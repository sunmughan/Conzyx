package com.codeair.mhe.ui

import com.codeair.mhe.model.ActivityItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionDidWorkTest {

    @Test
    fun `files changed means work was done`() {
        assertTrue(
            sessionDidWork(
                wasApproved = false,
                liveProcess = listOf(ActivityItem("Files changed", "a.kt")),
            ),
        )
    }

    @Test
    fun `approved plan means work was done even without a files-changed entry`() {
        assertTrue(sessionDidWork(wasApproved = true, liveProcess = emptyList()))
    }

    @Test
    fun `plain question did no work`() {
        assertFalse(
            sessionDidWork(
                wasApproved = false,
                liveProcess = listOf(
                    ActivityItem("Think", "Reviewing the request"),
                    ActivityItem("Preparing to inspect a project file", "Read a.kt"),
                ),
            ),
        )
        assertFalse(sessionDidWork(wasApproved = false, liveProcess = emptyList()))
    }
}
