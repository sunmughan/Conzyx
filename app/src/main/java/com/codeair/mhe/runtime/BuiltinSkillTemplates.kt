package com.codeair.mhe.runtime

/**
 * §7.3–§7.8: the six built-in skill templates shown in the Skills tab.
 * Each template installs a real SKILL.md into the skill registry
 * ([SkillManager.installBuiltinTemplate]), so the agent actually gets
 * the context in its runs via [SkillManager.buildPromptContext] and the
 * skill syncs to the active project's `.agents/skills`.
 *
 * A skill gives the agent context and tools — it never runs code on its
 * own. Every template says honestly what exists today: Agent Teams runs
 * Builder → Tester → Reviewer as sequential phases inside one agent run
 * (Conzyx has no parallel team runs), and Voice Commands covers the
 * exact phrases the voice parser understands.
 */
data class BuiltinSkillTemplate(
    val name: String,
    val description: String,
    val folder: String,
    val access: List<String>,
    val capabilities: List<String>,
    val skillMdContent: String,
    // Detail screen (HTML "Skill detail" phone): a longer lead than
    // [description] when the HTML has one, and the "What it can do"
    // title/subtitle rows. Blank lead falls back to [description];
    // empty rows fall back to [capabilities] as title-only rows.
    val detailLead: String = "",
    val detailCapabilities: List<Pair<String, String>> = emptyList(),
    // Install dialog (HTML "Skill install" phone): a longer lead than
    // [description] when the HTML has one. Blank falls back to [description].
    val installLead: String = "",
)

