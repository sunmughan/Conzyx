package com.codeair.mhe.agent

import com.codeair.mhe.model.ActiveRoadmap
import com.codeair.mhe.model.ActivityItem
import com.codeair.mhe.model.ChatAttachment
import com.codeair.mhe.model.ChatMessage
import com.codeair.mhe.model.ExecutionMode
import com.codeair.mhe.ui.RoadmapParser
import com.codeair.mhe.model.ScratchpadItem
import com.codeair.mhe.model.StepStatus
import com.codeair.mhe.model.TaskStatus
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Controller responsible for managing chat execution, message history,
 * prompt construction, attachment sanitization, and stream response parsing.
 * Decoupled from MainViewModel for architectural separation and unit testing.
 */
class AgentChatController {

    companion object {
        const val MAX_ATTACHMENTS_PER_MESSAGE = 10
        const val MAX_FAILURE_OUTPUT_CHARS = 600
        const val MAX_SYSTEM_MESSAGE_BLOCKS = 8
        val TASK_RESULT_MARKER: Regex =
            Regex("""Task id "([^"]+)" finished with result: Command exited with code (-?\d+)""")

        /** Text/log extensions a picked file may carry. */
        val SUPPORTED_TEXT_EXTENSIONS: Set<String> = setOf(
            "txt", "md", "markdown", "json", "jsonl", "csv", "tsv", "xml", "yaml", "yml", "log",
            "kt", "kts", "java", "py", "js", "mjs", "cjs", "ts", "tsx", "jsx", "html", "htm",
            "css", "scss", "sass", "less", "c", "cc", "cpp", "h", "hpp", "sh", "bash", "zsh",
            "gradle", "properties", "toml", "ini", "conf", "sql", "pdf", "out", "err", "env",
        )

        /** Archive extensions a picked file may carry. */
        val ARCHIVE_EXTENSIONS: Set<String> = setOf("zip", "rar", "7z")

        /** MIME types a picked archive may report. */
        val ARCHIVE_MIME_TYPES: Set<String> = setOf(
            "application/zip",
            "application/x-zip-compressed",
            "application/vnd.rar",
            "application/x-rar-compressed",
            "application/x-7z-compressed",
        )

        /** Longest side, in pixels, an attached image may keep (AntiGravity parity: 2000 px). */
        const val MAX_IMAGE_SIDE_PX = 2000
    }

