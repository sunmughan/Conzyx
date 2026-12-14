package com.codeair.mhe.model

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Settings → General pure mappings: editor font size, terminal shell
 * detection, Meta poll status line, and the Code execution mode.
 */
class GeneralSettingsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun testEditorFontSizeSp() {
        assertEquals(11f, editorFontSizeSp("Small"), 0f)
        assertEquals(13f, editorFontSizeSp("Medium"), 0f)
        assertEquals(16f, editorFontSizeSp("Large"), 0f)
        // Unknown stored values fall back to Medium (the previous hardcoded size).
        assertEquals(13f, editorFontSizeSp("Huge"), 0f)
        assertEquals(13f, editorFontSizeSp(""), 0f)
    }

    @Test
    fun testTerminalShellGuestPath() {
        assertEquals("/usr/bin/bash", terminalShellGuestPath("bash"))
        assertEquals("/bin/sh", terminalShellGuestPath("sh"))
        assertEquals("/usr/bin/zsh", terminalShellGuestPath("zsh"))
        assertEquals("/usr/bin/bash", terminalShellGuestPath("fish"))
        assertEquals("/usr/bin/bash", terminalShellGuestPath(""))
    }

    @Test
    fun testTerminalShellLabel() {
        assertEquals("Bash", terminalShellLabel("bash"))
        assertEquals("Sh", terminalShellLabel("sh"))
        assertEquals("Zsh", terminalShellLabel("zsh"))
        assertEquals("Bash", terminalShellLabel("unknown"))
    }

    @Test
    fun testAvailableTerminalShells() {
        // No rootfs (runtime not installed): only Bash, the installer-guaranteed shell.
        assertEquals(listOf("bash"), availableTerminalShells(null))

        val rootfs = tempFolder.newFolder("rootfs")
        File(rootfs, "usr/bin").mkdirs()
        File(rootfs, "usr/bin/bash").writeText("#!/bin/bash")
        assertEquals(listOf("bash"), availableTerminalShells(rootfs))

        File(rootfs, "bin").mkdirs()
        File(rootfs, "bin/sh").writeText("#!/bin/sh")
        assertEquals(listOf("bash", "sh"), availableTerminalShells(rootfs))

        File(rootfs, "usr/bin/zsh").writeText("#!/bin/zsh")
        assertEquals(listOf("bash", "sh", "zsh"), availableTerminalShells(rootfs))
    }

    @Test
    fun testMetaPollStatusLine() {
        assertEquals(
            "Checking every 30s, last poll never, 0 errors",
            metaPollStatusLine(30, null, 0, 1_000_000L),
        )
        assertEquals(
            "Checking every 30s, last poll 12s ago, 0 errors",
            metaPollStatusLine(30, 1_000_000L - 12_000L, 0, 1_000_000L),
        )
        assertEquals(
            "Checking every 30s, last poll 45s ago, 2 errors",
            metaPollStatusLine(30, 1_000_000L - 45_000L, 2, 1_000_000L),
        )
        // A clock-skewed future stamp never shows a negative age.
        assertEquals(
            "Checking every 30s, last poll 0s ago, 0 errors",
            metaPollStatusLine(30, 1_000_000L + 5_000L, 0, 1_000_000L),
        )
    }

    @Test
    fun testCodeModeIsDirect() {
        // Code is a real mode, stored and restored by name.
        assertEquals(ExecutionMode.BUILD, ExecutionMode.fromStored("CODE"))
        assertEquals(ExecutionMode.BUILD, ExecutionMode.fromStored("code"))
        assertEquals("Build", ExecutionMode.BUILD.title)
        // Code behaves like Build: full tools, no roadmap approval gate.
        assertTrue(ExecutionMode.BUILD.isDirect)
        assertTrue(ExecutionMode.BUILD.isDirect)
        assertFalse(ExecutionMode.PLAN.isDirect)
        assertFalse(ExecutionMode.UNIFIED.isDirect)
    }
}
