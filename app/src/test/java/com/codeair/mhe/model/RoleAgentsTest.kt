package com.codeair.mhe.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoleAgentsTest {

    @Test
    fun builtinRolesHaveExactNamesAndDescriptions() {
        val roles = builtinRoleAgents()
        assertEquals(5, roles.size)
        assertEquals("Builder", roles[0].name)
        assertEquals("Writes code, runs tests, commits", roles[0].description)
        assertEquals("Reviewer", roles[1].name)
        assertEquals("Checks diffs, flags risky changes", roles[1].description)
        assertEquals("Tester", roles[2].name)
        assertEquals("Runs workflows and terminal checks", roles[2].description)
        assertEquals("Docs", roles[3].name)
        assertEquals("Updates README and changelogs", roles[3].description)
        assertEquals("Meta Ops", roles[4].name)
        assertEquals("Runs bridge checks and posting order", roles[4].description)
    }

    @Test
    fun roleRunPromptPutsInstructionsFirstThenTask() {
        val role = builtinRoleAgents().first { it.id == "builder" }
        val prompt = roleRunPrompt(role, "Add the list UI")
        assertTrue(prompt.startsWith(role.instructions))
        assertTrue(prompt.contains("Task: Add the list UI"))
    }

    @Test
    fun filterRoleAgentsMatchesNameOrDescription() {
        val roles = builtinRoleAgents()
        assertEquals(listOf("Builder"), filterRoleAgents(roles, "build").map { it.name })
        assertEquals(listOf("Docs"), filterRoleAgents(roles, "changelog").map { it.name })
        assertEquals(5, filterRoleAgents(roles, "").size)
        assertEquals(0, filterRoleAgents(roles, "zzz").size)
    }

    @Test
    fun roleToolsOnlyClaimWhatIsReallyAvailable() {
        assertEquals(
            listOf(RoleTool.TERMINAL, RoleTool.FILE_EDITOR, RoleTool.CHECKPOINTS),
            roleToolsFor(githubConnected = false, mcpServerEnabled = false),
        )
        assertEquals(
            listOf(RoleTool.TERMINAL, RoleTool.FILE_EDITOR, RoleTool.CHECKPOINTS, RoleTool.GITHUB, RoleTool.MCP_TOOLS),
            roleToolsFor(githubConnected = true, mcpServerEnabled = true),
        )
    }

    @Test
    fun customRoleJsonRoundTrip() {
        val role = newCustomRoleAgent("Release Manager", "Cuts releases", AgentKind.CODEX, "Cut the release.")
        val restored = customRoleAgentsFromJson(customRoleAgentsToJson(listOf(role)))
        assertEquals(1, restored.size)
        assertEquals("Release Manager", restored[0].name)
        assertEquals(AgentKind.CODEX, restored[0].provider)
        assertEquals("Cut the release.", restored[0].instructions)
        assertTrue(restored[0].custom)
        assertEquals(emptyList<RoleAgent>(), customRoleAgentsFromJson(""))
        assertEquals(emptyList<RoleAgent>(), customRoleAgentsFromJson("not json"))
    }

    @Test
    fun teamRunsBuilderTesterReviewerInOrder() {
        assertEquals(
            listOf("builder", "tester", "reviewer"),
            teamRoleOrder().map { it.id },
        )
        var team = startTeamRun("Ship the list UI", nowMillis = 1000L)
        assertTrue(team.active)
        assertEquals(listOf("builder", "tester", "reviewer"), team.steps.map { it.roleId })
        assertTrue(team.steps.all { it.status == TeamStepStatus.QUEUED })

        team = teamStepStarted(team, "builder", "s1", 2000L)
        assertEquals(TeamStepStatus.LIVE, team.steps[0].status)
        assertEquals("s1", team.currentSessionId)

        team = teamStepSettled(team, "s1", true, "Finished", 3000L)
        assertEquals(TeamStepStatus.DONE, team.steps[0].status)
        assertTrue(team.active)

        team = teamStepStarted(team, "tester", "s2", 4000L)
        assertEquals(TeamStepStatus.DONE, team.steps[0].status)
        assertEquals(TeamStepStatus.LIVE, team.steps[1].status)

        team = teamStepSettled(team, "s2", true, "Finished", 5000L)
        team = teamStepStarted(team, "reviewer", "s3", 6000L)
        team = teamStepSettled(team, "s3", true, "Finished", 7000L)
        assertTrue(team.steps.all { it.status == TeamStepStatus.DONE })
        assertEquals(7000L, team.finishedAtMillis)
        assertFalse(team.active)
    }

    @Test
    fun teamSettleIgnoresForeignSessions() {
        var team = startTeamRun("Task", nowMillis = 1000L)
        team = teamStepStarted(team, "builder", "s1", 2000L)
        val untouched = teamStepSettled(team, "other-session", true, "Finished", 3000L)
        assertEquals(team, untouched)
    }

    @Test
    fun teamFailureSkipsRemainingSteps() {
        var team = startTeamRun("Task", nowMillis = 1000L)
        team = teamStepStarted(team, "builder", "s1", 2000L)
        team = teamStepSettled(team, "s1", false, "Tests failed", 3000L)
        assertEquals(TeamStepStatus.FAILED, team.steps[0].status)
        assertEquals(TeamStepStatus.SKIPPED, team.steps[1].status)
        assertEquals(TeamStepStatus.SKIPPED, team.steps[2].status)
        assertNotNull(team.finishedAtMillis)
    }

    @Test
    fun teamStoppedSkipsLiveAndQueuedSteps() {
        var team = startTeamRun("Task", nowMillis = 1000L)
        team = teamStepStarted(team, "builder", "s1", 2000L)
        team = teamStopped(team, 3000L)
        assertTrue(team.steps.all { it.status == TeamStepStatus.SKIPPED })
        assertEquals(3000L, team.finishedAtMillis)
        assertNull(team.currentSessionId)
    }
}
