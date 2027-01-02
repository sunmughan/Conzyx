package com.codeair.mhe.runtime

import android.content.Context
import com.codeair.mhe.network.HttpRetry
import com.codeair.mhe.model.ChangeItem
import com.codeair.mhe.model.ChatMessage
import com.codeair.mhe.model.ProjectKind
import com.codeair.mhe.model.ProviderKind
import com.codeair.mhe.model.ProviderProfile
import com.codeair.mhe.model.RuntimeEvent
import com.codeair.mhe.model.ToolRequest
import com.codeair.mhe.security.PermissionLevel
import com.codeair.mhe.security.SafetyGateway
import com.codeair.mhe.security.SafetyOperation
import com.codeair.mhe.security.chatGrantKey
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Bring-your-own-API agent: talks directly to an OpenAI-compatible
 * (`/chat/completions`) or Claude-compatible (`/messages`) endpoint using the
 * user's own API key. No binary install, no runtime updates.
 *
 * Bash tool loop: the model runs a command by emitting one fenced bash
 * block. The app executes it in the project Linux workspace by itself
 * (safety gated), shows the output in chat, returns it to the model and
 * the model continues. Commands never sit in the terminal waiting for a
 * manual Enter or Send.
 */
class CustomAgentBridge(
    private val secretFor: (ProviderProfile) -> String?,
    /**
     * Phase 4: rotates to the next healthy key when the provider rejects
     * the current one (HTTP 401/403/429). Returns the new secret, or null
     * when there is nothing else to try. When null, the bridge fails the
     * session on a key failure exactly as before.
     */
    private val rotateKey: ((providerId: String, reason: String) -> String?)? = null,
    private val context: Context? = null,
    private val safetyGateway: SafetyGateway? = null,
    /** Test seam: runs one bash command and returns its output text. */
    private val shellRunner: (suspend (String) -> String)? = null,
) : RuntimeBridge {
    private val launchGate = safetyGateway?.let { FullAccessLaunchGate(it) }
    @Volatile private var activeShellProcess: Process? = null
    private val eventBus = MutableSharedFlow<RuntimeEvent>(extraBufferCapacity = 64)
    override val events: Flow<RuntimeEvent> = eventBus

    internal enum class ApiType { OPENAI, ANTHROPIC }

    // QA Medium: stopSession used to be a no-op — a streaming request
    // could not be cancelled and kept reading until the server closed or
    // the 120s timeout. Active connections are now tracked per session
    // so stop disconnects the socket immediately.
    private val activeConnections = java.util.concurrent.ConcurrentHashMap<String, java.net.HttpURLConnection>()
    private val stoppedSessions = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    override suspend fun startSession(
        projectId: String,
        projectSlug: String,
        projectKind: ProjectKind,
        prompt: String,
        conversationHistory: List<ChatMessage>,
        provider: ProviderProfile,
        clientSessionId: String?,
        chatId: String?,
    ): String = withContext(Dispatchers.IO) {
        val sessionId = clientSessionId ?: UUID.randomUUID().toString()
        eventBus.emit(RuntimeEvent.SessionStarted(sessionId))
        val secret = secretFor(provider).orEmpty()
        if (secret.isBlank()) {
            eventBus.emit(
                RuntimeEvent.SessionFailed(
                    sessionId,
                    "No API key is saved. Add your key in Agent → Custom.",
                ),
            )
            return@withContext sessionId
        }
        val baseUrl = provider.resolvedBaseUrl.trim().trimEnd('/')
        if (baseUrl.isBlank()) {
            eventBus.emit(
                RuntimeEvent.SessionFailed(
                    sessionId,
                    "No API endpoint is configured. Set the base URL in Agent → Custom.",
                ),
            )
            return@withContext sessionId
        }
        val model = provider.model.trim()
        if (model.isBlank()) {
            eventBus.emit(
                RuntimeEvent.SessionFailed(
                    sessionId,
                    "No model is configured. Set the model in Agent → Custom.",
                ),
            )
            return@withContext sessionId
        }
        try {
            // Streaming: deltas are emitted live as they arrive so the chat shows
            // the reply growing instead of one silent "deciding" line until the
            // whole response is done. Endpoints that ignore stream=true fall back
            // to a single full response, which is then emitted chunked as before.
            val apiType = resolveApiType(provider)
            val messages = JSONArray()
            messages.put(JSONObject().put("role", "system").put("content", BASH_TOOL_INSTRUCTION))
            historyMessages(conversationHistory).let { history ->
                for (i in 0 until history.length()) messages.put(history.get(i))
            }
            messages.put(JSONObject().put("role", "user").put("content", prompt))
            var rounds = 0
            var lastText = ""
            while (true) {
                val turn = when (apiType) {
                    ApiType.ANTHROPIC -> callAnthropicTurn(baseUrl, secret, model, messages, sessionId, provider.kind.name)
                    ApiType.OPENAI -> callOpenAiTurn(baseUrl, secret, model, messages, sessionId, provider.kind.name)
                }
                lastText = turn.text
                turn.usage?.let { usage ->
                    eventBus.emit(RuntimeEvent.UsageReported(sessionId, usage))
                }
                val commands = extractBashCommands(turn.text)
                if (commands.isEmpty() || rounds >= MAX_BASH_ROUNDS || sessionId in stoppedSessions) break
                rounds++
                messages.put(JSONObject().put("role", "assistant").put("content", turn.text))
                val outputs = StringBuilder()
                for (command in commands) {
                    val output = executeBash(command, sessionId, projectId, projectSlug, chatId)
                    outputs.append("Command:\n").append(command).append("\nOutput:\n")
                        .append(output).append("\n\n")
                    eventBus.emit(
                        RuntimeEvent.AssistantDelta(
                            sessionId,
                            "\n\nTerminal output:\n```\n$output\n```\n",
                        ),
                    )
                }
                messages.put(
                    JSONObject().put("role", "user").put(
                        "content",
                        "Terminal output from your bash command(s):\n$outputs" +
                            "Continue the task. Run another bash block only if needed.",
                    ),
                )
            }
            if (lastText.isBlank()) {
                eventBus.emit(RuntimeEvent.SessionFailed(sessionId, "The API returned an empty response."))
                postTaskResult(projectSlug, failed = true, detail = "The API returned an empty response.")
            } else {
                eventBus.emit(RuntimeEvent.SessionCompleted(sessionId))
                postTaskResult(projectSlug, failed = false, detail = "Custom API finished the task in $projectSlug.")
            }
        } catch (e: Exception) {
            // A session stopped by the user is completed, not failed: the
            // disconnect below breaks the read loop with a SocketException.
            if (stoppedSessions.remove(sessionId)) {
                eventBus.emit(RuntimeEvent.SessionCompleted(sessionId))
            } else {
                val reason = "Custom API error: ${e.message?.take(200) ?: "unknown error"}"
                eventBus.emit(RuntimeEvent.SessionFailed(sessionId, reason))
                postTaskResult(projectSlug, failed = true, detail = reason)
            }
        }
        sessionId
    }

    private fun resolveApiType(provider: ProviderProfile): ApiType = when (provider.kind) {
        ProviderKind.ANTHROPIC -> ApiType.ANTHROPIC
        // OpenRouter and other OpenAI-protocol providers use chat completions.
        ProviderKind.LLM_ROUTER -> ApiType.OPENAI
        // Custom API: the API type is stored in dshApi ("anthropic-messages" | "openai-completions").
        else -> if (provider.dshApi == "anthropic-messages") ApiType.ANTHROPIC else ApiType.OPENAI
    }

    private fun historyMessages(history: List<ChatMessage>): JSONArray {
        val messages = JSONArray()
        history.takeLast(20).forEach { message ->
            if (message.text.isNotBlank()) {
                messages.put(
                    JSONObject()
                        .put("role", if (message.fromUser) "user" else "assistant")
                        .put("content", message.text),
                )
            }
        }
        return messages
    }

    private data class ApiTurnResult(
        val text: String,
        val usage: com.codeair.mhe.model.ProviderUsage? = null,
    )

    /** Task complete alert through the one notification policy. This
     * bridge runs without a foreground service, so it posts the result
     * directly like the other bridges do through theirs. */
    private fun postTaskResult(projectSlug: String, failed: Boolean, detail: String) {
        val ctx = context ?: return
        runCatching {
            NotificationCoordinator.postResult(
                ctx,
                if (failed) "Task needs attention" else "Task complete",
                detail,
                failed,
            )
        }
    }

    /**
     * One model turn: sends [messages] (which already ends with the user
     * prompt) and returns the assistant text. Text deltas stream live via
     * [RuntimeEvent.AssistantDelta]; a non-streamed answer is emitted
     * chunked, as before.
     */
    private suspend fun callOpenAiTurn(
        baseUrl: String,
        secret: String,
        model: String,
        messages: JSONArray,
        sessionId: String,
        providerId: String,
    ): ApiTurnResult {
        val body = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("max_tokens", 4096)
            .put("stream", true)
        var streamedUsage: com.codeair.mhe.model.ProviderUsage? = null
        val (response, streamed) = postStreaming(
            "$baseUrl/chat/completions", secret, body.toString(), anthropic = false, sessionId = sessionId,
            providerId = providerId,
            onDelta = { chunk -> eventBus.tryEmit(RuntimeEvent.AssistantDelta(sessionId, chunk)) },
            extractDelta = { json ->
                // Usage rides the final chunk on providers that report
                // it. Absent usage stays unknown, never estimated.
                ProviderUsageParser.openAi(json)?.let { streamedUsage = it }
                json.optJSONArray("choices")?.optJSONObject(0)
                    ?.optJSONObject("delta")?.optString("content").orEmpty()
            },
        )
        if (!streamed) {
            val json = JSONObject(response)
            if (json.has("error")) {
                throw IllegalStateException(json.getJSONObject("error").optString("message", "API error"))
            }
            val message = json.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
            val content = message.optString("content").orEmpty()
            if (content.isNotBlank()) {
                content.chunked(600).forEach { eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, it)) }
            }
            return ApiTurnResult(content, ProviderUsageParser.openAi(json))
        }
        return ApiTurnResult(response, streamedUsage)
    }

    private suspend fun callAnthropicTurn(
        baseUrl: String,
        secret: String,
        model: String,
        messages: JSONArray,
        sessionId: String,
        providerId: String,
    ): ApiTurnResult {
        // Anthropic takes the system prompt as a top level field, not a
        // system role message.
        val chatMessages = JSONArray()
        var systemText = ""
        for (i in 0 until messages.length()) {
            val message = messages.getJSONObject(i)
            if (message.optString("role") == "system") {
                systemText = message.optString("content")
            } else {
                chatMessages.put(message)
            }
        }
        val body = JSONObject()
            .put("model", model)
            .put("max_tokens", 4096)
            .put("messages", chatMessages)
            .put("stream", true)
        if (systemText.isNotBlank()) body.put("system", systemText)
        // Anthropic streams usage in two parts: input tokens on
        // message_start, cumulative output tokens on message_delta.
        var streamedInput: Long? = null
        var streamedOutput: Long? = null
        val (response, streamed) = postStreaming(
            "$baseUrl/messages", secret, body.toString(), anthropic = true, sessionId = sessionId,
            providerId = providerId,
            onDelta = { chunk -> eventBus.tryEmit(RuntimeEvent.AssistantDelta(sessionId, chunk)) },
            extractDelta = { json ->
                when (json.optString("type")) {
                    "message_start" -> {
                        val usage = json.optJSONObject("message")?.optJSONObject("usage")
                        streamedInput = usage?.optLong("input_tokens", 0L)?.takeIf { it > 0L }
                            ?: streamedInput
                        streamedOutput = usage?.optLong("output_tokens", 0L)?.takeIf { it > 0L }
                            ?: streamedOutput
                    }
                    "message_delta" -> {
                        val usage = json.optJSONObject("usage")
                        streamedOutput = usage?.optLong("output_tokens", 0L)?.takeIf { it > 0L }
                            ?: streamedOutput
                    }
                }
                if (json.optString("type") == "content_block_delta") {
                    json.optJSONObject("delta")?.optString("text").orEmpty()
                } else {
                    ""
                }
            },
        )
        if (!streamed) {
            val json = JSONObject(response)
            if (json.has("error")) {
                val error = json.optJSONObject("error")
                throw IllegalStateException(error?.optString("message", "API error") ?: "API error")
            }
            val content = json.getJSONArray("content")
            val text = StringBuilder()
            for (i in 0 until content.length()) {
                val block = content.getJSONObject(i)
                if (block.optString("type") == "text") text.append(block.optString("text"))
            }
            val textOut = text.toString()
            if (textOut.isNotBlank()) {
                textOut.chunked(600).forEach { eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, it)) }
            }
            return ApiTurnResult(textOut, ProviderUsageParser.anthropic(json))
        }
        val streamedUsage = if (streamedInput == null && streamedOutput == null) {
            null
        } else {
            com.codeair.mhe.model.ProviderUsage(
                inputTokens = streamedInput,
                outputTokens = streamedOutput,
                totalTokens = if (streamedInput != null && streamedOutput != null) {
                    streamedInput!! + streamedOutput!!
                } else {
                    null
                },
                source = "Provider",
            )
        }
        return ApiTurnResult(response, streamedUsage)
    }

    /**
     * POSTs [body] and returns the full response text plus whether it arrived as
     * a live SSE stream. When the server answers with `text/event-stream`, each
     * `data:` chunk is parsed with [extractDelta] and forwarded to [onDelta]
     * immediately so the UI streams. When the server ignores `stream=true` and
     * answers with plain JSON, the whole body is returned with streamed=false
     * and the caller parses it the old way.
     */
    private fun postStreaming(
        url: String,
        secret: String,
        body: String,
        anthropic: Boolean,
        sessionId: String,
        providerId: String,
        onDelta: (String) -> Unit,
        extractDelta: (JSONObject) -> String,
    ): Pair<String, Boolean> {
        // QA Medium: one transient 429/5xx used to be final. The initial
        // request is retried with backoff before the error path throws.
        // Phase 4: a 401/403/429 rotates to the next healthy key instead of
        // retrying the dead one. Rotation happens at most once per request.
        // shortcut: a 200 response carrying an error payload does not rotate
        // (only the HTTP status is checked); that upgrade parses the error
        // body for quota/auth signals before failing.
        var attempt = 0
        var currentSecret = secret
        var rotated = false
        while (true) {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 30_000
                readTimeout = 120_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "text/event-stream")
                if (anthropic) {
                    setRequestProperty("x-api-key", currentSecret)
                    setRequestProperty("anthropic-version", "2023-06-01")
                } else {
                    setRequestProperty("Authorization", "Bearer $currentSecret")
                }
            }
            try {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                if (!rotated && rotateKey != null && code in KEY_FAILURE_CODES) {
                    val next = rotateKey(providerId, "HTTP $code")
                        ?.takeIf { it.isNotBlank() && it != currentSecret }
                    if (next != null) {
                        rotated = true
                        currentSecret = next
                        runCatching { conn.disconnect() }
                        continue
                    }
                }
                if (HttpRetry.isRetryable(code) &&
                    attempt < HttpRetry.MAX_ATTEMPTS - 1
                ) {
                    val retryAfter = conn.getHeaderField("Retry-After")
                    HttpRetry.sleepBeforeRetry(attempt, retryAfter)
                    attempt++
                    continue
                }
                activeConnections[sessionId] = conn
                try {
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            if (code !in 200..299) {
                // QA Medium: errorStream is null when the connection fails
                // before any response exists — reading it NPE'd and lost
                // the HTTP code. A null stream reads as an empty body.
                val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IllegalStateException(friendlyError(response, code).take(200))
            }
            val isEventStream = (conn.contentType ?: "").contains("text/event-stream")
            if (!isEventStream) {
                return stream.bufferedReader().use { it.readText() } to false
            }
            val accumulated = StringBuilder()
            // Runs inside startSession's withContext(Dispatchers.IO), so these
            // blocking reads stay off the main thread.
            val reader = stream.bufferedReader()
            // QA Medium: legal SSE splits one event's JSON across several
            // consecutive `data:` lines — each line alone is not valid
            // JSON and used to be silently dropped. Lines are accumulated
            // per event (blank line = event boundary) and parsed joined.
            val eventData = StringBuilder()
            fun flushEvent() {
                if (eventData.isEmpty()) return
                val payload = eventData.toString()
                eventData.clear()
                if (payload == "[DONE]") return
                val delta = runCatching { extractDelta(JSONObject(payload)) }.getOrDefault("")
                if (delta.isNotEmpty()) {
                    accumulated.append(delta)
                    runCatching { onDelta(delta) }
                }
            }
            while (true) {
                val line = reader.readLine() ?: break
                val trimmed = line.trim()
                if (trimmed.isEmpty()) {
                    flushEvent()
                    continue
                }
                if (!trimmed.startsWith("data:")) continue
                val payload = trimmed.removePrefix("data:").trim()
                if (payload.isEmpty()) continue
                if (eventData.isNotEmpty()) eventData.append('\n')
                eventData.append(payload)
            }
            flushEvent()
            return accumulated.toString() to true
            } finally {
                activeConnections.remove(sessionId, conn)
            }
        } finally {
            // Disconnects the attempt's connection on every path: the
            // retry-continue above, and the success path (already
            // removed from the map; disconnect is idempotent).
            conn.disconnect()
        }
        }
    }

    /**
     * Runs one model bash command by itself in the project Linux
     * workspace and returns its output. No terminal input, no manual
     * Enter: the process is spawned directly and waited on.
     */
    private suspend fun executeBash(
        command: String,
        sessionId: String,
        projectId: String,
        projectSlug: String,
        chatId: String?,
    ): String {
        eventBus.emit(RuntimeEvent.ToolStarted(sessionId, "bash", command))
        val output = runCatching {
            shellRunner?.invoke(command) ?: runGuestShell(command, sessionId, projectId, projectSlug, chatId) { live ->
                eventBus.emit(RuntimeEvent.ToolOutput(sessionId, "bash", command, live, isFinal = false))
            }
        }.getOrElse { "Error: ${it.message.orEmpty().ifBlank { "command failed" }}" }
        eventBus.emit(RuntimeEvent.ToolOutput(sessionId, "bash", command, output))
        eventBus.emit(RuntimeEvent.ToolCompleted(sessionId, "bash", output.lineSequence().firstOrNull().orEmpty()))
        return output
    }

    /** Manual input from the embedded panel goes to the same process. */
    fun sendShellInput(text: String): Boolean = runCatching {
        val process = activeShellProcess ?: return false
        process.outputStream.write((text + "\n").toByteArray())
        process.outputStream.flush()
        true
    }.getOrDefault(false)

    fun stopShell() {
        activeShellProcess?.destroy()
    }

    private suspend fun runGuestShell(
        command: String,
        sessionId: String,
        projectId: String,
        projectSlug: String,
        chatId: String?,
        onLiveOutput: suspend (String) -> Unit = {},
    ): String {
        val appContext = context ?: return "Error: terminal is not available for this agent."
        val installer = RuntimeInstaller(appContext)
        if (!installer.isInstalled()) return "Error: the Linux runtime is not installed."
        val gate = launchGate
        if (gate != null) {
            val approved = gate.authorizeShellCommand(
                operation = SafetyOperation.ShellExec(command, "/workspace/$projectSlug"),
                sessionId = sessionId,
                projectId = projectSlug,
                emit = { eventBus.emit(it) },
                chatId = chatGrantKey(projectSlug, chatId),
            )
            if (!approved) return "Error: command was not approved."
        }
        val installed = installer.installedRuntime()
        val workspace = WorkspaceCheckpoints(appContext.filesDir).ensureWorkspace(projectId)
        val outputFile = File(appContext.cacheDir, "custom-shell-${System.nanoTime()}.log")
        return try {
            val process = installer.process(
                installed.proot,
                installed.rootfs,
                workspace,
                emptyMap(),
                listOf("bash", "-lc", command),
                guestWorkspacePath = "/workspace/$projectSlug",
                emulateHardLinks = false,
                outputFile = outputFile,
            )
            activeShellProcess = process
            val deadline = System.currentTimeMillis() + SHELL_TIMEOUT_SECONDS * 1000
            var lastLive = ""
            while (process.isAlive && System.currentTimeMillis() < deadline) {
                delay(300)
                val live = runCatching { outputFile.readText() }.getOrDefault("")
                if (live.isNotBlank() && live != lastLive) {
                    lastLive = live
                    onLiveOutput(live.takeLast(32_000))
                }
            }
            val finished = !process.isAlive
            activeShellProcess = null
            if (!finished) {
                runCatching { process.destroyForcibly() }
                return "Error: command timed out after $SHELL_TIMEOUT_SECONDS seconds.\n" +
                    outputFile.readTailText(MAX_TOOL_OUTPUT_BYTES).trim()
            }
            val out = outputFile.readTailText(MAX_TOOL_OUTPUT_BYTES).trim()
            "exit=${process.exitValue()}\n$out".trim()
        } finally {
            activeShellProcess = null
            runCatching { outputFile.delete() }
        }
    }

    private fun friendlyError(response: String, code: Int): String {
        val parsed = runCatching {
            val json = JSONObject(response)
            json.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: json.optString("error").takeIf { it.isNotBlank() }
        }.getOrNull()
        return parsed ?: "HTTP $code"
    }

    override suspend fun respondToApproval(request: ToolRequest, approved: Boolean) {
        launchGate?.respondToCommandApproval(request.approvalId, approved)
    }

    override suspend fun respondToApprovalWithLevel(
        request: ToolRequest,
        approved: Boolean,
        level: PermissionLevel,
    ) {
        launchGate?.respondToCommandApproval(request.approvalId, approved, level)
    }

    override suspend fun stopSession(sessionId: String) {
        stoppedSessions += sessionId
        launchGate?.abortPendingForSession(sessionId)
        runCatching { activeShellProcess?.destroyForcibly() }
        // Session ids are UUIDs and never repeat; still, keep the set
        // bounded for long-running processes.
        if (stoppedSessions.size > 200) stoppedSessions.clear()
        activeConnections[sessionId]?.disconnect()
    }
    override suspend fun stopActiveSession() {
        stoppedSessions += activeConnections.keys
        activeConnections.values.forEach { runCatching { it.disconnect() } }
    }
    override suspend fun undoLastChanges(projectId: String): Boolean = false
    override suspend fun acceptLastChanges(projectId: String) = Unit
    override suspend fun loadPendingChanges(projectId: String): List<ChangeItem> = emptyList()
    override suspend fun undoFileChange(projectId: String, path: String): Boolean = false
    override suspend fun acceptFileChange(projectId: String, path: String): Boolean = false

    private companion object {
        // HTTP statuses that mean "this key is dead" (matches
        // ApiKeyFailoverCoordinator.isKeyFailure): rotating to the next key
        // beats retrying the same one.
        val KEY_FAILURE_CODES = setOf(401, 403, 429)
        const val MAX_BASH_ROUNDS = 12
        const val SHELL_TIMEOUT_SECONDS = 120L
        const val MAX_TOOL_OUTPUT_BYTES = 32 * 1024
        const val BASH_TOOL_INSTRUCTION =
            "You are the coding agent inside Conzyx on Android. You have a real bash terminal " +
                "in the project Linux workspace. To run a command, emit exactly one fenced bash " +
                "code block and stop. Conzyx runs it by itself, shows the output in chat and " +
                "returns it to you. Never ask the user to run a command or press Enter. " +
                "After the output returns, continue the task."
    }
}

/** Bash commands the model asked to run, from fenced bash/sh/shell blocks. */
internal fun extractBashCommands(text: String): List<String> =
    Regex("```(?:bash|sh|shell)\\s*\\n(.*?)```", RegexOption.DOT_MATCHES_ALL)
        .findAll(text)
        .map { it.groupValues[1].trim() }
        .filter { it.isNotBlank() }
        .toList()
