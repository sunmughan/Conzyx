package com.codeair.mhe.agent.team.runtime

import com.codeair.mhe.agent.team.model.ReviewRecord
import com.codeair.mhe.agent.team.model.TeamTask
import com.codeair.mhe.agent.team.model.TeamTaskStatus

/** Per-task outcome aggregated by the real runtime. */
data class TeamTaskOutcome(
    val task: TeamTask,
    val status: TeamTaskStatus,
    val outputSummary: String,
    val durationMs: Long,
    val tokensUsed: Long?,
    val reviewVerdict: com.codeair.mhe.agent.team.model.ReviewVerdict? = null,
)

/** Aggregated result of one real multi-agent run — genuine, never simulated. */
data class TeamRunReport(
    val goal: String,
    val outcomes: List<TeamTaskOutcome>,
    val reviews: List<ReviewRecord>,
    val totalDurationMs: Long,
    val cancelled: Boolean = false,
) {
    val succeeded: Int get() = outcomes.count { it.status == TeamTaskStatus.COMPLETED }
    val failed: Int get() = outcomes.count { it.status == TeamTaskStatus.FAILED }
    val blocked: Int get() = outcomes.count { it.status == TeamTaskStatus.BLOCKED }
    val skipped: Int get() = outcomes.count { it.status == TeamTaskStatus.PENDING }
    val underReview: Int get() = outcomes.count { it.status == TeamTaskStatus.UNDER_REVIEW }
    // Success means every dispatched-or-listed task completed. The old
    // definition (no failures, no blocks) called a run successful when a
    // single task completed and the other nine never ran.
    val isSuccess: Boolean get() = !cancelled && outcomes.isNotEmpty() && outcomes.all { it.status == TeamTaskStatus.COMPLETED }
}
