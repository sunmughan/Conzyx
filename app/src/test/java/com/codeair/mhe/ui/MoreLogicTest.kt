package com.codeair.mhe.ui

import com.codeair.mhe.model.Project
import com.codeair.mhe.model.ProjectChat
import com.codeair.mhe.model.RoadmapStep
import com.codeair.mhe.model.StepStatus
import com.codeair.mhe.runtime.SkillInfo
import com.codeair.mhe.security.AuditDecision
import com.codeair.mhe.security.PermissionCategory
import com.codeair.mhe.security.SecurityAuditEntry
import com.codeair.mhe.workspace.SearchMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoreLogicTest {

    private fun project(name: String) = Project(name = name, description = "", language = "Kotlin")

    @Test
    fun `groupMoreSearch filters each group by query and counts content hits`() {
        val groups = groupMoreSearch(
            query = "checkpoint",
            projects = listOf(project("Conzyx Checkpoints"), project("Other App")),
            chats = listOf(ProjectChat(title = "Restore checkpoint 18"), ProjectChat(title = "Hello")),
            fileMatches = listOf(
                SearchMatch("a.kt", 1, "checkpoint", 0, 10, "checkpoint"),
                SearchMatch("b.kt", 2, "checkpoint", 0, 10, "checkpoint"),
            ),
            skills = listOf(
                SkillInfo("Checkpoint Restore", "restores", "local", 0L, "/x"),
                SkillInfo("Other", "unrelated", "local", 0L, "/y"),
            ),
        )
        assertEquals(listOf("Conzyx Checkpoints"), groups.projects.map { it.name })
        assertEquals(listOf("Restore checkpoint 18"), groups.chats.map { it.title })
        assertEquals(2, groups.files.size)
        assertEquals(listOf("Checkpoint Restore"), groups.skills.map { it.name })
        assertEquals(2, groups.contentHits)
    }

    @Test
    fun `groupMoreSearch blank query returns empty groups`() {
        val groups = groupMoreSearch(
            query = "  ",
            projects = listOf(project("Conzyx")),
            chats = emptyList(),
            fileMatches = listOf(SearchMatch("a.kt", 1, "x", 0, 1, "x")),
            skills = emptyList(),
        )
        assertTrue(groups.projects.isEmpty())
        assertEquals(0, groups.contentHits)
    }

    @Test
    fun `offlineBundleSteps reports real file count and honest pending checks`() {
        val steps = offlineBundleSteps(
            fileCount = 1248,
            offlineBundlesBakedIn = true,
            runtimeSetupComplete = true,
        )
        assertEquals(BundleStepState.DONE, steps[0].state)
        assertEquals("1,248 files, done", steps[0].detail)
        assertEquals(BundleStepState.DONE, steps[1].state)
        assertEquals(BundleStepState.PENDING, steps[2].state)
        assertEquals("No offline check run recorded yet", steps[2].detail)
        assertEquals(BundleStepState.PENDING, steps[3].state)
        assertEquals("No report saved yet", steps[3].detail)
    }

    @Test
    fun `offlineBundleSteps with no project leaves step one pending`() {
        val steps = offlineBundleSteps(
            fileCount = null,
            offlineBundlesBakedIn = true,
            runtimeSetupComplete = false,
        )
        assertEquals(BundleStepState.PENDING, steps[0].state)
        assertEquals(BundleStepState.IN_PROGRESS, steps[1].state)
    }

    @Test
    fun `groupRunUpdates groups when on and lists when off`() {
        val updates = listOf(
            RunStepUpdate("Step one", true),
            RunStepUpdate("Step two", false),
        )
        assertEquals(listOf("1 of 2 step updates grouped into this one alert"), groupRunUpdates(updates, true))
        assertEquals(listOf("Step one", "Step two"), groupRunUpdates(updates, false))
        assertTrue(groupRunUpdates(emptyList(), true).isEmpty())
    }

    @Test
    fun `runStepUpdatesFromRoadmap marks completed steps done`() {
        val updates = runStepUpdatesFromRoadmap(
            listOf(
                RoadmapStep(title = "Fix", status = StepStatus.COMPLETED),
                RoadmapStep(title = "Test", status = StepStatus.PENDING),
            ),
        )
        assertEquals(listOf(true, false), updates.map { it.done })
    }

    @Test
    fun `gatewayRows uses real audit entries and honest empty states`() {
        val entries = listOf(
            SecurityAuditEntry(
                category = PermissionCategory.FILE_WRITE,
                action = "GATEWAY_ALLOWED",
                target = "File write: notes.txt",
                decision = AuditDecision.ALLOWED,
                reason = "Allowed by policy",
            ),
            SecurityAuditEntry(
                category = PermissionCategory.SHELL_EXEC,
                action = "GATEWAY_BLOCKED_DANGEROUS",
                target = "Shell exec: rm -rf /",
                decision = AuditDecision.BLOCKED_DANGEROUS,
                reason = "Blocked critical dangerous command",
            ),
        )
        val rows = gatewayRows(entries, secretRedacted = true)
        assertEquals("Pass", rows[0].verdict)
        assertEquals("Blocked", rows[1].verdict)
        assertEquals("Blocked", rows[2].verdict)
        assertEquals("Blocked, keys are never printed", rows[2].detail)
    }

    @Test
    fun `gatewayRows with no entries says not checked yet`() {
        val rows = gatewayRows(emptyList(), secretRedacted = false)
        assertTrue(rows.all { it.verdict == "Not checked yet" })
        assertEquals("No file edits checked yet", rows[0].detail)
    }

    @Test
    fun `secretRedactionSelfCheck really redacts a fake key`() {
        assertTrue(secretRedactionSelfCheck())
    }

    @Test
    fun `relativeTimeLabel formats minutes and hours`() {
        val now = 1_700_000_000_000L
        assertEquals("12 min ago", relativeTimeLabel(now, now - 12 * 60 * 1000))
        assertEquals("just now", relativeTimeLabel(now, now))
        assertEquals("2 hr ago", relativeTimeLabel(now, now - 2 * 60 * 60 * 1000))
    }
}
