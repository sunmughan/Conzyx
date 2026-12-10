package com.codeair.mhe.ui

import com.codeair.mhe.mcp.McpServerInfo
import java.io.File
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/** Which blueprint provider the user picked on the setup screen. */
enum class BlueprintProviderChoice {
    CONZYX_AGENT,
    WITH_GITHUB_MCP,
    NONE,
}

/** The real inputs that produced a generated blueprint. */
data class BlueprintInput(
    val goal: String,
    val projectName: String,
    val branch: String,
    val providerLabel: String,
)

/** A generated blueprint together with the inputs that produced it. Null means none yet. */
data class BlueprintGeneration(
    val input: BlueprintInput,
    val steps: List<String>,
)

/** What the plan generator knows about the real project. */
data class BlueprintProjectStructure(
    val screenFiles: List<String> = emptyList(),
    val checkpointFiles: List<String> = emptyList(),
    val workflowFiles: List<String> = emptyList(),
    val testFiles: List<String> = emptyList(),
    /** Total snapshots in the project checkpoint store; 0 when none exist. */
    val checkpointCount: Int = 0,
)

/** Display label for a picked provider, matching the generated-output screen. */
fun blueprintProviderLabel(choice: BlueprintProviderChoice): String = when (choice) {
    BlueprintProviderChoice.CONZYX_AGENT -> "Conzyx Agent"
    BlueprintProviderChoice.WITH_GITHUB_MCP -> "Conzyx Agent with GitHub MCP"
    BlueprintProviderChoice.NONE -> "No provider"
}

/**
 * A GitHub MCP server counts as available when installed and enabled.
 * Template installs keep the global id "github"; project installs get
 * the scoped id "github::<projectId>".
 */
fun isGitHubMcpAvailable(servers: List<McpServerInfo>): Boolean =
    servers.any { (it.id == "github" || it.id.startsWith("github::")) && it.enabled }

/**
 * Builds the numbered plan for a goal from the real project structure.
 * Same shape as the design example (build -> wire -> test -> run workflow
 * -> report), but every step is derived from the typed goal and the files
 * actually found in the project — never the example text pasted in.
 */
fun generateBlueprintPlan(
    goal: String,
    projectName: String,
    branch: String,
    structure: BlueprintProjectStructure = BlueprintProjectStructure(),
): List<String> {
    val cleanGoal = goal.trim().trimEnd('.').trim()
    if (cleanGoal.isBlank()) return emptyList()
    val lower = cleanGoal.lowercase(Locale.ROOT)
    val words = lower.split(Regex("\\s+"))
    val isScreen = "screen" in words
    val mentionsCheckpoint = "checkpoint" in lower || "restore" in lower
    val relevant = relevantFiles(cleanGoal, structure.screenFiles + structure.checkpointFiles + structure.testFiles)

    // 1. Build: a screen goal names its screen and file; anything else
    // names the goal and the closest real file, or the project itself.
    val buildStep = if (isScreen) {
        val title = screenTitleFromGoal(cleanGoal)
        val fileName = screenFileName(title)
        val existing = structure.screenFiles.firstOrNull { it.contains(fileName.removeSuffix(".kt"), ignoreCase = true) }
        val detail = when {
            mentionsCheckpoint -> " with list and restore action"
            "list" in words -> " with a list"
            else -> ""
        }
        if (existing != null) "Update the $title screen$detail."
        else "Add $title screen$detail."
    } else {
        val target = relevant.firstOrNull()
            ?: "$projectName${if (branch.isNotBlank()) ", $branch branch" else ""}"
        "$cleanGoal ($target)."
    }

    // 2. Wire: checkpoint goals wire into the real snapshot format
    // (one meta.json per snapshot); anything else wires into the closest
    // real file, or the app navigation and state when there is none.
    val wireStep = when {
        // The latest checkpoint is the Nth snapshot, so "checkpoint N" is
        // the real number; with no snapshots yet, name the format instead.
        mentionsCheckpoint && structure.checkpointCount > 0 ->
            "Wire restore to checkpoint ${structure.checkpointCount} format."
        mentionsCheckpoint -> "Wire restore to the checkpoint snapshot format (meta.json per snapshot)."
        relevant.firstOrNull() != null -> "Wire it into ${relevant.first()}."
        else -> "Wire it into the app navigation and state."
    }

    // 3. Test: checkpoint restores are verified on a copy first, so a
    // bad restore can never touch live data; other changes get a
    // verification test before they ship.
    val testStep = if (mentionsCheckpoint) {
        "Add a test that restores on a copy first."
    } else {
        "Add a test that verifies this change without touching live data."
    }

    // 4. Run: the project's real workflow when one exists, else the
    // project checks. Reporting the result is part of this step.
    val runStep = structure.workflowFiles.firstOrNull()
        ?.let { "Run the ${it.substringAfterLast('/')} workflow and report the result." }
        ?: "Run the project checks and report the result."

    return listOf(buildStep, wireStep, testStep, runStep)
}

