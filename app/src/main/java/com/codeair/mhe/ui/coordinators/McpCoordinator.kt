package com.codeair.mhe.ui.coordinators

import com.codeair.mhe.mcp.McpAuditLogger
import com.codeair.mhe.mcp.McpAuthType
import com.codeair.mhe.mcp.McpCredentialStore
import com.codeair.mhe.mcp.McpDeniedException
import com.codeair.mhe.mcp.McpPermissionManager
import com.codeair.mhe.mcp.McpPromptRequiredException
import com.codeair.mhe.mcp.McpRegistry
import com.codeair.mhe.mcp.McpServerInfo
import com.codeair.mhe.mcp.McpServerStartResult
import com.codeair.mhe.mcp.McpSessionState
import com.codeair.mhe.mcp.McpToolRegistry
import com.codeair.mhe.mcp.defaultRemoteCredentialName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** How the user approved a single MCP tool run from the UI. */
enum class McpToolApproval {
    ONE_TIME,
    ALWAYS_ALLOW
}

/**
 * MCP (Model Context Protocol) domain coordinator (Milestone 1).
 *
 * Explicit owner of the MCP server state machine: install/toggle/remove,
 * tool discovery, tool execution and the audit log. Discovery and calls go
 * through [McpToolRegistry] (correct NDJSON wire protocol, permission
 * gating, audit logging, caching, remote support, credential resolution);
 * the registry owns permission evaluation and audit entries, so this
 * coordinator only maps outcomes into UI state and the
 * [com.codeair.mhe.runtime.McpToolCallResult] shape the callers use.
 *
 * Extracted from `MainViewModel`; the ViewModel delegates to this coordinator
 * so its public API is unchanged.
 */
