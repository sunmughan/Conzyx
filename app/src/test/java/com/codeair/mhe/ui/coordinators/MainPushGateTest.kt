package com.codeair.mhe.ui.coordinators

import com.codeair.mhe.network.GitHubWorkflowRun
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MainPushGateTest {

    private fun run(number: Int, status: String, conclusion: String?, branch: String = "main") =
        GitHubWorkflowRun(
            id = number.toLong(),
            name = "Build",
            status = status,
            conclusion = conclusion,
            htmlUrl = "https://example.invalid/$number",
            headBranch = branch,
            event = "push",
            createdAt = "2026-12-10T00:00:00Z",
            runNumber = number,
        )

    @Test
    fun passingLatestRunAllowsPush() {
        val (gate, message) = mainPushGateDecision(listOf(run(42, "completed", "success")), "main")
        assertEquals(MainPushGate.ALLOWED, gate)
        assertNull(message)
    }

    @Test
    fun failingLatestRunBlocksPush() {
        val (gate, message) = mainPushGateDecision(listOf(run(42, "completed", "failure")), "main")
        assertEquals(MainPushGate.BLOCKED, gate)
        assertEquals(true, message?.contains("#42"))
    }

    @Test
    fun inProgressRunBlocksPush() {
        val (gate, _) = mainPushGateDecision(listOf(run(42, "in_progress", null)), "main")
        assertEquals(MainPushGate.BLOCKED, gate)
    }

    @Test
    fun noRunsForBranchIsUnknown() {
        val (gate, _) = mainPushGateDecision(listOf(run(42, "completed", "success", branch = "feature")), "main")
        assertEquals(MainPushGate.UNKNOWN, gate)
        val (emptyGate, _) = mainPushGateDecision(emptyList(), "main")
        assertEquals(MainPushGate.UNKNOWN, emptyGate)
    }

    @Test
    fun onlyTheLatestRunForTheBranchDecides() {
        val runs = listOf(run(43, "completed", "failure"), run(42, "completed", "success"))
        val (gate, _) = mainPushGateDecision(runs, "main")
        assertEquals(MainPushGate.BLOCKED, gate)
    }
}
