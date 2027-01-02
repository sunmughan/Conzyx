package com.codeair.mhe.runtime

import com.codeair.mhe.security.SafetyOperation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentSafetyBridgeTest {

    @Test
    fun `codex plan mode uses read only sandbox`() {
        val plan = codexCommand("gpt-5-codex", "/workspace/demo", "Plan it", planMode = true)
        val index = plan.indexOf("--sandbox")
        assertTrue(index >= 0)
        assertEquals("read-only", plan[index + 1])

        val build = codexCommand("gpt-5-codex", "/workspace/demo", "Build it")
        assertFalse("--sandbox" in build)
    }

    @Test
    fun `claude browser tools map to browser operation`() {
        val fetch = mapClaudeApprovalToOperation(
            "WebFetch", null, listOf("https://example.com"),
        )
        assertTrue(fetch is SafetyOperation.BrowserOp)
        assertTrue((fetch as SafetyOperation.BrowserOp).readOnly)
        assertEquals("https://example.com", fetch.target)

        val click = mapClaudeApprovalToOperation("mcp__browser__click", null, listOf("#submit"))
        assertTrue(click is SafetyOperation.BrowserOp)
        assertFalse((click as SafetyOperation.BrowserOp).readOnly)
    }
}
