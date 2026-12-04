package com.codeair.mhe.runtime

import com.codeair.mhe.network.HttpRetry
import com.codeair.mhe.model.ChangeItem
import com.codeair.mhe.model.ChatMessage
import com.codeair.mhe.model.ProjectKind
import com.codeair.mhe.model.ProviderKind
import com.codeair.mhe.model.ProviderProfile
import com.codeair.mhe.model.RuntimeEvent
import com.codeair.mhe.model.ToolRequest
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.Dispatchers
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
 * This is direct API chat — it answers via the configured model but does not
 * edit files or run tools. For full agentic code execution, install one of the
 * harness agents (Claude Code, DeepSeek, Antigravity).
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
    /**
     * Item 18: the MCP tools this agent may call, as native model tools
     * (list_mcp_tools / call_mcp_tool), executed in-app through
     * [McpToolRouter]. When null no tools are declared and the bridge
     * behaves exactly as before: direct API chat, no tool loop.
     */
    private val mcpTools: McpAgentTools? = null,
) : RuntimeBridge {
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
        rolePermissions: com.codeair.mhe.agent.team.model.TeamRolePermissions?,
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
            // Item 18: the tool loop. With no MCP tools this is exactly one
            // turn, as before. With tools, the model may call list_mcp_tools
            // / call_mcp_tool; each call executes in-app and its result is
            // fed back as the next turn, up to MAX_MCP_TOOL_ROUNDS rounds.
            // Streaming: deltas are emitted live as they arrive so the chat shows
            // the reply growing instead of one silent "deciding" line until the
            // whole response is done. Endpoints that ignore stream=true fall back
            // to a single full response, which is then emitted chunked as before.
            val apiType = resolveApiType(provider)
            val messages = JSONArray()
            historyMessages(conversationHistory).let { history ->
                for (i in 0 until history.length()) messages.put(history.get(i))
            }
            messages.put(JSONObject().put("role", "user").put("content", prompt))
            var anyText = false
            var rounds = 0
            while (true) {
                val turn = when (apiType) {
                    ApiType.ANTHROPIC -> callAnthropicTurn(baseUrl, secret, model, messages, sessionId, provider.kind.name)
                    ApiType.OPENAI -> callOpenAiTurn(baseUrl, secret, model, messages, sessionId, provider.kind.name)
                }
                if (turn.text.isNotBlank()) anyText = true
                if (turn.toolCalls.isEmpty() || mcpTools == null || rounds >= MAX_MCP_TOOL_ROUNDS) break
                rounds++
                appendToolTurn(messages, apiType, turn, projectId, sessionId)
            }
            if (!anyText) {
                eventBus.emit(RuntimeEvent.SessionFailed(sessionId, "The API returned an empty response."))
            } else {
                eventBus.emit(RuntimeEvent.SessionCompleted(sessionId))
            }
        } catch (e: Exception) {
            // A session stopped by the user is completed, not failed: the
            // disconnect below breaks the read loop with a SocketException.
            if (stoppedSessions.remove(sessionId)) {
                eventBus.emit(RuntimeEvent.SessionCompleted(sessionId))
            } else {
                eventBus.emit(
                    RuntimeEvent.SessionFailed(
                        sessionId,
                        "Custom API error: ${e.message?.take(200) ?: "unknown error"}",
                    ),
                )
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

    // ---- Item 18: native MCP tool calling for the Custom API bridge. ----
    // The model only ever sees two tools, the same pair the Gemini loop
    // declares in geminiFunctionDeclarations(): discover, then call. The
    // calls execute in-app through McpToolRouter, so permission checks and
    // audit logging are the same as the Antigravity path.

    private data class ApiTurnResult(val text: String, val toolCalls: List<McpToolCall>)

    private fun mcpRouter(projectId: String?): McpToolRouter = McpToolRouter(mcpTools, projectId)

    private fun executeMcpToolCall(call: McpToolCall, projectId: String?): String {
        val router = mcpRouter(projectId)
        return when (call.name) {
            "list_mcp_tools" -> router.listTools()
            "call_mcp_tool" -> {
                val args = runCatching { JSONObject(call.argumentsJson) }.getOrNull() ?: JSONObject()
                val arguments = args.optJSONObject("arguments")
                    ?: runCatching { JSONObject(args.optString("arguments")) }.getOrNull()
                    ?: JSONObject()
                router.callTool(args.optString("server_id"), args.optString("tool_name"), arguments, projectId)
            }
            else -> "Error: unknown tool '${call.name}'."
        }
    }

    /**
     * Runs one tool round: executes every call from [turn] (emitting
     * ToolStarted/ToolCompleted so the UI shows it), then appends the
     * assistant message carrying the calls plus one result message per call,
     * in the wire shape the provider expects. The next turn then continues
     * from these messages.
     */
    private suspend fun appendToolTurn(
        messages: JSONArray,
        apiType: ApiType,
        turn: ApiTurnResult,
        projectId: String?,
        sessionId: String,
    ) {
        val results = turn.toolCalls.map { call ->
            val label = if (call.name == "call_mcp_tool") {
                runCatching { JSONObject(call.argumentsJson) }.getOrNull()
                    ?.let { "${it.optString("server_id")}:${it.optString("tool_name")}" }
                    ?: "call_mcp_tool"
            } else {
                call.name
            }
            eventBus.emit(RuntimeEvent.ToolStarted(sessionId, call.name, label))
            val result = executeMcpToolCall(call, projectId)
            eventBus.emit(RuntimeEvent.ToolCompleted(sessionId, call.name, result.take(200)))
            call to result
        }
        when (apiType) {
            ApiType.ANTHROPIC -> {
                val content = JSONArray()
                if (turn.text.isNotBlank()) {
                    content.put(JSONObject().put("type", "text").put("text", turn.text))
                }
                for ((call, _) in results) {
                    content.put(
                        JSONObject().put("type", "tool_use").put("id", call.id)
                            .put("name", call.name)
                            .put(
                                "input",
                                runCatching { JSONObject(call.argumentsJson) }.getOrNull() ?: JSONObject(),
                            ),
                    )
                }
                messages.put(JSONObject().put("role", "assistant").put("content", content))
                for ((call, result) in results) {
                    messages.put(
                        JSONObject().put("role", "user").put(
                            "content",
                            JSONArray().put(
                                JSONObject().put("type", "tool_result")
                                    .put("tool_use_id", call.id).put("content", result),
                            ),
                        ),
                    )
                }
            }
            ApiType.OPENAI -> {
                val toolCallsJson = JSONArray()
                for ((call, _) in results) {
                    toolCallsJson.put(
                        JSONObject().put("id", call.id).put("type", "function")
                            .put(
                                "function",
                                JSONObject().put("name", call.name)
                                    .put("arguments", call.argumentsJson),
                            ),
                    )
                }
                val assistant = JSONObject().put("role", "assistant")
                    .put("content", turn.text)
                    .put("tool_calls", toolCallsJson)
                messages.put(assistant)
                for ((call, result) in results) {
                    messages.put(
                        JSONObject().put("role", "tool")
                            .put("tool_call_id", call.id).put("content", result),
                    )
                }
            }
        }
    }

    private fun mcpToolDeclarations(): List<Triple<String, String, JSONObject>> {
        val noParams = JSONObject().put("type", "object").put("properties", JSONObject())
        val callParams = JSONObject().put("type", "object")
            .put(
                "properties",
                JSONObject()
                    .put("server_id", JSONObject().put("type", "string").put("description", "The MCP server id from list_mcp_tools."))
                    .put("tool_name", JSONObject().put("type", "string").put("description", "The MCP tool name from list_mcp_tools."))
                    .put("arguments", JSONObject().put("type", "object").put("description", "Arguments for the tool, matching its input schema.")),
            )
            .put("required", JSONArray(listOf("server_id", "tool_name")))
        return listOf(
            Triple(
                "list_mcp_tools",
                "List the tools offered by the project's configured MCP servers. " +
                    "Call this first to discover what external tools are available before calling one.",
                noParams,
            ),
            Triple(
                "call_mcp_tool",
                "Call one tool on one MCP server. The server_id and tool_name come from list_mcp_tools. " +
                    "Arguments must match the tool's input schema. The call is permission-checked and " +
                    "audit-logged; a denied or approval-required tool returns an error instead of running.",
                callParams,
            ),
        )
    }

    private fun anthropicMcpTools(): JSONArray = JSONArray().apply {
        for ((name, description, parameters) in mcpToolDeclarations()) {
            put(
                JSONObject().put("name", name).put("description", description)
                    .put("input_schema", parameters),
            )
        }
    }

    private fun openAiMcpTools(): JSONArray = JSONArray().apply {
        for ((name, description, parameters) in mcpToolDeclarations()) {
            put(
                JSONObject().put("type", "function").put(
                    "function",
                    JSONObject().put("name", name).put("description", description)
                        .put("parameters", parameters),
                ),
            )
        }
    }

    /**
     * One model turn: sends [messages] (which already ends with the user
     * prompt or the last tool results) and returns the assistant text plus
     * any MCP tool calls the model made. Text deltas stream live via
     * [RuntimeEvent.AssistantDelta]; a non-streamed answer is emitted
     * chunked, as before. Tools are declared only when [mcpTools] is set.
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
        if (mcpTools != null) body.put("tools", openAiMcpTools())
        val collector = StreamingToolCollector(ApiType.OPENAI)
        val (response, streamed) = postStreaming(
            "$baseUrl/chat/completions", secret, body.toString(), anthropic = false, sessionId = sessionId,
            providerId = providerId,
            onDelta = { chunk -> eventBus.tryEmit(RuntimeEvent.AssistantDelta(sessionId, chunk)) },
            extractDelta = { json ->
                json.optJSONArray("choices")?.optJSONObject(0)
                    ?.optJSONObject("delta")?.optString("content").orEmpty()
            },
            onEventJson = collector::onEvent,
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
            return ApiTurnResult(content, parseOpenAiToolCalls(message))
        }
        return ApiTurnResult(response, collector.finish())
    }

    private fun parseOpenAiToolCalls(message: JSONObject): List<McpToolCall> {
        val calls = message.optJSONArray("tool_calls") ?: return emptyList()
        return (0 until calls.length()).mapNotNull { i ->
            val call = calls.optJSONObject(i) ?: return@mapNotNull null
            val function = call.optJSONObject("function") ?: return@mapNotNull null
            val name = function.optString("name")
            if (name.isBlank()) null else McpToolCall(
                id = call.optString("id").ifBlank { UUID.randomUUID().toString() },
                name = name,
                argumentsJson = function.optString("arguments").ifBlank { "{}" },
            )
        }
    }

    private suspend fun callAnthropicTurn(
        baseUrl: String,
        secret: String,
        model: String,
        messages: JSONArray,
        sessionId: String,
        providerId: String,
    ): ApiTurnResult {
        val body = JSONObject()
            .put("model", model)
            .put("max_tokens", 4096)
            .put("messages", messages)
            .put("stream", true)
        if (mcpTools != null) body.put("tools", anthropicMcpTools())
        val collector = StreamingToolCollector(ApiType.ANTHROPIC)
        val (response, streamed) = postStreaming(
            "$baseUrl/messages", secret, body.toString(), anthropic = true, sessionId = sessionId,
            providerId = providerId,
            onDelta = { chunk -> eventBus.tryEmit(RuntimeEvent.AssistantDelta(sessionId, chunk)) },
            extractDelta = { json ->
                if (json.optString("type") == "content_block_delta") {
                    json.optJSONObject("delta")?.optString("text").orEmpty()
                } else {
                    ""
                }
            },
            onEventJson = collector::onEvent,
        )
        if (!streamed) {
            val json = JSONObject(response)
            if (json.has("error")) {
                val error = json.optJSONObject("error")
                throw IllegalStateException(error?.optString("message", "API error") ?: "API error")
            }
            val content = json.getJSONArray("content")
            val text = StringBuilder()
            val toolCalls = ArrayList<McpToolCall>()
            for (i in 0 until content.length()) {
                val block = content.getJSONObject(i)
                when (block.optString("type")) {
                    "text" -> text.append(block.optString("text"))
                    "tool_use" -> {
                        val name = block.optString("name")
                        if (name.isNotBlank()) {
                            toolCalls.add(
                                McpToolCall(
                                    id = block.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    name = name,
                                    argumentsJson = block.optJSONObject("input")?.toString() ?: "{}",
                                ),
                            )
                        }
                    }
                }
            }
            val textOut = text.toString()
            if (textOut.isNotBlank()) {
                textOut.chunked(600).forEach { eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, it)) }
            }
            return ApiTurnResult(textOut, toolCalls)
        }
        return ApiTurnResult(response, collector.finish())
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
        // Item 18: every parsed SSE event is also offered here so a caller
        // can collect tool calls out of a stream. Null means text only.
        onEventJson: ((JSONObject) -> Unit)? = null,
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
                runCatching { onEventJson?.invoke(JSONObject(payload)) }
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

    private fun friendlyError(response: String, code: Int): String {
        val parsed = runCatching {
            val json = JSONObject(response)
            json.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: json.optString("error").takeIf { it.isNotBlank() }
        }.getOrNull()
        return parsed ?: "HTTP $code"
    }

    // The Custom agent is direct-API chat: no tools, no file operations.
    override suspend fun respondToApproval(request: ToolRequest, approved: Boolean) = Unit
    override suspend fun stopSession(sessionId: String) {
        stoppedSessions += sessionId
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

        /** Item 18: cap on consecutive MCP tool rounds per session. */
        const val MAX_MCP_TOOL_ROUNDS = 8
    }
}

