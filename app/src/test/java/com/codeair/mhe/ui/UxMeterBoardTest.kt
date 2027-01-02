package com.codeair.mhe.ui

import com.codeair.mhe.model.AgentKind
import com.codeair.mhe.model.ProviderKind
import com.codeair.mhe.model.ProviderUsage
import com.codeair.mhe.runtime.ProviderUsageParser
import com.codeair.mhe.session.AgentSessionStatus
import com.codeair.mhe.session.PersistedAgentSession
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Meter, board, share and pricing honesty: only provider reported
 * numbers, dash when unknown, no invented price or free claim, and a
 * preview link is shareable only when it is truly public.
 */
class UxMeterBoardTest {

    @Test
    fun `claude result usage and cost parse as reported`() {
        val usage = ProviderUsageParser.claudeResult(
            JSONObject(
                """{"type":"result","total_cost_usd":0.0321,"usage":{"input_tokens":1200,"output_tokens":300,"cache_read_input_tokens":900}}""",
            ),
        )
        assertEquals(1200L, usage?.inputTokens)
        assertEquals(300L, usage?.outputTokens)
        assertEquals(1500L, usage?.totalTokens)
        assertEquals(0.0321, usage?.costUsd ?: -1.0, 0.000001)
    }

    @Test
    fun `codex turn completed usage parses without cost`() {
        val usage = ProviderUsageParser.codexTurnCompleted(
            JSONObject(
                """{"type":"turn.completed","usage":{"input_tokens":5000,"cached_input_tokens":4000,"output_tokens":250,"reasoning_output_tokens":100}}""",
            ),
        )
        assertEquals(5000L, usage?.inputTokens)
        assertEquals(250L, usage?.outputTokens)
        assertEquals(5250L, usage?.totalTokens)
        assertNull(usage?.costUsd)
    }

    @Test
    fun `openai usage with reported cost parses`() {
        val usage = ProviderUsageParser.openAi(
            JSONObject(
                """{"usage":{"prompt_tokens":100,"completion_tokens":50,"total_tokens":150,"cost":0.00042}}""",
            ),
        )
        assertEquals(150L, usage?.totalTokens)
        assertEquals(0.00042, usage?.costUsd ?: -1.0, 0.0000001)
    }

    @Test
    fun `missing or zero usage stays unknown`() {
        assertNull(ProviderUsageParser.claudeResult(JSONObject("""{"type":"result"}""")))
        assertNull(ProviderUsageParser.openAi(JSONObject("""{"usage":{"prompt_tokens":0,"completion_tokens":0}}""")))
        assertNull(ProviderUsageParser.anthropic(JSONObject("""{"content":[]}""")))
    }

    @Test
    fun `reported zero cost is kept`() {
        val usage = ProviderUsageParser.openAi(
            JSONObject("""{"usage":{"prompt_tokens":10,"completion_tokens":5,"cost":0}}"""),
        )
        assertEquals(0.0, usage?.costUsd ?: -1.0, 0.0)
        assertEquals("$0", formatCostUsd(usage?.costUsd))
    }

    @Test
    fun `usage sums keep unknown unknown`() {
        val a = ProviderUsage(inputTokens = 100, outputTokens = 10, totalTokens = 110)
        val b = ProviderUsage(inputTokens = 50, outputTokens = null, totalTokens = null, costUsd = 0.01)
        val sum = a + b
        assertEquals(150L, sum.inputTokens)
        assertEquals(10L, sum.outputTokens)
        assertEquals(110L, sum.totalTokens)
        assertEquals(0.01, sum.costUsd ?: -1.0, 0.000001)
    }

    @Test
    fun `meter shows dash when unknown and real numbers when known`() {
        assertEquals("— tok", usageChipText(null))
        assertEquals("— tok", usageChipText(ProviderUsage()))
        assertEquals("1.5k tok", usageChipText(ProviderUsage(totalTokens = 1500)))
        assertEquals(
            "12.4k tok · $0.0321",
            usageChipText(ProviderUsage(totalTokens = 12400, costUsd = 0.0321)),
        )
        assertEquals("—", formatTokenCount(null))
        assertEquals("999", formatTokenCount(999))
        assertEquals("2M", formatTokenCount(2_000_000))
        assertEquals("—", formatCostUsd(null))
        assertEquals("$0.000042", formatCostUsd(0.000042))
        assertEquals("$1.50", formatCostUsd(1.5))
    }

