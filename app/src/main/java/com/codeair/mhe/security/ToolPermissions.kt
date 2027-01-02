package com.codeair.mhe.security

import com.codeair.mhe.model.ExecutionMode
import java.util.Locale

/**
 * Per-tool permission categories the user controls in Settings:
 * Read, Edit, Command and Browser, each Allow / Ask / Deny.
 *
 * This layer sits on top of [PermissionPolicyEngine], it never replaces it:
 * - DENY is a hard deny, even over an older grant.
 * - ASK turns an otherwise-baseline-allowed operation into an approval
 *   prompt. An operation the user already granted (once/session/chat/
 *   project/always) is not re-prompted for the same target.
 * - ALLOW falls through to the existing engine, so dangerous commands,
 *   sensitive files and the prompt baselines (delete, git push, APK
 *   install, secrets) keep behaving exactly as before.
 *
 * Defaults are ALLOW for every category, which preserves the behaviour
 * existing installs already have until the user changes a setting.
 */
enum class ToolCategory(val label: String, val detail: String) {
    READ("Read", "Agent reads files and searches the project"),
    EDIT("Edit", "Agent creates, edits or deletes files"),
    COMMAND("Command", "Agent runs shell and build commands"),
    BROWSER("Browser", "Agent opens or drives browser pages"),
}

enum class ToolPermission(val label: String) {
    ALLOW("Allow"),
    ASK("Ask"),
    DENY("Deny"),
}

data class ToolPermissionSettings(
    val read: ToolPermission = ToolPermission.ALLOW,
    val edit: ToolPermission = ToolPermission.ALLOW,
    val command: ToolPermission = ToolPermission.ALLOW,
    val browser: ToolPermission = ToolPermission.ALLOW,
) {
    fun permissionFor(category: ToolCategory): ToolPermission = when (category) {
        ToolCategory.READ -> read
        ToolCategory.EDIT -> edit
        ToolCategory.COMMAND -> command
        ToolCategory.BROWSER -> browser
    }

    fun with(category: ToolCategory, permission: ToolPermission): ToolPermissionSettings = when (category) {
        ToolCategory.READ -> copy(read = permission)
        ToolCategory.EDIT -> copy(edit = permission)
        ToolCategory.COMMAND -> copy(command = permission)
        ToolCategory.BROWSER -> copy(browser = permission)
    }

    /** Stable name-to-name map for persistence in the policy file. */
    fun toStoredMap(): Map<String, String> =
        ToolCategory.entries.associate { it.name to permissionFor(it).name }

    companion object {
        fun fromStoredMap(stored: Map<String, String>): ToolPermissionSettings {
            var settings = ToolPermissionSettings()
            for ((key, value) in stored) {
                val category = ToolCategory.entries.firstOrNull { it.name.equals(key, ignoreCase = true) }
                val permission = ToolPermission.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
                if (category != null && permission != null) settings = settings.with(category, permission)
            }
            return settings
        }
    }
}

/** Which user-facing tool category a fine-grained policy category belongs to. */
fun toolCategoryFor(category: PermissionCategory): ToolCategory? = when (category) {
    PermissionCategory.FILE_READ,
    PermissionCategory.SECRETS,
    PermissionCategory.ACCESS_ENV,
    -> ToolCategory.READ

    PermissionCategory.FILE_CREATE,
    PermissionCategory.FILE_WRITE,
    PermissionCategory.FILE_MODIFY,
    PermissionCategory.FILE_DELETE,
    -> ToolCategory.EDIT

    PermissionCategory.SHELL_EXEC,
    PermissionCategory.INSTALL_PACKAGE,
    PermissionCategory.GIT_COMMIT,
    PermissionCategory.GIT_PUSH,
    PermissionCategory.GIT_BRANCH,
    PermissionCategory.INSTALL_APK,
    PermissionCategory.EXTERNAL_SERVICES,
    -> ToolCategory.COMMAND

    PermissionCategory.BROWSER -> ToolCategory.BROWSER

    // Plain network access keeps its own existing toggle/baseline; it is
    // not the browser and must not be silently reclassified as one.
    PermissionCategory.NETWORK -> null
}

/** Tool category for an agent tool name, across bridges (Claude, Gemini, MCP). */
fun toolCategoryForToolName(toolName: String): ToolCategory {
    val name = toolName.lowercase(Locale.ROOT)
    return when {
        "browser" in name || "webfetch" in name || "web_fetch" in name ||
            "websearch" in name || "web_search" in name || "chromix" in name ||
            "pocket-browser" in name || "playwright" in name || "puppeteer" in name ->
            ToolCategory.BROWSER

        "bash" in name || "shell" in name || "exec" in name || "command" in name ||
            "terminal" in name -> ToolCategory.COMMAND

        "write" in name || "edit" in name || "create" in name || "delete" in name ||
            "remove" in name || "notebook" in name || "apply_patch" in name ||
            "patch" in name -> ToolCategory.EDIT

        else -> ToolCategory.READ
    }
}

private val BROWSER_COMMAND_MARKERS = listOf(
    "pocket-browser", "chromix", "playwright", "puppeteer",
)

/** True when a shell command drives a browser instead of doing plain shell work. */
fun isBrowserCommand(command: String): Boolean {
    val lower = command.lowercase(Locale.ROOT)
    return BROWSER_COMMAND_MARKERS.any { it in lower }
}

/**
 * Conservative read-only shell check for Plan mode. Anything not clearly
 * read-only returns false: redirection, chaining, substitution, package
 * installs, builds and every mutating verb are all treated as edits.
 * A pipe is allowed only into a read-only filter (head/tail/grep/wc/sort).
 */
