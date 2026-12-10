package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Chat hub navigation: the message list stays the root; the plan, the live
 * run and a pending approval each open their own screen and come back to
 * the chat. Pins the back chain so a future screen cannot strand the user.
 */
class ChatSubScreenTest {

    @Test
    fun `chat has no parent`() {
        assertNull(chatSubScreenParent(ChatSubScreen.CHAT))
    }

    @Test
    fun `plan run and approvals go back to chat`() {
        assertEquals(ChatSubScreen.CHAT, chatSubScreenParent(ChatSubScreen.PLAN))
        assertEquals(ChatSubScreen.CHAT, chatSubScreenParent(ChatSubScreen.RUN))
        assertEquals(ChatSubScreen.CHAT, chatSubScreenParent(ChatSubScreen.APPROVALS))
    }
}
