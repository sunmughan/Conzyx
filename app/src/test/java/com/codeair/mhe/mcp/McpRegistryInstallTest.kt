package com.codeair.mhe.mcp

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * installFromTemplate envOverrides and remote-server persistence.
 * Secrets must never land in the registry JSON: a secret override is
 * refused, and requiredEnv names are recorded only as secretEnvNames.
 */
class McpRegistryInstallTest {

    private lateinit var dir: File
    private lateinit var registry: McpRegistry

    @Before
    fun setUp() {
        dir = File(System.getProperty("java.io.tmpdir"), "mcp_install_test_" + System.nanoTime())
        registry = McpRegistry(File(dir, "registry"))
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun installFromTemplatePersistsNonSecretEnvOverrides() {
        val server = registry.installFromTemplate("fetch", mapOf("CUSTOM_FLAG" to "1"))
        assertEquals(mapOf("CUSTOM_FLAG" to "1"), server.env)
        assertTrue(server.secretEnvNames.isEmpty())
        assertEquals("1", registry.getServer(server.id)?.env?.get("CUSTOM_FLAG"))
    }

    @Test
    fun installFromTemplateRecordsRequiredEnvAsSecretNamesOnly() {
        val server = registry.installFromTemplate("github")
        assertTrue(server.env.isEmpty())
        assertEquals(listOf("GITHUB_PERSONAL_ACCESS_TOKEN"), server.secretEnvNames)
    }

    @Test
    fun installFromTemplateRefusesSecretEnvOverrideInPlaintext() {
        // brave-search carries a required secret but is not seeded, so
        // absence after the refusal still proves nothing was installed.
        try {
            registry.installFromTemplate(
                "brave-search",
                mapOf("BRAVE_API_KEY" to "secret-value")
            )
            fail("Expected refusal to persist a secret env override")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message.orEmpty().contains("BRAVE_API_KEY"))
        }
        assertNull(registry.getServer("brave-search"))
    }

    @Test
    fun remoteServerFieldsSurvivePersistAndReload() {
        registry.installServer(
            McpServerInfo(
                id = "remote-1",
                name = "Remote",
                command = "",
                transport = McpTransportType.SSE,
                remoteUrl = "https://mcp.example.com/sse",
                authType = McpAuthType.BEARER,
                credentialName = "bearer_token",
            )
        )
        val reloaded = McpRegistry(File(dir, "registry"))
        val server = reloaded.getServer("remote-1")
        assertEquals(McpTransportType.SSE, server?.transport)
        assertEquals("https://mcp.example.com/sse", server?.remoteUrl)
        assertEquals(McpAuthType.BEARER, server?.authType)
        assertEquals("bearer_token", server?.credentialName)
        assertTrue(server?.isRemote == true)
    }
}
