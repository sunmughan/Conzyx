package com.codeair.mhe.ui

import com.codeair.mhe.model.ActivityItem
import com.codeair.mhe.network.GitHubWorkflowRun
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeDrawerGapsTest {

    @Test
    fun `formatDailyHours matches the badge shape`() {
        assertEquals("0 min", formatDailyHours(0L))
        assertEquals("25 min", formatDailyHours(25 * 60_000L))
        assertEquals("4 hrs", formatDailyHours(4 * 3_600_000L))
        assertEquals("1h 22m", formatDailyHours(82 * 60_000L))
    }

    @Test
    fun `relativeTimeAgo matches the recents shape`() {
        val now = 1_770_000_000_000L
        assertEquals("just now", relativeTimeAgo(now - 10_000L, now))
        assertEquals("12 min ago", relativeTimeAgo(now - 12 * 60_000L, now))
        assertEquals("1 hr ago", relativeTimeAgo(now - 60 * 60_000L, now))
        assertEquals("yesterday", relativeTimeAgo(now - 25 * 3_600_000L, now))
    }

    @Test
    fun `summarizeLiveTrace pulls thought tools and files from real items`() {
        val items = listOf(
            ActivityItem("Think", "The build job fails on the test step. I will read the workflow file.", true),
            ActivityItem("Running Read", ".github/workflows/build.yml", true),
            ActivityItem("Read completed", ".github/workflows/build.yml, package.json, src/app.ts", true),
            ActivityItem("Running Bash", "npm test", true),
            ActivityItem("Bash completed", "npm test", true),
            ActivityItem("Running Edit", "src/app.ts", true),
            ActivityItem("Edit completed", "src/app.ts", true),
            ActivityItem("Files changed", "src/app.ts, package.json", true),
            ActivityItem("Task completed", "Claude Code finished successfully in 33s", true),
        )
        val summary = summarizeLiveTrace(items)
        assertTrue(summary.thought!!.startsWith("The build job fails"))
        assertEquals(listOf("File read", "Terminal", "File edit"), summary.tools)
        assertEquals(
            listOf(".github/workflows/build.yml", "package.json", "src/app.ts"),
            summary.readFiles,
        )
        assertTrue(summary.allToolsCompleted)
    }

    @Test
    fun `summarizeLiveTrace adds GitHub Actions only when a workflow is mentioned`() {
        val plain = summarizeLiveTrace(listOf(ActivityItem("Bash completed", "ls", true)))
        assertFalse(plain.tools.contains("GitHub Actions"))
        val withWorkflow = summarizeLiveTrace(
            listOf(ActivityItem("Bash completed", "gh run list --workflow build.yml", true)),
        )
        assertTrue(withWorkflow.tools.contains("GitHub Actions"))
        assertTrue(withWorkflow.tools.contains("Terminal"))
    }

    @Test
    fun `summarizeLiveTrace hides the summary when nothing ran`() {
        val summary = summarizeLiveTrace(listOf(ActivityItem("Think", "Planning.", true)))
        assertTrue(summary.tools.isEmpty())
        assertTrue(summary.readFiles.isEmpty())
        assertFalse(summary.allToolsCompleted)
    }

    @Test
    fun `workflowRunElapsed uses the real run timestamps`() {
        val run = GitHubWorkflowRun(
            id = 1L, name = "Build", status = "completed", conclusion = "success",
            htmlUrl = "", headBranch = "main", event = "push",
            createdAt = "2026-12-10T09:00:00Z", runNumber = 1842,
            updatedAt = "2026-12-10T09:01:12Z",
        )
        assertEquals("1m 12s", workflowRunElapsed(run))
    }

    @Test
    fun `latestWorkflowRunForTask ignores runs from before the task`() {
        val old = GitHubWorkflowRun(
            id = 1L, name = "Build", status = "completed", conclusion = "success",
            htmlUrl = "", headBranch = "main", event = "push",
            createdAt = "2026-12-10T08:00:00Z", runNumber = 1841,
        )
        val fresh = GitHubWorkflowRun(
            id = 2L, name = "Build", status = "in_progress", conclusion = null,
            htmlUrl = "", headBranch = "main", event = "push",
            createdAt = "2026-12-10T09:00:30Z", runNumber = 1842,
        )
        val start = parseIsoMillis("2026-12-10T08:30:00Z")!! // after 08:00, before 09:00:30
        assertEquals(1842, latestWorkflowRunForTask(listOf(fresh, old), start)?.runNumber)
        assertNull(latestWorkflowRunForTask(listOf(old), start))
        assertNull(latestWorkflowRunForTask(listOf(fresh), null))
    }

    @Test
    fun `daily usage session math counts only foreground time`() {
        assertEquals(0L, DailyUsageStore.sessionMillis(null, 1_000L))
        assertEquals(90_000L, DailyUsageStore.sessionMillis(1_000L, 91_000L))
        assertEquals(0L, DailyUsageStore.sessionMillis(91_000L, 1_000L))
    }
}
