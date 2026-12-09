package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Gap fix §6.5/§8.10: repo "updated" times and MCP "last call" times are
 * rendered from real timestamps — the mapping must never invent a date.
 */
class RelativeTimeTest {

    private val now = 1_769_000_000_000L // 2026-01-21T00:00:00Z-ish, fixed for the test

    @Test
    fun `just now under a minute`() {
        assertEquals("just now", relativeTimeAgo(now - 30_000, now))
    }

    @Test
    fun `minutes ago`() {
        assertEquals("12 min ago", relativeTimeAgo(now - 12 * 60_000, now))
    }

    @Test
    fun `hours ago`() {
        assertEquals("1 hr ago", relativeTimeAgo(now - 61 * 60_000, now))
        assertEquals("3 hrs ago", relativeTimeAgo(now - 3 * 60 * 60_000, now))
    }

    @Test
    fun `yesterday and days ago`() {
        assertEquals("yesterday", relativeTimeAgo(now - 26 * 60 * 60_000, now))
        assertEquals("3 days ago", relativeTimeAgo(now - 3 * 24 * 60 * 60_000, now))
    }

    @Test
    fun `last week then a date`() {
        assertEquals("last week", relativeTimeAgo(now - 8 * 24 * 60 * 60_000, now))
        assertEquals("7 Jan 2026", relativeTimeAgo(now - 14 * 24 * 60 * 60_000, now))
    }

    @Test
    fun `github iso parses to relative time`() {
        assertEquals("12 min ago", relativeTimeFromGithubIso("2026-01-20T23:48:00Z", now))
    }

    @Test
    fun `unparseable github timestamp is unknown, never guessed`() {
        assertEquals("unknown", relativeTimeFromGithubIso("not-a-date", now))
        assertEquals("unknown", relativeTimeFromGithubIso("", now))
    }

    @Test
    fun `uptime durations for the MCP detail row`() {
        assertEquals("less than a min", formatUptimeDuration(30_000))
        assertEquals("45 min", formatUptimeDuration(45 * 60_000))
        assertEquals("2 hrs", formatUptimeDuration(2 * 60 * 60_000))
        assertEquals("3 days", formatUptimeDuration(3 * 24 * 60 * 60_000))
    }
}
