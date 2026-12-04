package com.codeair.mhe.runtime

/**
 * Item 18 (per-bridge, 2026-12-04 23:02 correction): Codex's OWN MCP
 * wiring. Nothing in this file is shared with any other bridge: the server
 * shape, the name rules, the TOML renderer, the config merge and the guest
 * home path all belong to Codex alone. The MCP servers and registry stay
 * shared infrastructure; this file is only the execution path from them
 * into the Codex CLI.
 *
 * The CLI runs tools inside its own process, so the servers reach it as
 * native `[mcp_servers]` tables in a generated `$CODEX_HOME/config.toml`.
 */
data class CodexMcpServer(
    /** Sanitized with [sanitizeCodexServerName]; unique per rendered config. */
    val name: String,
    val command: String,
    val args: List<String> = emptyList(),
    /** Fully resolved env: static values plus secrets from the credential store. */
    val env: Map<String, String> = emptyMap(),
    /** Non-null for remote (streamable HTTP) servers. */
    val remoteUrl: String? = null,
    /** Resolved auth headers for a remote server; empty when none. */
    val headers: Map<String, String> = emptyMap(),
)

/** Codex server names may only contain letters, digits, hyphens and underscores. */
fun sanitizeCodexServerName(id: String): String {
    val cleaned = id.map { if (it.isLetterOrDigit() || it == '-' || it == '_') it else '-' }
        .joinToString("").replace(Regex("-+"), "-").trim('-')
    return cleaned.ifBlank { "server" }
}

private fun sanitizeFileSlug(value: String): String =
    value.map { if (it.isLetterOrDigit() || it == '.' || it == '-' || it == '_') it else '_' }
        .joinToString("").ifBlank { "project" }

/** Guest path of the per-project Codex home dir (written into the rootfs). */
fun codexHomeGuestPath(projectSlug: String): String =
    "/opt/pocket/codex-${sanitizeFileSlug(projectSlug)}"

/** Sanitizes names, then makes them unique, so two servers never collide in one config. */
private fun uniqueCodexServers(servers: List<CodexMcpServer>): List<CodexMcpServer> {
    val seen = mutableSetOf<String>()
    return servers.map { server ->
        val base = sanitizeCodexServerName(server.name)
        var name = base
        var suffix = 2
        while (!seen.add(name)) {
            name = "$base-$suffix"
            suffix++
        }
        if (name != server.name) server.copy(name = name) else server
    }
}

private fun tomlString(value: String): String {
    val escaped = StringBuilder()
    for (ch in value) {
        when (ch) {
            '\\' -> escaped.append("\\\\")
            '"' -> escaped.append("\\\"")
            '\n' -> escaped.append("\\n")
            '\r' -> escaped.append("\\r")
            '\t' -> escaped.append("\\t")
            else -> if (ch.code < 0x20) escaped.append("\\u%04X".format(ch.code)) else escaped.append(ch)
        }
    }
    return "\"$escaped\""
}

private fun tomlStringList(values: List<String>): String =
    values.joinToString(prefix = "[", postfix = "]", separator = ", ") { tomlString(it) }

private fun tomlStringMap(values: Map<String, String>): String =
    values.entries.joinToString(prefix = "{ ", postfix = " }", separator = ", ") { (k, v) -> "${tomlString(k)} = ${tomlString(v)}" }

private fun codexServerTable(server: CodexMcpServer): String {
    val body = StringBuilder()
    body.appendLine("[mcp_servers.${server.name}]")
    val url = server.remoteUrl
    if (url != null) {
        body.appendLine("url = ${tomlString(url)}")
        if (server.headers.isNotEmpty()) {
            body.appendLine("http_headers = ${tomlStringMap(server.headers)}")
        }
    } else {
        body.appendLine("command = ${tomlString(server.command)}")
        body.appendLine("args = ${tomlStringList(server.args)}")
        if (server.env.isNotEmpty()) {
            body.appendLine("env = ${tomlStringMap(server.env)}")
        }
    }
    body.appendLine("enabled = true")
    return body.toString().trimEnd()
}

/**
 * Codex `$CODEX_HOME/config.toml` fragment: one `[mcp_servers.<name>]`
 * table per server. Stdio servers carry command/args/env; remote servers
 * carry a streamable-HTTP url + http_headers.
 */
fun codexMcpConfigToml(servers: List<CodexMcpServer>): String =
    uniqueCodexServers(servers).joinToString("\n\n") { codexServerTable(it) }

internal const val CODEX_MANAGED_MARKER = "# conzyx-managed"

/**
 * Merges our servers into an existing Codex config.toml: any
 * `[mcp_servers.<name>]` table we are about to write, plus any table
 * previously written by us (marked [CODEX_MANAGED_MARKER]), is dropped
 * first, then our current tables are appended. Everything else in the
 * user's config survives untouched.
 */
fun mergeCodexConfig(existingToml: String, servers: List<CodexMcpServer>): String {
    val managed = uniqueCodexServers(servers)
    val managedNames = managed.map { it.name }.toSet()
    val lines = existingToml.lines()
    val kept = ArrayList<String>()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trimStart()
        if (trimmed.startsWith(CODEX_MANAGED_MARKER)) {
            // Skip the marker and the table that follows it.
            i++
            if (i < lines.size && lines[i].trimStart().startsWith("[mcp_servers.")) i++
            while (i < lines.size && !lines[i].trimStart().startsWith("[")) i++
            continue
        }
        val headerName = Regex("^\\[mcp_servers\\.([^]]+)]").find(trimmed)?.groupValues?.get(1)
        if (headerName != null && headerName in managedNames) {
            i++
            while (i < lines.size && !lines[i].trimStart().startsWith("[")) i++
            continue
        }
        kept.add(line)
        i++
    }
    val base = kept.joinToString("\n").trimEnd()
    if (managed.isEmpty()) return base
    val tables = managed.joinToString("\n\n") { "$CODEX_MANAGED_MARKER ${it.name}\n${codexServerTable(it)}" }
    return if (base.isEmpty()) tables else "$base\n\n$tables"
}
