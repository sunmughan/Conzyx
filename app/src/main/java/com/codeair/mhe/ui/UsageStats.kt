package com.codeair.mhe.ui

import com.codeair.mhe.session.AgentSessionStatus
import com.codeair.mhe.session.PersistedAgentSession
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Pure usage math for Settings → Usage. No Android framework types, so it
 * is unit testable without a device. All grouping is by the session's real
 * start time, in the device timezone. */

data class TodayRunSummary(
    val total: Int,
    val passed: Int,
    val stopped: Int,
    val failed: Int,
)

fun startOfTodayMillis(nowMillis: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = nowMillis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

fun sessionsToday(sessions: List<PersistedAgentSession>, nowMillis: Long): List<PersistedAgentSession> {
    val start = startOfTodayMillis(nowMillis)
    return sessions.filter { it.startedAt >= start }
}

/** Today's finished runs. Running sessions are not finished runs, so they
 * are left out of the total, exactly like the design's "6 runs, 4 passed,
 * 1 stopped, 1 failed". */
fun todayRunSummary(sessions: List<PersistedAgentSession>, nowMillis: Long): TodayRunSummary {
    val today = sessionsToday(sessions, nowMillis)
    return TodayRunSummary(
        total = today.count { it.status != AgentSessionStatus.RUNNING },
        passed = today.count { it.status == AgentSessionStatus.COMPLETED },
        stopped = today.count { it.status == AgentSessionStatus.INTERRUPTED },
        failed = today.count { it.status == AgentSessionStatus.FAILED },
    )
}

/** Today's active time per project, longest first. Duration is the real
 * recorded span (updatedAt - startedAt) per session. */
fun activeTimeByProject(
    sessions: List<PersistedAgentSession>,
    nowMillis: Long,
): List<Pair<String, Long>> =
    sessionsToday(sessions, nowMillis)
        .groupBy { it.projectTitle.ifBlank { "Project" } }
        .mapValues { (_, list) -> list.sumOf { (it.updatedAt - it.startedAt).coerceAtLeast(0L) } }
        .toList()
        .sortedByDescending { (_, millis) -> millis }

fun longestSession(sessions: List<PersistedAgentSession>): PersistedAgentSession? =
    sessions.maxByOrNull { (it.updatedAt - it.startedAt).coerceAtLeast(0L) }

/** Short display name for a session: the roadmap title when the run had
 * one, else the first words of the prompt, else the project title. */
fun sessionDisplayName(session: PersistedAgentSession): String {
    session.activeRoadmap?.title?.takeIf { it.isNotBlank() }?.let { return it }
    val prompt = session.initialPrompt.trim().split(Regex("\\s+")).take(4).joinToString(" ")
    if (prompt.isNotBlank()) return prompt
    return session.projectTitle.ifBlank { "Run" }
}

fun formatDurationMs(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    return when {
        totalSeconds < 60L -> "${totalSeconds}s"
        totalSeconds < 3600L -> "${totalSeconds / 60}m ${totalSeconds % 60}s"
        else -> "${totalSeconds / 3600}h ${(totalSeconds % 3600) / 60}m"
    }
}

fun formatWeekdayShort(millis: Long): String =
    SimpleDateFormat("EEE", Locale.getDefault()).format(java.util.Date(millis))
