package com.codeair.mhe.session

import com.codeair.mhe.runtime.ProjectMemoryStore
import com.codeair.mhe.workspace.GitCommandResult
import com.codeair.mhe.workspace.GitDomainController
import com.codeair.mhe.workspace.WorkspaceCheckpointManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AgentOrchestratorFullPipelineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var workspaceDir: File
    private lateinit var baseDir: File
    private lateinit var memoryStore: ProjectMemoryStore
    private lateinit var checkpointManager: WorkspaceCheckpointManager
    private lateinit var gitController: GitDomainController
    private lateinit var orchestrator: AgentOrchestrator

    @Before
    fun setUp() {
        workspaceDir = tempFolder.newFolder("orch_pipeline_ws")
        baseDir = tempFolder.newFolder("orch_pipeline_base")
        memoryStore = ProjectMemoryStore(baseDir)
        checkpointManager = WorkspaceCheckpointManager(baseDir)

        gitController = GitDomainController { args, _, _ ->
            when (args.firstOrNull()) {
                "status" -> 0 to " M src/Auth.kt\n?? src/AuthTest.kt"
                "diff" -> 0 to "2 files changed, 20 insertions(+)"
                "commit" -> 0 to "[main abc1234] commit succeeded"
                else -> 0 to ""
            }
        }

        orchestrator = AgentOrchestrator(
            checkpointManager = checkpointManager,
            memoryStore = memoryStore,
            gitDomainController = gitController,
            maxSelfHealingIterations = 3,
        )
    }

    @Test
    fun `canTransition enforces legitimate state machine pipeline`() {
        assertTrue(EngineeringStateMachine.canTransition(EngineeringState.IDLE, EngineeringState.ANALYZING))
        assertTrue(EngineeringStateMachine.canTransition(EngineeringState.ANALYZING, EngineeringState.PLANNING))
        assertTrue(EngineeringStateMachine.canTransition(EngineeringState.PLANNING, EngineeringState.IMPLEMENTING))
        assertTrue(EngineeringStateMachine.canTransition(EngineeringState.IMPLEMENTING, EngineeringState.BUILDING))
        assertTrue(EngineeringStateMachine.canTransition(EngineeringState.BUILDING, EngineeringState.TESTING))
        assertTrue(EngineeringStateMachine.canTransition(EngineeringState.TESTING, EngineeringState.ANALYZING_FAILURE))
        assertTrue(EngineeringStateMachine.canTransition(EngineeringState.ANALYZING_FAILURE, EngineeringState.FIXING))
        assertTrue(EngineeringStateMachine.canTransition(EngineeringState.FIXING, EngineeringState.RETESTING))
        assertTrue(EngineeringStateMachine.canTransition(EngineeringState.RETESTING, EngineeringState.REVIEWING))
        assertTrue(EngineeringStateMachine.canTransition(EngineeringState.REVIEWING, EngineeringState.WAITING_FOR_APPROVAL))
        assertTrue(EngineeringStateMachine.canTransition(EngineeringState.WAITING_FOR_APPROVAL, EngineeringState.COMPLETED))

        // FAILED and ROLLED_BACK are universally reachable from active work
        assertTrue(EngineeringStateMachine.canTransition(EngineeringState.IMPLEMENTING, EngineeringState.FAILED))
        assertTrue(EngineeringStateMachine.canTransition(EngineeringState.FAILED, EngineeringState.ROLLED_BACK))

        // Invalid direct jump
        assertFalse(EngineeringStateMachine.canTransition(EngineeringState.IDLE, EngineeringState.COMPLETED))
    }

    @Test
    fun `state persistence saves and restores active session across restarts`() {
        orchestrator.startTask("proj-recover", workspaceDir, "Persisted task goal", listOf("Step A", "Step B"))
        orchestrator.transition(EngineeringState.IMPLEMENTING, "Working on Step A")

        val saved = orchestrator.saveState(baseDir, "proj-recover")
        assertTrue(saved)

        val freshOrchestrator = AgentOrchestrator(checkpointManager, memoryStore, gitController)
        val restored = freshOrchestrator.restoreActiveSession("proj-recover", baseDir)
        assertTrue(restored)

        val snap = freshOrchestrator.snapshot.value
        assertEquals(EngineeringState.IMPLEMENTING, snap.state)
        assertEquals("Persisted task goal", snap.currentTaskGoal)
        assertEquals(2, snap.planSteps.size)
        assertEquals(2, snap.history.size)
    }

    @Test
    fun `rollbackToBaseline reverts workspace and transitions state to ROLLED_BACK`() {
        val file = File(workspaceDir, "code.txt").apply { writeText("original") }
        orchestrator.startTask("proj-rollback", workspaceDir, "Destructive task")

        // Modify file
        file.writeText("corrupted modification")

        val reverted = orchestrator.rollbackToBaseline(workspaceDir)
        assertTrue(reverted)
        assertEquals("original", file.readText())
        assertEquals(EngineeringState.ROLLED_BACK, orchestrator.snapshot.value.state)
    }
}
