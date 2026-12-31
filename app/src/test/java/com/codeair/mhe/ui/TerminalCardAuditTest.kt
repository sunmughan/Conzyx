package com.codeair.mhe.ui

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Chat screen terminal card header stays one line with a long cwd.
 * Regression 31 Dec 2026: path /workspace/swift-ramanujan squeezed
 * Close to one letter per line, vertical wrap, row height bloated.
 */
class TerminalCardAuditTest {

    @Test
    fun `terminal card header path ellipsizes close stays one line`() {
        val source = File(
            "src/main/java/com/codeair/mhe/ui/TerminalScreen.kt",
        ).readText()
        val start = source.indexOf("fun EmbeddedTerminalPanel(")
        val header = source.substring(start, source.indexOf("if (expanded) {", start))

        // Path gets only leftover width, one line, ellipsis.
        assertTrue(header.contains("modifier = Modifier.weight(1f),"))
        assertTrue(header.contains("overflow = TextOverflow.Ellipsis"))
        // No spacer competing for width before the path.
        assertFalse(header.contains("Spacer(Modifier.weight(1f))"))
        // Close/Open intrinsic one line, never vertical wrap.
        val close = header.substring(header.indexOf("if (expanded) \"Close\""))
        assertTrue(close.contains("maxLines = 1"))
        assertTrue(close.contains("softWrap = false"))
        // Terminal and status labels one line too.
        assertTrue(header.split("softWrap = false").size >= 6)
    }
}
