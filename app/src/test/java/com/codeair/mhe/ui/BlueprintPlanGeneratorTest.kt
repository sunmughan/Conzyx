package com.codeair.mhe.ui

import com.codeair.mhe.mcp.McpServerInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * The plan generator is pure logic over a fake project structure: the
 * checkpoint-screen goal must produce the design's four-step shape from
 * real inputs, and a generic goal must wire into the matching real file.
 */
class BlueprintPlanGeneratorTest {

    private val structure = BlueprintProjectStructure(
        screenFiles = listOf("ui/SettingsScreenModern.kt"),
        checkpointFiles = listOf("workspace/WorkspaceCheckpointManager.kt"),
        workflowFiles = listOf(".github/workflows/android.yml"),
        testFiles = listOf("src/test/java/com/codeair/mhe/ui/RoadmapParserTest.kt"),
    )

    @Test
    fun `checkpoint list screen goal produces the design shaped plan`() {
        val steps = generateBlueprintPlan("Add a checkpoint list screen", "Conzyx", "main", structure)
        assertEquals(4, steps.size)
        assertTrue(steps[0].contains("Checkpoint list screen"))
        assertTrue(steps[0].contains("with list and restore action"))
        assertTrue(steps[1].contains("checkpoint snapshot format"))
        assertTrue(steps[2].contains("restores on a copy"))
        assertTrue(steps[3].contains("android.yml"))
    }

    @Test
    fun `generic goal wires into the matching real file`() {
        val steps = generateBlueprintPlan("Add a dark mode toggle in Settings", "Conzyx", "main", structure)
        assertEquals(4, steps.size)
        assertTrue(steps[0].contains("SettingsScreenModern.kt"))
        assertTrue(steps[3].contains("android.yml"))
    }

    @Test
    fun `blank goal generates nothing`() {
        assertTrue(generateBlueprintPlan("  ", "Conzyx", "main", structure).isEmpty())
    }

    @Test
    fun `no workflow file falls back to project checks`() {
        val steps = generateBlueprintPlan(
            "Add a checkpoint list screen", "Conzyx", "main", structure.copy(workflowFiles = emptyList()),
        )
        assertTrue(steps[3].contains("project checks"))
    }

    @Test
    fun `generation survives a json round trip`() {
        val original = BlueprintGeneration(
            BlueprintInput(
                "Add a checkpoint list screen", "Conzyx", "main",
                "Conzyx Agent with GitHub MCP",
            ),
            generateBlueprintPlan("Add a checkpoint list screen", "Conzyx", "main", structure),
        )
        assertEquals(original, blueprintGenerationFromJson(original.toJson()))
    }

    @Test
    fun `github mcp availability needs an installed enabled server`() {
        assertFalse(isGitHubMcpAvailable(emptyList()))
        val disabled = McpServerInfo(id = "github", name = "GitHub Platform", command = "npx", enabled = false)
        assertFalse(isGitHubMcpAvailable(listOf(disabled)))
        assertTrue(isGitHubMcpAvailable(listOf(disabled.copy(enabled = true))))
        val scoped = McpServerInfo(id = "github::proj-1", name = "GitHub Platform", command = "npx")
        assertTrue(isGitHubMcpAvailable(listOf(scoped)))
    }

    @Test
    fun `scan finds screens workflows and tests in a real directory`() {
        val root = Files.createTempDirectory("blueprint-scan").toFile()
        try {
            File(root, "ui").mkdirs()
            File(root, "ui/CheckpointListScreen.kt").writeText("x")
            File(root, ".github/workflows").mkdirs()
            File(root, ".github/workflows/android.yml").writeText("x")
            File(root, "src/test").mkdirs()
            File(root, "src/test/FooTest.kt").writeText("x")
            val found = scanBlueprintProjectStructure(root, null)
            assertTrue(found.screenFiles.any { it.endsWith("CheckpointListScreen.kt") })
            assertTrue(found.workflowFiles.any { it.endsWith("android.yml") })
            assertTrue(found.testFiles.any { it.endsWith("FooTest.kt") })
        } finally {
            root.deleteRecursively()
        }
    }
}
