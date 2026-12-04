package com.codeair.mhe.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MetaAutomationConfigTest {

    @Test
    fun `defaults are prefilled from known user data`() {
        val config = MetaAutomationConfig()
        assertEquals("Sunmughan Swamy", config.founderName)
        assertEquals("Codeair Software Solutions", config.companyName)
        assertEquals("sunmughan", config.threadsUsername)
        assertEquals("https://github.com/sunmughan", config.github)
        assertEquals("Asia/Kolkata", config.timezone)
        assertEquals("sunmughan@gmail.com", config.googleAccountEmail)
    }

    @Test
    fun `defaults are safe off`() {
        val config = MetaAutomationConfig()
        assertTrue(config.dryRun)
        assertTrue(config.approval)
        assertFalse(config.goLive)
        assertTrue(config.effectiveDryRun)
        assertFalse(config.autoPublish)
    }

    @Test
    fun `go live turns dry run off`() {
        val live = MetaAutomationConfig().withAnswer("goLive", "true")
        assertFalse(live.effectiveDryRun)
        assertTrue(live.dryRun)
    }

    @Test
    fun `social wizard asks mode first and go live last`() {
        val questions = MetaAutomationConfig().questions()
        assertEquals("autopilotMode", questions.first().key)
        assertEquals("goLive", questions.last().key)
        assertTrue(questions.any { it.key == "founderName" })
        assertTrue(questions.any { it.key == "dryRun" })
        assertTrue(questions.any { it.key == "aiProvider" })
        // Browser type and CDP URL are never asked: always chromix + bridge.
        assertTrue(questions.none { it.key == "browserType" })
        assertTrue(questions.none { it.key == "cdpUrl" })
    }

    @Test
    fun `job wizard adds the eight job setup questions and go live is last`() {
        val questions = MetaAutomationConfig().withAnswer("autopilotMode", "job").questions()
        val jobKeys = listOf(
            "googleAccountEmail", "baseResumePath", "applicationMode",
            "minMatchScore", "maxApplicationsPerDay", "hasPortfolio",
            "portfolioUrl", "portfolioConsent",
        )
        jobKeys.forEach { key -> assertTrue("missing $key", questions.any { it.key == key }) }
        assertEquals("goLive", questions.last().key)
        assertTrue(questions.indexOfFirst { it.key == "goLive" } > questions.indexOfFirst { it.key == "portfolioConsent" })
    }

    @Test
    fun `openai provider swaps the model question for key questions`() {
        val questions = MetaAutomationConfig().withAnswer("aiProvider", "openai").questions()
        assertTrue(questions.any { it.key == "openaiApiKey" })
        assertTrue(questions.any { it.key == "openaiBaseUrl" })
        assertTrue(questions.none { it.key == "antigravityModel" })
    }

    @Test
    fun `withAnswer updates values and ignores unknown keys`() {
        val config = MetaAutomationConfig()
            .withAnswer("founderName", "  Ada  ")
            .withAnswer("likes", "42")
            .withAnswer("likes", "not-a-number")
            .withAnswer("autoLike", "true")
            .withAnswer("nope", "x")
        assertEquals("Ada", config.founderName)
        assertEquals(42, config.likes)
        assertTrue(config.autoLike)
    }

    @Test
    fun `onboard answers json carries chromix bridge and safety`() {
        val json = MetaAutomationConfig().buildOnboardAnswersJson("http://127.0.0.1:9232")
        assertTrue(json.startsWith("{"))
        assertTrue(json.endsWith("}"))
        assertTrue(json.contains("\"founderName\":\"Sunmughan Swamy\""))
        assertTrue(json.contains("\"threadsUsername\":\"sunmughan\""))
        assertTrue(json.contains("\"type\":\"chromix\""))
        assertTrue(json.contains("\"cdpUrl\":\"http://127.0.0.1:9232\""))
        assertTrue(json.contains("\"dryRun\":true"))
        assertTrue(json.contains("\"approval\":true"))
        assertTrue(json.contains("\"autoLike\":false"))
        assertTrue(json.contains("\"platforms\":\"threads, facebook, linkedin\""))
    }

    @Test
    fun `onboard answers json honours go live`() {
        val json = MetaAutomationConfig().withAnswer("goLive", "true")
            .buildOnboardAnswersJson("http://127.0.0.1:9232")
        assertTrue(json.contains("\"dryRun\":false"))
    }

    @Test
    fun `job answers json carries all eight fields`() {
        val json = MetaAutomationConfig().buildJobAnswersJson()
        assertTrue(json.contains("\"googleAccountEmail\":\"sunmughan@gmail.com\""))
        assertTrue(json.contains("\"applicationMode\":\"manual\""))
        assertTrue(json.contains("\"minMatchScore\":\"70\""))
        assertTrue(json.contains("\"maxApplicationsPerDay\":\"5\""))
        assertTrue(json.contains("\"hasPortfolio\":\"y\""))
        assertTrue(json.contains("\"portfolioUrl\":\"https://github.com/sunmughan\""))
        assertTrue(json.contains("\"portfolioConsent\":\"manual\""))
    }

    @Test
    fun `conzyx env pins chromix bridge and agy path`() {
        val env = MetaAutomationConfig().buildConzyxEnv("http://127.0.0.1:9232")
        assertEquals("1", env["CONZYX_MODE"])
        assertEquals("/root/.local/bin/agy", env["ANTIGRAVITY_CLI_BIN"])
        assertEquals("/root/.local/bin/agy", env["ANTIGRAVITY_CLI_PATH"])
        assertEquals("http://127.0.0.1:9232", env["THREADS_CDP_URL"])
        // Job mode drives the same visible tab as Social: no hidden browser.
        assertEquals("http://127.0.0.1:9232", env["JOB_BROWSER_CDP_URL"])
        assertEquals("chromix", env["JOB_BROWSER_TYPE"])
        assertEquals("chromix", env["BROWSER_TYPE"])
        assertEquals("true", env["DRY_RUN"])
        assertEquals("false", env["POSTING_ENABLED"])
    }

    @Test
    fun `conzyx env goes live when go live is yes`() {
        val env = MetaAutomationConfig().withAnswer("goLive", "true")
            .buildConzyxEnv("http://127.0.0.1:9232")
        assertEquals("false", env["DRY_RUN"])
        assertEquals("true", env["POSTING_ENABLED"])
    }

    @Test
    fun `jsonString escapes quotes backslashes and newlines`() {
        assertEquals("\"a\\\"b\\\\c\\nd\"", jsonString("a\"b\\c\nd"))
        assertEquals("\"plain\"", jsonString("plain"))
    }
}