    @Test
    fun `explore without key gates only key providers`() {
        assertTrue(needsApiKey(AgentKind.CLAUDE_CODE, ProviderKind.ANTHROPIC, hasSavedKey = false))
        assertTrue(needsApiKey(AgentKind.CUSTOM, ProviderKind.CUSTOM, hasSavedKey = false))
        assertFalse(needsApiKey(AgentKind.CLAUDE_CODE, ProviderKind.ANTHROPIC, hasSavedKey = true))
        assertFalse(needsApiKey(AgentKind.ANTIGRAVITY, ProviderKind.CUSTOM, hasSavedKey = false))
        assertFalse(needsApiKey(AgentKind.CLAUDE_CODE, ProviderKind.CLAUDE, hasSavedKey = false))
    }

    @Test
    fun `only public preview links are shareable`() {
        assertEquals(
            "https://demo.example.com/app",
            shareablePreviewUrl("https://demo.example.com/app"),
        )
        assertNull(shareablePreviewUrl(null))
        assertNull(shareablePreviewUrl(""))
        assertNull(shareablePreviewUrl("http://localhost:3000"))
        assertNull(shareablePreviewUrl("http://127.0.0.1:8080"))
        assertNull(shareablePreviewUrl("http://192.168.1.5:3000"))
        assertNull(shareablePreviewUrl("http://10.0.0.2:3000"))
        assertNull(shareablePreviewUrl("http://172.16.0.9:3000"))
        assertNull(shareablePreviewUrl("http://myphone.local:3000"))
        assertNull(shareablePreviewUrl("file:///sdcard/index.html"))
        assertNull(shareablePreviewUrl("https://user:pass@example.com"))
    }

    @Test
    fun `task board puts running first and never duplicates the active run`() {
        fun session(id: String, status: AgentSessionStatus, updated: Long, chat: String = "c$id") =
            PersistedAgentSession(
                sessionId = id,
                projectId = "p1",
                projectTitle = "Demo",
                chatId = chat,
                initialPrompt = "Task $id",
                startedAt = updated - 1000,
                updatedAt = updated,
                status = status,
            )
        val history = listOf(
            session("1", AgentSessionStatus.COMPLETED, 3000),
            session("2", AgentSessionStatus.RUNNING, 2000, chat = "active"),
            session("3", AgentSessionStatus.FAILED, 4000),
        )
        val board = buildTaskBoard(
            history = history,
            activeRunning = true,
            activeProjectId = "p1",
            activeProjectTitle = "Demo",
            activeChatId = "active",
            activeTaskTitle = "Task 2",
            nowMillis = 5000,
        )
        assertEquals(listOf("2", "3", "1"), board.map { it.sessionId })

        val withSynthetic = buildTaskBoard(
            history = history.filter { it.status != AgentSessionStatus.RUNNING },
            activeRunning = true,
            activeProjectId = "p1",
            activeProjectTitle = "Demo",
            activeChatId = "active",
            activeTaskTitle = "Live task",
            nowMillis = 5000,
        )
        assertEquals(AgentSessionStatus.RUNNING, withSynthetic.first().status)
        assertEquals("Live task", withSynthetic.first().title)
    }

    @Test
    fun `pricing facts claim no invented price or free quota`() {
        val text = PRICING_FACTS.joinToString(" ") { it.first + " " + it.second }
        assertTrue(text.contains("MIT"))
        assertTrue(text.contains("never resells"))
        assertTrue(text.contains("your provider plan"))
        // No currency amount, no credit pack size, no free quota number.
        assertFalse(Regex("""[$₹]\s*\d""").containsMatchIn(text))
        assertFalse(Regex("""\d+\s*(credits|tokens free|free tokens)""").containsMatchIn(text))
        assertFalse(text.contains("free tier", ignoreCase = true))
    }
}