    /**
     * Largest side of an image after downscaling to [MAX_IMAGE_SIDE_PX] px,
     * keeping the aspect ratio. Images already inside the cap come back
     * unchanged, as do degenerate sizes.
     */
    fun downscaledDimensions(width: Int, height: Int, maxSide: Int = MAX_IMAGE_SIDE_PX): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return width to height
        val longest = maxOf(width, height)
        if (longest <= maxSide) return width to height
        val scale = maxSide.toDouble() / longest
        return maxOf(1, (width * scale).roundToInt()) to maxOf(1, (height * scale).roundToInt())
    }

    /**
     * Sanitizes attachment names to prevent path traversal or unsafe characters.
     */
    fun sanitizeAttachmentName(name: String): String {
        val clean = name.substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9._ -]"), "_")
            .trim()
            .trim('.')
            .take(100)
        return clean.ifBlank { "attachment-${UUID.randomUUID().toString().take(8)}" }
    }

    /**
     * Decides whether a picked file may be attached to a chat message.
     * Pure function of the resolver MIME type and the display name only.
     * Archives (zip/rar/7z) are supported so project patches can be picked
     * from internal storage and handed to the agent, alongside images,
     * PDFs, and text/log files. Anything else (executables, APKs, ...) stays out.
     */
    fun isSupportedAttachment(mimeType: String, displayName: String): Boolean {
        val mime = mimeType.lowercase()
        val extension = displayName.substringAfterLast('.', "").lowercase()
        val isPdf = mime == "application/pdf" || extension == "pdf"
        val isNoExtension = !displayName.contains('.') || extension.isBlank()
        val isLogOrText = mime.startsWith("text/") || extension in SUPPORTED_TEXT_EXTENSIONS ||
            isNoExtension || mime == "application/octet-stream" || mime.contains("log") ||
            extension.contains("log")
        val isArchive = extension in ARCHIVE_EXTENSIONS || mime in ARCHIVE_MIME_TYPES
        return mime.startsWith("image/") || isPdf || mime.startsWith("text/") ||
            mime == "application/json" || mime == "application/xml" ||
            mime.endsWith("+json") || mime.endsWith("+xml") || isLogOrText || isArchive
    }

    /**
     * Resolves `@path/to/file` mentions from the prompt within the given workspace.
     * Files and folders both resolve: a folder mention points the agent at the
     * whole directory, a file mention at one file.
     */
    fun resolveMentionedWorkspacePaths(prompt: String, workspace: File?): List<String> {
        val validWorkspace = runCatching { workspace?.canonicalFile }.getOrNull() ?: return emptyList()
        val workspacePath = validWorkspace.toPath()
        val candidates = Regex("@([A-Za-z0-9._/-]+)")
            .findAll(prompt)
            .map { it.groupValues[1].trimEnd('.', ',', ';', ':', ')', ']', '}') }
            .filter { it.isNotBlank() && !it.startsWith("/") && ".." !in it.split('/') }
            .distinct()
            .toList()

        return candidates.filter { relativePath ->
            runCatching {
                val target = File(validWorkspace, relativePath).canonicalFile
                (target.isFile || target.isDirectory) && target.toPath().startsWith(workspacePath)
            }.getOrDefault(false)
        }.take(16)
    }

    /**
     * Constructs mode instructions for PLAN, BUILD, or UNIFIED modes.
     */
    fun buildModeInstruction(mode: ExecutionMode, requestText: String): String {
        if (requestText.contains("<execution_mode")) return ""
        return when (mode) {
            ExecutionMode.PLAN -> """
<execution_mode name="PLAN">
You are running in PLAN mode.
Your objective: Formulate a concise implementation plan and roadmap for the user's request.
CRITICAL CONSTRAINTS FOR PLAN MODE:
- DO NOT perform any file edits, modifications, creations, deletions, or write operations.
- DO NOT execute commands that modify system state, files, or environment. Only read-only exploration commands (ls, cat, git status, etc.) or read-only tools are allowed.
- Be token-efficient: keep the summary to 2-3 sentences, architecture decisions to a short bullet list, and each roadmap step to one title line plus one brief description line. No verbose prose.
- Explain first: BEFORE the '### Implementation Roadmap' header, write a short explanation — at most 3 short bullets naming the main issues or risks, plus 1-2 lines on what to do first. Then output the roadmap: a brief summary, key architecture decisions, and an interactive roadmap under the header '### Implementation Roadmap'. Do NOT write a separate implementation narrative after the roadmap, and do NOT repeat step content in prose. The roadmap steps ARE the plan.
- In the roadmap, format each task as a checklist item:
1. [ ] Step title
   - Description / Details
   - Files affected: `path/to/file`
2. [ ] Next step
</execution_mode>
""".trimIndent()
            ExecutionMode.BUILD -> """
<execution_mode name="BUILD">
You are running in BUILD mode.
Your objective: Directly understand the user request, plan internally, and immediately begin implementing all required changes end-to-end.
- Read relevant files, edit code, execute build/test commands, verify changes, and report progress.
- Once finished, summarize concisely what was accomplished: list what changed (files), with one brief line per verification. Keep it short, no verbose prose.
- Do NOT output future roadmaps, speculative checklists, or ask the user to 'Approve & Build' when the task is complete.
</execution_mode>
""".trimIndent()
            ExecutionMode.UNIFIED -> """
<execution_mode name="UNIFIED">
You are running in UNIFIED mode (Plan and Build).
Your objective: Work directly on the user's request end-to-end — do NOT output a roadmap first and do NOT ask the user to review or approve anything before building.
- Read relevant files, edit code, execute build/test commands, verify changes, and report progress.
- Be token-efficient: no verbose prose.
- Once finished, report a short summary of what was done: what changed (files), with one brief line per verification.
- Do NOT output future roadmaps, speculative checklists, or a separate implementation narrative repeating the work.
</execution_mode>
""".trimIndent()
            ExecutionMode.CODE -> """
<execution_mode name="CODE">
You are running in CODE mode.
Your objective: Directly understand the user request, plan internally, and immediately begin implementing all required changes end-to-end, using the repo, the terminal and GitHub tools.
- Read relevant files, edit code, execute build/test commands, verify changes, and report progress.
- Once finished, summarize concisely what was accomplished: list what changed (files), with one brief line per verification. Keep it short, no verbose prose.
- Do NOT output future roadmaps, speculative checklists, or ask the user to 'Approve & Build' when the task is complete.
</execution_mode>
""".trimIndent()
        }
    }

    /**
     * Builds full prompt string with mode instructions, mentioned files, attachments, and skill context.
     */
    fun buildEnrichedPrompt(
        requestText: String,
        modeInstruction: String,
        mentionedPaths: List<String>,
        attachments: List<ChatAttachment>,
        guestRoot: String,
        skillContext: String = "",
    ): String = buildString {
        appendLine(requestText)
        if (modeInstruction.isNotBlank()) {
            appendLine()
            appendLine(modeInstruction)
        }
        if (mentionedPaths.isNotEmpty()) {
            appendLine()
            appendLine("<mentioned_files>")
            appendLine("The user explicitly referenced these workspace files with @mentions. Inspect the referenced files before deciding what to change; they are context pointers, not permission to modify other files.")
            mentionedPaths.forEach { relativePath ->
                appendLine("- $guestRoot/$relativePath")
            }
            appendLine("</mentioned_files>")
        }
        if (attachments.isNotEmpty()) {
            appendLine()
            appendLine("<attached_files>")
            attachments.forEach { attachment ->
                appendLine("- ${attachment.displayName}: $guestRoot/${attachment.relativePath} (${attachment.mimeType})")
            }
            appendLine("These files were explicitly attached by the user. Inspect them only as needed for the request.")
            appendLine("</attached_files>")
        }
        if (skillContext.isNotBlank()) {
            appendLine()
            appendLine(skillContext)
        }
    }

    /**
     * Filters noisy runtime internal logs from the user-facing process list.
     */
    fun isNoisyRuntimeItem(item: ActivityItem): Boolean {
        val combined = "${item.title} ${item.detail}"
        return combined.contains("Starting Claude Code", true) ||
            combined.contains("Agent process started", true) ||
            combined.contains("Claude Code connected", true) ||
            combined.contains("Runtime warning", true) ||
            combined.contains("unrecognized_model", true) ||
            combined.contains("Writing response", true) ||
            combined.contains("Claude Code finished", true) ||
            combined.contains("Task completed", true)
    }

    /**
     * Summarizes tool actions for the planning summary.
     */
    fun toolPlanSummary(toolName: String, detail: String): String {
        val clean = detail.replace(Regex("\\s+"), " ").trim()
        val short = clean.take(90).ifBlank { "the current project" }
        return when (toolName) {
            "Write" -> "Preparing to create ${clean.substringAfterLast('/').ifBlank { "a project file" }}"
            "Edit", "NotebookEdit" -> "Preparing to update ${clean.substringAfterLast('/').ifBlank { "a project file" }}"
            "Read" -> "Preparing to inspect ${clean.substringAfterLast('/').ifBlank { "a project file" }}"
            "Glob" -> "Preparing to find matching project files"
            "Grep" -> "Preparing to search the project for $short"
            "Bash" -> if (clean.contains("cat ", true) || clean.contains("printf ", true) || clean.contains(" >")) {
                "Preparing to create or update project files with Bash"
            } else {
                "Preparing to run: $short"
            }
            else -> "Preparing to use $toolName for the next step"
        }
    }

    /**
     * Generates a human-friendly request planning summary for display in the process stream.
     */
    fun requestPlanningSummary(
        request: String,
        agentTitle: String,
        toolName: String? = null,
        detail: String = "",
    ): String {
        val cleanRequest = request.replace(Regex("\\s+"), " ").trim().take(110)
        val requestPart = if (cleanRequest.isBlank()) {
            "$agentTitle is reviewing the request"
        } else {
            "The user is asking: “$cleanRequest”"
        }
        return if (toolName == null) {
            "$requestPart. $agentTitle is deciding the next useful step."
        } else {
            "$requestPart. ${toolPlanSummary(toolName, detail)}."
        }
    }

    /**
     * Appends streaming assistant delta text to existing messages, coalescing contiguous assistant tokens.
     */
    fun appendAssistantDelta(messages: List<ChatMessage>, text: String): List<ChatMessage> {
        val lastMessage = messages.lastOrNull()
        return if (lastMessage != null && !lastMessage.fromUser && lastMessage.workItems.isEmpty() && lastMessage.workedMillis == 0L) {
            messages.dropLast(1) + lastMessage.copy(text = lastMessage.text + text)
        } else {
            messages + ChatMessage(fromUser = false, text = text)
        }
    }

    /**
     * Converts completed work items into a structured ChatMessage block in the timeline.
     */
    fun finishWorkSegment(
        messages: List<ChatMessage>,
        liveProcess: List<ActivityItem>,
        liveThinking: Boolean,
        workSegmentStartedAtMillis: Long?,
        taskStartedAtMillis: Long?,
        finishedAt: Long = System.currentTimeMillis(),
    ): Pair<List<ChatMessage>, Boolean> {
        val meaningfulItems = liveProcess.filterNot(::isNoisyRuntimeItem)
            .map { if (it.isComplete) it else it.copy(isComplete = true) }
        if (!liveThinking && meaningfulItems.isEmpty()) {
            return messages to false
        }
        val startedAt = workSegmentStartedAtMillis ?: taskStartedAtMillis ?: finishedAt
        val block = ChatMessage(
            fromUser = false,
            text = "",
            workItems = meaningfulItems,
            workedMillis = (finishedAt - startedAt).coerceAtLeast(0L),
        )
        return (messages + block) to true
    }

    /**
     * Adds the completed task duration to the final response produced for the latest user message.
     */
    fun attachTaskDuration(
        messages: List<ChatMessage>,
        taskStartedAtMillis: Long?,
        finishedAt: Long,
    ): List<ChatMessage> {
        val startedAt = taskStartedAtMillis ?: return messages
        val lastUserIndex = messages.indexOfLast { it.fromUser }
        val responseIndex = messages.indices.lastOrNull { index ->
            index > lastUserIndex && !messages[index].fromUser && messages[index].text.isNotBlank()
        } ?: return messages
        val updated = messages.toMutableList()
        updated[responseIndex] = updated[responseIndex].copy(
            workedMillis = (finishedAt - startedAt).coerceAtLeast(1L),
        )
        return updated
    }

    /**
     * Derives scratchpad progress items from the active roadmap and live process items.
     */
    fun deriveScratchpadItems(
        roadmap: ActiveRoadmap?,
        liveProcess: List<ActivityItem>,
        isRunning: Boolean,
    ): List<ScratchpadItem> {
        val items = mutableListOf<ScratchpadItem>()
        if (roadmap != null && roadmap.steps.isNotEmpty()) {
            roadmap.steps.forEach { step ->
                val status = when (step.status) {
                    StepStatus.COMPLETED -> TaskStatus.FINISHED
                    StepStatus.IN_PROGRESS -> if (isRunning) TaskStatus.RUNNING else TaskStatus.FINISHED
                    StepStatus.SKIPPED -> TaskStatus.FINISHED
                    StepStatus.PENDING -> TaskStatus.PENDING
                }
                items.add(
                    ScratchpadItem(
                        id = step.id,
                        title = step.title,
                        status = status,
                        detail = step.description,
                    )
                )
            }
        }
        liveProcess.forEach { proc ->
            if (proc.title.isNotBlank() && proc.title != "Think") {
                val status = if (proc.isComplete || !isRunning) TaskStatus.FINISHED else TaskStatus.RUNNING
                if (items.none { it.title.equals(proc.title, ignoreCase = true) }) {
                    items.add(
                        ScratchpadItem(
                            id = UUID.randomUUID().toString(),
                            title = proc.title,
                            status = status,
                            detail = proc.detail,
                        )
                    )
                }
            }
        }
        return items
    }

    fun compactSystemMessageText(text: String): String {
        var result = text
        repeat(MAX_SYSTEM_MESSAGE_BLOCKS) {
            val compacted = compactFirstSystemMessageBlock(result) ?: return result
            result = compacted
        }
        return result
    }

    private fun compactFirstSystemMessageBlock(text: String): String? {
        val marker = TASK_RESULT_MARKER.find(text) ?: return null
        val taskId = marker.groupValues[1]
        val exitCode = marker.groupValues[2].toIntOrNull() ?: return null
        val messageHeader = text.lastIndexOf("[Message]", marker.range.first)
        var blockStart = if (messageHeader >= 0) {
            text.lastIndexOf('\n', messageHeader - 1) + 1
        } else {
            text.lastIndexOf('\n', marker.range.first - 1) + 1
        }
        if (blockStart > 0) {
            val previousLineStart = text.lastIndexOf('\n', blockStart - 2) + 1
            val previousLine = text.substring(previousLineStart, blockStart).trim()
            if (previousLine.contains("SYSTEM_MESSAGE")) {
                blockStart = previousLineStart
            }
        }
        val nextHeader = text.indexOf("\n[Message]", marker.range.last)
        val blockEnd = if (nextHeader >= 0) nextHeader else text.length
        val outputLabel = text.indexOf("Command output:", marker.range.last)
        val rawOutput = if (outputLabel >= 0 && outputLabel < blockEnd) {
            text.substring(outputLabel + "Command output:".length, blockEnd).trim()
        } else {
            ""
        }
        val shortId = taskId.substringAfterLast('/').ifBlank { taskId.takeLast(8) }
        val replacement = buildString {
            if (exitCode == 0) {
                append("Background task $shortId finished (exit code 0).")
            } else {
                append("Background task $shortId failed (exit code $exitCode).")
                if (rawOutput.isNotBlank()) {
                    append('\n')
                    append(rawOutput.takeLast(MAX_FAILURE_OUTPUT_CHARS))
                }
            }
        }
        val prefix = text.substring(0, blockStart).trimEnd()
        val suffix = text.substring(blockEnd).trimStart('\n')
        return buildString {
            if (prefix.isNotBlank()) {
                append(prefix)
                append("\n\n")
            }
            append(replacement)
            if (suffix.isNotBlank()) {
                append("\n\n")
                append(suffix)
            }
        }
    }

    fun compactSystemMessageDumps(messages: List<ChatMessage>): List<ChatMessage> =
        messages.map { message ->
            if (message.fromUser) {
                message
            } else {
                val compacted = compactSystemMessageText(message.text)
                if (compacted == message.text) message else message.copy(text = compacted)
            }
        }

    fun roadmapForMessage(text: String, mode: ExecutionMode): ActiveRoadmap? {
        val parsed = RoadmapParser.parseFromText(text, mode) ?: return null
        if (!mode.isDirect) return parsed
        return if (parsed.isApproved || text.contains("Approve & Build", ignoreCase = true)) parsed else null
    }

    /**
     * Ensures a completion message is present in the chat history if assistant did not emit text.
     */
    fun ensureCompletionMessage(
        messages: List<ChatMessage>,
        totalDurationText: String,
    ): List<ChatMessage> {
        val lastUserIndex = messages.indexOfLast { it.fromUser }
        val hasResponseForLastUser = messages.indices.any {
            it > lastUserIndex && !messages[it].fromUser && messages[it].text.isNotBlank()
        }
        return if (!hasResponseForLastUser) {
            messages + ChatMessage(
                fromUser = false,
                text = "Task completed successfully in $totalDurationText.",
            )
        } else {
            messages
        }
    }
}
