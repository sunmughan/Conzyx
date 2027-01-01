package com.codeair.mhe.ui

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Papa order 1 Jan 2027: Browser screen par Self hosted tools card nahi
 * hoga, aur page wala hissa toolbar ke upar stack hokar click nahi
 * khayega. Toolbar upar, page uske neeche bachi hui jagah me.
 */
class BrowserScreenAuditTest {

    private val browser = File(
        "src/main/java/com/codeair/mhe/ui/WebBrowserScreen.kt",
    ).readText()

    @Test
    fun `self hosted tools card code me nahi hai`() {
        assertFalse(browser.contains("Self-hosted tools"))
        assertFalse(browser.contains("STANDALONE_SYSTEM_SHORTCUTS"))
        assertFalse(browser.contains("StandaloneSystemShortcut"))
        assertFalse(browser.contains("Run your social automation"))
    }

    @Test
    fun `chromix browser preview section code me nahi hai`() {
        assertFalse(browser.contains("Chromix Browser & Preview"))
        assertFalse(browser.contains("Multiple tabs, Desktop view"))
        assertFalse(browser.contains("DevTools inspection, and online/local"))
    }

    @Test
    fun `browser branch column wrap hai page toolbar overlap nahi karta`() {
        val branch = browser.indexOf("BrowserSubScreen.BROWSER -> {")
        assertTrue(branch >= 0)
        val wrap = browser.indexOf("Column(Modifier.fillMaxSize()) {", branch)
        val toolbar = browser.indexOf("Search or enter address", branch)
        val page = browser.indexOf("// Active page rendering", branch)
        assertTrue(wrap > branch)
        assertTrue(toolbar > wrap)
        assertTrue(page > toolbar)
        val pageArea = browser.substring(page, browser.indexOf("BrowserSubScreen.TABS ->", page))
        assertTrue(pageArea.contains(".weight(1f)"))
        assertTrue(pageArea.contains("Column(Modifier.weight(1f).fillMaxWidth())"))
    }
}
