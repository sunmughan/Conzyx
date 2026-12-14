package com.codeair.mhe.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatScrollTest {
    @Test fun `at bottom follows`() =
        assertTrue(shouldAutoScrollChat(userScrolledUp = false, canScrollForward = false, isScrollInProgress = false))
    @Test fun `scrolled up pauses`() =
        assertFalse(shouldAutoScrollChat(userScrolledUp = true, canScrollForward = true, isScrollInProgress = false))
    @Test fun `while scrolling pauses`() =
        assertFalse(shouldAutoScrollChat(userScrolledUp = false, canScrollForward = false, isScrollInProgress = true))
}
