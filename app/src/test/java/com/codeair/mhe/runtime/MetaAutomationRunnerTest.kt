package com.codeair.mhe.runtime

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MetaAutomationRunnerTest {

    @Test
    fun `reset config files are the answers only, never the code`() {
        val names = metaAutomationConfigFiles(File("meta-automation")).map { it.name }
        assertTrue(names.contains(".env"))
        assertTrue(names.contains("user-profile.json"))
        assertTrue(names.contains("conzyx-onboard-answers.json"))
        assertTrue(names.contains("conzyx-job-answers.json"))
        assertFalse(names.contains("package.json"))
        assertFalse(names.contains("node_modules"))
    }

    @Test
    fun `social auth checks all three platforms by default`() {
        assertEquals(
            listOf("threads", "facebook", "linkedin"),
            socialAuthPlatforms("threads, facebook, linkedin"),
        )
        assertEquals(listOf("threads"), socialAuthPlatforms("threads"))
        assertEquals(listOf("facebook", "linkedin"), socialAuthPlatforms("facebook, linkedin"))
        assertEquals(listOf("threads"), socialAuthPlatforms(""))
        assertEquals(listOf("threads"), socialAuthPlatforms("nonsense"))
        assertEquals(
            listOf("threads", "facebook", "linkedin"),
            socialAuthPlatforms(" Threads,FACEBOOK , linkedin "),
        )
    }

    @Test
    fun `social platform login urls name each platform`() {
        assertEquals("Threads" to "https://www.threads.net/login", socialPlatformLogin("threads"))
        assertEquals("Facebook" to "https://www.facebook.com/login", socialPlatformLogin("facebook"))
        assertEquals("LinkedIn" to "https://www.linkedin.com/login", socialPlatformLogin("linkedin"))
    }

    @Test
    fun `bridge url uses the per-project port`() {
        assertEquals("http://127.0.0.1:9232", MetaAutomationRunner.bridgeUrlFor("my-app"))
        assertEquals("http://127.0.0.1:9223", MetaAutomationRunner.bridgeUrlFor(null))
        assertEquals("http://127.0.0.1:9223", MetaAutomationRunner.bridgeUrlFor(""))
    }

    @Test
    fun `status parser reads running pids`() {
        val status = parseMetaAutomationStatus("threads-agent:running:1234\njob-agent:stopped\n")
        assertTrue(status.socialRunning)
        assertEquals(1234, status.socialPid)
        assertFalse(status.jobRunning)
        assertNull(status.jobPid)
    }

    @Test
    fun `status parser tolerates empty output`() {
        val status = parseMetaAutomationStatus("")
        assertFalse(status.socialRunning)
        assertFalse(status.jobRunning)
    }

    @Test
    fun `status parser tolerates garbage lines`() {
        val status = parseMetaAutomationStatus("hello\nthreads-agent:running:not-a-pid\n")
        assertTrue(status.socialRunning)
        assertNull(status.socialPid)
    }

    @Test
    fun `upsert env replaces existing keys and appends missing ones`() {
        val out = upsertEnvValues(
            "FOO=1\nTHREADS_CDP_URL=http://127.0.0.1:9222\n# comment\n",
            mapOf("THREADS_CDP_URL" to "http://127.0.0.1:9232", "CONZYX_MODE" to "1"),
        )
        assertTrue(out.contains("FOO=1"))
        assertTrue(out.contains("THREADS_CDP_URL=http://127.0.0.1:9232"))
        assertTrue(out.contains("# comment"))
        assertTrue(out.contains("CONZYX_MODE=1"))
        assertEquals(1, out.lines().count { it.startsWith("THREADS_CDP_URL=") })
    }

    @Test
    fun `upsert env on empty content just appends`() {
        val out = upsertEnvValues("", mapOf("A" to "1"))
        assertEquals("A=1\n", out)
    }
}
