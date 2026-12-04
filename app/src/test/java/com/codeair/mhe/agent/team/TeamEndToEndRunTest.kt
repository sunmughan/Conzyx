package com.codeair.mhe.agent.team

import com.codeair.mhe.agent.team.blackboard.TeamBlackboard
import com.codeair.mhe.agent.team.budget.TeamBudgetTracker
import com.codeair.mhe.agent.team.comm.TeamCommunicationBus
import com.codeair.mhe.agent.team.model.ArtifactType
import com.codeair.mhe.agent.team.model.ReviewVerdict
import com.codeair.mhe.agent.team.model.TeamArtifact
import com.codeair.mhe.agent.team.model.TeamRole
import com.codeair.mhe.agent.team.model.TeamTask
import com.codeair.mhe.agent.team.model.TeamTaskPriority
import com.codeair.mhe.agent.team.model.TeamTaskStatus
import com.codeair.mhe.agent.team.review.TeamReviewGatekeeper
import com.codeair.mhe.agent.team.runtime.ConcurrentTeamDispatcher
import com.codeair.mhe.agent.team.runtime.SecurityScanResult
import com.codeair.mhe.agent.team.runtime.TeamAgentExecutor
import com.codeair.mhe.agent.team.runtime.TeamExecutionResult
import com.codeair.mhe.agent.team.runtime.TeamRoleValidator
import com.codeair.mhe.agent.team.runtime.TestSuiteResult
import com.codeair.mhe.agent.team.scheduler.TeamTaskScheduler
import com.codeair.mhe.core.result.OperationResult
import java.io.File
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * End-to-end team-run tests (item 20). These run the real
 * [AgentTeamOrchestrator] + [ConcurrentTeamDispatcher] with a fake executor
 * standing in for the agent runtimes — no per-task approvals are pre-seeded,
 * which is the production case: the old tests recorded a CODE_REVIEWER
 * approval against every task id before the run, hiding the fact that no
 * production code ever did, so a real run parked at the first code task.
 */
class TeamEndToEndRunTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun approvingValidator() = TeamRoleValidator(
        testSuiteRunner = { TestSuiteResult(ran = true, passed = 10, failed = 0, skipped = 0, note = "exit=0") },
        securityScanner = { SecurityScanResult(filesScanned = 50) },
    )

    /**
     * Fake agent runtime: succeeds every task, and the CODE_REVIEWER emits
     * the verdict marker the real executor parses from reviewer output.
     * [reviewerVerdict] is the verdict the reviewer agent returns.
     */
    private fun fakeExecutor(
        reviewerVerdict: ReviewVerdict = ReviewVerdict.APPROVED,
        onExecute: (TeamTask) -> Unit = {},
    ) = TeamAgentExecutor { task, context ->
        onExecute(task)
        val verdict = if (context.role == TeamRole.CODE_REVIEWER) reviewerVerdict else null
        TeamExecutionResult(
            result = OperationResult.success(verificationEvidence = "agent completed"),
            outputText = "Real output for ${task.title}." + (verdict?.let { "\nVERDICT: $it" } ?: ""),
            artifacts = listOf(
                TeamArtifact(
                    title = "${context.role.title}: ${task.title}",
                    type = ArtifactType.SOURCE_PATCH,
                    authorRole = context.role,
                    content = "Real output for ${task.title}.",
                    metadata = mapOf("taskId" to task.id),
                    isSimulated = false,
                )
            ),
            reviewVerdict = verdict,
        )
    }

    @Test
    fun testFullDagCompletesWithoutPreseededApprovals() = runBlocking {
        val active = AtomicInteger(0)
        val maxObserved = AtomicInteger(0)
        val executionOrder = Collections.synchronizedList(mutableListOf<String>())
        val executor = fakeExecutor {
            executionOrder += it.title
            val now = active.incrementAndGet()
            maxObserved.updateAndGet { m -> maxOf(m, now) }
            Thread.sleep(150)
            active.decrementAndGet()
        }
        val orchestrator = AgentTeamOrchestrator(
            teamExecutor = executor,
            teamValidator = approvingValidator(),
            projectDir = tempFolder.root,
            maxConcurrentAgents = 3,
        )
        orchestrator.planProject("Build a notes app")
        val report = orchestrator.autoRunAllReal()

        // Report assembly: every planned task listed, all completed.
        assertEquals(10, report.outcomes.size)
        assertEquals(10, report.succeeded)
        assertEquals(0, report.failed)
        assertEquals(0, report.underReview)
        assertTrue(report.isSuccess)
        assertTrue(orchestrator.scheduler.getTasks().all { it.status == TeamTaskStatus.COMPLETED })
        // The run surfaces its own report instead of discarding it.
        assertEquals(report, orchestrator.lastRunReport.value)
        assertFalse(orchestrator.sessionState.value.isRunning)

        // Parallel execution: the db/backend/ui stage ran concurrently.
        assertTrue("tasks never overlapped: max $maxObserved", maxObserved.get() >= 2)
        // Dispatch order: the reviewer ran last, after the DevOps packaging
        // it reviews; DevOps ran before it.
        assertEquals("Code Quality & Architectural Review Gate", executionOrder.last())
        assertTrue(executionOrder.indexOf("CI/CD & Release Build Packaging") < executionOrder.lastIndex)

        // The review gate was satisfied by the reviewer's genuine verdict,
        // fanned out as a real per-task approval for each parked code task.
        val codeTasks = orchestrator.scheduler.getTasks().filter {
            it.assignedRole != TeamRole.MANAGER &&
                it.assignedRole != TeamRole.TESTER &&
                it.assignedRole != TeamRole.SECURITY_REVIEWER &&
                it.assignedRole != TeamRole.CODE_REVIEWER
        }
        assertEquals(6, codeTasks.size)
        codeTasks.forEach { task ->
            assertTrue(
                "no real CODE_REVIEWER approval for ${task.title}",
                orchestrator.gatekeeper.getReviewsForTask(task.id).any {
                    it.reviewerRole == TeamRole.CODE_REVIEWER &&
                        it.verdict == ReviewVerdict.APPROVED && !it.isSimulated
                }
            )
        }
    }

    @Test
    fun testReviewerRejectionParksTasksAndReportIsNotSuccess() = runBlocking {
        val orchestrator = AgentTeamOrchestrator(
            teamExecutor = fakeExecutor(reviewerVerdict = ReviewVerdict.CHANGES_REQUESTED),
            teamValidator = approvingValidator(),
            projectDir = tempFolder.root,
        )
        orchestrator.planProject("Build a notes app")
        val report = orchestrator.autoRunAllReal()

        // Reviewer roles completed; the six code tasks stay parked.
        assertEquals(4, report.succeeded)
        assertEquals(6, report.underReview)
        assertEquals(0, report.failed)
        assertFalse(report.isSuccess)
        assertEquals(10, report.outcomes.size)
        val parked = orchestrator.scheduler.getTasks()
            .filter { it.status == TeamTaskStatus.UNDER_REVIEW }
        assertEquals(6, parked.size)
        // The stalled run stops claiming to run and says why.
        assertFalse(orchestrator.sessionState.value.isRunning)
        val error = orchestrator.sessionState.value.lastError
        assertNotNull(error)
        assertTrue(error!!.contains("UNDER_REVIEW"))
        assertTrue(error.contains("code reviewer"))
    }

    @Test
    fun testUnderReviewDependencyUnlocksDependentAndParkedRunIsStalled() {
        val scheduler = TeamTaskScheduler()
        val first = TeamTask(
            id = "id-first", title = "First", description = "",
            assignedRole = TeamRole.DEVELOPER, priority = TeamTaskPriority.HIGH,
        )
        val second = TeamTask(
            id = "id-second", title = "Second", description = "",
            assignedRole = TeamRole.DEVELOPER, priority = TeamTaskPriority.HIGH,
            dependencies = listOf("id-first"),
        )
        scheduler.setTasks(listOf(first, second))
        assertEquals(TeamTaskStatus.PENDING, scheduler.getTask("id-second")?.status)

        // Finished-but-unreviewed unblocks the dependent.
        scheduler.updateTaskStatus("id-first", TeamTaskStatus.UNDER_REVIEW)
        assertEquals(TeamTaskStatus.READY, scheduler.getTask("id-second")?.status)
        assertFalse(scheduler.isStalled())

        // With only the parked task left, the run is stalled, not "active".
        scheduler.updateTaskStatus("id-second", TeamTaskStatus.COMPLETED)
        assertTrue(scheduler.isStalled())
        assertFalse(scheduler.isAllCompleted())
    }

    @Test
    fun testReportListsUndispatchedTasks() = runBlocking {
        val scheduler = TeamTaskScheduler()
        val bad = TeamTask(
            id = "id-bad", title = "Bad", description = "",
            assignedRole = TeamRole.DEVELOPER, priority = TeamTaskPriority.HIGH,
        )
        val dependent = TeamTask(
            id = "id-dependent", title = "Dependent", description = "",
            assignedRole = TeamRole.DEVELOPER, priority = TeamTaskPriority.HIGH,
            dependencies = listOf("id-bad"),
        )
        scheduler.setTasks(listOf(bad, dependent))
        val executor = TeamAgentExecutor { task, _ ->
            if (task.title == "Bad") {
                TeamExecutionResult(
                    result = OperationResult.failure(error = "agent failed"),
                    outputText = "failed",
                )
            } else {
                TeamExecutionResult(result = OperationResult.success(), outputText = "ok")
            }
        }
        val dispatcher = ConcurrentTeamDispatcher(
            scheduler = scheduler,
            blackboard = TeamBlackboard(),
            commBus = TeamCommunicationBus(),
            gatekeeper = TeamReviewGatekeeper(),
            budgetTracker = TeamBudgetTracker(),
            executor = executor,
        )
        val report = dispatcher.runAll()
        assertEquals(1, report.failed)
        assertEquals(2, report.outcomes.size)
        val dependentOutcome = report.outcomes.first { it.task.id == "id-dependent" }
        assertEquals(TeamTaskStatus.BLOCKED, dependentOutcome.status)
        assertTrue(dependentOutcome.outputSummary.contains("Not dispatched"))
        assertFalse(report.isSuccess)
    }

    @Test
    fun testValidatorUsesTheWorkspaceTheAgentActuallyWorkedIn() = runBlocking {
        val markerDir = tempFolder.newFolder("team-workspace")
        val validatedDirs = Collections.synchronizedList(mutableListOf<File?>())
        val validator = TeamRoleValidator(
            testSuiteRunner = { dir ->
                validatedDirs += dir
                TestSuiteResult(ran = true, passed = 5, failed = 0, skipped = 0, note = "exit=0")
            },
            securityScanner = { SecurityScanResult(filesScanned = 3) },
        )
        val scheduler = TeamTaskScheduler()
        scheduler.setTasks(
            listOf(
                TeamTask(
                    id = "id-tester", title = "Tester", description = "",
                    assignedRole = TeamRole.TESTER, priority = TeamTaskPriority.HIGH,
                )
            )
        )
        // The executor worked in markerDir; the orchestrator's projectDir
        // is null (the production case), so without the workspace threading
        // the validator would see null and fail the task outright.
        val executor = TeamAgentExecutor { task, _ ->
            TeamExecutionResult(
                result = OperationResult.success(verificationEvidence = "ok"),
                outputText = "ok",
                workspaceDir = markerDir,
            )
        }
        val dispatcher = ConcurrentTeamDispatcher(
            scheduler = scheduler,
            blackboard = TeamBlackboard(),
            commBus = TeamCommunicationBus(),
            gatekeeper = TeamReviewGatekeeper(),
            budgetTracker = TeamBudgetTracker(),
            executor = executor,
            validator = validator,
            projectDir = null,
        )
        val report = dispatcher.runAll()
        assertEquals(1, report.succeeded)
        assertEquals(listOf(markerDir), validatedDirs)
    }
}
