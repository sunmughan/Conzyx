package com.codeair.mhe.mcp

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * First-run seeding (MC-1): GitHub, Filesystem and Terminal exist on a
 * fresh install instead of an empty list. Seeded once — a deliberate
 * removal never comes back.
 */
class McpRegistrySeedTest {

    private lateinit var dir: File

    @Before
    fun setUp() {
        dir = File(System.getProperty("java.io.tmpdir"), "mcp_seed_test_" + System.nanoTime())
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun freshRegistrySeedsThreeBuiltInServers() {
        val registry = McpRegistry(File(dir, "registry"))
        assertEquals(
            listOf("filesystem", "github", "terminal"),
            registry.listServers().map { it.id }.sorted()
        )
        val github = registry.getServer("github")!!
        assertEquals("GitHub MCP", github.name)
        assertEquals(listOf("GITHUB_PERSONAL_ACCESS_TOKEN"), github.secretEnvNames)
        assertTrue(github.env.isEmpty())
        assertTrue(github.enabled)
        assertTrue(github.isBuiltIn)
        assertNull(github.projectId)
        assertEquals("Filesystem MCP", registry.getServer("filesystem")!!.name)
        assertEquals("Terminal MCP", registry.getServer("terminal")!!.name)
    }

    @Test
    fun secondRegistryOnSameDirDoesNotDuplicateSeeds() {
        McpRegistry(File(dir, "registry"))
        val again = McpRegistry(File(dir, "registry"))
        assertEquals(3, again.listServers().size)
    }

    @Test
    fun removedSeedStaysRemoved() {
        val registry = McpRegistry(File(dir, "registry"))
        assertTrue(registry.removeServer("terminal"))
        val again = McpRegistry(File(dir, "registry"))
        assertEquals(listOf("filesystem", "github"), again.listServers().map { it.id }.sorted())
        assertNull(again.getServer("terminal"))
    }

    @Test
    fun installFromTemplateAfterSeedDoesNotDuplicate() {
        val registry = McpRegistry(File(dir, "registry"))
        registry.installFromTemplate("github")
        assertEquals(1, registry.listServers().count { it.id == "github" })
        assertEquals(3, registry.listServers().size)
    }
}
