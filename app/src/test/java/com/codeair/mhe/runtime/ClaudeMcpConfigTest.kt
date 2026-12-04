package com.codeair.mhe.runtime

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 18 (per-bridge): Claude's MCP config renderer, proven on its own.
 * Nothing here touches Codex or any other bridge.
 */
class ClaudeMcpConfigTest {

    @Test
    fun `stdio server renders command args and env`() {
        val json = claudeMcpConfigJson(
            listOf(
                ClaudeMcpServer(
                    name = "fs",
                    command = "npx",
                    args = listOf("-y", "@modelcontextprotocol/server-filesystem", "/data"),
                    env = mapOf("API_KEY" to "secret"),
                ),
            ),
        )
        val parsed = JSONObject(json).getJSONObject("mcpServers").getJSONObject("fs")
        assertEquals("npx", parsed.getString("command"))
        assertEquals("/data", parsed.getJSONArray("args").getString(2))
        assertEquals("secret", parsed.getJSONObject("env").getString("API_KEY"))
    }

    @Test
    fun `remote server renders type http with url and headers`() {
        val json = claudeMcpConfigJson(
            listOf(
                ClaudeMcpServer(
                    name = "remote",
                    command = "",
                    remoteUrl = "https://mcp.example.com/sse",
                    headers = mapOf("Authorization" to "Bearer abc"),
                ),
            ),
        )
        val parsed = JSONObject(json).getJSONObject("mcpServers").getJSONObject("remote")
        assertEquals("http", parsed.getString("type"))
        assertEquals("https://mcp.example.com/sse", parsed.getString("url"))
        assertEquals("Bearer abc", parsed.getJSONObject("headers").getString("Authorization"))
    }

    @Test
    fun `empty env and headers are omitted`() {
        val json = claudeMcpConfigJson(listOf(ClaudeMcpServer(name = "plain", command = "x")))
        val parsed = JSONObject(json).getJSONObject("mcpServers").getJSONObject("plain")
        assertTrue(!parsed.has("env"))
        assertTrue(!parsed.has("headers"))
    }

    @Test
    fun `sanitize keeps only cli safe name characters`() {
        assertEquals("my-server-1", sanitizeClaudeServerName("my server@1!"))
        assertEquals("server", sanitizeClaudeServerName("!!!"))
    }

    @Test
    fun `duplicate sanitized names get a numeric suffix`() {
        val json = claudeMcpConfigJson(
            listOf(
                ClaudeMcpServer(name = "a b", command = "x"),
                ClaudeMcpServer(name = "a-b", command = "y"),
            ),
        )
        val servers = JSONObject(json).getJSONObject("mcpServers")
        assertTrue(servers.has("a-b"))
        assertTrue(servers.has("a-b-2"))
    }

    @Test
    fun `guest path is under opt pocket`() {
        assertEquals("/opt/pocket/mcp-my-project.json", claudeMcpConfigGuestPath("my-project"))
    }
}
