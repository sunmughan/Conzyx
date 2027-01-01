package com.codeair.mhe.ui

import androidx.compose.ui.graphics.Color
import com.codeair.mhe.model.ActivityItem
import com.codeair.mhe.model.ChatAttachment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Papa reference design 1 Jan 2027: one line one step, Thought blue,
 * Run orange terminal, Find files yellow search, Read green file,
 * Workspace teal cloud, attachment card with bottom sheet preview.
 */
class ChatActivityDesignTest {

    @Test
    fun `each step is its own row with reference labels`() {
        val groups = groupActivityItems(
            listOf(
                ActivityItem("Think", "planning"),
                ActivityItem("Running Bash", "ls -la", isCommand = true),
                ActivityItem("Running Glob", "skills/**/*.md"),
                ActivityItem("Running Read", "skills/study-a-video.md"),
                ActivityItem("Workspace", "ready"),
            ),
        )
        assertEquals(
            listOf("Thought", "Run", "Find files", "Read", "Workspace"),
            groups.map { it.label },
        )
    }

    @Test
    fun `back to back thought merges but tools never merge`() {
        val groups = groupActivityItems(
            listOf(
                ActivityItem("Think", "one"),
                ActivityItem("Think", "two"),
                ActivityItem("Running Bash", "ls", isCommand = true),
                ActivityItem("Running Bash", "pwd", isCommand = true),
            ),
        )
        assertEquals(3, groups.size)
        assertEquals(2, groups[0].items.size)
    }

    @Test
    fun `reference icon colours`() {
        assertEquals(Color(0xFF38BDF8), activityItemColor(ActivityItem("Think", "")))
        assertEquals(
            Color(0xFFF59E0B),
            activityItemColor(ActivityItem("Running Bash", "ls", isCommand = true)),
        )
        assertEquals(
            Color(0xFFFACC15),
            activityItemColor(ActivityItem("Running Glob", "*.md")),
        )
        assertEquals(
            Color(0xFF34D399),
            activityItemColor(ActivityItem("Running Read", "a.md")),
        )
        assertEquals(Color(0xFF2DD4BF), activityKindColor(ActivityKind.WORKSPACE))
    }

    @Test
    fun `attachment extension label and preview gate`() {
        val md = ChatAttachment(
            displayName = "script-01-dosa-v2.md",
            relativePath = "attachments/x/script-01-dosa-v2.md",
            mimeType = "text/markdown",
            sizeBytes = 2048,
        )
        assertEquals("MD", attachmentExtensionLabel(md))
        assertTrue(isPreviewableText(md))
        val zip = md.copy(displayName = "patch.zip", mimeType = "application/zip")
        assertEquals("ZIP", attachmentExtensionLabel(zip))
        assertFalse(isPreviewableText(zip))
    }

    @Test
    fun `ran tools summary line`() {
        val summary = activitySummary(
            listOf(
                ActivityItem("Think", "planning"),
                ActivityItem("Running Bash", "ls", isCommand = true),
                ActivityItem("Running Bash", "pwd", isCommand = true),
                ActivityItem("Running Read", "a.md"),
                ActivityItem("Running Glob", "*.md"),
            ),
        )
        assertEquals("Ran tools, ran 2 commands, read 1 file, found files", summary)
    }

    @Test
    fun `work duration format`() {
        assertEquals("45s", formatWorkDuration(45))
        assertEquals("1m 35s", formatWorkDuration(95))
        assertEquals("1h 2m", formatWorkDuration(3720))
    }
}
