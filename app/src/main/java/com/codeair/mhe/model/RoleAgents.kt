package com.codeair.mhe.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Role agents (HTML §4): named presets over the real runtime providers.
 * A role is NOT a separate engine — it runs on a real [AgentKind]
 * provider with role instructions prepended to the task prompt.
 * [provider] null means "the active provider at run time".
 */
enum class RoleTool(val label: String) {
    TERMINAL("Terminal"),
    GITHUB("GitHub"),
    FILE_EDITOR("File editor"),
    MCP_TOOLS("MCP tools"),
    CHECKPOINTS("Checkpoints"),
}

data class RoleAgent(
    val id: String,
    val name: String,
    val initial: String,
    val description: String,
    /** Null = runs on the active provider. Custom roles store an explicit provider. */
    val provider: AgentKind? = null,
    val instructions: String,
    val custom: Boolean = false,
)

fun builtinRoleAgents(): List<RoleAgent> = listOf(
    RoleAgent(
        id = "builder",
        name = "Builder",
        initial = "B",
        description = "Writes code, runs tests, commits",
        instructions = "You are the Builder. Write the code, run the tests, and commit the change. " +
            "Save a checkpoint before every edit. Do not push to main without a passing workflow run.",
    ),
    RoleAgent(
        id = "reviewer",
        name = "Reviewer",
        initial = "R",
        description = "Checks diffs, flags risky changes",
        instructions = "You are the Reviewer. Read the diff of the last change, flag risky changes, " +
            "and say exactly what must change before it can be committed. Do not edit files yourself.",
    ),
    RoleAgent(
        id = "tester",
        name = "Tester",
        initial = "T",
        description = "Runs workflows and terminal checks",
        instructions = "You are the Tester. Run the project's workflows and terminal checks on a copy " +
            "of the current state, report pass or fail per check, and never commit.",
    ),
    RoleAgent(
        id = "docs",
        name = "Docs",
        initial = "D",
        description = "Updates README and changelogs",
        instructions = "You are the Docs writer. Update the README and changelog to match the code " +
            "that is actually in the repo. Do not change code or tests.",
    ),
    RoleAgent(
        id = "meta-ops",
        name = "Meta Ops",
        initial = "M",
        description = "Runs bridge checks and posting order",
        instructions = "You are Meta Ops. Run the Meta bridge checks and verify the posting order " +
            "before anything is posted. Report each check as pass or fail; do not post anything yourself.",
    ),
)

/** The prompt a role run actually sends: role instructions first, then the task. */
fun roleRunPrompt(role: RoleAgent, task: String): String =
    "${role.instructions}\n\nTask: ${task.trim().ifBlank { "Review this project and do your role's job on it." }}"

/** Tools a provider really has, from live state only — never claimed blindly. */
fun roleToolsFor(
    githubConnected: Boolean,
    mcpServerEnabled: Boolean,
): List<RoleTool> = buildList {
    add(RoleTool.TERMINAL)
    add(RoleTool.FILE_EDITOR)
    add(RoleTool.CHECKPOINTS)
    if (githubConnected) add(RoleTool.GITHUB)
    if (mcpServerEnabled) add(RoleTool.MCP_TOOLS)
}

/** Filter roles by the search query (name or description); blank query keeps all. */
fun filterRoleAgents(roles: List<RoleAgent>, query: String): List<RoleAgent> {
    val q = query.trim()
    if (q.isBlank()) return roles
    return roles.filter { it.name.contains(q, ignoreCase = true) || it.description.contains(q, ignoreCase = true) }
}

fun resolveRoleAgent(id: String, roles: List<RoleAgent>): RoleAgent? =
    roles.firstOrNull { it.id == id }

/** Custom roles persist as a small JSON array in SharedPreferences. */
fun customRoleAgentsToJson(roles: List<RoleAgent>): String {
    val arr = JSONArray()
    roles.filter { it.custom }.forEach { role ->
        arr.put(JSONObject().apply {
            put("id", role.id)
            put("name", role.name)
            put("description", role.description)
            put("provider", role.provider?.name ?: "")
            put("instructions", role.instructions)
        })
    }
    return arr.toString()
}

fun customRoleAgentsFromJson(json: String): List<RoleAgent> {
    if (json.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val obj = arr.getJSONObject(i)
                val providerName = obj.optString("provider", "")
                RoleAgent(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    initial = obj.getString("name").firstOrNull()?.uppercase() ?: "?",
                    description = obj.optString("description", ""),
                    provider = providerName.takeIf { it.isNotBlank() }?.let { AgentKind.valueOf(it) },
                    instructions = obj.optString("instructions", ""),
                    custom = true,
                )
            }.getOrNull()
        }
    }.getOrDefault(emptyList())
}

fun newCustomRoleAgent(name: String, description: String, provider: AgentKind?, instructions: String): RoleAgent =
    RoleAgent(
        id = "custom-${UUID.randomUUID()}",
        name = name.trim(),
        initial = name.trim().firstOrNull()?.uppercase() ?: "?",
        description = description.trim().ifBlank { "Custom role" },
        provider = provider,
        instructions = instructions.trim().ifBlank { "You are ${name.trim()}. Do the task the user describes." },
        custom = true,
    )

