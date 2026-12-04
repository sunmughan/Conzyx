package com.codeair.mhe.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardCommandMapTest {

    @Test
    fun defaultMapHasNoShortcutConflicts() {
        val conflicts = KeyboardCommandMap.findConflicts()
        assertTrue(
            "Conflicting shortcuts: ${conflicts.map { it.map { c -> c.id } }}",
            conflicts.isEmpty(),
        )
    }

    @Test
    fun everyCommandHasIdTitleAndCategory() {
        for (command in KeyboardCommandMap.defaultCommands()) {
            assertTrue(command.id.isNotBlank())
            assertTrue(command.title.isNotBlank())
            assertTrue(command.category.isNotBlank())
        }
    }

    @Test
    fun coreCommandsExistWithShortcuts() {
        val ids = listOf(
            "editor.save",
            "editor.findInFile",
            "editor.findInProject",
            "editor.goToLine",
            "editor.commandPalette",
            "terminal.new",
            "terminal.toggle",
        )
        for (id in ids) {
            val command = KeyboardCommandMap.byId(id)
            assertNotNull("$id missing", command)
            assertNotNull("$id has no shortcut", command?.shortcut)
        }
    }

    @Test
    fun shortcutDisplayNames() {
        val shortcut = KeyShortcut(ctrlOrCmd = true, shift = true, key = "P")
        assertEquals("Ctrl+Shift+P", shortcut.displayName())
        assertEquals("⌘⇧P", shortcut.displayName(useMacSymbols = true))
    }

    @Test
    fun commandsWithoutShortcutsAreStillPaletteAccessible() {
        val noShortcut = KeyboardCommandMap.defaultCommands().filter { it.shortcut == null }
        assertTrue(noShortcut.isNotEmpty())
        // Every command without a shortcut must be touch-accessible (palette/menu).
        assertTrue(noShortcut.all { it.touchAccessible })
    }

    @Test
    fun commandIdForResolvesUndoRedoAndSave() {
        assertEquals("editor.undo", KeyboardCommandMap.commandIdFor(ctrlOrCmd = true, shift = false, alt = false, key = "Z"))
        assertEquals("editor.redo", KeyboardCommandMap.commandIdFor(ctrlOrCmd = true, shift = true, alt = false, key = "Z"))
        assertEquals("editor.save", KeyboardCommandMap.commandIdFor(ctrlOrCmd = true, shift = false, alt = false, key = "S"))
        assertEquals("editor.splitEditor", KeyboardCommandMap.commandIdFor(ctrlOrCmd = true, shift = false, alt = false, key = "\\"))
        assertEquals("editor.findInFile", KeyboardCommandMap.commandIdFor(ctrlOrCmd = true, shift = false, alt = false, key = "F"))
        assertEquals("editor.findInProject", KeyboardCommandMap.commandIdFor(ctrlOrCmd = true, shift = true, alt = false, key = "F"))
    }

    @Test
    fun commandIdForReturnsNullWithoutExactModifierMatch() {
        // Plain Z (no Ctrl) is typing, not undo.
        assertNull(KeyboardCommandMap.commandIdFor(ctrlOrCmd = false, shift = false, alt = false, key = "Z"))
        // Ctrl+Alt+Z is no command.
        assertNull(KeyboardCommandMap.commandIdFor(ctrlOrCmd = true, shift = false, alt = true, key = "Z"))
        // Unknown key.
        assertNull(KeyboardCommandMap.commandIdFor(ctrlOrCmd = true, shift = false, alt = false, key = "Q"))
    }
}
