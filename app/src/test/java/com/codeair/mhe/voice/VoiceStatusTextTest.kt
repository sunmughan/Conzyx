package com.codeair.mhe.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceStatusTextTest {

    @Test
    fun `running status matches the design sentence shape`() {
        assertEquals(
            "Builder is running. Step 3 of 5, workflow check in progress. " +
                "One minute eight seconds elapsed. No errors so far.",
            buildSpokenStatus(
                RunStatusInput(
                    agentTitle = "Builder",
                    isRunning = true,
                    stepIndex = 3,
                    stepTotal = 5,
                    stepName = "Workflow check",
                    elapsedMillis = 68_000,
                    errorCount = 0,
                ),
            ),
        )
    }

    @Test
    fun `idle status says so instead of inventing a run`() {
        assertEquals(
            "Builder is idle. No run is active. No errors so far.",
            buildSpokenStatus(RunStatusInput(agentTitle = "Builder", isRunning = false)),
        )
    }

    @Test
    fun `missing step and elapsed drop their clauses`() {
        assertEquals(
            "Builder is running. No errors so far.",
            buildSpokenStatus(RunStatusInput(agentTitle = "Builder", isRunning = true)),
        )
    }

    @Test
    fun `one error is counted out loud`() {
        assertEquals(
            "Builder is running. Forty-two seconds elapsed. One error so far.",
            buildSpokenStatus(
                RunStatusInput(
                    agentTitle = "Builder",
                    isRunning = true,
                    elapsedMillis = 42_000,
                    errorCount = 1,
                ),
            ),
        )
    }

    @Test
    fun `durations use spoken words`() {
        assertEquals("Zero seconds", formatSpokenDuration(0))
        assertEquals("One second", formatSpokenDuration(1_000))
        assertEquals("Two minutes", formatSpokenDuration(120_000))
        assertEquals("One minute one second", formatSpokenDuration(61_000))
    }
}
