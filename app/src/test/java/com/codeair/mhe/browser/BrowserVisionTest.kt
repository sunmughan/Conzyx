package com.codeair.mhe.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.SecureRandom

class BrowserControlTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun attach() = AgentBrowserAttachState(
        webSocketDebuggerUrl = "ws://127.0.0.1:9223/devtools/page/A",
        tabUrl = "https://example.com/login",
        tabTitle = "Sign in",
        attachedAt = 1_000L,
    )

    @Test
    fun `no control file means agent may drive`() {
        assertNull(readBrowserControlState(tmp.root, "proj"))
        assertTrue(canAgentDrive(null))
    }

    @Test
    fun `take over pauses agent and keeps tab identity`() {
        val control = controlAfterTakeOver(attach(), nowMs = 2_000L)
        assertEquals(BrowserControlMode.USER, control.mode)
        assertEquals("https://example.com/login", control.tabUrl)
        assertFalse(canAgentDrive(control))
        writeBrowserControlState(tmp.root, "proj", control)
        assertEquals(control, readBrowserControlState(tmp.root, "proj"))
        // Keyed per project: another project is unaffected.
        assertNull(readBrowserControlState(tmp.root, "other"))
    }

    @Test
    fun `stop keeps domain for the card after attach is cleared`() {
        val control = controlAfterStop(null, controlAfterTakeOver(attach(), 2_000L), 3_000L)
        assertEquals(BrowserControlMode.STOPPED, control.mode)
        assertEquals("https://example.com/login", control.tabUrl)
        assertFalse(canAgentDrive(control))
    }

    @Test
    fun `resume clears the control file`() {
        writeBrowserControlState(tmp.root, "proj", controlAfterTakeOver(attach(), 2_000L))
        clearBrowserControlState(tmp.root, "proj")
        assertNull(readBrowserControlState(tmp.root, "proj"))
        assertFalse(File(tmp.root, controlFileNameFor("proj")).exists())
    }

    @Test
    fun `corrupt or agent control file never pauses`() {
        File(tmp.root, controlFileNameFor("proj")).writeText("not json")
        assertNull(readBrowserControlState(tmp.root, "proj"))
        File(tmp.root, controlFileNameFor("proj"))
            .writeText(BrowserControlState(BrowserControlMode.AGENT).toJson())
        assertNull(readBrowserControlState(tmp.root, "proj"))
    }

    @Test
    fun `domain extraction for the live card`() {
        assertEquals("example.com", browserDomainOf("https://Example.COM/login?x=1"))
        assertEquals("", browserDomainOf("about:blank"))
        assertEquals("", browserDomainOf(null))
    }
}

class BrowserWindowLimitTest {

    private val gib = 1024L * 1024L * 1024L

    @Test
    fun `limit scales with total RAM`() {
        assertEquals(1, maxBrowserWindows(1 * gib, 4 * gib, false))
        assertEquals(2, maxBrowserWindows(2 * gib, 4 * gib, false))
        assertEquals(3, maxBrowserWindows(3 * gib, 4 * gib, false))
        assertEquals(4, maxBrowserWindows(4 * gib, 4 * gib, false))
        assertEquals(5, maxBrowserWindows(6 * gib, 4 * gib, false))
        assertEquals(6, maxBrowserWindows(8 * gib, 4 * gib, false))
        assertEquals(8, maxBrowserWindows(16 * gib, 8 * gib, false))
    }

    @Test
    fun `low available RAM only lowers the limit`() {
        assertEquals(1, maxBrowserWindows(16 * gib, 256L * 1024 * 1024, false))
        assertEquals(2, maxBrowserWindows(16 * gib, 512L * 1024 * 1024, false))
        assertEquals(3, maxBrowserWindows(16 * gib, 1 * gib, false))
        assertEquals(5, maxBrowserWindows(16 * gib, 2 * gib, false))
    }

    @Test
    fun `low RAM device and unknown probe stay conservative`() {
        assertEquals(2, maxBrowserWindows(16 * gib, 8 * gib, true))
        assertEquals(2, maxBrowserWindows(0L, 0L, false))
        assertEquals(2, maxBrowserWindows(0L, 0L, true))
    }

    @Test
    fun `canOpenBrowserWindow enforces the ceiling`() {
        assertTrue(canOpenBrowserWindow(1, 4))
        assertFalse(canOpenBrowserWindow(4, 4))
        assertFalse(canOpenBrowserWindow(5, 4))
    }
}

class VaultLogicTest {

