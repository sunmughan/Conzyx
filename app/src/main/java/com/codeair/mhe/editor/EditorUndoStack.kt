package com.codeair.mhe.editor

/**
 * One undoable editor state: the full buffer text plus cursor/selection, so
 * undo/redo restores exactly where the cursor was.
 */
data class EditorUndoEntry(
    val text: String,
    val selectionStart: Int,
    val selectionEnd: Int,
)

/**
 * Per-file bounded undo/redo stack for the editor buffer.
 *
 * Pure Kotlin (no Compose dependency) so it is fully unit-testable. Each
 * push records the state *before* an edit; undo pops it back onto the redo
 * stack, redo does the reverse. Selection-only changes are not undo steps.
 */
class EditorUndoStack(private val maxEntries: Int = MAX_UNDO_ENTRIES) {

    companion object {
        /** Oldest entries drop off past this; 100 keystroke-level edits is
         * plenty for a phone editor without unbounded memory growth. */
        const val MAX_UNDO_ENTRIES = 100
    }

    private val undoEntries = ArrayDeque<EditorUndoEntry>()
    private val redoEntries = ArrayDeque<EditorUndoEntry>()

    val canUndo: Boolean get() = undoEntries.isNotEmpty()
    val canRedo: Boolean get() = redoEntries.isNotEmpty()

    /** Records the pre-edit state. Clears the redo stack: a new edit after
     * an undo means the redone future no longer applies. */
    fun push(entry: EditorUndoEntry) {
        if (undoEntries.lastOrNull()?.text == entry.text) return
        undoEntries.addLast(entry)
        while (undoEntries.size > maxEntries) undoEntries.removeFirst()
        redoEntries.clear()
    }

    /** Returns the state to restore, or null when there is nothing to undo. */
    fun undo(current: EditorUndoEntry): EditorUndoEntry? {
        val previous = undoEntries.removeLastOrNull() ?: return null
        redoEntries.addLast(current)
        return previous
    }

    /** Returns the state to restore, or null when there is nothing to redo. */
    fun redo(current: EditorUndoEntry): EditorUndoEntry? {
        val next = redoEntries.removeLastOrNull() ?: return null
        undoEntries.addLast(current)
        return next
    }

    fun clear() {
        undoEntries.clear()
        redoEntries.clear()
    }
}
