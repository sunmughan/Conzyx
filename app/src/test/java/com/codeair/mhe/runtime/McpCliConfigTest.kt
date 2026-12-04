package com.codeair.mhe.runtime

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 18: the CLI config renderers are the load-bearing part of the
 * Claude/Codex wiring — a malformed config means the CLI silently starts
 * with no MCP servers, so the exact JSON/TOML shape is pinned here.
 */
class McpCliConfigTest {

    @Test
    fun `claude json renders stdio and remote servers`() {
        val json = JSONObject(
            claudeMcpConfigJson(
                listOf(
                    McpCliServer(
                        name = "fs",
                        command = "npx",
                        args = listOf("-y", "@modelcontextprotocol/server-filesystem", "/tmp"),
                        env = mapOf("NODE_ENV" to "production"),
                    ),
                    McpCliServer(
                        name = "api",
                        command = "",
                        remoteUrl = "https://mcp.example.com/mcp",
                        headers = mapOf("Authorization" to "Bearer secret"),
                    ),
                ),
            ),
        )
        val servers = json.getJSONObject("mcpServers")
        val fs = servers.getJSONObject("fs")
        assertEquals("npx", fs.getString("command"))
        assertEquals("@modelcontextprotocol/server-filesystem", fs.getJSONArray("args").getString(1))
        assertEquals("production", fs.getJSONObject("env").getString("NODE_ENV"))
        val api = servers.getJSONObject("api")
        assertEquals("http", api.getString("type"))
        assertEquals("https://mcp.example.com/mcp", api.getString("url"))
        assertEquals("Bearer secret", api.getJSONObject("headers").getString("Authorization"))
    }

    @Test
    fun `claude json omits empty env and headers`() {
        val json = JSONObject(claudeMcpConfigJson(listOf(McpCliServer(name = "plain", command = "node"))))
        val plain = json.getJSONObject("mcpServers").getJSONObject("plain")
        assertFalse(plain.has("env"))
        assertEquals("node", plain.getString("command"))
    }

    @Test
    fun `codex toml renders stdio and remote servers`() {
        val toml = codexMcpConfigToml(
            listOf(
                McpCliServer(name = "fs", command = "npx", args = listOf("-y", "server"), env = mapOf("K" to "V")),
                McpCliServer(
                    name = "docs",
                    command = "",
                    remoteUrl = "https://docs.example.com/mcp",
                    headers = mapOf("X-API-Key" to "abc"),
                ),
            ),
        )
        assertTrue(toml.contains("[mcp_servers.fs]"))
        assertTrue(toml.contains("command = \"npx\""))
        assertTrue(toml.contains("args = [\"-y\", \"server\"]"))
        assertTrue(toml.contains("env = { \"K\" = \"V\" }"))
        assertTrue(toml.contains("[mcp_servers.docs]"))
        assertTrue(toml.contains("url = \"https://docs.example.com/mcp\""))
        assertTrue(toml.contains("http_headers = { \"X-API-Key\" = \"abc\" }"))
        assertTrue(toml.contains("enabled = true"))
    }

    @Test
    fun `codex toml escapes quotes and backslashes`() {
        val toml = codexMcpConfigToml(
            listOf(McpCliServer(name = "x", command = "cmd", args = listOf("a\"b", "c\\d"))),
        )
        assertTrue(toml.contains("args = [\"a\\\"b\", \"c\\\\d\"]"))
    }

    @Test
    fun `sanitize keeps only cli safe name characters`() {
        assertEquals("my-server_1", sanitizeMcpServerName("my server@1!"))
        assertEquals("server", sanitizeMcpServerName("!!!"))
    }

    @Test
    fun `duplicate sanitized names get a numeric suffix`() {
        val json = JSONObject(
            claudeMcpConfigJson(
                listOf(
                    McpCliServer(name = "a b", command = "x"),
                    McpCliServer(name = "a-b", command = "y"),
                ),
            ),
        )
        val servers = json.getJSONObject("mcpServers")
        assertTrue(servers.has("a-b"))
        assertTrue(servers.has("a-b-2"))
    }

    @Test
    fun `merge drops stale managed tables and keeps user config`() {
        val existing = """
            model = "gpt-5"

            # conzyx-managed old-server
            [mcp_servers.old-server]
            command = "old"
            enabled = true

            [mcp_servers.keep-me]
            command = "keep"
        """.trimIndent()
        val merged = mergeCodexConfig(
            existing,
            listOf(McpCliServer(name = "new-server", command = "npx", args = listOf("-y", "pkg"))),
        )
        assertTrue(merged.contains("model = \"gpt-5\""))
        assertFalse(merged.contains("old-server"))
        assertTrue(merged.contains("[mcp_servers.keep-me]"))
        assertTrue(merged.contains("[mcp_servers.new-server]"))
        assertTrue(merged.contains("# conzyx-managed new-server"))
    }

    @Test
    fun `merge replaces a user table with the same name as ours`() {
        val existing = """
            [mcp_servers.fs]
            command = "stale"
        """.trimIndent()
        val merged = mergeCodexConfig(existing, listOf(McpCliServer(name = "fs", command = "npx")))
        assertFalse(merged.contains("stale"))
        assertTrue(merged.contains("command = \"npx\""))
    }

    @Test
    fun `merge with no servers only strips managed tables`() {
        val existing = """
            model = "gpt-5"

            # conzyx-managed gone
            [mcp_servers.gone]
            command = "gone"
        """.trimIndent()
        val merged = mergeCodexConfig(existing, emptyList())
        assertTrue(merged.contains("model = \"gpt-5\""))
        assertFalse(merged.contains("gone"))
    }
}
