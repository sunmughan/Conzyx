package com.codeair.mhe.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorUndoStackTest {

    private fun entry(text: String, cursor: Int = 0) = EditorUndoEntry(text, cursor, cursor)

    @Test
    fun `undo restores previous text and selection`() {
        val stack = EditorUndoStack()
        stack.push(entry("hello", 5))
        val restored = stack.undo(entry("hello world", 11))
        assertEquals(entry("hello", 5), restored)
        assertTrue(stack.canRedo)
        assertFalse(stack.canUndo)
    }

    @Test
    fun `redo restores undone text`() {
        val stack = EditorUndoStack()
        stack.push(entry("a"))
        stack.undo(entry("ab"))
        val redone = stack.redo(entry("a"))
        assertEquals(entry("ab", 0), redone)
        assertTrue(stack.canUndo)
        assertFalse(stack.canRedo)
    }

    @Test
    fun `undo on empty stack returns null`() {
        val stack = EditorUndoStack()
        assertNull(stack.undo(entry("x")))
        assertFalse(stack.canUndo)
    }

    @Test
    fun `redo on empty stack returns null`() {
        val stack = EditorUndoStack()
        assertNull(stack.redo(entry("x")))
        assertFalse(stack.canRedo)
    }

    @Test
    fun `new edit after undo clears redo`() {
        val stack = EditorUndoStack()
        stack.push(entry("a"))
        stack.undo(entry("ab"))
        assertTrue(stack.canRedo)
        stack.push(entry("a"))
        assertFalse(stack.canRedo)
    }

    @Test
    fun `stack is bounded and drops oldest entries`() {
        val stack = EditorUndoStack(maxEntries = 3)
        stack.push(entry("1"))
        stack.push(entry("2"))
        stack.push(entry("3"))
        stack.push(entry("4"))
        // Oldest ("1") dropped: three undos reach "2", the fourth is null.
        assertEquals(entry("4"), stack.undo(entry("5")))
        assertEquals(entry("3"), stack.undo(entry("4")))
        assertEquals(entry("2"), stack.undo(entry("3")))
        assertNull(stack.undo(entry("2")))
    }

    @Test
    fun `pushing identical text is not an undo step`() {
        val stack = EditorUndoStack()
        stack.push(entry("same", 1))
        stack.push(entry("same", 4))
        assertEquals(entry("same", 1), stack.undo(entry("same", 4)))
        assertFalse(stack.canUndo)
    }

    @Test
    fun `clear empties both stacks`() {
        val stack = EditorUndoStack()
        stack.push(entry("a"))
        stack.undo(entry("ab"))
        stack.clear()
        assertFalse(stack.canUndo)
        assertFalse(stack.canRedo)
    }
}