class McpCoordinator(
    private val host: CoordinatorHost,
    private val mcpRegistry: McpRegistry,
    private val mcpAuditLogger: McpAuditLogger,
    private val mcpPermissionManager: McpPermissionManager,
    private val toolRegistry: McpToolRegistry,
    private val credentialStore: McpCredentialStore,
    private val workspaceRootFor: (com.codeair.mhe.model.Project) -> java.io.File = { project ->
        java.io.File(project.rootPath)
    },
    // Guest root home (runtime rootfs/root): what the guest spawner binds
    // to /workspace for servers with no project. Only used to place the
    // Terminal MCP script when no project is open.
    private val guestRootHomeFor: () -> java.io.File? = { null },
) {
    fun refreshMcpServers(projectId: String? = host.state().activeProject?.id) {
        val servers = mcpRegistry.listServers(projectId)
        val catalog = mcpRegistry.catalogTemplates
        host.updateState { it.copy(mcpServers = servers, mcpCatalog = catalog) }
    }

    /**
     * Installs a custom MCP server. [secrets] are stored in the credential
     * store (encrypted), never in the server config: [McpServerInfo] only
     * carries their names in `secretEnvNames`. The server is registered
     * first so a failure there never leaves orphaned secrets behind.
     * Remote servers persist remoteUrl, transport and authType through the
     * registry like any other field; a remote server needs a URL and a
     * stdio server needs a command, enforced here, not just in the dialog.
     */
    fun installMcpServer(server: McpServerInfo, secrets: Map<String, String> = emptyMap()) {
        requireValidMcpServer(server, secrets)
        mcpRegistry.installServer(server)
        secrets.forEach { (name, value) ->
            if (name.isNotBlank() && value.isNotBlank()) {
                credentialStore.setCredential(server.id, name, value)
            }
        }
        refreshMcpServers()
    }

    private fun requireValidMcpServer(server: McpServerInfo, secrets: Map<String, String>) {
        if (server.isRemote) {
            require(!server.remoteUrl.isNullOrBlank()) { "A remote MCP server needs a URL." }
            if (server.authType != McpAuthType.NONE) {
                val credentialName = server.credentialName
                    ?: defaultRemoteCredentialName(server.authType)
                require(!secrets[credentialName].isNullOrBlank()) {
                    "A ${server.authType} remote MCP server needs its credential value."
                }
            }
        } else {
            require(server.command.isNotBlank()) { "A stdio MCP server needs a command." }
        }
    }

    fun installMcpTemplate(templateId: String, envOverrides: Map<String, String> = emptyMap(), projectId: String? = host.state().activeProject?.id) {
        runCatching {
            val template = mcpRegistry.catalogTemplates.find { it.id == templateId }
                ?: throw IllegalArgumentException("Template with ID '$templateId' not found.")
            // A template with required secrets must go through
            // installMcpTemplateWithSecrets; installing it bare would only
            // fail later at Discover with missing credentials.
            require(template.requiredEnv.isEmpty()) {
                "MCP template '$templateId' needs its secrets first: ${template.requiredEnv.joinToString(", ")}"
            }
            val server = mcpRegistry.installFromTemplate(templateId, envOverrides, projectId)
            afterTemplateInstall(server)
            refreshMcpServers(projectId)
        }.onFailure { err ->
            host.updateState { it.copy(toastMessage = "Failed to install MCP template: ${err.message}") }
        }
    }

    /**
     * §8.4: the Terminal MCP script lives in the app assets; it is copied
     * into the active project's `.agents/mcp/` at install time (and again
     * at start time, in case the workspace was wiped) and the installed
     * server's working directory is set to the project workspace, so its
     * shell commands run in the project.
     */
    private fun afterTemplateInstall(server: McpServerInfo) {
        if (server.command != "node" || server.args.none { it.endsWith("terminal-mcp.mjs") }) return
        val project = host.state().activeProject ?: return
        val root = workspaceRootFor(project)
        runCatching {
            val dest = java.io.File(root, ".agents/mcp/terminal-mcp.mjs")
            dest.parentFile?.mkdirs()
            if (!dest.isFile) {
                host.appContext.assets.open("mcp/terminal-mcp.mjs").use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
            }
            mcpRegistry.updateServer(server.copy(workingDir = root.absolutePath))
        }.onFailure { err ->
            host.updateState { it.copy(toastMessage = "Terminal MCP installed, but its script could not be written: ${err.message}") }
        }
    }

    /** Re-copies the Terminal MCP script before a start, in case the workspace was wiped. */
    private fun ensureTerminalScript(server: McpServerInfo) {
        if (server.command == "node" && server.args.any { it.endsWith("terminal-mcp.mjs") }) {
            val project = host.state().activeProject
            if (project != null) {
                afterTemplateInstall(server)
                return
            }
            // No project open: the guest spawner binds the guest root home
            // to /workspace, so the script goes there instead — otherwise
            // a seeded Terminal server could never start.
            val rootHome = guestRootHomeFor() ?: return
            runCatching {
                val dest = java.io.File(rootHome, ".agents/mcp/terminal-mcp.mjs")
                dest.parentFile?.mkdirs()
                if (!dest.isFile) {
                    host.appContext.assets.open("mcp/terminal-mcp.mjs").use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    }
                }
            }
        }
    }

    /** Real Stop: stops the session without disabling the server, so Start stays available. */
    fun stopMcpServer(serverId: String) {
        toolRegistry.stopServer(serverId)
        refreshMcpServers()
    }

    /** Stores secrets for an already-installed server (e.g. the seeded GitHub token). */
    fun saveMcpServerSecrets(serverId: String, secrets: Map<String, String>) {
        secrets.forEach { (name, value) ->
            if (name.isNotBlank() && value.isNotBlank()) {
                credentialStore.setCredential(serverId, name, value)
            }
        }
    }

    /** Tools-screen toggle state, from the persisted policy (MC-18). */
    fun isMcpToolEnabled(serverId: String, toolName: String): Boolean =
        mcpPermissionManager.getGlobalToolPolicy(serverId, toolName) != com.codeair.mhe.mcp.McpPermissionPolicy.DENY

    /** Tools-screen toggle write: OFF persists as DENY, ON as require-prompt (the default). */
    fun setMcpToolEnabled(serverId: String, toolName: String, enabled: Boolean) {
        mcpPermissionManager.setGlobalToolPolicy(
            serverId, toolName,
            if (enabled) com.codeair.mhe.mcp.McpPermissionPolicy.REQUIRE_PROMPT else com.codeair.mhe.mcp.McpPermissionPolicy.DENY
        )
    }

    /**
     * Installs a catalog template whose requiredEnv secrets the user just
     * entered. Secrets go to the credential store only, never to the
     * registry JSON (installFromTemplate still refuses secret env
     * overrides in plaintext). The server is registered first so a failure
     * there never leaves orphaned secrets behind.
     */
    fun installMcpTemplateWithSecrets(
        templateId: String,
        secrets: Map<String, String>,
        startAfterInstall: Boolean = true,
        projectId: String? = host.state().activeProject?.id,
    ) {
        runCatching {
            val template = mcpRegistry.catalogTemplates.find { it.id == templateId }
                ?: throw IllegalArgumentException("Template with ID '$templateId' not found.")
            val missing = template.requiredEnv.filter { secrets[it].isNullOrBlank() }
            require(missing.isEmpty()) { "Missing required MCP secrets: ${missing.joinToString(", ")}" }
            val server = mcpRegistry.installFromTemplate(templateId, emptyMap(), projectId)
            secrets.forEach { (name, value) ->
                if (name.isNotBlank() && value.isNotBlank()) {
                    credentialStore.setCredential(server.id, name, value)
                }
            }
            afterTemplateInstall(server)
            refreshMcpServers(projectId)
            // §8.9: "Start after install" really starts the server when on.
            if (startAfterInstall) {
                host.scope.launch {
                    val started = startMcpServer(server.id, projectId)
                    host.updateState {
                        it.copy(
                            mcpMessage = if (started.state == McpSessionState.RUNNING) "${server.name} installed and running."
                            else "${server.name} installed, but start failed: ${started.error ?: "unknown error"}",
                        )
                    }
                }
            }
        }.onFailure { err ->
            host.updateState { it.copy(toastMessage = "Failed to install MCP template: ${err.message}") }
        }
    }

    /**
     * §8.10: Restart really restarts — stop the session (which drops the
     * discovery cache and the uptime clock) and start it again.
     */
    fun restartMcpServer(server: McpServerInfo) {
        host.scope.launch {
            host.updateState { it.copy(mcpBusy = true, mcpMessage = "Restarting ${server.name}...") }
            val result = withContext(Dispatchers.IO) {
                toolRegistry.stopServer(server.id)
                startMcpServer(server.id, host.state().activeProject?.id)
            }
            host.updateState {
                it.copy(
                    mcpBusy = false,
                    mcpMessage = if (result.state == McpSessionState.RUNNING) "${server.name} restarted and running."
                    else "${server.name} restart failed: ${result.error ?: "unknown error"}",
                )
            }
        }
    }

    /**
     * §8.11: really tests a remote server — a live `tools/list` round-trip
     * against the configured URL with the credential. The credential is
     * stored first (that is how McpRemoteClient resolves it); installing
     * the server afterwards stores the same value again, and cancelling
     * after a test only leaves an unused credential keyed by the server
     * id, never a server.
     */
    suspend fun testRemoteMcp(server: McpServerInfo, secrets: Map<String, String> = emptyMap()): String {
        val config = server.remoteConfig()
            ?: return "No server URL configured."
        return withContext(Dispatchers.IO) {
            runCatching {
                secrets.forEach { (name, value) ->
                    if (name.isNotBlank() && value.isNotBlank()) {
                        credentialStore.setCredential(server.id, name, value)
                    }
                }
                val tools = com.codeair.mhe.mcp.McpRemoteClient(server, config, credentialStore).listTools()
                "Connected — ${tools.size} tool(s) found."
            }.getOrElse { err -> "Connection failed: ${err.message ?: "unknown error"}" }
        }
    }

    /** §8.12: read-only confirm check for the tools list (never spends a grant). */
    fun mcpToolRequiresConfirm(
        serverId: String,
        toolName: String,
        projectId: String? = host.state().activeProject?.id,
    ): Boolean {
        val server = mcpRegistry.getServer(serverId) ?: return true
        return mcpPermissionManager.toolRequiresConfirm(server, toolName, projectId)
    }

    /**
     * Explicitly starts a server and returns the honest session outcome:
     * RUNNING only when the session really is, FAILED with the real error
     * otherwise. Runs off Main: stdio start does blocking process I/O.
     */
    suspend fun startMcpServer(serverId: String, projectId: String? = host.state().activeProject?.id): McpServerStartResult {
        return withContext(Dispatchers.IO) {
            val server = mcpRegistry.getServer(serverId)
            if (server != null) ensureTerminalScript(server)
            runCatching { toolRegistry.startServer(serverId, projectId) }
                .getOrElse { McpServerStartResult(McpSessionState.FAILED, it.message ?: "MCP server '$serverId' could not be started") }
        }
    }

    fun toggleMcpServer(serverId: String, enabled: Boolean) {
        mcpRegistry.toggleServer(serverId, enabled)
        // Disabling must stop a running session, not just block new calls:
        // otherwise the old process keeps running with its old config.
        if (!enabled) toolRegistry.stopServer(serverId)
        refreshMcpServers()
    }

    fun removeMcpServer(serverId: String) {
        toolRegistry.stopServer(serverId)
        mcpRegistry.removeServerAndCredentials(serverId, credentialStore)
        refreshMcpServers()
    }

    fun updateMcpConfig(server: McpServerInfo) {
        mcpRegistry.updateServer(server)
        // The old session was built from the pre-update configuration and
        // would otherwise keep running (and re-spawn) the old command.
        toolRegistry.stopServer(server.id)
        refreshMcpServers()
    }

    fun discoverMcpTools(server: McpServerInfo) {
        host.scope.launch {
            host.updateState { it.copy(mcpBusy = true, mcpSelectedServerId = server.id, mcpMessage = "Discovering tools for ${server.name}...") }
            // Registry discovery does blocking process I/O: keep it off Main.
            val res = withContext(Dispatchers.IO) {
                runCatching { toolRegistry.discover(server.id, host.state().activeProject?.id) }
            }
            res.onSuccess { discovered ->
                val tools = discovered.map { tool ->
                    com.codeair.mhe.runtime.McpToolDefinition(
                        name = tool.name,
                        description = tool.description,
                        inputSchemaJson = tool.inputSchema.toString(),
                        serverId = server.id,
                    )
                }
                host.updateState { it.copy(mcpBusy = false, mcpTools = tools, mcpMessage = "Found ${tools.size} tools") }
            }.onFailure { err ->
                val message = if (err is McpPromptRequiredException) {
                    "Tool discovery needs your first-use confirmation for ${server.name}: allow it in MCP settings, then discover again."
                } else {
                    "Tool discovery failed: ${err.message}"
                }
                host.updateState { it.copy(mcpBusy = false, mcpMessage = message) }
            }
        }
    }

    suspend fun executeMcpTool(
        server: McpServerInfo,
        toolName: String,
        arguments: JSONObject,
        projectId: String? = host.state().activeProject?.id
    ): com.codeair.mhe.runtime.McpToolCallResult {
        // Permission evaluation + audit logging are owned by the registry;
        // this coordinator only maps the outcome into the UI-facing shape.
        val startedAt = System.currentTimeMillis()
        val duration = { System.currentTimeMillis() - startedAt }
        return try {
            val outcome = withContext(Dispatchers.IO) {
                toolRegistry.callTool(server.id, toolName, arguments, projectId)
            }
            loadMcpAuditLogs()
            com.codeair.mhe.runtime.McpToolCallResult(
                success = !outcome.isError,
                content = outcome.text,
                error = if (outcome.isError) outcome.text else null,
                durationMs = duration(),
            )
        } catch (e: McpDeniedException) {
            loadMcpAuditLogs()
            com.codeair.mhe.runtime.McpToolCallResult(
                success = false,
                content = "",
                error = "Permission check failed: ${e.decision.reason}",
                durationMs = duration(),
            )
        } catch (e: McpPromptRequiredException) {
            loadMcpAuditLogs()
            com.codeair.mhe.runtime.McpToolCallResult(
                success = false,
                content = "",
                error = "MCP tool requires confirmation: ${e.decision.reason}",
                durationMs = duration(),
            )
        } catch (e: Exception) {
            loadMcpAuditLogs()
            com.codeair.mhe.runtime.McpToolCallResult(
                success = false,
                content = "",
                error = e.message ?: "MCP tool call failed",
                durationMs = duration(),
            )
        }
    }

    fun setMcpProjectPermission(projectId: String, serverId: String, policy: com.codeair.mhe.mcp.McpPermissionPolicy) {
        mcpPermissionManager.setProjectServerPolicy(projectId, serverId, policy)
    }

    fun setMcpGlobalPermission(serverId: String, policy: com.codeair.mhe.mcp.McpPermissionPolicy) {
        mcpPermissionManager.setGlobalServerPolicy(serverId, policy)
    }

    fun mcpToolDecision(
        serverId: String,
        toolName: String,
        projectId: String? = host.state().activeProject?.id
    ): com.codeair.mhe.mcp.McpPermissionDecision {
        val server = mcpRegistry.getServer(serverId)
            ?: return com.codeair.mhe.mcp.McpPermissionDecision(
                allowed = false,
                requiresPrompt = false,
                reason = "MCP server '$serverId' is not installed"
            )
        return mcpPermissionManager.evaluate(server, toolName, projectId)
    }

    fun grantOneTimeMcpToolApproval(
        serverId: String,
        toolName: String,
        projectId: String? = host.state().activeProject?.id
    ) {
        mcpPermissionManager.grantOneTimeApproval(serverId, toolName, projectId)
    }

    fun allowMcpToolAlways(
        serverId: String,
        toolName: String,
        projectId: String? = host.state().activeProject?.id
    ) {
        if (projectId != null) {
            mcpPermissionManager.setProjectToolPolicy(
                projectId, serverId, toolName,
                com.codeair.mhe.mcp.McpPermissionPolicy.ALLOW_ALWAYS
            )
        } else {
            mcpPermissionManager.setGlobalToolPolicy(
                serverId, toolName,
                com.codeair.mhe.mcp.McpPermissionPolicy.ALLOW_ALWAYS
            )
        }
    }

    fun loadMcpAuditLogs(limit: Int = 100) {
        val logs = mcpAuditLogger.getEntries(limit)
        host.updateState { it.copy(mcpAuditLogs = logs) }
    }

    fun clearMcpAuditLogs() {
        mcpAuditLogger.clear()
        host.updateState { it.copy(mcpAuditLogs = emptyList()) }
    }
}
