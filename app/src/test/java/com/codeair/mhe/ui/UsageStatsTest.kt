package com.codeair.mhe.ui

import com.codeair.mhe.session.AgentSessionStatus
import com.codeair.mhe.session.PersistedAgentSession
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageStatsTest {

    private fun session(
        id: String,
        startedAt: Long,
        updatedAt: Long,
        status: AgentSessionStatus,
        projectTitle: String = "Conzyx",
        prompt: String = "Fix the workflow",
    ) = PersistedAgentSession(
        sessionId = id,
        projectId = "p1",
        projectTitle = projectTitle,
        chatId = "c1",
        initialPrompt = prompt,
        startedAt = startedAt,
        updatedAt = updatedAt,
        status = status,
    )

    private fun todayAt(hour: Int): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    @Test
    fun `today summary counts only finished runs started today`() {
        val now = todayAt(15)
        val yesterday = todayAt(10) - 86_400_000L
        val sessions = listOf(
            session("1", todayAt(9), todayAt(9) + 60_000L, AgentSessionStatus.COMPLETED),
            session("2", todayAt(10), todayAt(10) + 30_000L, AgentSessionStatus.COMPLETED),
            session("3", todayAt(11), todayAt(11) + 30_000L, AgentSessionStatus.INTERRUPTED),
            session("4", todayAt(12), todayAt(12) + 30_000L, AgentSessionStatus.FAILED),
            session("5", todayAt(13), todayAt(13) + 30_000L, AgentSessionStatus.RUNNING),
            session("6", yesterday, yesterday + 60_000L, AgentSessionStatus.COMPLETED),
        )
        val summary = todayRunSummary(sessions, now)
        assertEquals(4, summary.total)
        assertEquals(2, summary.passed)
        assertEquals(1, summary.stopped)
        assertEquals(1, summary.failed)
    }

    @Test
    fun `active time groups today by project longest first`() {
        val now = todayAt(15)
        val sessions = listOf(
            session("1", todayAt(9), todayAt(9) + 60_000L, AgentSessionStatus.COMPLETED, "Conzyx"),
            session("2", todayAt(10), todayAt(10) + 120_000L, AgentSessionStatus.COMPLETED, "PixelGo"),
            session("3", todayAt(11), todayAt(11) + 30_000L, AgentSessionStatus.COMPLETED, "Conzyx"),
        )
        val byProject = activeTimeByProject(sessions, now)
        assertEquals(listOf("PixelGo" to 120_000L, "Conzyx" to 90_000L), byProject)
    }

    @Test
    fun `longest session picks the longest real span`() {
        val sessions = listOf(
            session("1", 1_000L, 61_000L, AgentSessionStatus.COMPLETED),
            session("2", 1_000L, 301_000L, AgentSessionStatus.FAILED),
        )
        assertEquals("2", longestSession(sessions)?.sessionId)
        assertTrue(longestSession(emptyList()) == null)
    }

    @Test
    fun `formatDurationMs renders seconds minutes and hours`() {
        assertEquals("45s", formatDurationMs(45_000L))
        assertEquals("4m 10s", formatDurationMs(250_000L))
        assertEquals("1h 22m", formatDurationMs(4_920_000L))
    }
}
