package com.codeair.mhe.ui

import com.codeair.mhe.model.Project
import com.codeair.mhe.model.ProjectChat
import com.codeair.mhe.model.StepStatus
import com.codeair.mhe.runtime.SkillInfo
import com.codeair.mhe.runtime.redactGeminiToolText
import com.codeair.mhe.security.AuditDecision
import com.codeair.mhe.security.PermissionCategory
import com.codeair.mhe.security.SecurityAuditEntry
import com.codeair.mhe.workspace.SearchMatch
import java.io.File
import java.util.concurrent.TimeUnit
import org.json.JSONArray

/**
 * Pure logic for the More screens (search, offline CI bundle, smart
 * notifications, security gateway). No Android framework types here so the
 * grouping and state mapping are unit testable without a device.
 */

// ---- Search grouping -------------------------------------------------------

data class MoreSearchGroups(
    val projects: List<Project>,
    val chats: List<ProjectChat>,
    val files: List<SearchMatch>,
    val skills: List<SkillInfo>,
    /** Content hits: real file-content matches from GlobalSearchEngine. */
    val contentHits: Int,
)

/**
 * Groups a query against real project data. File matches already come
 * filtered from [com.codeair.mhe.workspace.GlobalSearchEngine]; projects,
 * chats and skills are filtered here by name/title/description.
 */
fun groupMoreSearch(
    query: String,
    projects: List<Project>,
    chats: List<ProjectChat>,
    fileMatches: List<SearchMatch>,
    skills: List<SkillInfo>,
): MoreSearchGroups {
    val q = query.trim().lowercase()
    if (q.isBlank()) return MoreSearchGroups(emptyList(), emptyList(), emptyList(), emptyList(), 0)
    return MoreSearchGroups(
        projects = projects.filter { it.name.lowercase().contains(q) },
        chats = chats.filter { it.title.lowercase().contains(q) },
        files = fileMatches,
        skills = skills.filter {
            it.name.lowercase().contains(q) || it.description.lowercase().contains(q)
        },
        contentHits = fileMatches.size,
    )
}

/** Short relative label, e.g. "12 min ago" or "today". */
fun relativeTimeLabel(nowMillis: Long, timestampMillis: Long): String {
    val diff = (nowMillis - timestampMillis).coerceAtLeast(0)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        TimeUnit.MILLISECONDS.toHours(diff) < 24 -> "${TimeUnit.MILLISECONDS.toHours(diff)} hr ago"
        else -> "today"
    }
}

/** Latest checkpoint for a project: total snapshot count + newest time. Null when none exist. */
data class CheckpointSummary(val count: Int, val latestMillis: Long)

fun latestCheckpointInfo(filesDir: File, projectId: String): CheckpointSummary? {
    val file = File(filesDir, "checkpoints/$projectId/snapshots/checkpoints_index.json")
    if (!file.isFile) return null
    return runCatching {
        val arr = JSONArray(file.readText())
        if (arr.length() == 0) return null
        var latest = 0L
        for (i in 0 until arr.length()) {
            latest = maxOf(latest, arr.getJSONObject(i).optLong("timestamp", 0L))
        }
        CheckpointSummary(arr.length(), latest)
    }.getOrNull()
}

// ---- Offline CI bundle -----------------------------------------------------

enum class BundleStepState { DONE, IN_PROGRESS, PENDING }

data class OfflineBundleStep(
    val number: Int,
    val title: String,
    val detail: String,
    val state: BundleStepState,
)

/**
 * Maps real, checkable facts onto the four bundle steps. Steps 3-4 report
 * the last real offline check run and report saved by the app (see
 * MainViewModel.runOfflineChecks / saveOfflineCheckReport); until one is
 * recorded they stay PENDING with an honest label — no numbers invented.
 * The 68.8 MB core runtime size is the figure the app itself already
 * reports for the bundled core runtime.
 */
