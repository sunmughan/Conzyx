package com.codeair.mhe.mcp

import com.codeair.mhe.security.PermissionPolicyEngine
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

private class PingableRemoteOps(var pingResult: Boolean) : McpRemoteOperations {
    override fun listTools(): List<McpToolDefinition> = emptyList()
    override fun callTool(toolName: String, arguments: JSONObject): McpToolCallOutcome =
        McpToolCallOutcome(false, "remote-ok")
    override fun ping(): Boolean = pingResult
}

/**
 * Explicit Start must report the honest session state: RUNNING only when
 * the session really is, FAILED with the real error otherwise.
 */
class McpServerStartTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var baseDir: File
    private lateinit var registry: McpRegistry
    private lateinit var permissionManager: McpPermissionManager
    private lateinit var auditLogger: McpAuditLogger
    private lateinit var credentialStore: McpCredentialStore
    private var remoteOps = PingableRemoteOps(true)

    private fun stdioSessionFactory(server: McpServerInfo): McpServerSession {
        val fake = FakeMcpProcess(mcpHandshakeResponders())
        return McpServerSession(
            server,
            ScriptedMcpProcessFactory(mutableListOf(fake)),
            ioTimeoutMs = 2_000,
            restartBackoffMs = 0
        )
    }

    private fun deadSessionFactory(server: McpServerInfo): McpServerSession {
        val fake = FakeMcpProcess(mcpHandshakeResponders(), alive = false)
        return McpServerSession(
            server,
            ScriptedMcpProcessFactory(mutableListOf(fake)),
            ioTimeoutMs = 2_000,
            restartBackoffMs = 0
        )
    }

    private fun toolRegistry(sessionFactory: (McpServerInfo) -> McpServerSession = ::stdioSessionFactory): McpToolRegistry =
        McpToolRegistry(
            registry = registry,
            permissionManager = permissionManager,
            auditLogger = auditLogger,
            credentialStore = credentialStore,
            sessionFactory = sessionFactory,
            remoteClientFactory = { _, _ -> remoteOps },
            clock = { 1_000_000L }
        )

    @Before
    fun setUp() {
        baseDir = tempFolder.newFolder("start_test")
        val securityDir = tempFolder.newFolder("start_security")
        registry = McpRegistry(baseDir)
        permissionManager = McpPermissionManager(baseDir, PermissionPolicyEngine(securityDir))
        auditLogger = McpAuditLogger(baseDir)
        credentialStore = McpCredentialStore(baseDir, InMemoryCredentialBackend())
        remoteOps = PingableRemoteOps(true)

        registry.installServer(testStdioServer("s1").copy(isBuiltIn = true))
        registry.installServer(
            McpServerInfo(
                id = "r1",
                name = "Remote",
                command = "",
                transport = McpTransportType.STREAMABLE_HTTP,
                remoteUrl = "https://mcp.example.com/rpc",
                isBuiltIn = true
            )
        )
        registry.installServer(
            testStdioServer("s-secret").copy(
                isBuiltIn = true,
                secretEnvNames = listOf("API_TOKEN")
            )
        )
    }

    @Test
    fun startStdioReportsRunningAndSessionState() {
        val tr = toolRegistry()
        assertNull(tr.serverState("s1"))
        val result = tr.startServer("s1")
        assertEquals(McpSessionState.RUNNING, result.state)
        assertNull(result.error)
        assertEquals(McpSessionState.RUNNING, tr.serverState("s1"))
    }

    @Test
    fun startSucceedsWhenHandshakeIsSlowButWithinHandshakeTimeout() {
        // A cold `npx -y` first run downloads the server package before it
        // answers: the handshake takes seconds, far past the 1s RPC
        // timeout, but well within the 10s handshake timeout.
        val slowResponders = mapOf<String, (JSONObject) -> String>(
            "initialize" to { req ->
                Thread.sleep(3_000)
                testRpcOk(
                    req,
                    JSONObject()
                        .put("protocolVersion", McpProtocolVersion.PROTOCOL_VERSION)
                        .put("capabilities", JSONObject())
                        .put("serverInfo", JSONObject().put("name", "fake").put("version", "0.1"))
                )
            },
        )
        val fake = FakeMcpProcess(slowResponders)
        val session = McpServerSession(
            testStdioServer("s1"),
            ScriptedMcpProcessFactory(mutableListOf(fake)),
            ioTimeoutMs = 1_000,
            handshakeTimeoutMs = 10_000,
            restartBackoffMs = 0
        )
        assertTrue(session.start(emptyMap()))
        assertEquals(McpSessionState.RUNNING, session.state)
    }

    @Test
    fun startDeadStdioReportsFailedWithRealError() {
        val tr = toolRegistry(::deadSessionFactory)
        val result = tr.startServer("s1")
        assertEquals(McpSessionState.FAILED, result.state)
        assertTrue(result.error.orEmpty().isNotBlank())
        assertEquals(McpSessionState.FAILED, tr.serverState("s1"))
    }

    @Test
    fun startWithMissingCredentialsReportsFailedHonestly() {
        val tr = toolRegistry()
        val result = tr.startServer("s-secret")
        assertEquals(McpSessionState.FAILED, result.state)
        assertTrue(result.error.orEmpty().contains("API_TOKEN"))
    }

    @Test
    fun startRemoteReportsRunningWhenPingAnswers() {
        val tr = toolRegistry()
        val result = tr.startServer("r1")
        assertEquals(McpSessionState.RUNNING, result.state)
    }

    @Test
    fun startRemoteReportsFailedWhenPingDoesNotAnswer() {
        remoteOps = PingableRemoteOps(false)
        val tr = toolRegistry()
        val result = tr.startServer("r1")
        assertEquals(McpSessionState.FAILED, result.state)
        assertTrue(result.error.orEmpty().isNotBlank())
    }
}
