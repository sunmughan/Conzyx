package com.codeair.mhe.runtime

import org.json.JSONArray
import org.json.JSONObject

/**
 * Item 18 (per-bridge, 2026-12-04 23:02 correction): Claude Code's OWN MCP
 * wiring. Nothing in this file is shared with any other bridge: the server
 * shape, the name rules, the config renderer and the guest path all belong
 * to Claude alone. The MCP servers and registry stay shared infrastructure;
 * this file is only the execution path from them into the Claude CLI.
 *
 * The CLI runs tools inside its own process, so the servers reach it as a
 * native `--mcp-config` file, written into the guest rootfs (never into the
 * user's project) and rewritten on every session.
 */
data class ClaudeMcpServer(
    /** Sanitized with [sanitizeClaudeServerName]; unique per rendered config. */
    val name: String,
    val command: String,
    val args: List<String> = emptyList(),
    /** Fully resolved env: static values plus secrets from the credential store. */
    val env: Map<String, String> = emptyMap(),
    /** Non-null for remote (SSE / streamable HTTP) servers. */
    val remoteUrl: String? = null,
    /** Resolved auth headers for a remote server; empty when none. */
    val headers: Map<String, String> = emptyMap(),
)

/** Claude server names may only contain letters, digits, hyphens and underscores. */
fun sanitizeClaudeServerName(id: String): String {
    val cleaned = id.map { if (it.isLetterOrDigit() || it == '-' || it == '_') it else '-' }
        .joinToString("").replace(Regex("-+"), "-").trim('-')
    return cleaned.ifBlank { "server" }
}

private fun sanitizeFileSlug(value: String): String =
    value.map { if (it.isLetterOrDigit() || it == '.' || it == '-' || it == '_') it else '_' }
        .joinToString("").ifBlank { "project" }

/** Guest path of the per-project Claude MCP config file (written into the rootfs). */
fun claudeMcpConfigGuestPath(projectSlug: String): String =
    "/opt/pocket/mcp-${sanitizeFileSlug(projectSlug)}.json"

/** Sanitizes names, then makes them unique, so two servers never collide in one config. */
private fun uniqueClaudeServers(servers: List<ClaudeMcpServer>): List<ClaudeMcpServer> {
    val seen = mutableSetOf<String>()
    return servers.map { server ->
        val base = sanitizeClaudeServerName(server.name)
        var name = base
        var suffix = 2
        while (!seen.add(name)) {
            name = "$base-$suffix"
            suffix++
        }
        if (name != server.name) server.copy(name = name) else server
    }
}

/**
 * Claude Code `--mcp-config` JSON: `{"mcpServers": {...}}`.
 * Stdio servers carry command/args/env; remote servers carry type http + url + headers.
 */
fun claudeMcpConfigJson(servers: List<ClaudeMcpServer>): String {
    val root = JSONObject()
    val all = JSONObject()
    for (server in uniqueClaudeServers(servers)) {
        val entry = JSONObject()
        val url = server.remoteUrl
        if (url != null) {
            entry.put("type", "http")
            entry.put("url", url)
            if (server.headers.isNotEmpty()) {
                val headers = JSONObject()
                server.headers.forEach { (k, v) -> headers.put(k, v) }
                entry.put("headers", headers)
            }
        } else {
            entry.put("command", server.command)
            entry.put("args", JSONArray(server.args))
            if (server.env.isNotEmpty()) {
                val env = JSONObject()
                server.env.forEach { (k, v) -> env.put(k, v) }
                entry.put("env", env)
            }
        }
        all.put(server.name, entry)
    }
    root.put("mcpServers", all)
    return root.toString()
}