fun isReadOnlyCommand(command: String): Boolean {
    val trimmed = command.trim()
    if (trimmed.isBlank()) return false
    if (isBrowserCommand(trimmed)) return false
    // Redirection, substitution, backgrounding and chaining can all write.
    if (Regex("""(>>?|<|`|\$\(|&&|\|\||;|\n|\r|&(?!\s*$))""").containsMatchIn(trimmed)) return false
    val segments = trimmed.split('|').map { it.trim() }
    if (segments.any { it.isBlank() }) return false
    return segments.withIndex().all { (index, segment) ->
        isReadOnlySegment(segment, isPipeTarget = index > 0)
    }
}

private fun isReadOnlySegment(segment: String, isPipeTarget: Boolean): Boolean {
    val tokens = segment.split(Regex("\\s+")).filter { it.isNotBlank() }
    if (tokens.isEmpty()) return false
    // Strip a leading env assignment or sudo: neither makes a command read-only,
    // and sudo itself is never read-only here.
    var start = 0
    while (start < tokens.size && Regex("""^[A-Za-z_][A-Za-z0-9_]*=""").containsMatchIn(tokens[start])) start++
    if (start >= tokens.size) return false
    val verb = tokens[start].substringAfterLast('/').lowercase(Locale.ROOT)
    val args = tokens.drop(start + 1)
    if (isPipeTarget && verb !in setOf("head", "tail", "grep", "rg", "wc", "sort", "uniq", "cut", "tr")) {
        return false
    }
    return when (verb) {
        "ls", "cat", "head", "tail", "pwd", "whoami", "hostname", "date",
        "wc", "file", "stat", "du", "df", "which", "type", "env", "printenv",
        "echo", "printf", "grep", "rg", "egrep", "fgrep", "sort", "uniq",
        "cut", "tr", "diff", "cmp", "md5sum", "sha256sum", "tree", "realpath",
        "readlink", "basename", "dirname", "uname", "id", "ps",
        -> args.none { it == "-i" || it.startsWith("--in-place") }

        "find" -> args.none {
            it in setOf("-delete", "-exec", "-execdir", "-ok", "-okdir", "-fprint", "-fprintf", "-fls")
        }

        "git" -> {
            val sub = args.firstOrNull { !it.startsWith("-") }?.lowercase(Locale.ROOT)
            when (sub) {
                "status", "diff", "log", "show", "rev-parse", "ls-files",
                "describe", "blame", "grep", "shortlog",
                -> true

                "branch" -> args.none { it in setOf("-d", "-D", "-m", "-M", "-c", "-C", "--delete", "--move", "--copy") } &&
                    args.count { !it.startsWith("-") } <= 1

                "remote" -> args.none { it in setOf("add", "remove", "rm", "rename", "set-url", "prune", "update") }

                "config" -> args.none { !it.startsWith("-") && it != "config" } ||
                    args.any { it in setOf("--get", "--list", "-l", "--get-all", "--get-regexp") }

                "stash" -> args.getOrNull(1) in setOf("list", "show")

                else -> false
            }
        }

        "sed", "awk", "perl" -> false // in-place capable; not clearly read-only
        "less", "more" -> true
        "jq" -> args.none { it == "-i" || it.startsWith("--in-place") }
        "python3", "python", "node", "ruby", "php", "java", "kotlin" -> false
        else -> false
    }
}

/**
 * Plan mode hard rule: edits are fully off. Returns the denial reason for
 * [operation] in Plan mode, or null when the operation may proceed (reads
 * and clearly read-only commands). This is a deny, never a prompt: a Plan
 * session must not be able to talk its way into an edit.
 */
fun planModeDenial(operation: SafetyOperation): String? = when (operation) {
    is SafetyOperation.FileOp -> when (operation.kind) {
        FileOpKind.READ -> null
        FileOpKind.CREATE, FileOpKind.WRITE, FileOpKind.DELETE ->
            "Plan mode: file edits are off. Switch to Build to make changes."
    }

    is SafetyOperation.ShellExec -> when {
        // A full-access launch hands the guest agent every tool at once, so
        // the launch itself is not an edit the gateway can classify. Those
        // bridges are contained by their read-only CLI flags where the CLI
        // has one (Claude, Codex) and by the post-run rollback guard in the
        // ViewModel for the rest; per-tool calls still hit this rule.
        operation.fullAccess -> null
        isReadOnlyCommand(operation.command) -> null
        else -> "Plan mode: only read-only commands run. Switch to Build to make changes."
    }

    is SafetyOperation.GitOp -> when (operation.kind) {
        GitOpKind.FETCH -> null
        GitOpKind.STAGE, GitOpKind.COMMIT, GitOpKind.PUSH, GitOpKind.BRANCH, GitOpKind.CLONE ->
            "Plan mode: git changes are off. Switch to Build to make changes."
    }

    is SafetyOperation.NetworkRequest ->
        if (operation.method.equals("GET", ignoreCase = true) ||
            operation.method.equals("HEAD", ignoreCase = true)
        ) {
            null
        } else {
            "Plan mode: only read requests run. Switch to Build to make changes."
        }

    is SafetyOperation.ApkInstall ->
        "Plan mode: installs are off. Switch to Build to make changes."

    is SafetyOperation.RemoteExec ->
        if (isReadOnlyCommand(operation.command)) null
        else "Plan mode: only read-only commands run. Switch to Build to make changes."

    is SafetyOperation.BrowserOp ->
        if (operation.readOnly) null
        else "Plan mode: browser actions are off. Switch to Build to make changes."
}

/** True when [mode] is Plan; kept here so gateway callers share one check. */
fun ExecutionMode.isPlan(): Boolean = this == ExecutionMode.PLAN