fun offlineBundleSteps(
    fileCount: Int?,
    offlineBundlesBakedIn: Boolean,
    runtimeSetupComplete: Boolean,
    lastCheckAtMillis: Long = 0L,
    lastCheckCommand: String = "",
    checksRunning: Boolean = false,
    lastReportAtMillis: Long = 0L,
    nowMillis: Long = System.currentTimeMillis(),
): List<OfflineBundleStep> = listOf(
    OfflineBundleStep(
        number = 1,
        title = "Collect sources",
        detail = if (fileCount != null) "${"%,d".format(java.util.Locale.US, fileCount)} files, done" else "No project open",
        state = if (fileCount != null) BundleStepState.DONE else BundleStepState.PENDING,
    ),
    OfflineBundleStep(
        number = 2,
        title = "Pack bundle",
        detail = when {
            !offlineBundlesBakedIn -> "Online build: bundle downloads on demand"
            runtimeSetupComplete -> "68.8 MB core runtime, packed"
            else -> "68.8 MB core runtime, setting up"
        },
        state = when {
            !offlineBundlesBakedIn -> BundleStepState.PENDING
            runtimeSetupComplete -> BundleStepState.DONE
            else -> BundleStepState.IN_PROGRESS
        },
    ),
    OfflineBundleStep(
        number = 3,
        title = "Run offline checks",
        detail = when {
            checksRunning -> "Running ${lastCheckCommand.ifBlank { "tests" }} with network off"
            lastCheckAtMillis > 0L -> "${lastCheckCommand.ifBlank { "Tests" }} · ${relativeTimeLabel(nowMillis, lastCheckAtMillis)}"
            else -> "No offline check run recorded yet"
        },
        state = when {
            checksRunning -> BundleStepState.IN_PROGRESS
            lastCheckAtMillis > 0L -> BundleStepState.DONE
            else -> BundleStepState.PENDING
        },
    ),
    OfflineBundleStep(
        number = 4,
        title = "Save report",
        detail = if (lastReportAtMillis > 0L) "Saved ${relativeTimeLabel(nowMillis, lastReportAtMillis)}" else "No report saved yet",
        state = if (lastReportAtMillis > 0L) BundleStepState.DONE else BundleStepState.PENDING,
    ),
)

// ---- Smart notifications ---------------------------------------------------

data class RunStepUpdate(val title: String, val done: Boolean)

/**
 * Groups step updates into one summary line when grouping is on, or lists
 * them individually when off. The toggle only changes this in-app grouping;
 * Android-level grouping of result notifications is already always on in
 * NotificationCoordinator.
 */
fun groupRunUpdates(updates: List<RunStepUpdate>, group: Boolean): List<String> {
    if (updates.isEmpty()) return emptyList()
    if (!group) return updates.map { it.title }
    val done = updates.count { it.done }
    return listOf("$done of ${updates.size} step updates grouped into this one alert")
}

fun runStepUpdatesFromRoadmap(steps: List<com.codeair.mhe.model.RoadmapStep>): List<RunStepUpdate> =
    steps.map { RunStepUpdate(it.title, it.status == StepStatus.COMPLETED) }

// ---- Security gateway ------------------------------------------------------

data class GatewayCheckRow(
    val title: String,
    val detail: String,
    /** "Pass", "Blocked", "Needs approval" or "Not checked yet". */
    val verdict: String,
)

private fun latestEntryFor(
    entries: List<SecurityAuditEntry>,
    categories: Set<PermissionCategory>,
): SecurityAuditEntry? = entries.firstOrNull { it.category in categories }

private fun verdictOf(entry: SecurityAuditEntry): String = when (entry.decision) {
    AuditDecision.ALLOWED, AuditDecision.BYPASSED_SAFE -> "Pass"
    AuditDecision.DENIED, AuditDecision.BLOCKED_DANGEROUS -> "Blocked"
    AuditDecision.REQUIRES_CONFIRMATION -> "Needs approval"
}

/**
 * Rows from the real persisted audit log ([entries] newest first) plus a
 * live secret-redaction self-check: the redactor runs on a fake key at
 * render time and the row only says Blocked when the key really came out
 * redacted. A call type with no audit entry yet says so instead of
 * claiming a pass.
 */
fun gatewayRows(
    entries: List<SecurityAuditEntry>,
    secretRedacted: Boolean,
): List<GatewayCheckRow> {
    val fileEdit = latestEntryFor(
        entries,
        setOf(PermissionCategory.FILE_WRITE, PermissionCategory.FILE_CREATE, PermissionCategory.FILE_DELETE),
    )
    val shell = latestEntryFor(entries, setOf(PermissionCategory.SHELL_EXEC))
    return listOf(
        GatewayCheckRow(
            title = "File edit in Conzyx",
            detail = fileEdit?.reason?.takeIf { it.isNotBlank() }
                ?: fileEdit?.target?.takeIf { it.isNotBlank() }
                ?: "No file edits checked yet",
            verdict = fileEdit?.let(::verdictOf) ?: "Not checked yet",
        ),
        GatewayCheckRow(
            title = "Terminal command",
            detail = shell?.reason?.takeIf { it.isNotBlank() }
                ?: shell?.target?.takeIf { it.isNotBlank() }
                ?: "No terminal commands checked yet",
            verdict = shell?.let(::verdictOf) ?: "Not checked yet",
        ),
        GatewayCheckRow(
            title = "Secret in output",
            detail = if (secretRedacted) "Blocked, keys are never printed" else "Redactor check did not run",
            verdict = if (secretRedacted) "Blocked" else "Not checked yet",
        ),
    )
}

/** Live self-check: a fake key must come out redacted, never in cleartext. */
fun secretRedactionSelfCheck(): Boolean {
    val redacted = redactGeminiToolText("api_key=sk-live-0000testkey")
    return "sk-live" !in redacted && "...." in redacted
}
