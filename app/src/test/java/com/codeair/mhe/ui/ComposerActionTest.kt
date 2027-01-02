package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Composer right slot holds exactly one action. After send the field is
 * empty and the task runs: Stop only, in the send position. Typing while
 * running swaps Send back into the same slot for queueing.
 */
class ComposerActionTest {

    @Test
    fun `idle empty composer shows send`() {
        assertEquals(ComposerAction.SEND, composerAction(isRunning = false, canSend = false))
    }

    @Test
    fun `idle typed composer shows send`() {
        assertEquals(ComposerAction.SEND, composerAction(isRunning = false, canSend = true))
    }

    @Test
    fun `running empty composer shows stop only`() {
        assertEquals(ComposerAction.STOP, composerAction(isRunning = true, canSend = false))
    }

    @Test
    fun `running typed composer shows send for queue`() {
        assertEquals(ComposerAction.SEND, composerAction(isRunning = true, canSend = true))
    }
}
