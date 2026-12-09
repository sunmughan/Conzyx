package com.codeair.mhe.ui

import com.codeair.mhe.model.ActivityItem
import com.codeair.mhe.network.GitHubWorkflowRun
import java.time.Instant

/**
 * Pure derivations for the Home live trace and the drawer, so the UI only
 * renders what the run really did: the agent's thought text, the distinct
 * tools it ran, the repo files it read, and the workflow run it started.
 * No value here is invented — every row is absent when its source data is.
 */

/** Badge text for time spent in the app today, e.g. "4 hrs", "25 min". */
fun formatDailyHours(millisToday: Long): String {
    val minutes = (millisToday.coerceAtLeast(0L) / 60_000L)
    if (minutes < 60) return "$minutes min"
    val hours = minutes / 60
    val rem = minutes % 60
    return if (rem == 0L) "$hours hrs" else "${hours}h ${rem}m"
}

data class LiveTraceSummary(
    val thought: String?,
    val tools: List<String>,
    val readFiles: List<String>,
    val allToolsCompleted: Boolean,
)

/** Display name for a raw runtime tool name, in the HTML trace wording. */
fun toolDisplayName(raw: String): String = when (raw.trim()) {
    "Bash" -> "Terminal"
    "Read" -> "File read"
    "Edit", "Write", "NotebookEdit" -> "File edit"
    "Glob", "Grep" -> "File search"
    else -> raw.trim().removePrefix("Running ").removeSuffix(" completed")
        .replaceFirstChar { it.uppercase() }
}

private val pathTokenRegex = Regex("""[A-Za-z0-9_.\-/]+""")

private val workflowWordRegex = Regex("(?i)\\bworkflow\\b")

private fun extractPaths(detail: String): List<String> =
    // Trim trailing punctuation only: a leading dot is part of the path
    // (".github/workflows/build.yml"), trimming it would corrupt it.
    pathTokenRegex.findAll(detail).map { it.value.trimEnd('.', ',', ';', ':') }
        .filter { token ->
            val isPath = token.contains("/") && (token.contains(".") || token.startsWith("."))
            val isFile = token.matches(Regex("""[A-Za-z0-9_][A-Za-z0-9_.\-]*\.[A-Za-z]{1,5}"""))
            isPath || isFile
        }
        .toList()

/**
 * Summarizes one run's [ActivityItem]s. The "Think" item is the agent's
 * real thought text; tool names come from "Running X" / "X completed"
 * items; file lists come from Read items and the "Files changed" item.
 * "GitHub Actions" is listed only when a step actually mentions a workflow
 * run, never by default.
 */
fun summarizeLiveTrace(items: List<ActivityItem>): LiveTraceSummary {
    val think = items.firstOrNull { it.title == "Think" }
    val thought = think?.detail?.trim()?.takeIf { it.isNotBlank() }?.let { detail ->
        if (detail.contains("reasoning tokens processed", ignoreCase = true)) {
            "Reviewed the request and planned the next action"
        } else {
            detail
        }
    }
    val toolNames = linkedSetOf<String>()
    var sawTool = false
    var allComplete = true
    var hasError = false
    items.forEach { item ->
        val raw = item.title.removePrefix("Running ").removeSuffix(" completed").trim()
        val isTool = item.title.startsWith("Running ") || item.title.endsWith(" completed")
        // "Task completed" is the run outcome, not a tool the agent ran.
        if (isTool && raw.isNotEmpty() && raw != "Think" && raw != "Task") {
            sawTool = true
            toolNames += toolDisplayName(raw)
            if (!item.isComplete) allComplete = false
        }
        if (item.title.startsWith("Task stopped", ignoreCase = true) ||
            item.title.contains("failed", ignoreCase = true) ||
            item.detail.contains("failed", ignoreCase = true)
        ) {
            hasError = true
        }
        // Word-boundary, tool steps only: reading ".github/workflows/build.yml"
        // is a file read, and the Think text ("I will read the workflow file")
        // is planning — neither proves a workflow ran. Only a tool step whose
        // command mentions a workflow ("gh run ...", a standalone "workflow")
        // puts GitHub Actions in the list.
        if (isTool && (workflowWordRegex.containsMatchIn(item.detail) ||
            item.detail.contains("gh run", ignoreCase = true) ||
            workflowWordRegex.containsMatchIn(item.title))
        ) {
            toolNames += "GitHub Actions"
        }
    }
    val files = linkedSetOf<String>()
    items.forEach { item ->
        val isRead = item.title == "Read completed" || item.title == "Running Read"
        if (isRead || item.title == "Files changed") {
            files += extractPaths(item.detail)
        }
    }
    return LiveTraceSummary(
        thought = thought,
        tools = toolNames.toList(),
        readFiles = files.take(6),
        allToolsCompleted = sawTool && allComplete && !hasError,
    )
}

fun parseIsoMillis(iso: String): Long? =
    runCatching { Instant.parse(iso).toEpochMilli() }.getOrNull()

/** Elapsed time of a finished workflow run, e.g. "1m 12s", or null when unknown. */
fun workflowRunElapsed(run: GitHubWorkflowRun): String? {
    val start = parseIsoMillis(run.createdAt) ?: return null
    val end = parseIsoMillis(run.updatedAt) ?: return null
    val seconds = ((end - start) / 1_000L).coerceAtLeast(0L)
    return when {
        seconds >= 3_600 -> "${seconds / 3_600}h ${(seconds % 3_600) / 60}m"
        seconds >= 60 -> "${seconds / 60}m ${seconds % 60}s"
        else -> "${seconds}s"
    }
}

/**
 * The latest workflow run started during this task (created at/after the
 * task start), or null when the run predates the task or none was fetched.
 * The API returns newest first, so the first match is the run to show.
 */
fun latestWorkflowRunForTask(
    runs: List<GitHubWorkflowRun>,
    taskStartedAtMillis: Long?,
): GitHubWorkflowRun? {
    if (taskStartedAtMillis == null) return null
    return runs.firstOrNull { run ->
        (parseIsoMillis(run.createdAt) ?: Long.MIN_VALUE) >= taskStartedAtMillis
    }
}
