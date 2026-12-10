package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Editor hub navigation: every sub-screen has exactly one parent, and the
 * editor is the only root. Pins the back chain EDITOR <- FIND/SYMBOLS/
 * SEARCH/DIAGNOSTICS/COMMANDS so a future screen cannot strand the user
 * with no way back.
 */
class EditorSubScreenTest {

    @Test
    fun `editor has no parent`() {
        assertNull(editorSubScreenParent(EditorSubScreen.EDITOR))
    }

    @Test
    fun `every sub-screen goes back to editor`() {
        assertEquals(EditorSubScreen.EDITOR, editorSubScreenParent(EditorSubScreen.FIND))
        assertEquals(EditorSubScreen.EDITOR, editorSubScreenParent(EditorSubScreen.SYMBOLS))
        assertEquals(EditorSubScreen.EDITOR, editorSubScreenParent(EditorSubScreen.SEARCH))
        assertEquals(EditorSubScreen.EDITOR, editorSubScreenParent(EditorSubScreen.DIAGNOSTICS))
        assertEquals(EditorSubScreen.EDITOR, editorSubScreenParent(EditorSubScreen.COMMANDS))
    }
}
