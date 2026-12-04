package com.codeair.mhe.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 18 (per-bridge): Codex's MCP config renderer and merge, proven on
 * its own. Nothing here touches Claude or any other bridge.
 */
class CodexMcpConfigTest {

    @Test
    fun `stdio server renders command args env and enabled`() {
        val toml = codexMcpConfigToml(
            listOf(
                CodexMcpServer(
                    name = "fs",
                    command = "npx",
                    args = listOf("-y", "@modelcontextprotocol/server-filesystem", "/data"),
                    env = mapOf("API_KEY" to "secret"),
                ),
            ),
        )
        assertTrue(toml.contains("[mcp_servers.fs]"))
        assertTrue(toml.contains("command = \"npx\""))
        assertTrue(toml.contains("args = [\"-y\", \"@modelcontextprotocol/server-filesystem\", \"/data\"]"))
        assertTrue(toml.contains("env = { \"API_KEY\" = \"secret\" }"))
        assertTrue(toml.contains("enabled = true"))
    }

    @Test
    fun `remote server renders url and http headers`() {
        val toml = codexMcpConfigToml(
            listOf(
                CodexMcpServer(
                    name = "remote",
                    command = "",
                    remoteUrl = "https://mcp.example.com/mcp",
                    headers = mapOf("Authorization" to "Bearer abc"),
                ),
            ),
        )
        assertTrue(toml.contains("[mcp_servers.remote]"))
        assertTrue(toml.contains("url = \"https://mcp.example.com/mcp\""))
        assertTrue(toml.contains("http_headers = { \"Authorization\" = \"Bearer abc\" }"))
    }

    @Test
    fun `toml escaping quotes backslashes and control chars`() {
        val toml = codexMcpConfigToml(
            listOf(
                CodexMcpServer(name = "weird", command = "x", env = mapOf("K" to "a\"b\\c\nd")),
            ),
        )
        assertTrue(toml.contains("env = { \"K\" = \"a\\\"b\\\\c\\nd\" }"))
    }

    @Test
    fun `sanitize keeps only cli safe name characters`() {
        assertEquals("my-server-1", sanitizeCodexServerName("my server@1!"))
        assertEquals("server", sanitizeCodexServerName("!!!"))
    }

    @Test
    fun `duplicate sanitized names get a numeric suffix`() {
        val toml = codexMcpConfigToml(
            listOf(
                CodexMcpServer(name = "a b", command = "x"),
                CodexMcpServer(name = "a-b", command = "y"),
            ),
        )
        assertTrue(toml.contains("[mcp_servers.a-b]"))
        assertTrue(toml.contains("[mcp_servers.a-b-2]"))
    }

    @Test
    fun `merge keeps user tables and replaces managed ones`() {
        val existing = "[model]\nname = \"gpt-5\"\n\n# conzyx-managed old\n[mcp_servers.old]\ncommand = \"old\"\n\n[mcp_servers.keep]\ncommand = \"keep\"\n"
        val merged = mergeCodexConfig(
            existing,
            listOf(CodexMcpServer(name = "new", command = "npx")),
        )
        assertTrue(merged.contains("name = \"gpt-5\""))
        assertTrue(merged.contains("[mcp_servers.keep]"))
        assertTrue(!merged.contains("[mcp_servers.old]"))
        assertTrue(merged.contains(CODEX_MANAGED_MARKER + " new"))
        assertTrue(merged.contains("[mcp_servers.new]"))
    }

    @Test
    fun `merge replaces a table we are about to rewrite`() {
        val existing = "[mcp_servers.fs]\ncommand = \"stale\"\n"
        val merged = mergeCodexConfig(
            existing,
            listOf(CodexMcpServer(name = "fs", command = "npx")),
        )
        assertTrue(!merged.contains("stale"))
        assertTrue(merged.contains("command = \"npx\""))
        assertEquals(1, merged.split("[mcp_servers.fs]").size - 1)
    }

    @Test
    fun `merge with no servers drops managed tables and keeps the rest`() {
        val existing = "# conzyx-managed gone\n[mcp_servers.gone]\ncommand = \"x\"\n\n[other]\nkeep = true\n"
        val merged = mergeCodexConfig(existing, emptyList())
        assertTrue(!merged.contains("gone"))
        assertTrue(merged.contains("[other]"))
    }

    @Test
    fun `guest home is under opt pocket`() {
        assertEquals("/opt/pocket/codex-my-project", codexHomeGuestPath("my-project"))
    }
}
