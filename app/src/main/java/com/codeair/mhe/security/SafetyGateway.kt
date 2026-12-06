package com.codeair.mhe.security

import com.codeair.mhe.mcp.McpPermissionDecision
import com.codeair.mhe.mcp.McpPermissionManager
import com.codeair.mhe.mcp.McpPermissionPolicy
import com.codeair.mhe.mcp.McpServerInfo
import java.io.File

/**
 * M5: the single safety gateway. Every side-effecting operation — file, shell,
 * Git, MCP, network, APK install, remote work — is authorized here before any
 * provider executes it.
 *
 * Decision order for every operation:
 * 1. Emergency kill switch (deny everything).
 * 2. Path audit for file-bearing operations (traversal / symlink / absolute
 *    escape is a hard deny — never promptable).
 * 3. MCP tool calls additionally consult [McpPermissionManager]; DENY wins.
 * 4. [PermissionPolicyEngine] evaluation (dangerous commands, sensitive
 *    files, explicit deny, grants, baselines).
 *
 * Providers integrate via [ProviderSafetyAdapter]: they call
 * [authorize] / [requireAllowed] and only run their effect lambda when the
 * verdict is [SafetyVerdict.ALLOW]. A [SafetyVerdict.DENY] always throws
 * [SafetyDeniedException] from [requireAllowed] — there is no bypass path.
 */
