package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Item 31: the Issues sheet is pre-filled from the current project's git
 * remote, so the remote URL must parse to "owner/repo" in every form
 * GitHub remotes use. Non-GitHub remotes parse to null (blank = "ask").
 */
class RepoFullNameFromRemoteUrlTest {

    @Test
    fun `https remote with git suffix parses`() {
        assertEquals(
            "sunmughan/Conzyx",
            repoFullNameFromRemoteUrl("https://github.com/sunmughan/Conzyx.git"),
        )
    }

    @Test
    fun `https remote without git suffix parses`() {
        assertEquals(
            "sunmughan/Conzyx",
            repoFullNameFromRemoteUrl("https://github.com/sunmughan/Conzyx"),
        )
    }

    @Test
    fun `scp-style ssh remote parses`() {
        assertEquals(
            "sunmughan/Conzyx",
            repoFullNameFromRemoteUrl("git@github.com:sunmughan/Conzyx.git"),
        )
    }

    @Test
    fun `ssh protocol remote parses`() {
        assertEquals(
            "sunmughan/Conzyx",
            repoFullNameFromRemoteUrl("ssh://git@github.com/sunmughan/Conzyx.git"),
        )
    }

    @Test
    fun `non-github remote returns null`() {
        assertNull(repoFullNameFromRemoteUrl("https://gitlab.com/sunmughan/Conzyx.git"))
    }

    @Test
    fun `blank and malformed urls return null`() {
        assertNull(repoFullNameFromRemoteUrl(""))
        assertNull(repoFullNameFromRemoteUrl("not-a-url"))
        assertNull(repoFullNameFromRemoteUrl("https://github.com/onlyowner"))
    }
}
