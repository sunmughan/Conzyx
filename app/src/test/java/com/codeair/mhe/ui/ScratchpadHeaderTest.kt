package com.codeair.mhe.ui

import com.codeair.mhe.model.ScratchpadItem
import com.codeair.mhe.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScratchpadHeaderTest {

    private fun item(status: TaskStatus) =
        ScratchpadItem(id = status.name, title = status.name, status = status)

    @Test
    fun `pill label is exactly Scratchpad with no count or status`() {
        assertEquals("Scratchpad", SCRATCHPAD_PILL_LABEL)
    }

    @Test
    fun `ongoing incomplete task list shows active pill`() {
        val items = listOf(item(TaskStatus.FINISHED), item(TaskStatus.PENDING))
        assertEquals(
            ScratchpadHeaderVisibility.ACTIVE,
            scratchpadHeaderVisibility(items, isRunning = true, modesVisible = true, dismissed = false),
        )
    }

    @Test
    fun `completed task list shows highlighted pill`() {
        val items = listOf(item(TaskStatus.FINISHED))
        assertEquals(
            ScratchpadHeaderVisibility.COMPLETED_HIGHLIGHT,
            scratchpadHeaderVisibility(items, isRunning = false, modesVisible = true, dismissed = false),
        )
    }

    @Test
    fun `clicking completed pill dismisses it`() {
        val items = listOf(item(TaskStatus.FINISHED))
        assertEquals(
            ScratchpadHeaderVisibility.HIDDEN,
            scratchpadHeaderVisibility(items, isRunning = false, modesVisible = true, dismissed = true),
        )
    }

    @Test
    fun `dismissal key changes for the next task list`() {
        val first = listOf(ScratchpadItem(id = "a", title = "A", status = TaskStatus.FINISHED))
        val next = listOf(ScratchpadItem(id = "b", title = "B", status = TaskStatus.PENDING))
        assertTrue(scratchpadDismissalKey(first) != scratchpadDismissalKey(next))
    }

    @Test
    fun `modes toggle on shows mode pills and scratchpad together`() {
        val visibility = modesControlsVisibility(modesVisible = true)
        assertTrue(visibility.showModePills)
        assertTrue(visibility.showScratchpad)
        assertEquals(
            ScratchpadHeaderVisibility.ACTIVE,
            scratchpadHeaderVisibility(
                listOf(item(TaskStatus.PENDING)),
                isRunning = false,
                modesVisible = true,
                dismissed = false,
            ),
        )
    }

    @Test
    fun `modes toggle off hides mode pills and scratchpad together`() {
        val visibility = modesControlsVisibility(modesVisible = false)
        assertFalse(visibility.showModePills)
        assertFalse(visibility.showScratchpad)
        assertEquals(
            ScratchpadHeaderVisibility.HIDDEN,
            scratchpadHeaderVisibility(
                listOf(item(TaskStatus.RUNNING)),
                isRunning = true,
                modesVisible = false,
                dismissed = false,
            ),
        )
    }

    @Test
    fun `empty task list never shows pill`() {
        assertEquals(
            ScratchpadHeaderVisibility.HIDDEN,
            scratchpadHeaderVisibility(emptyList(), isRunning = true, modesVisible = true, dismissed = false),
        )
    }
}
