package com.codeair.mhe.git.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * GitHub hub navigation: every sub-screen has exactly one parent, and the
 * hub is the only root. Pins the back chain HUB <- ISSUES <- AUTONOMOUS
 * and HUB <- every other sub-screen, so a future screen cannot strand
 * the user with no way back.
 */
class GitHubSubScreenTest {

    @Test
    fun `hub has no parent`() {
        assertNull(githubSubScreenParent(GitHubSubScreen.HUB))
    }

    @Test
    fun `all hub rows go back to hub`() {
        listOf(
            GitHubSubScreen.REPOSITORIES,
            GitHubSubScreen.STAGING,
            GitHubSubScreen.BRANCHES,
            GitHubSubScreen.COMMITS,
            GitHubSubScreen.CHECKPOINTS,
            GitHubSubScreen.RELEASES,
            GitHubSubScreen.WORKFLOWS,
            GitHubSubScreen.PULL_REQUESTS,
            GitHubSubScreen.ISSUES,
        ).forEach { assertEquals(GitHubSubScreen.HUB, githubSubScreenParent(it)) }
    }

    @Test
    fun `autonomous goes back to issues`() {
        assertEquals(GitHubSubScreen.ISSUES, githubSubScreenParent(GitHubSubScreen.AUTONOMOUS))
    }
}