val BUILTIN_SKILL_TEMPLATES: List<BuiltinSkillTemplate> = listOf(
    BuiltinSkillTemplate(
        name = "github-workflow-engine",
        description = "Read, fix and rerun Actions workflows from chat.",
        folder = "GitHub",
        access = listOf("Project files", "GitHub account (workflows and runs)", "Terminal"),
        // Must match the "What it can do" bullets in skillMdContent below:
        // skillCapabilities() parses those bullets, and the test asserts
        // the two lists are the same.
        capabilities = listOf(
            "List recent workflow runs with `gh run list` and read a run with `gh run view <id> --log`.",
            "Read the failing step from the log and explain it in plain words.",
            "Edit the workflow file under `.github/workflows/` in the project, commit the fix, and rerun with `gh run rerun <id>`.",
            "Check the rerun result with `gh run view <id>`.",
        ),
        // HTML "Skill detail" phone, exact lead and rows.
        detailLead = "Reads failing Actions runs, finds the broken step, patches the workflow file, and reruns it until it passes or hits a real blocker.",
        detailCapabilities = listOf(
            "Read run logs" to "Full job logs, not just the summary",
            "Edit workflow files" to "With a checkpoint saved first",
            "Rerun workflows" to "On the same branch and commit",
        ),
        skillMdContent = """---
name: github-workflow-engine
description: Read, fix and rerun Actions workflows from chat.
---

# GitHub Workflow Engine Skill

Work with GitHub Actions workflows in the linked repository, from chat.

## What it can do

- List recent workflow runs with `gh run list` and read a run with `gh run view <id> --log`.
- Read the failing step from the log and explain it in plain words.
- Edit the workflow file under `.github/workflows/` in the project, commit the fix, and rerun with `gh run rerun <id>`.
- Check the rerun result with `gh run view <id>`.

## Rules

- Only run these commands when a GitHub account is connected in the app; without it, say so instead of failing silently.
- Never rerun a workflow that deploys or publishes without the user asking for the rerun.
- A rerun is a real action on the real repository: report the run id and its result after every rerun.
""",
    ),
    BuiltinSkillTemplate(
        name = "mcp-server-connect",
        description = "Connect MCP servers and use their tools in runs.",
        folder = "Automation",
        access = listOf("MCP servers", "Project files"),
        capabilities = listOf(
            "Install an MCP server from the catalog",
            "Start and stop servers",
            "Use server tools in runs",
            "Ask before a tool that changes things",
        ),
        detailCapabilities = listOf(
            "Install an MCP server" to "From the catalog in the app",
            "Start and stop servers" to "Tools appear in runs when started",
            "Use server tools in runs" to "Read-only tools run without a tap",
            "Ask before a tool that changes things" to "Creating, merging or writing needs your confirm tap",
        ),
        skillMdContent = """---
name: mcp-server-connect
description: Connect MCP servers and use their tools in runs.
---

# MCP Server Connect Skill

Connect Model Context Protocol servers so the agent can use their tools.

## What it can do

- Install a server from the MCP catalog in the app (GitHub, Filesystem, Terminal, Brave Search, Postgres and others).
- Start a server after install; its tools then appear in agent runs.
- Stop a server when it is not needed; its tools disappear right away.
- Remote servers connect over SSE or streamable HTTP with an auth token from the credential store.

## Rules

- Servers run through the Conzyx runtime on the device session, never as raw host processes.
- A tool that changes something (creating, merging, writing) always needs the user's confirm tap first; read-only tools run without it.
- Never paste a server's auth token into chat or into a file.
""",
    ),
    BuiltinSkillTemplate(
        name = "terminal-commands",
        description = "Run, stop and read shell jobs inside a project.",
        folder = "Coding",
        access = listOf("Project terminal", "Project files"),
        capabilities = listOf(
            "Run a shell command in the project",
            "Stop a running job",
            "Read job output",
            "Run build and test commands",
        ),
        detailCapabilities = listOf(
            "Run a command" to "Build, test, lint or git, and read its output",
            "Stop a running job" to "Before starting a different one",
            "Read the last output" to "Of a finished job, to explain a failure",
        ),
        skillMdContent = """---
name: terminal-commands
description: Run, stop and read shell jobs inside a project.
---

# Terminal Commands Skill

Run shell jobs inside the active project and read their output.

## What it can do

- Run a command in the project terminal (build, test, lint, git) and read its output.
- Stop a running job before starting a different one.
- Read the last output of a finished job to explain a failure.

## Rules

- Commands run in the project directory, in the guest runtime.
- Never run a destructive command (delete, force push, reset) without the user asking for it by name.
- If a command hangs, stop it and say so instead of starting a second copy.
""",
    ),
    BuiltinSkillTemplate(
        name = "checkpoint-restore",
        description = "Save full project state and roll back in one tap.",
        folder = "Coding",
        access = listOf("Project files", "Checkpoint storage"),
        capabilities = listOf(
            "Save a full project snapshot",
            "List checkpoints with dates",
            "Roll back in one tap",
            "Restore before a branch switch",
        ),
        // HTML "Skill install" phone, exact lead.
        installLead = "Adds checkpoint save and restore tools to every agent in this project.",
        detailCapabilities = listOf(
            "Save a checkpoint" to "Of the whole project before a risky change",
            "List checkpoints" to "With label, date and file count",
            "Restore a checkpoint" to "The workspace goes back to that snapshot",
            "Save before a branch switch" to "A checkpoint is saved on the current branch first",
        ),
        skillMdContent = """---
name: checkpoint-restore
description: Save full project state and roll back in one tap.
---

# Checkpoint Restore Skill

Save full snapshots of the project and roll back to one when needed.

## What it can do

- Save a checkpoint of the whole project before a risky change.
- List checkpoints with their label, date and file count.
- Restore a checkpoint: the workspace goes back to that snapshot.
- Switching branches saves a checkpoint on the current branch first.

## Rules

- A checkpoint is a full copy of the project files; saving one before every edit is wasteful, so save one per change-set.
- Restoring discards the current workspace state after the checkpoint; say so before restoring.
- Editor saves already save a checkpoint first when a change-set starts.
""",
    ),
    BuiltinSkillTemplate(
        name = "agent-teams",
        description = "Split one task across Builder, Tester and Reviewer.",
        folder = "Coding",
        access = listOf("Project files", "Terminal"),
        capabilities = listOf(
            "Split one task into Builder, Tester and Reviewer phases",
            "Run the phases in order in one agent run",
            "Reviewer checks the Builder output before delivery",
        ),
        detailCapabilities = listOf(
            "Builder" to "Implements the change in the project",
            "Tester" to "Runs the build and the tests and reports what fails",
            "Reviewer" to "Reads the Builder output and test result, then says what still needs fixing",
        ),
        skillMdContent = """---
name: agent-teams
description: Split one task across Builder, Tester and Reviewer.
---

# Agent Teams Skill

Split one task across three roles: Builder, Tester, Reviewer.

## What it can do

- Builder: implement the change in the project.
- Tester: run the build and the tests and report what fails.
- Reviewer: read the Builder output and the test result, then say what still needs fixing.

## Honest limit

Conzyx runs one agent at a time: there are no parallel team runs.
The three roles run as sequential phases inside a single agent run,
in the order Builder, then Tester, then Reviewer. Never claim the
phases ran in parallel or on separate agents.
""",
    ),
    BuiltinSkillTemplate(
        name = "voice-commands",
        description = "Start runs and read status out loud, hands free.",
        folder = "Voice",
        access = listOf("Microphone", "Agent runs"),
        capabilities = listOf(
            "Stop the current task by voice",
            "Resume the session by voice",
            "Open the command center by voice",
            "Read run status out loud",
        ),
        detailCapabilities = listOf(
            "Stop the current task" to "Say \"stop the task\"",
            "Resume the session" to "Say \"resume the session\"",
            "Open the command center" to "Say \"open command center\"",
            "Read run status out loud" to "Say \"show status\"",
        ),
        skillMdContent = """---
name: voice-commands
description: Start runs and read status out loud, hands free.
---

# Voice Commands Skill

Control agent runs by voice, hands free.

## Exact phrases the app understands

- "stop the task": stops the running task.
- "resume the session": resumes the paused session.
- "open command center": opens the command center.
- "show status": reads the current run status out loud.

## Starting a run

There is no "start run" voice phrase. Dictating any other text sends
it as a prompt, and a prompt starts a run. Say the task out loud and
the run starts from the dictation.

## Rules

- Only the four phrases above are commands; anything else is dictation.
- Never claim a phrase works that is not in this list.
""",
    ),
)