class SafetyGateway(
    private val policyEngine: PermissionPolicyEngine,
    private val pathAuditor: PathSecurityAuditor = PathSecurityAuditor(),
    private val workspaceRoot: File? = null,
    private val workspaceRootResolver: ((projectId: String?) -> File?)? = null,
    private val mcpPermissionManager: McpPermissionManager? = null,
    private val mcpServerResolver: ((serverId: String) -> McpServerInfo?)? = null,
    private val auditLogger: SecurityAuditLogger = policyEngine.auditLogger,
    // Allowed root for APK installs when no workspace root resolves.
    // Installs carry no project: the OTA updater downloads into the
    // app-private updates dir, so that dir is the install root.
    private val apkInstallRoot: File? = null
) {

    data class SafetyDecision(
        val verdict: SafetyVerdict,
        val reason: String,
        val prompt: AuthorizationPrompt? = null,
        val category: PermissionCategory,
        val level: PermissionLevel? = null
    )

    fun authorize(
        operation: SafetyOperation,
        sessionId: String? = null,
        projectId: String? = null,
        chatId: String? = null
    ): SafetyDecision {
        // 1. Kill switch denies everything, including prompts.
        if (policyEngine.isEmergencyKillSwitchEngaged()) {
            val reason = "Emergency kill switch is ACTIVE"
            audit(operation, categoryOf(operation), AuditDecision.DENIED, reason, sessionId, projectId)
            return SafetyDecision(SafetyVerdict.DENY, reason, null, categoryOf(operation))
        }

        // 2. Path audit for file-bearing operations: hard deny on escape.
        val effectiveRoot = workspaceRootResolver?.invoke(projectId) ?: workspaceRoot
        // An APK install has no project, so no workspace root ever resolves
        // for it: without the updates-dir fallback every absolute install
        // path failed closed here (OTA update 3.5.24). A missing updates
        // root still fails closed; traversal and symlink checks still apply.
        val auditRoot = if (operation is SafetyOperation.ApkInstall && effectiveRoot == null) {
            apkInstallRoot
        } else {
            effectiveRoot
        }
        val pathToAudit: String? = when (operation) {
            is SafetyOperation.FileOp -> operation.path
            is SafetyOperation.ApkInstall -> operation.apkPath
            is SafetyOperation.GitOp -> operation.repoPath
            is SafetyOperation.ShellExec -> operation.workingDir
            else -> null
        }
        if (pathToAudit != null) {
            when (val pathResult = pathAuditor.audit(pathToAudit, auditRoot)) {
                is PathSecurityAuditor.PathAuditResult.Rejected -> {
                    val reason = "Path rejected (${pathResult.kind}): ${pathResult.reason}"
                    audit(operation, categoryOf(operation), AuditDecision.BLOCKED_DANGEROUS, reason, sessionId, projectId)
                    return SafetyDecision(SafetyVerdict.DENY, reason, null, categoryOf(operation))
                }
                is PathSecurityAuditor.PathAuditResult.Safe -> Unit
            }
        }

        // 2b. Dangerous command audit for command-carrying operations that are
        // not SHELL_EXEC (the policy engine covers SHELL_EXEC itself). A
        // critical payload must not bypass detection by switching provider,
        // e.g. rm -rf / via remote execution.
        val commandToAudit: String? = when (operation) {
            is SafetyOperation.RemoteExec -> operation.command
            else -> null
        }
        if (commandToAudit != null) {
            val cmdEval = policyEngine.commandDetector.evaluate(commandToAudit)
            if (cmdEval.severity == DangerSeverity.CRITICAL) {
                val reason =
                    "Blocked critical dangerous command: ${cmdEval.reason} (${cmdEval.matchedPattern})"
                audit(
                    operation, categoryOf(operation), AuditDecision.BLOCKED_DANGEROUS,
                    reason, sessionId, projectId
                )
                return SafetyDecision(SafetyVerdict.DENY, reason, null, categoryOf(operation))
            }
        }

        // 3. MCP tool calls: MCP permission manager decides; DENY wins outright.
        if (operation is SafetyOperation.McpToolCall && mcpPermissionManager != null) {
            val server = mcpServerResolver?.invoke(operation.serverId)
            if (server != null) {
                val mcpDecision: McpPermissionDecision =
                    mcpPermissionManager.evaluate(server, operation.toolName, projectId)
                if (!mcpDecision.allowed && !mcpDecision.requiresPrompt) {
                    val reason = "MCP denied: ${mcpDecision.reason}"
                    audit(operation, PermissionCategory.EXTERNAL_SERVICES, AuditDecision.DENIED, reason, sessionId, projectId)
                    return SafetyDecision(SafetyVerdict.DENY, reason, null, PermissionCategory.EXTERNAL_SERVICES)
                }
                if (mcpDecision.requiresPrompt) {
                    val prompt = AuthorizationPrompt.forOperation(operation)
                    audit(operation, PermissionCategory.EXTERNAL_SERVICES, AuditDecision.REQUIRES_CONFIRMATION, mcpDecision.reason, sessionId, projectId)
                    return SafetyDecision(SafetyVerdict.PROMPT, mcpDecision.reason, prompt, PermissionCategory.EXTERNAL_SERVICES)
                }
            }
        }

        // 4. Policy engine evaluation.
        val category = categoryOf(operation)
        val request = toPermissionRequest(operation, sessionId, projectId, chatId)
        val policyDecision = policyEngine.evaluatePermission(request)
        val auditDecision = when {
            policyDecision.allowed -> AuditDecision.ALLOWED
            policyDecision.requiresPrompt -> AuditDecision.REQUIRES_CONFIRMATION
            else -> AuditDecision.DENIED
        }
        audit(operation, category, auditDecision, policyDecision.reason, sessionId, projectId, policyDecision.level)

        return when {
            policyDecision.allowed ->
                SafetyDecision(SafetyVerdict.ALLOW, policyDecision.reason, null, category, policyDecision.level)
            policyDecision.requiresPrompt -> {
                val prompt = AuthorizationPrompt.forOperation(operation, policyEngine.commandDetector)
                SafetyDecision(SafetyVerdict.PROMPT, policyDecision.reason, prompt, category, policyDecision.level)
            }
            else ->
                SafetyDecision(SafetyVerdict.DENY, policyDecision.reason, null, category, policyDecision.level)
        }
    }

    /**
     * Authorizes and returns the decision, throwing [SafetyDeniedException] on
     * DENY. Callers must treat PROMPT as "do not execute yet".
     */
    fun requireAllowed(
        operation: SafetyOperation,
        sessionId: String? = null,
        projectId: String? = null,
        chatId: String? = null
    ): SafetyDecision {
        val decision = authorize(operation, sessionId, projectId, chatId)
        if (decision.verdict == SafetyVerdict.DENY) {
            throw SafetyDeniedException(operation, decision.reason)
        }
        return decision
    }

    /**
     * Records a user grant that resulted from an [AuthorizationPrompt]. The
     * grant persists according to its intended scope: PROJECT, ALWAYS and
     * CHAT are persisted to disk by [PermissionPolicyEngine]; SESSION and
     * ONCE live for the session only — by design, not by accident. A CHAT
     * grant is keyed by conversation (project slug + chat id) and never
     * applies to another conversation or project.
     *
     * There is deliberately NO wildcard default for [targetPattern]: a
     * caller that forgets to pass one records a grant that matches nothing
     * (fail closed), so one approval can never silently widen to every
     * target in the category. Callers must pass the exact approved scope,
     * normally [narrowPatternFor] of the approved operation.
     */
    fun recordGrant(
        operation: SafetyOperation,
        level: PermissionLevel,
        sessionId: String? = null,
        projectId: String? = null,
        targetPattern: String = "",
        chatId: String? = null
    ) {
        policyEngine.grantPermission(
            category = categoryOf(operation),
            level = level,
            targetPattern = targetPattern,
            projectId = projectId,
            sessionId = sessionId,
            chatId = chatId
        )
        // MCP tool grants persist through the MCP permission manager as well.
        if (operation is SafetyOperation.McpToolCall && mcpPermissionManager != null) {
            val mcpPolicy = when (level) {
                PermissionLevel.ALWAYS -> McpPermissionPolicy.ALLOW_ALWAYS
                PermissionLevel.DENY -> McpPermissionPolicy.DENY
                else -> McpPermissionPolicy.REQUIRE_PROMPT
            }
            if (projectId != null) {
                mcpPermissionManager.setProjectToolPolicy(projectId, operation.serverId, operation.toolName, mcpPolicy)
            } else {
                mcpPermissionManager.setGlobalToolPolicy(operation.serverId, operation.toolName, mcpPolicy)
            }
        }
        auditLogger.log(
            SecurityAuditEntry(
                category = categoryOf(operation),
                action = "GRANT_RECORDED",
                target = operation.describe(),
                decision = AuditDecision.ALLOWED,
                reason = "User granted ${level.name} scope",
                sessionId = sessionId,
                projectId = projectId,
                level = level
            )
        )
    }

    private fun categoryOf(operation: SafetyOperation): PermissionCategory = when (operation) {
        is SafetyOperation.FileOp -> when (operation.kind) {
            FileOpKind.READ -> PermissionCategory.FILE_READ
            FileOpKind.CREATE -> PermissionCategory.FILE_CREATE
            FileOpKind.WRITE -> PermissionCategory.FILE_WRITE
            FileOpKind.DELETE -> PermissionCategory.FILE_DELETE
        }
        is SafetyOperation.ShellExec -> PermissionCategory.SHELL_EXEC
        is SafetyOperation.GitOp -> when (operation.kind) {
            GitOpKind.STAGE -> PermissionCategory.GIT_COMMIT
            GitOpKind.COMMIT -> PermissionCategory.GIT_COMMIT
            GitOpKind.PUSH -> PermissionCategory.GIT_PUSH
            GitOpKind.BRANCH -> PermissionCategory.GIT_BRANCH
            GitOpKind.CLONE, GitOpKind.FETCH -> PermissionCategory.NETWORK
        }
        is SafetyOperation.McpToolCall -> PermissionCategory.EXTERNAL_SERVICES
        is SafetyOperation.NetworkRequest -> PermissionCategory.NETWORK
        is SafetyOperation.ApkInstall -> PermissionCategory.INSTALL_APK
        is SafetyOperation.RemoteExec -> PermissionCategory.EXTERNAL_SERVICES
    }

    /**
     * The exact grant scope for [operation]: the same target string the
     * policy engine matches grants against. A grant recorded with this
     * pattern covers only this operation's target, never every target in
     * the category.
     */
    fun narrowPatternFor(operation: SafetyOperation): String = when (operation) {
        is SafetyOperation.FileOp -> operation.path
        is SafetyOperation.ShellExec -> operation.workingDir ?: operation.command
        is SafetyOperation.GitOp -> operation.repoPath
        is SafetyOperation.McpToolCall -> "${operation.serverId}:${operation.toolName}"
        is SafetyOperation.NetworkRequest -> operation.url
        is SafetyOperation.ApkInstall -> operation.apkPath
        is SafetyOperation.RemoteExec -> "${operation.target}:${operation.command}"
    }

    private fun toPermissionRequest(
        operation: SafetyOperation,
        sessionId: String?,
        projectId: String?,
        chatId: String? = null
    ): PermissionRequest {
        val category = categoryOf(operation)
        val target = narrowPatternFor(operation)
        val command = when (operation) {
            is SafetyOperation.ShellExec -> operation.command
            is SafetyOperation.RemoteExec -> operation.command
            else -> null
        }
        return PermissionRequest(
            category = category,
            target = target,
            command = command,
            sessionId = sessionId,
            projectId = projectId,
            chatId = chatId
        )
    }

    private fun audit(
        operation: SafetyOperation,
        category: PermissionCategory,
        decision: AuditDecision,
        reason: String,
        sessionId: String?,
        projectId: String?,
        level: PermissionLevel? = null
    ) {
        auditLogger.log(
            SecurityAuditEntry(
                category = category,
                action = "GATEWAY_${decision.name}",
                target = operation.describe(),
                decision = decision,
                reason = reason,
                sessionId = sessionId,
                projectId = projectId,
                level = level
            )
        )
    }
}

enum class SafetyVerdict { ALLOW, DENY, PROMPT }
