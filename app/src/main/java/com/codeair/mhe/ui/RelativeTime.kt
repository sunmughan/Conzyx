package com.codeair.mhe.ui

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Human relative time ("12 min ago", "yesterday", "last week") shared by
 * the GitHub repo list, MCP last-call rows and checkpoint lists. Pure:
 * every count comes from the timestamps passed in, nothing is invented.
 */
fun relativeTimeAgo(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val diff = (nowMillis - epochMillis).coerceAtLeast(0L)
    val minutes = diff / 60_000L
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 120 -> "1 hr ago"
        minutes < 24 * 60 -> "${minutes / 60} hrs ago"
        minutes < 48 * 60 -> "yesterday"
        minutes < 7 * 24 * 60 -> "${minutes / (24 * 60)} days ago"
        minutes < 14 * 24 * 60 -> "last week"
        else -> SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(epochMillis)
    }
}

/** Uptime duration ("45 min", "2 hrs", "3 days") for the MCP server detail row (§8.10). */
fun formatUptimeDuration(elapsedMillis: Long): String {
    val minutes = (elapsedMillis.coerceAtLeast(0L) / 60_000L)
    return when {
        minutes < 1 -> "less than a min"
        minutes < 60 -> "$minutes min"
        minutes < 24 * 60 -> "${minutes / 60} hrs"
        else -> "${minutes / (24 * 60)} days"
    }
}

/** Parses a GitHub ISO-8601 timestamp ("2026-12-09T10:00:00Z") to epoch millis, or null. */
fun githubIsoToMillis(iso: String): Long? = runCatching {
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.parse(iso)?.time
}.getOrNull()

/** Relative time for a GitHub `updated_at` value; "unknown" when unparseable, never a guessed date. */
fun relativeTimeFromGithubIso(iso: String, nowMillis: Long = System.currentTimeMillis()): String {
    val millis = iso.takeIf { it.isNotBlank() }?.let(::githubIsoToMillis) ?: return "unknown"
    return relativeTimeAgo(millis, nowMillis)
}
