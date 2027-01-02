package com.codeair.mhe.browser

import java.io.File

/**
 * Who may drive the agent browser window right now.
 *
 * The state lives in a small file inside the guest tmp dir, next to the
 * existing discovery/attach files, because the agent's pocket-browser CLI
 * runs inside the guest and must honour it before every command:
 *
 *  - [AGENT]: the agent may attach and drive. No control file on disk.
 *  - [USER]: the user took over. The attach file is kept so Resume is
 *    instant, but every agent command is refused until the user resumes.
 *  - [STOPPED]: the user stopped the agent. The attach file is cleared and
 *    even a fresh `attach` is refused until the user resumes.
 *
 * The file also snapshots the tab URL/title so the chat card can keep
 * showing the real domain after Stop cleared the attach state.
 */
enum class BrowserControlMode { AGENT, USER, STOPPED }

data class BrowserControlState(
    val mode: BrowserControlMode,
    val tabUrl: String = "",
    val tabTitle: String = "",
    val updatedAt: Long = 0L,
) {
    fun toJson(): String =
        "{\"mode\":" + jsonEscape(mode.name.lowercase()) +
            ",\"tabUrl\":" + jsonEscape(tabUrl) +
            ",\"tabTitle\":" + jsonEscape(tabTitle) +
            ",\"updatedAt\":" + updatedAt + "}"

    companion object {
        fun fromJson(json: String): BrowserControlState? {
            val mode = when (parseStringField(json, "mode").lowercase()) {
                "user" -> BrowserControlMode.USER
                "stopped" -> BrowserControlMode.STOPPED
                "agent" -> BrowserControlMode.AGENT
                else -> return null
            }
            return BrowserControlState(
                mode = mode,
                tabUrl = parseStringField(json, "tabUrl"),
                tabTitle = parseStringField(json, "tabTitle"),
                updatedAt = parseLongField(json, "updatedAt"),
            )
        }
    }
}

const val AGENT_BROWSER_CONTROL_FILE = "pocket-browser-control.json"

fun controlFileNameFor(projectKey: String?): String {
    val key = sanitizeProjectKey(projectKey)
    return if (key.isBlank()) AGENT_BROWSER_CONTROL_FILE else "pocket-browser-control-$key.json"
}

/** Null state (no file) means the agent is allowed to drive. */
fun canAgentDrive(control: BrowserControlState?): Boolean =
    control == null || control.mode == BrowserControlMode.AGENT

fun controlAfterTakeOver(attach: AgentBrowserAttachState?, nowMs: Long): BrowserControlState =
    BrowserControlState(
        mode = BrowserControlMode.USER,
        tabUrl = attach?.tabUrl.orEmpty(),
        tabTitle = attach?.tabTitle.orEmpty(),
        updatedAt = nowMs,
    )

fun controlAfterStop(
    attach: AgentBrowserAttachState?,
    previous: BrowserControlState?,
    nowMs: Long,
): BrowserControlState =
    BrowserControlState(
        mode = BrowserControlMode.STOPPED,
        tabUrl = attach?.tabUrl?.ifBlank { null } ?: previous?.tabUrl.orEmpty(),
        tabTitle = attach?.tabTitle?.ifBlank { null } ?: previous?.tabTitle.orEmpty(),
        updatedAt = nowMs,
    )

fun readBrowserControlState(rootfsTmp: File, projectKey: String? = null): BrowserControlState? {
    val file = File(rootfsTmp, controlFileNameFor(projectKey))
    if (!file.isFile) return null
    val raw = runCatching { file.readText() }.getOrNull() ?: return null
    val state = BrowserControlState.fromJson(raw) ?: return null
    // An explicit AGENT file is the same as no file; never surface it as a
    // paused state in the UI.
    return state.takeIf { it.mode != BrowserControlMode.AGENT }
}

fun writeBrowserControlState(rootfsTmp: File, projectKey: String?, state: BrowserControlState) {
    runCatching {
        rootfsTmp.mkdirs()
        File(rootfsTmp, controlFileNameFor(projectKey)).writeText(state.toJson())
    }
}

/** Resume: removing the file is what lets the agent drive again. */
fun clearBrowserControlState(rootfsTmp: File, projectKey: String? = null) {
    runCatching { File(rootfsTmp, controlFileNameFor(projectKey)).delete() }
}

/** Host shown on the live card; empty when the URL has no host. */
fun browserDomainOf(url: String?): String {
    if (url.isNullOrBlank()) return ""
    return runCatching { java.net.URI(url.trim()).host }.getOrNull()
        ?.lowercase()?.removeSuffix(".").orEmpty()
}
