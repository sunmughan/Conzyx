package com.codeair.mhe.session

import com.codeair.mhe.model.ChatMessage
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Chat management over Recents: pin/archive ordering, full transcript
 * search and share/export text. Pure functions over real stored data,
 * so every rule here is unit tested without Android.
 */

/** One Recents row after search. [snippet] is the matching message excerpt. */
data class RecentChatHit(
    val session: PersistedAgentSession,
    val snippet: String? = null,
)

/** Pinned first, then newest first. Archived state does not reorder. */
fun sortRecents(sessions: List<PersistedAgentSession>): List<PersistedAgentSession> =
    sessions.sortedWith(
        compareByDescending<PersistedAgentSession> { it.pinned }
            .thenByDescending { it.updatedAt },
    )

/** Default Recents list: archived chats are hidden, pinned stay on top. */
fun visibleRecents(sessions: List<PersistedAgentSession>): List<RecentChatHit> =
    sortRecents(sessions.filterNot { it.archived }).map { RecentChatHit(it) }

/**
 * Full transcript search. Every query word must appear somewhere in the
 * chat title, project title, initial prompt, summary or any message
 * text, so a word that only exists deep in the conversation still
 * finds the chat. Archived chats are included. A blank query is the
 * default Recents list (archived hidden).
 *
 * [transcripts] maps "projectId/chatId" to that chat's real messages.
 */
fun searchRecents(
    sessions: List<PersistedAgentSession>,
    query: String,
    transcripts: Map<String, List<ChatMessage>>,
): List<RecentChatHit> {
    val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.isEmpty()) return visibleRecents(sessions)
    val hits = sessions.mapNotNull { session ->
        val messages = transcripts[transcriptKey(session.projectId, session.chatId)].orEmpty()
        val haystack = buildString {
            append(session.recentTitle).append('\n')
            append(session.initialPrompt).append('\n')
            append(session.projectTitle).append('\n')
            append(session.summary.orEmpty()).append('\n')
            messages.forEach { append(it.text).append('\n') }
        }.lowercase()
        if (!words.all { it in haystack }) return@mapNotNull null
        val snippet = messages.firstOrNull { message ->
            val text = message.text.lowercase()
            words.any { it in text }
        }?.let { message -> excerptAround(message.text, words) }
        RecentChatHit(session, snippet)
    }
    return hits.sortedWith(
        compareByDescending<RecentChatHit> { it.session.pinned }
            .thenByDescending { it.session.updatedAt },
    )
}

fun transcriptKey(projectId: String, chatId: String): String = "$projectId/$chatId"

/** Short excerpt centred on the first matching word, for search rows. */
fun excerptAround(text: String, words: List<String>, radius: Int = 48): String {
    val flat = text.replace(Regex("\\s+"), " ").trim()
    val lower = flat.lowercase()
    val index = words.map { lower.indexOf(it) }.filter { it >= 0 }.minOrNull() ?: 0
    val start = (index - radius).coerceAtLeast(0)
    val end = (index + radius).coerceAtMost(flat.length)
    return buildString {
        if (start > 0) append("…")
        append(flat.substring(start, end).trim())
        if (end < flat.length) append("…")
    }
}

private val exportTimeFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

/**
 * Share/export body for one chat: title, project, then every message in
 * order with its real timestamp and attachment names. Nothing invented;
 * an empty transcript says so plainly.
 */
fun exportChatText(
    title: String,
    projectTitle: String,
    messages: List<ChatMessage>,
    zoneId: ZoneId = ZoneId.systemDefault(),
): String = buildString {
    append("# ").append(title.ifBlank { "Chat" }).append("\n\n")
    if (projectTitle.isNotBlank()) append("Project: ").append(projectTitle).append("\n\n")
    if (messages.isEmpty()) {
        append("No messages in this chat yet.\n")
        return@buildString
    }
    messages.forEach { message ->
        val who = if (message.fromUser) "You" else "Conzyx"
        val whenText = exportTimeFormat.format(message.createdAt.atZone(zoneId))
        append("## ").append(who).append(" · ").append(whenText).append("\n\n")
        if (message.text.isNotBlank()) append(message.text.trim()).append("\n")
        message.attachments.forEach { attachment ->
            append("\nAttachment: ").append(attachment.displayName).append("\n")
        }
        append("\n")
    }
}.trimEnd() + "\n"

/** Safe export file name from the chat title, always ending in .md. */
fun exportChatFileName(title: String): String {
    val base = title.trim()
        .replace(Regex("[^A-Za-z0-9]+"), "-")
        .trim('-')
        .take(60)
        .trim('-')
        .ifBlank { "chat" }
    return "$base.md"
}
