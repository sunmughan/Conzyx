package com.codeair.mhe.session

import com.codeair.mhe.runtime.ProjectMemoryStore
import com.codeair.mhe.workspace.GitDomainController
import com.codeair.mhe.workspace.SafeFileOps
import com.codeair.mhe.workspace.WorkspaceCheckpointManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Autonomous Agent Orchestrator.
 * Drives the complete autonomous engineering pipeline:
 * UNDERSTAND -> PLAN -> CONTEXT -> IMPLEMENT -> BUILD -> TEST -> ANALYZE -> FIX -> RETEST -> REVIEW -> APPROVAL -> COMMIT
 */
class AgentOrchestrator(
    private val checkpointManager: WorkspaceCheckpointManager? = null,
    private val memoryStore: ProjectMemoryStore? = null,
    private val gitDomainController: GitDomainController? = null,
    val maxSelfHealingIterations: Int = 3,
    /** Settings → General auto-checkpoints toggle; when off, no pre-task checkpoint is saved. */
    private val autoCheckpointsEnabled: () -> Boolean = { true },
) {
    val selfHealing = SelfHealingLoop(maxSelfHealingIterations)

    private val _snapshot = MutableStateFlow(
        OrchestratorSnapshot(
            state = EngineeringState.IDLE,
            currentIteration = 0,
            maxIterations = maxSelfHealingIterations,
            planSteps = emptyList(),
            currentStepIndex = 0,
            history = emptyList(),
        )
    )
    val snapshot: StateFlow<OrchestratorSnapshot> = _snapshot.asStateFlow()

    @Volatile private var baselineCheckpointId: String? = null
    @Volatile private var activeProjectId: String? = null
    @Volatile private var approvalGranted: Boolean = false

    /** Project whose task the shared snapshot currently describes, if any.
     * ViewModels use this to avoid showing one project's live banner inside
     * another project's chat (multi-project concurrency). */
    fun currentProjectId(): String? = activeProjectId

    fun startTask(
        projectId: String,
        workspaceDir: File,
        userGoal: String,
        plan: List<String> = emptyList(),
        autoCheckpoints: Boolean = true,
    ) {
        selfHealing.reset()
        activeProjectId = projectId
        approvalGranted = false

        // Settings → General auto-checkpoints toggle is on AND the
        // project has auto checkpoints on; off means no baseline is kept.
        val cp = if (autoCheckpoints && autoCheckpointsEnabled()) {
            checkpointManager?.createCheckpoint(projectId, workspaceDir, "Pre-task baseline: $userGoal")
        } else {
            null
        }
        baselineCheckpointId = cp?.id

        val initialEvent = EngineeringStepEvent(
            state = EngineeringState.ANALYZING,
            stepTitle = "Analyzing requirements",
            details = userGoal,
            iteration = 1,
        )

        _snapshot.value = OrchestratorSnapshot(
            state = EngineeringState.ANALYZING,
            currentIteration = 1,
            maxIterations = maxSelfHealingIterations,
            planSteps = plan,
            currentStepIndex = 0,
            history = listOf(initialEvent),
            currentTaskGoal = userGoal,
        )
    }

    fun transition(state: EngineeringState, stepTitle: String, details: String? = null) {
        val event = EngineeringStepEvent(
            state = state,
            stepTitle = stepTitle,
            details = details,
            iteration = selfHealing.currentIteration + 1,
        )
        _snapshot.update { cur ->
            cur.copy(
                state = state,
                history = cur.history + event,
            )
        }
    }

    // --- Human Approval APIs ---

    fun requestApproval(
        title: String,
        description: String,
        changes: List<String> = emptyList(),
        isHighRisk: Boolean = false,
    ) {
        approvalGranted = false
        val request = PendingApprovalRequest(
            id = UUID.randomUUID().toString().take(8),
            title = title,
            description = description,
            changes = changes,
            isHighRisk = isHighRisk,
        )
        _snapshot.update { cur ->
            cur.copy(
                state = EngineeringState.WAITING_FOR_APPROVAL,
                pendingApproval = request,
                isPaused = true,
            )
        }
    }

    fun approveCurrentStep() {
        approvalGranted = true
        _snapshot.update { cur ->
            cur.copy(
                pendingApproval = null,
                isPaused = false,
            )
        }
    }

    fun rejectCurrentStep(reason: String) {
        approvalGranted = false
        _snapshot.update { cur ->
            cur.copy(
                state = EngineeringState.FAILED,
                failureSummary = "User rejected step: $reason",
                pendingApproval = null,
                isPaused = false,
            )
        }
    }

    /**
     * Waits for the pending approval until it is granted or rejected, or
     * [timeoutMs] elapses. A timeout fails the run honestly instead of
     * parking the pipeline in WAITING_FOR_APPROVAL forever.
     */
    internal suspend fun awaitApprovalDecision(timeoutMs: Long = APPROVAL_TIMEOUT_MS): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!approvalGranted && _snapshot.value.state == EngineeringState.WAITING_FOR_APPROVAL) {
            if (System.currentTimeMillis() >= deadline) {
                val msg = "Approval timed out after ${timeoutMs / 60_000} min with no response."
                transition(EngineeringState.FAILED, msg)
                _snapshot.update { it.copy(failureSummary = msg) }
                return false
            }
            kotlinx.coroutines.delay(50)
        }
        return _snapshot.value.state != EngineeringState.FAILED
    }

    // --- Change Review & Git Integration ---

    fun buildChangeReview(workspaceDir: File): ChangeReviewReport {
        if (gitDomainController == null) {
            return ChangeReviewReport(diffSummary = "Git domain controller not attached.")
        }
        val statusRes = gitDomainController.status(workspaceDir)
        val diffRes = gitDomainController.diff(workspaceDir)

        val modified = mutableListOf<String>()
        val added = mutableListOf<String>()
        val deleted = mutableListOf<String>()

        if (statusRes.success) {
            statusRes.output.lines().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isNotEmpty()) {
                    val parts = trimmed.split(Regex("\\s+"), limit = 2)
                    if (parts.size == 2) {
                        val statusCode = parts[0]
                        val path = parts[1]
                        when {
                            statusCode.contains("M") -> modified.add(path)
                            statusCode.contains("?") || statusCode.contains("A") -> added.add(path)
                            statusCode.contains("D") -> deleted.add(path)
                            else -> modified.add(path)
                        }
                    }
                }
            }
        }

        val total = modified.size + added.size + deleted.size
        val summary = if (diffRes.success) diffRes.output else "Changes across $total file(s)"

        val report = ChangeReviewReport(
            modifiedFiles = modified,
            addedFiles = added,
            deletedFiles = deleted,
            diffSummary = summary,
            totalChanges = total,
        )
        _snapshot.update { it.copy(changeReview = report) }
        return report
    }

    fun commitVerifiedWork(workspaceDir: File, commitMessage: String): Boolean {
        if (gitDomainController == null) return false
        val addRes = gitDomainController.executeGit(listOf("add", "-A"), workspaceDir)
        if (!addRes.success) return false
        val commitRes = gitDomainController.executeGit(listOf("commit", "-m", commitMessage), workspaceDir)
        return commitRes.success
    }

    // --- Session Persistence & Recovery ---

    fun saveState(baseDir: File, projectId: String? = activeProjectId): Boolean {
        val pId = projectId ?: return false
        val stateFile = File(baseDir, "orchestrator_state/$pId.json")
        val json = EngineeringStateMachine.toJson(_snapshot.value)
        return runCatching {
            SafeFileOps.atomicWriteText(stateFile, json.toString())
            true
        }.getOrDefault(false)
    }

    fun restoreActiveSession(projectId: String, baseDir: File): Boolean {
        val stateFile = File(baseDir, "orchestrator_state/$projectId.json")
        if (!stateFile.isFile) return false
        return runCatching {
            val json = JSONObject(stateFile.readText(Charsets.UTF_8))
            val restored = EngineeringStateMachine.fromJson(json)
            activeProjectId = projectId
            _snapshot.value = restored
            true
        }.getOrDefault(false)
    }

    // --- Checkpoint Rollback ---

    fun rollbackToBaseline(workspaceDir: File): Boolean {
        transition(EngineeringState.ROLLED_BACK, "Rolling back to baseline checkpoint")
        val pId = activeProjectId ?: return false
        val cpId = baselineCheckpointId ?: return false
        return checkpointManager?.rollbackToCheckpoint(pId, cpId, workspaceDir) ?: false
    }

    companion object {
        /** Approvals that sit unanswered this long fail the run instead of hanging it. */
        const val APPROVAL_TIMEOUT_MS = 30 * 60_000L
    }
}
