package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Browser address bar: search words search, hosts open, ports preview. */
class BrowserAddressTest {

    @Test
    fun `search words become a search`() {
        val url = normalizePreviewUrl("dosa business ideas")
        assertTrue(url!!.startsWith("https://www.google.com/search?q=dosa"))
    }

    @Test
    fun `single word becomes a search`() {
        assertTrue(normalizePreviewUrl("conzyx")!!.contains("google.com/search"))
    }

    @Test
    fun `host opens as https`() {
        assertEquals("https://google.com", normalizePreviewUrl("google.com"))
    }

    @Test
    fun `port opens localhost preview`() {
        assertEquals("http://localhost:3000", normalizePreviewUrl("3000"))
    }

    @Test
    fun `blank is nothing`() {
        assertNull(normalizePreviewUrl("  "))
    }
}