/** The generated plan as one prompt for the existing agent run flow. */
fun blueprintRunPrompt(generation: BlueprintGeneration): String = buildString {
    append("Follow this blueprint plan for ${generation.input.projectName}")
    if (generation.input.branch.isNotBlank()) append(" (${generation.input.branch} branch)")
    append(": ${generation.input.goal}\n")
    append("Provider: ${generation.input.providerLabel}\n")
    append("Plan:\n")
    generation.steps.forEachIndexed { index, step -> append("${index + 1}. $step\n") }
    append("Work through each step in order and report the result.")
}

/** Files whose name matches goal keywords, best match first. */
private fun relevantFiles(goal: String, candidates: List<String>): List<String> {
    val keywords = goal.lowercase(Locale.ROOT)
        .split(Regex("[^a-z0-9]+"))
        .filter { it.length >= 4 }
        .toSet()
    if (keywords.isEmpty()) return emptyList()
    return candidates
        .map { file -> file to keywords.count { it in file.lowercase(Locale.ROOT) } }
        .filter { it.second > 0 }
        .sortedByDescending { it.second }
        .map { it.first }
}

/** "Add a checkpoint list screen" -> "Checkpoint list". */
private fun screenTitleFromGoal(goal: String): String {
    val before = goal.substring(0, goal.lowercase(Locale.ROOT).indexOf("screen").takeIf { it >= 0 } ?: goal.length).trim()
    val words = before.split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .dropWhile { it.lowercase(Locale.ROOT) in setOf("add", "create", "build", "make", "a", "an", "the", "new") }
    if (words.isEmpty()) return "New"
    return words.joinToString(" ") { word ->
        if (word == words.first()) word.replaceFirstChar { it.titlecase(Locale.ROOT) } else word
    }
}

/** "Checkpoint list" -> "CheckpointListScreen.kt". */
private fun screenFileName(screenTitle: String): String {
    val pascal = screenTitle.split(Regex("\\s+"))
        .joinToString("") { it.replaceFirstChar { c -> c.titlecase(Locale.ROOT) } }
    return "${pascal}Screen.kt"
}

// shortcut: bounded walk (depth 6, 1500 files) that skips VCS, build and
// dependency dirs; upgrade to a real indexer if projects grow past this.
fun scanBlueprintProjectStructure(workspaceRoot: File, checkpointsDir: File? = null): BlueprintProjectStructure {
    val screens = mutableListOf<String>()
    val checkpoints = mutableListOf<String>()
    val workflows = mutableListOf<String>()
    val tests = mutableListOf<String>()
    var seen = 0
    fun walk(dir: File, depth: Int) {
        if (depth > 6 || seen > 1500) return
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (seen > 1500) return
            if (child.isDirectory) {
                if (child.name in setOf(".git", "build", "node_modules", ".gradle", ".idea", ".cxx")) continue
                walk(child, depth + 1)
            } else {
                seen++
                val rel = child.relativeTo(workspaceRoot).path.replace(File.separatorChar, '/')
                val name = child.name
                val lowerName = name.lowercase(Locale.ROOT)
                when {
                    rel.startsWith(".github/workflows/") -> workflows += rel
                    "/test/" in "/$rel" || rel.startsWith("test/") -> tests += rel
                    // Screen before checkpoint: a checkpoint list screen is
                    // a screen first, so an existing one is found as the
                    // build target instead of only as a checkpoint file.
                    isCodeFile(name) && ("screen" in lowerName || "/ui/" in "/$rel") -> screens += rel
                    "checkpoint" in lowerName -> checkpoints += rel
                }
            }
        }
    }
    if (workspaceRoot.isDirectory) walk(workspaceRoot, 0)
    // The app's own checkpoint store lives outside the workspace: one
    // meta.json per snapshot, which is the format the plan wires into.
    // The total snapshot count is the latest checkpoint's real number.
    val snapshotDirs = checkpointsDir?.takeIf { it.isDirectory }?.listFiles()
        ?.filter { it.isDirectory } ?: emptyList()
    snapshotDirs.sortedBy { it.name }.take(5)
        .forEach { checkpoints += "checkpoints/${it.name}/meta.json" }
    return BlueprintProjectStructure(screens, checkpoints, workflows, tests, checkpointCount = snapshotDirs.size)
}

private fun isCodeFile(name: String): Boolean =
    name.endsWith(".kt") || name.endsWith(".kts") || name.endsWith(".java") ||
        name.endsWith(".ts") || name.endsWith(".tsx") || name.endsWith(".js") || name.endsWith(".jsx")

/** Persisted form of the last generation (AppPreferences.blueprintJson). */
fun BlueprintGeneration.toJson(): String = JSONObject().apply {
    put("goal", input.goal)
    put("project", input.projectName)
    put("branch", input.branch)
    put("provider", input.providerLabel)
    put("steps", JSONArray(steps))
}.toString()

fun blueprintGenerationFromJson(json: String): BlueprintGeneration? = runCatching {
    if (json.isBlank()) return null
    val obj = JSONObject(json)
    val stepsArray = obj.getJSONArray("steps")
    BlueprintGeneration(
        BlueprintInput(
            goal = obj.getString("goal"),
            projectName = obj.getString("project"),
            branch = obj.getString("branch"),
            providerLabel = obj.getString("provider"),
        ),
        steps = (0 until stepsArray.length()).map { stepsArray.getString(it) },
    )
}.getOrNull()
