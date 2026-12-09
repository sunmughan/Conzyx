package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Badge thresholds match the design (Starter 1, Builder 10, Master 25,
 * 7-day streak badge at a 7-day streak) and trigger/action pairs map to
 * the template that actually runs them.
 */
class TricksBadgeTest {

    @Test
    fun `no tricks earns nothing`() {
        val badges = trickBadgeStates(trickCount = 0, streak = 0)
        assertTrue(badges.none { it.earned })
    }

    @Test
    fun `first trick earns Starter only`() {
        val badges = trickBadgeStates(trickCount = 1, streak = 1)
        assertTrue(badges[0].earned)
        assertFalse(badges[1].earned)
        assertFalse(badges[2].earned)
        assertFalse(badges[3].earned)
    }

    @Test
    fun `nine tricks does not earn Builder`() {
        assertFalse(trickBadgeStates(trickCount = 9, streak = 0)[1].earned)
    }

    @Test
    fun `ten tricks earns Builder but not Master`() {
        val badges = trickBadgeStates(trickCount = 10, streak = 0)
        assertTrue(badges[1].earned)
        assertFalse(badges[2].earned)
    }

    @Test
    fun `twenty four tricks does not earn Master`() {
        assertFalse(trickBadgeStates(trickCount = 24, streak = 0)[2].earned)
    }

    @Test
    fun `twenty five tricks earns Master`() {
        assertTrue(trickBadgeStates(trickCount = 25, streak = 0)[2].earned)
    }

    @Test
    fun `six day streak does not earn the streak badge`() {
        assertFalse(trickBadgeStates(trickCount = 0, streak = 6)[3].earned)
    }

    @Test
    fun `seven day streak earns the streak badge`() {
        val badge = trickBadgeStates(trickCount = 0, streak = 7)[3]
        assertTrue(badge.earned)
        assertEquals("7 day trick streak", badge.name)
    }

    @Test
    fun `morning summary runs as daily report`() {
        assertEquals(
            TrickTemplate.DAILY_REPORT,
            templateForTriggerAction("Every morning", "Send a morning summary"),
        )
    }

    @Test
    fun `new pull request runs as repo watcher`() {
        assertEquals(
            TrickTemplate.REPO_WATCHER,
            templateForTriggerAction("New pull request opened", "Post a short summary in chat"),
        )
    }

    @Test
    fun `new issue with a reply runs as auto reply`() {
        assertEquals(
            TrickTemplate.AUTO_REPLY,
            templateForTriggerAction("New issue opened", "Reply and add a label"),
        )
    }
}
