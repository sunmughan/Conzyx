package com.codeair.mhe.mcp

import com.codeair.mhe.security.PermissionPolicyEngine
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Discovery vs the agent path (MC-18): the tools screen lists every
 * discovered tool with its toggle, while agents only ever see tools that
 * are not DENY. merge_pull_request is off by default. Built-in servers
 * discover without a first-use prompt (listing executes nothing); custom
 * servers still need their one-time approval before discovery.
 */
class McpToolRegistryDiscoverTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var baseDir: File
    private lateinit var registry: McpRegistry
    private lateinit var permissionManager: McpPermissionManager
    private lateinit var auditLogger: McpAuditLogger
    private lateinit var credentialStore: McpCredentialStore

    private fun responders(): Map<String, (JSONObject) -> String> {
        val base = mcpHandshakeResponders().toMutableMap()
        base["tools/list"] = { req ->
            testRpcOk(
                req,
                JSONObject().put(
                    "tools",
                    JSONArray()
                        .put(JSONObject().put("name", "echo").put("description", "Echoes input"))
                        .put(JSONObject().put("name", "list_repos").put("description", "List repos"))
                        .put(JSONObject().put("name", "merge_pull_request").put("description", "Merge a PR"))
                )
            )
        }
        return base
    }

    private fun sessionFactory(server: McpServerInfo): McpServerSession {
        val fake = FakeMcpProcess(responders())
        return McpServerSession(
            server,
            ScriptedMcpProcessFactory(mutableListOf(fake)),
            ioTimeoutMs = 2_000,
            restartBackoffMs = 0
        )
    }

    private fun toolRegistry(): McpToolRegistry =
        McpToolRegistry(
            registry = registry,
            permissionManager = permissionManager,
            auditLogger = auditLogger,
            credentialStore = credentialStore,
            sessionFactory = ::sessionFactory,
            clock = { 1_000_000L }
        )

    @Before
    fun setUp() {
        baseDir = tempFolder.newFolder("discover_test")
        val securityDir = tempFolder.newFolder("discover_security")
        registry = McpRegistry(baseDir)
        permissionManager = McpPermissionManager(baseDir, PermissionPolicyEngine(securityDir))
        auditLogger = McpAuditLogger(baseDir)
        credentialStore = McpCredentialStore(baseDir, InMemoryCredentialBackend())

        registry.installServer(testStdioServer("srv").copy(isBuiltIn = true))
        registry.installServer(testStdioServer("custom").copy(isBuiltIn = false))
    }

    @Test
    fun discoverBuiltInReturnsAllToolsIncludingMerge() {
        val tools = toolRegistry().discover("srv")
        assertEquals(listOf("echo", "list_repos", "merge_pull_request"), tools.map { it.name })
    }

    @Test
    fun discoverEnabledExcludesMergeByDefault() {
        val tools = toolRegistry().discoverEnabled("srv")
        assertEquals(listOf("echo", "list_repos"), tools.map { it.name })
        assertEquals(
            McpPermissionPolicy.DENY,
            permissionManager.getGlobalToolPolicy("srv", "merge_pull_request")
        )
    }

    @Test
    fun discoverEnabledRespectsExplicitDenyButDiscoverStillLists() {
        val tr = toolRegistry()
        permissionManager.setGlobalToolPolicy("srv", "echo", McpPermissionPolicy.DENY)
        assertEquals(listOf("list_repos"), tr.discoverEnabled("srv").map { it.name })
        assertEquals(
            listOf("echo", "list_repos", "merge_pull_request"),
            tr.discover("srv").map { it.name }
        )
    }

    @Test
    fun callToolOnDisabledToolIsDenied() {
        val tr = toolRegistry()
        tr.discover("srv") // establishes the merge default-DENY
        try {
            tr.callTool("srv", "merge_pull_request")
            fail("Expected McpDeniedException for a DENY tool")
        } catch (e: McpDeniedException) {
            assertTrue(e.decision.reason.isNotBlank())
        }
    }

    @Test
    fun callToolOnBuiltInRequiresPromptUntilApproved() {
        val tr = toolRegistry()
        try {
            tr.callTool("srv", "echo")
            fail("Expected McpPromptRequiredException before approval")
        } catch (e: McpPromptRequiredException) {
            assertTrue(e.decision.reason.isNotBlank())
        }
        permissionManager.setGlobalToolPolicy("srv", "echo", McpPermissionPolicy.ALLOW_ALWAYS)
        val outcome = tr.callTool("srv", "echo")
        assertEquals("echo-ok", outcome.text)
    }

    @Test
    fun discoverCustomServerNeedsFirstUseApproval() {
        val tr = toolRegistry()
        try {
            tr.discover("custom")
            fail("Expected McpPromptRequiredException for an unapproved custom server")
        } catch (e: McpPromptRequiredException) {
            assertTrue(e.decision.reason.isNotBlank())
        }
        permissionManager.setGlobalServerPolicy("custom", McpPermissionPolicy.ALLOW_ALWAYS)
        assertEquals(
            listOf("echo", "list_repos", "merge_pull_request"),
            tr.discover("custom").map { it.name }
        )
    }

    @Test
    fun stopServerDropsSessionAndStartWorksAgain() {
        val tr = toolRegistry()
        val started = tr.startServer("srv")
        assertEquals(McpSessionState.RUNNING, started.state)
        assertEquals(McpSessionState.RUNNING, tr.serverState("srv"))
        tr.stopServer("srv")
        assertNull(tr.serverState("srv"))
        val restarted = tr.startServer("srv")
        assertEquals(McpSessionState.RUNNING, restarted.state)
    }
}
