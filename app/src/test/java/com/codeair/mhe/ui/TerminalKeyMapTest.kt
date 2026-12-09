package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalKeyMapTest {

    @Test
    fun deleteCharAtCursorRemovesCharAtCursor() {
        assertEquals("ac" to 1, deleteCharAtCursor("abc", 1))
        assertEquals("abc" to 3, deleteCharAtCursor("abc", 3))
        assertEquals("" to 0, deleteCharAtCursor("", 0))
    }

    @Test
    fun reverseHistorySearchFindsPreviousMatch() {
        val history = listOf("ls", "npm test", "npm run build")
        assertEquals(2, reverseHistorySearch(history, "npm", -1))
        assertEquals(1, reverseHistorySearch(history, "npm", 2))
        assertNull(reverseHistorySearch(history, "npm", 1))
        assertNull(reverseHistorySearch(history, "zzz", -1))
        assertNull(reverseHistorySearch(emptyList(), "npm", -1))
    }

    @Test
    fun completeCommandCompletesSingleMatch() {
        val history = listOf("npm run test", "npm run build")
        assertEquals("npm run test", completeCommand("npm run t", 9, history, listOf("ls -la")))
        assertNull(completeCommand("xyz", 3, history, listOf("ls -la")))
        assertNull(completeCommand("", 0, history, listOf("ls -la")))
    }

    @Test
    fun completeCommandCompletesToCommonPrefixForSeveralMatches() {
        val history = listOf("npm run test", "npm run build")
        assertEquals("npm run ", completeCommand("npm r", 5, history, emptyList()))
    }

    @Test
    fun formatTerminalLogHasTimestampCommandAndExitCode() {
        val lines = listOf(
            TerminalOutputLine(command = "npm test", output = "42 passed", exitCode = 0, startedAtMillis = 1_700_000_000_000L),
            TerminalOutputLine(command = "npm run build", output = "", exitCode = 1, startedAtMillis = null),
        )
        val log = formatTerminalLog(lines)
        assertTrue(log.contains("\$ npm test"))
        assertTrue(log.contains("42 passed"))
        assertTrue(log.contains("Exit code 0"))
        assertTrue(log.contains("\$ npm run build"))
        assertTrue(log.contains("Exit code 1"))
        assertTrue(Regex("\\d{2}:\\d{2}:\\d{2}").containsMatchIn(log))
    }

    @Test
    fun formatTerminalLogTimeIsEmptyWithoutTimestamp() {
        assertEquals("", formatTerminalLogTime(null))
        assertTrue(Regex("\\d{2}:\\d{2}:\\d{2}").matches(formatTerminalLogTime(1_700_000_000_000L)))
    }
}