/** Item 18: one MCP tool call the model asked for in a turn. */
internal data class McpToolCall(
    val id: String,
    val name: String,
    /** Raw JSON object string of the function's arguments. */
    val argumentsJson: String,
)

/**
 * Item 18: collects MCP tool calls out of a streamed response.
 *
 * Anthropic streams tool_use as content_block_start (id + name) followed by
 * input_json_delta fragments; the initial `"input": {}` in the start block
 * is a placeholder and is NOT part of the streamed JSON. OpenAI streams
 * tool_calls deltas keyed by index, with name and arguments arriving in
 * fragments. Unknown events are ignored, so text-only streams pass through
 * untouched. [finish] returns the completed calls in order.
 */
internal class StreamingToolCollector(private val apiType: CustomAgentBridge.ApiType) {

    private var anthropicId = ""
    private var anthropicName = ""
    private val anthropicInput = StringBuilder()
    private var anthropicActive = false

    private data class OpenAiCall(var id: String = "", var name: String = "", val args: StringBuilder = StringBuilder())

    private val openAiCalls = LinkedHashMap<Int, OpenAiCall>()
    private val finished = ArrayList<McpToolCall>()

    fun onEvent(event: JSONObject) {
        when (apiType) {
            CustomAgentBridge.ApiType.ANTHROPIC -> onAnthropicEvent(event)
            CustomAgentBridge.ApiType.OPENAI -> onOpenAiEvent(event)
        }
    }

