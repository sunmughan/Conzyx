package com.codeair.mhe.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AttachedTabMatchTest {

    @Test
    fun `matches by tab url`() {
        assertTrue(isAttachedTab("https://example.com/a", null, "https://example.com/a"))
    }

    @Test
    fun `matches by active url when tab url differs`() {
        assertTrue(isAttachedTab("https://example.com/a", "https://example.com/b", "https://example.com/b"))
    }

    @Test
    fun `no match for another page`() {
        assertFalse(isAttachedTab("https://example.com/a", "https://example.com/a", "https://example.com/other"))
    }

    @Test
    fun `no match for blank attached url`() {
        assertFalse(isAttachedTab("https://example.com/a", null, ""))
    }
}