    @Test
    fun `exact domain only, subdomains never match`() {
        assertTrue(vaultMatchesUrl("example.com", "https://example.com/login"))
        assertFalse(vaultMatchesUrl("example.com", "https://login.example.com/"))
        assertFalse(vaultMatchesUrl("login.example.com", "https://example.com/"))
        assertFalse(vaultMatchesUrl("example.com", "https://example.com.evil.com/"))
        assertFalse(vaultMatchesUrl("example.com", "https://notexample.com/"))
    }

    @Test
    fun `autofill requires https except loopback`() {
        assertNull(vaultDomainForUrl("http://example.com/login"))
        assertEquals("localhost", vaultDomainForUrl("http://localhost:3000/login"))
        assertEquals("127.0.0.1", vaultDomainForUrl("http://127.0.0.1:8080/"))
        assertEquals("example.com", vaultDomainForUrl("https://EXAMPLE.com./login"))
    }

    @Test
    fun `domain normalization rejects junk`() {
        assertEquals("example.com", normalizeVaultDomain("https://example.com/login"))
        assertEquals("example.com", normalizeVaultDomain("Example.COM"))
        assertNull(normalizeVaultDomain("not a domain"))
        assertNull(normalizeVaultDomain("example"))
        assertNull(normalizeVaultDomain(""))
        assertNull(normalizeVaultDomain(null))
        assertNull(normalizeVaultDomain("exa_mple.com"))
    }

    @Test
    fun `generated password has length and every class`() {
        repeat(50) {
            val password = generateVaultPassword(SecureRandom())
            assertEquals(VAULT_GENERATED_LENGTH, password.length)
            assertTrue(password.any { it.isLowerCase() })
            assertTrue(password.any { it.isUpperCase() })
            assertTrue(password.any { it.isDigit() })
            assertTrue(password.any { !it.isLetterOrDigit() })
        }
    }

    @Test
    fun `autofill script escapes values and returns no secret`() {
        val script = buildAutofillScript("user\"name", "p@ss\"word\\x")
        assertTrue(script.contains("data-conzyx-vault"))
        assertTrue(script.contains("filled"))
        // Values are JSON-escaped literals, not raw interpolation.
        assertTrue(script.contains("p@ss\\\"word\\\\x"))
        assertFalse(script.contains("password:"))
    }

    @Test
    fun `probe script reads no values back`() {
        val script = buildFormProbeScript()
        assertFalse(script.contains("user.value"))
        assertTrue(script.contains("passwordFilled"))
        val probe = parseFormProbe(
            "\"{\\\"hasPassword\\\":true,\\\"passwordCount\\\":2,\\\"hasNewPassword\\\":true," +
                "\\\"hasUsername\\\":true,\\\"passwordFilled\\\":false}\"",
        )
        assertEquals(VaultFormProbe(true, 2, true, true, false), probe)
        assertNull(parseFormProbe("null"))
        assertNull(parseFormProbe(null))
    }

    @Test
    fun `credentials parse only from user-approved readback`() {
        val parsed = parseReadCredentials(
            "\"{\\\"username\\\":\\\"a@b.com\\\",\\\"password\\\":\\\"s3cret\\\"}\"",
        )
        assertEquals("a@b.com" to "s3cret", parsed)
        assertNull(parseReadCredentials("\"{\\\"username\\\":\\\"a@b.com\\\",\\\"password\\\":\\\"\\\"}\""))
    }

    @Test
    fun `mask script forces vault fields back to password`() {
        val script = buildMaskScript()
        assertTrue(script.contains("data-conzyx-vault"))
        assertTrue(script.contains("el.type='password'"))
    }

    @Test
    fun `agent eval guard blocks password reads`() {
        assertTrue(isBlockedAgentEval("document.querySelector('input[type=password]').value"))
        assertTrue(isBlockedAgentEval("document.querySelector('[data-conzyx-vault]').value"))
        assertFalse(isBlockedAgentEval("document.title"))
    }

    @Test
    fun `discovery json carries the RAM window limit`() {
        val info = WebViewTargetInfo(
            devtoolsSocket = "webview_devtools_remote_1",
            webSocketDebuggerUrl = "ws://127.0.0.1:9222/devtools/page/A",
            tabUrl = "https://example.com",
            tabTitle = "Example",
            discoveredAt = 1_000L,
            maxWindows = 4,
        )
        assertEquals(4, WebViewTargetInfo.fromJson(info.toJson())?.maxWindows)
    }
}
