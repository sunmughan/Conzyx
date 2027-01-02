package com.codeair.mhe.context

import com.codeair.mhe.runtime.IndexedFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ProjectRulesRepoMapTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `discovers agents and common rules files in priority order`() {
        val workspace = tempFolder.newFolder("ws")
        File(workspace, "CLAUDE.md").writeText("Claude rules")
        File(workspace, "AGENTS.md").writeText("Agents rules: buttons 1-2 words")
        File(workspace, ".cursorrules").writeText("Cursor rules")
        File(workspace, ".github").mkdirs()
        File(workspace, ".github/muse-instructions.md").writeText("Copilot rules")
        File(workspace, "app").mkdirs()
        File(workspace, "app/AGENTS.md").writeText("Nested app rules")
        File(workspace, "src").mkdirs()
        File(workspace, "src/Main.kt").writeText("fun main() {}")

        val rules = ProjectRules.discover(workspace)
        assertEquals(
            listOf(
                "AGENTS.md",
                "CLAUDE.md",
                ".cursorrules",
                ".github/muse-instructions.md",
                "app/AGENTS.md",
            ),
            rules.map { it.relativePath },
        )
    }

    @Test
    fun `no rules files means no block and duplicates are dropped`() {
        val workspace = tempFolder.newFolder("empty")
        assertTrue(ProjectRules.discover(workspace).isEmpty())
        assertEquals("", ProjectRules.contextBlock(workspace, 500))

        File(workspace, "AGENTS.md").writeText("Same rules")
        File(workspace, "CLAUDE.md").writeText("Same rules")
        assertEquals(1, ProjectRules.discover(workspace).size)
    }

    @Test
    fun `render respects token budget and names truncation`() {
        val rules = listOf(
            ProjectRuleFile("AGENTS.md", "rule ".repeat(2_000)),
            ProjectRuleFile("CLAUDE.md", "other ".repeat(2_000)),
        )
        val tokenizer = ApproximateTokenizer()
        val block = ProjectRules.render(rules, tokenBudget = 200, tokenizer = tokenizer)
        assertTrue(block.contains("<project_rules>"))
        assertTrue(block.contains("AGENTS.md"))
        assertTrue(tokenizer.countTokens(block) <= 200)
    }

    @Test
    fun `oversized and binary rules files are skipped`() {
        val workspace = tempFolder.newFolder("ws2")
        File(workspace, "AGENTS.md").writeText("x".repeat(70_000))
        File(workspace, "CLAUDE.md").writeBytes(byteArrayOf(0, 1, 2, 3))
        assertTrue(ProjectRules.discover(workspace).isEmpty())
    }

    private fun indexed(path: String, symbols: List<String> = emptyList(), modified: Long = 0) =
        IndexedFile(
            path = path,
            language = path.substringAfterLast('.', ""),
            sizeBytes = 100,
            lastModified = modified,
            symbols = symbols,
            imports = emptyList(),
        )

    @Test
    fun `repo map ranks entry points and mentioned files within budget`() {
        val files = listOf(
            indexed("src/deep/nested/Leaf.kt"),
            indexed("src/Main.kt", listOf("main", "App")),
            indexed("README.md"),
            indexed("src/Feature.kt", listOf("FeatureScreen")),
        ) + (1..60).map { indexed("src/gen/File$it.kt", listOf("Symbol$it")) }

        val tokenizer = ApproximateTokenizer()
        val result = RepoMap.build(
            files = files,
            tokenBudget = 220,
            mentionedPaths = listOf("src/Feature.kt"),
            tokenizer = tokenizer,
        )
        assertTrue(result.text.contains("<repo_map"))
        assertTrue(result.text.contains("src/Feature.kt"))
        assertTrue(result.text.contains("Main.kt"))
        assertTrue(result.tokensUsed <= 220)
        assertEquals(files.size, result.filesShown + result.filesOmitted)
        assertTrue(result.filesOmitted > 0)
        assertTrue(result.text.contains("more files not shown"))
    }

    @Test
    fun `repo map empty input is honest`() {
        val result = RepoMap.build(emptyList(), tokenBudget = 500)
        assertEquals("", result.text)
        assertEquals(0, result.filesShown)
        assertFalse(result.text.contains("repo_map"))
    }
}
