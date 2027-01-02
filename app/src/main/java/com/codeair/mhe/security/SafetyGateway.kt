package com.codeair.mhe.security

import com.codeair.mhe.model.ExecutionMode
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * M5: the single safety gateway. Every side-effecting operation — file, shell,
 * Git, network, APK install, remote work — is authorized here before any
 * provider executes it.
 *
 * Decision order for every operation:
 * 1. Emergency kill switch (deny everything).
 * 2. Plan mode (edits fully off: a hard deny, never a prompt).
 * 3. Path audit for file-bearing operations (traversal / symlink / absolute
 *    escape is a hard deny — never promptable).
 * 4. [PermissionPolicyEngine] evaluation (dangerous commands, sensitive
 *    files, explicit deny, grants, baselines).
 * 5. Per-tool Allow/Ask/Deny (Read/Edit/Command/Browser): Deny hard-denies,
 *    Ask prompts unless this target already holds a grant.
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
    private val auditLogger: SecurityAuditLogger = policyEngine.auditLogger,
    // Allowed root for APK installs when no workspace root resolves.
    // Installs carry no project: the OTA updater downloads into the
    // app-private updates dir, so that dir is the install root.
    private val apkInstallRoot: File? = null,
    // Extra app-owned install roots (Issue 9): older builds downloaded
    // the update APK into the app's external files updates dir
    // (Android/data/<pkg>/files/updates), which is still the app's own
    // folder, never a shared or foreign path. An install path must sit
    // inside one of these roots or the workspace root; anything outside
    // every root is still a hard deny.
    private val apkInstallRoots: List<File> = emptyList()
) {

    // Execution mode per live session, registered by the ViewModel when a
    // task starts. Plan mode is enforced here, at the choke point every
    // gated tool call passes, not only in the prompt text.
    private val sessionModes = ConcurrentHashMap<String, ExecutionMode>()

    fun registerSessionMode(sessionId: String, mode: ExecutionMode) {
        if (sessionId.isNotBlank()) sessionModes[sessionId] = mode
    }

    fun clearSessionMode(sessionId: String) {
        sessionModes.remove(sessionId)
    }

    fun sessionMode(sessionId: String?): ExecutionMode? =
        sessionId?.let { sessionModes[it] }

    fun toolPermissions(): ToolPermissionSettings = policyEngine.getToolPermissions()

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

        // 2. Plan mode: edits are fully off. Hard deny before any grant or
        // baseline can allow the operation; reads and read-only commands pass.
        if (sessionMode(sessionId) == ExecutionMode.PLAN) {
            planModeDenial(operation)?.let { reason ->
                audit(operation, categoryOf(operation), AuditDecision.DENIED, reason, sessionId, projectId)
                return SafetyDecision(SafetyVerdict.DENY, reason, null, categoryOf(operation))
            }
        }

        // 3. Path audit for file-bearing operations: hard deny on escape.
        val effectiveRoot = workspaceRootResolver?.invoke(projectId) ?: workspaceRoot
        // An APK install has no project, so no workspace root ever resolves
        // for it: without the updates-dir fallback every absolute install
        // path failed closed here (OTA update 3.5.24). A missing updates
        // root still fails closed; traversal and symlink checks still apply.
        val auditRoots: List<File?> = if (operation is SafetyOperation.ApkInstall) {
            // Any one app-owned root may contain the APK: the workspace
            // (agent-built APK), the internal updates dir, or the app's
            // external updates dir. Outside all of them still denies.
            listOf(effectiveRoot, apkInstallRoot) + apkInstallRoots
        } else {
            listOf(effectiveRoot)
        }
        val pathToAudit: String? = when (operation) {
            is SafetyOperation.FileOp -> operation.path
            is SafetyOperation.ApkInstall -> operation.apkPath
            is SafetyOperation.GitOp -> operation.repoPath
            is SafetyOperation.ShellExec -> operation.workingDir
            else -> null
        }
        if (pathToAudit != null) {
            val roots = auditRoots.filterNotNull().distinctBy { it.path }
            // No root at all fails closed inside the auditor (null root).
            val results = if (roots.isEmpty()) {
                listOf(pathAuditor.audit(pathToAudit, null))
            } else {
                roots.map { pathAuditor.audit(pathToAudit, it) }
            }
            if (results.none { it is PathSecurityAuditor.PathAuditResult.Safe }) {
                val rejected = results.filterIsInstance<PathSecurityAuditor.PathAuditResult.Rejected>().first()
                val reason = "Path rejected (${rejected.kind}): ${rejected.reason}"
                audit(operation, categoryOf(operation), AuditDecision.BLOCKED_DANGEROUS, reason, sessionId, projectId)
                return SafetyDecision(SafetyVerdict.DENY, reason, null, categoryOf(operation))
            }
        }

        // 2b. Dangerous command audit for command-carrying operations that are
        // not SHELL_EXEC (the policy engine covers SHELL_EXEC itself). A
        // critical payload must not bypass detection by switching provider,
        // e.g. rm -rf / via remote execution.
        val commandToAudit: String? = when (operation) {
            is SafetyOperation.RemoteExec -> operation.command
            is SafetyOperation.BrowserOp -> operation.command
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

        // 4. Policy engine evaluation.
        val category = categoryOf(operation)
        val request = toPermissionRequest(operation, sessionId, projectId, chatId)
        val policyDecision = policyEngine.evaluatePermission(request)

        // 5. Per-tool Allow/Ask/Deny. Deny wins over grants and baselines.
        // Ask prompts only when the engine allowed by baseline (no grant
        // level): a target the user already approved is not re-asked.
        val toolSettings = policyEngine.getToolPermissions()
        val applicable = applicableToolCategories(operation, category)
        val deniedTool = applicable.firstOrNull {
            toolSettings.permissionFor(it) == ToolPermission.DENY
        }
        if (deniedTool != null) {
            val reason = "${deniedTool.label} is set to Deny in Settings. Change it to Allow or Ask to run this."
            audit(operation, category, AuditDecision.DENIED, reason, sessionId, projectId, policyDecision.level)
            return SafetyDecision(SafetyVerdict.DENY, reason, null, category, policyDecision.level)
        }
        val askTool = applicable.firstOrNull {
            toolSettings.permissionFor(it) == ToolPermission.ASK
        }
        val askPrompt = askTool != null && policyDecision.allowed && policyDecision.level == null

        val auditDecision = when {
            askPrompt || policyDecision.requiresPrompt -> AuditDecision.REQUIRES_CONFIRMATION
            policyDecision.allowed -> AuditDecision.ALLOWED
            else -> AuditDecision.DENIED
        }
        val reason = if (askPrompt) {
            "${askTool!!.label} is set to Ask in Settings."
        } else {
            policyDecision.reason
        }
        audit(operation, category, auditDecision, reason, sessionId, projectId, policyDecision.level)

        return when {
            askPrompt || policyDecision.requiresPrompt -> {
                val prompt = AuthorizationPrompt.forOperation(operation, policyEngine.commandDetector)
                SafetyDecision(SafetyVerdict.PROMPT, reason, prompt, category, policyDecision.level)
            }
            policyDecision.allowed ->
                SafetyDecision(SafetyVerdict.ALLOW, reason, null, category, policyDecision.level)
            else ->
                SafetyDecision(SafetyVerdict.DENY, reason, null, category, policyDecision.level)
        }
    }

    /**
     * Tool categories an operation answers to. A full-access launch answers
     * to all four (the guest agent holds every tool once launched); a shell
     * command that drives a browser answers to Command and Browser both.
     */
    private fun applicableToolCategories(
        operation: SafetyOperation,
        category: PermissionCategory
    ): List<ToolCategory> = when {
        operation is SafetyOperation.ShellExec && operation.fullAccess -> ToolCategory.entries
        operation is SafetyOperation.ShellExec && isBrowserCommand(operation.command) ->
            listOf(ToolCategory.COMMAND, ToolCategory.BROWSER)
        else -> listOfNotNull(toolCategoryFor(category))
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
        is SafetyOperation.NetworkRequest -> PermissionCategory.NETWORK
        is SafetyOperation.BrowserOp -> PermissionCategory.BROWSER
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
        is SafetyOperation.NetworkRequest -> operation.url
        is SafetyOperation.BrowserOp -> operation.target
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
            is SafetyOperation.BrowserOp -> operation.command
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