// ---- Team execution (HTML §4.19–4.22) ----

/** Team steps run in this order, one after another, on the same repo and checkpoint. */
fun teamRoleOrder(): List<RoleAgent> {
    val byId = builtinRoleAgents().associateBy { it.id }
    return listOfNotNull(byId["builder"], byId["tester"], byId["reviewer"])
}

enum class TeamStepStatus { QUEUED, LIVE, DONE, SKIPPED, FAILED }

data class TeamStep(
    val roleId: String,
    val status: TeamStepStatus = TeamStepStatus.QUEUED,
    /** Real detail for the step, e.g. "Running restore test, step 2 of 3". */
    val detail: String = "",
)

data class TeamLogEntry(val timeMillis: Long, val text: String)

data class TeamRunState(
    val task: String,
    val steps: List<TeamStep>,
    val log: List<TeamLogEntry> = emptyList(),
    val startedAtMillis: Long = System.currentTimeMillis(),
    /** Session id of the step currently running; null when no step is live. */
    val currentSessionId: String? = null,
    val finishedAtMillis: Long? = null,
) {
    val active: Boolean get() = finishedAtMillis == null
    val liveStep: TeamStep? get() = steps.firstOrNull { it.status == TeamStepStatus.LIVE }
}

fun startTeamRun(task: String, nowMillis: Long = System.currentTimeMillis()): TeamRunState =
    TeamRunState(
        task = task,
        steps = teamRoleOrder().map { TeamStep(roleId = it.id) },
        log = listOf(TeamLogEntry(nowMillis, "Team started: $task")),
        startedAtMillis = nowMillis,
    )

/** A team step started: the previous live step finished cleanly, this one goes live. Pure. */
fun teamStepStarted(team: TeamRunState, roleId: String, sessionId: String, nowMillis: Long): TeamRunState {
    val roleName = resolveRoleAgent(roleId, builtinRoleAgents())?.name ?: roleId
    val updated = team.steps.map { step ->
        when {
            step.roleId == roleId -> step.copy(status = TeamStepStatus.LIVE, detail = "Running")
            step.status == TeamStepStatus.LIVE -> step.copy(status = TeamStepStatus.DONE, detail = "Finished")
            else -> step
        }
    }
    return team.copy(
        steps = updated,
        log = team.log + TeamLogEntry(nowMillis, "$roleName started"),
        currentSessionId = sessionId,
    )
}

/**
 * A team step settled without a next step starting (last step, or a failure).
 * Pure; no-ops when the session is not the team's live step.
 */
fun teamStepSettled(team: TeamRunState, sessionId: String, success: Boolean, detail: String, nowMillis: Long): TeamRunState {
    if (team.currentSessionId != sessionId) return team
    val live = team.liveStep ?: return team
    val roleName = resolveRoleAgent(live.roleId, builtinRoleAgents())?.name ?: live.roleId
    return if (success) {
        val updated = team.steps.map { if (it.roleId == live.roleId) it.copy(status = TeamStepStatus.DONE, detail = detail) else it }
        val allDone = updated.all { it.status == TeamStepStatus.DONE || it.status == TeamStepStatus.SKIPPED }
        team.copy(
            steps = updated,
            log = team.log + TeamLogEntry(nowMillis, "$roleName finished"),
            currentSessionId = null,
            finishedAtMillis = if (allDone) nowMillis else team.finishedAtMillis,
        )
    } else {
        val updated = team.steps.map { step ->
            when {
                step.roleId == live.roleId -> step.copy(status = TeamStepStatus.FAILED, detail = detail)
                step.status == TeamStepStatus.QUEUED -> step.copy(status = TeamStepStatus.SKIPPED, detail = "Not needed — team stopped")
                else -> step
            }
        }
        team.copy(
            steps = updated,
            log = team.log + TeamLogEntry(nowMillis, "$roleName failed: $detail"),
            currentSessionId = null,
            finishedAtMillis = nowMillis,
        )
    }
}

/** The team was stopped by the user: live and queued steps are skipped, never faked as done. Pure. */
fun teamStopped(team: TeamRunState, nowMillis: Long): TeamRunState {
    val updated = team.steps.map { step ->
        when (step.status) {
            TeamStepStatus.LIVE, TeamStepStatus.QUEUED ->
                step.copy(status = TeamStepStatus.SKIPPED, detail = "Stopped by user")
            else -> step
        }
    }
    return team.copy(
        steps = updated,
        log = team.log + TeamLogEntry(nowMillis, "Team stopped by user"),
        currentSessionId = null,
        finishedAtMillis = nowMillis,
    )
}

/** "HH:mm" for team log lines. */
fun formatTeamLogTime(timeMillis: Long): String {
    val sdf = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(timeMillis))
}
