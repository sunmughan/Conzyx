package com.codeair.mhe.model

import java.io.File

/**
 * Settings → General pure mappings (no Android dependency, unit-tested).
 *
 * Editor font size: the code editor renders at 13sp today, which is Medium.
 * Terminal shell: the project terminal runs guest commands through one
 * shell binary inside the PRoot rootfs; only shells actually present in
 * the installed rootfs are offered, never an invented list.
 * Meta polling: the HTML design polls every 30s.
 */

/** Editor font size in sp for each Settings label. */
fun editorFontSizeSp(sizeName: String): Float = when (sizeName) {
    "Small" -> 11f
    "Large" -> 16f
    else -> 13f // "Medium" and any unknown stored value
}

val EDITOR_FONT_SIZE_OPTIONS: List<String> = listOf("Small", "Medium", "Large")

/** Guest path of each shell the picker can offer, by stored name. */
private val TERMINAL_SHELL_PATHS: Map<String, String> = mapOf(
    "bash" to "/usr/bin/bash",
    "sh" to "/bin/sh",
    "zsh" to "/usr/bin/zsh",
)

/** Display label for a stored shell name. */
fun terminalShellLabel(shellName: String): String = when (shellName) {
    "bash" -> "Bash"
    "sh" -> "Sh"
    "zsh" -> "Zsh"
    else -> "Bash"
}

/** Guest path for a stored shell name; unknown names fall back to Bash. */
fun terminalShellGuestPath(shellName: String): String =
    TERMINAL_SHELL_PATHS[shellName] ?: "/usr/bin/bash"

/**
 * Shells actually present in the installed rootfs, by stored name.
 * A null rootfs (runtime not installed) offers only Bash, the one shell
 * the installer guarantees (it refuses to finish without /usr/bin/bash).
 */
fun availableTerminalShells(rootfs: File?): List<String> {
    if (rootfs == null) return listOf("bash")
    return TERMINAL_SHELL_PATHS.entries
        .filter { (_, guestPath) -> File(rootfs, guestPath.removePrefix("/")).isFile }
        .map { (name, _) -> name }
        .ifEmpty { listOf("bash") }
}

/** Meta bridge poll interval, seconds — matches the HTML design (30s). */
const val META_POLL_INTERVAL_SECONDS: Int = 30

/**
 * The Meta polling status line, from real values only: the interval, the
 * seconds since the last successful status poll, and how many polls have
 * errored. A null last poll means no successful poll has happened yet.
 */
fun metaPollStatusLine(
    intervalSeconds: Int,
    lastPollMillis: Long?,
    pollErrorCount: Int,
    nowMillis: Long,
): String {
    val lastPoll = if (lastPollMillis == null) {
        "last poll never"
    } else {
        val secondsAgo = ((nowMillis - lastPollMillis) / 1000L).coerceAtLeast(0L)
        "last poll ${secondsAgo}s ago"
    }
    return "Checking every ${intervalSeconds}s, $lastPoll, $pollErrorCount errors"
}