    private fun onAnthropicEvent(event: JSONObject) {
        when (event.optString("type")) {
            "content_block_start" -> {
                val block = event.optJSONObject("content_block") ?: return
                if (block.optString("type") == "tool_use") {
                    anthropicId = block.optString("id")
                    anthropicName = block.optString("name")
                    anthropicInput.clear()
                    anthropicActive = true
                }
            }
            "content_block_delta" -> {
                val delta = event.optJSONObject("delta") ?: return
                if (delta.optString("type") == "input_json_delta") {
                    anthropicInput.append(delta.optString("partial_json"))
                }
            }
            "content_block_stop" -> {
                if (anthropicActive && anthropicName.isNotBlank()) {
                    finished.add(
                        McpToolCall(
                            id = anthropicId.ifBlank { UUID.randomUUID().toString() },
                            name = anthropicName,
                            argumentsJson = anthropicInput.toString().ifBlank { "{}" },
                        ),
                    )
                }
                anthropicActive = false
                anthropicId = ""
                anthropicName = ""
                anthropicInput.clear()
            }
        }
    }

    private fun onOpenAiEvent(event: JSONObject) {
        val delta = event.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta") ?: return
        val toolCalls = delta.optJSONArray("tool_calls") ?: return
        for (i in 0 until toolCalls.length()) {
            val call = toolCalls.optJSONObject(i) ?: continue
            val index = call.optInt("index", 0)
            val slot = openAiCalls.getOrPut(index) { OpenAiCall() }
            call.optString("id").takeIf { it.isNotBlank() }?.let { slot.id = it }
            val function = call.optJSONObject("function") ?: continue
            function.optString("name").takeIf { it.isNotBlank() }?.let { slot.name = it }
            function.optString("arguments").takeIf { it.isNotBlank() }?.let { slot.args.append(it) }
        }
    }

    fun finish(): List<McpToolCall> {
        if (anthropicActive && anthropicName.isNotBlank()) {
            finished.add(
                McpToolCall(
                    id = anthropicId.ifBlank { UUID.randomUUID().toString() },
                    name = anthropicName,
                    argumentsJson = anthropicInput.toString().ifBlank { "{}" },
                ),
            )
            anthropicActive = false
        }
        for ((_, call) in openAiCalls) {
            if (call.name.isNotBlank()) {
                finished.add(
                    McpToolCall(
                        id = call.id.ifBlank { UUID.randomUUID().toString() },
                        name = call.name,
                        argumentsJson = call.args.toString().ifBlank { "{}" },
                    ),
                )
            }
        }
        return finished
    }
}
