package com.codeair.mhe.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * GitHub search must only return repos that contain a SKILL.md. The filter
 * itself is tested here with a fake checker so no test touches the network;
 * a checker failure (rate limit, network) must propagate so the search
 * fails honestly and the caller keeps the previous list.
 */
class SkillManagerSearchFilterTest {

    private fun tempDir(): File = Files.createTempDirectory("skill-search-filter-test").toFile()

    private fun result(ownerRepo: String) = SkillSearchResult(
        name = ownerRepo,
        description = "desc",
        repositoryUrl = "https://github.com/$ownerRepo",
    )

    @Test
    fun keepsOnlyReposWithSkillMd() {
        val root = tempDir()
        try {
            val manager = SkillManager(baseDir = root)
            val kept = manager.filterSkillSearchResults(
                listOf(result("a/skill-one"), result("b/plain-repo"), result("c/skill-two"))
            ) { ownerRepo -> ownerRepo == "a/skill-one" || ownerRepo == "c/skill-two" }
            assertEquals(
                listOf("https://github.com/a/skill-one", "https://github.com/c/skill-two"),
                kept.map { it.repositoryUrl }
            )
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun checkerFailurePropagatesInsteadOfSilentlyDroppingResults() {
        val root = tempDir()
        try {
            val manager = SkillManager(baseDir = root)
            try {
                manager.filterSkillSearchResults(listOf(result("a/skill-one"))) {
                    throw IllegalStateException("GitHub API rate limit reached while checking for SKILL.md (HTTP 403); try again later.")
                }
                fail("Expected the checker failure to propagate")
            } catch (e: IllegalStateException) {
                assertTrue(e.message.orEmpty().contains("rate limit"))
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun unparseableUrlIsKeptForScanToJudge() {
        val root = tempDir()
        try {
            val manager = SkillManager(baseDir = root)
            val weird = SkillSearchResult("weird", "desc", "not a url")
            val kept = manager.filterSkillSearchResults(listOf(weird)) { fail("Checker must not run for an unparseable URL"); true }
            assertEquals(listOf(weird), kept)
        } finally {
            root.deleteRecursively()
        }
    }
}
