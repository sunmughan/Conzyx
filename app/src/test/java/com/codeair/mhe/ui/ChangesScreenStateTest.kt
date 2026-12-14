package com.codeair.mhe.ui

import com.codeair.mhe.workspace.WorkspaceCheckpoint
import org.junit.Assert.assertEquals
import org.junit.Test

class ChangesScreenStateTest {

    private fun checkpoint(id: Int, label: String = "Checkpoint $id") = WorkspaceCheckpoint(
        id = "ckpt_$id",
        projectId = "p1",
        label = label,
        timestamp = id.toLong(),
        fileCount = 0,
    )

    @Test
    fun `files section comes before rollback section`() {
        assertEquals(
            listOf(ChangesSection.FILES, ChangesSection.ROLLBACK),
            changesSectionOrder,
        )
    }

    @Test
    fun `checkpoint list is compact until show all`() {
        val checkpoints = (1..12).map { checkpoint(it) }
        assertEquals(CHECKPOINT_VISIBLE_LIMIT, visibleCheckpoints(checkpoints, showAll = false).size)
        assertEquals(12, visibleCheckpoints(checkpoints, showAll = true).size)
    }

    @Test
    fun `short checkpoint list shows fully`() {
        val checkpoints = (1..3).map { checkpoint(it) }
        assertEquals(3, visibleCheckpoints(checkpoints, showAll = false).size)
    }

    @Test
    fun `pre task baseline label shows the goal name`() {
        assertEquals(
            "Fix login crash",
            checkpointDisplayLabel("Pre-task baseline: Fix login crash"),
        )
    }

    @Test
    fun `blank baseline goal falls back to short name`() {
        assertEquals("Pre-task base", checkpointDisplayLabel("Pre-task baseline: "))
        assertEquals("Checkpoint", checkpointDisplayLabel("  "))
        assertEquals("My snapshot", checkpointDisplayLabel("My snapshot"))
    }
}
