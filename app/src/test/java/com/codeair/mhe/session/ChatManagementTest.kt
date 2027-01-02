package com.codeair.mhe.session

import com.codeair.mhe.model.ChatAttachment
import com.codeair.mhe.model.ChatMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Instant
import java.time.ZoneId

/**
 * Chat management: pin and archive in Recents, full transcript search
 * including message words and archived chats, share/export text.
 */
class ChatManagementTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun session(
        id: String,
        chatId: String,
        title: String,
        updatedAt: Long,
        pinned: Boolean = false,
        archived: Boolean = false,
    ) = PersistedAgentSession(
        sessionId = id,
        projectId = "p-1",
        projectTitle = "Project One",
        chatId = chatId,
        initialPrompt = title,
        startedAt = updatedAt,
        updatedAt = updatedAt,
        status = AgentSessionStatus.COMPLETED,
        pinned = pinned,
        archived = archived,
    )

    @Test
    fun pinnedChatsStayOnTopAndArchivedChatsLeaveRecents() {
        val sessions = listOf(
            session("s-1", "c-1", "Newest chat", updatedAt = 300),
            session("s-2", "c-2", "Pinned old chat", updatedAt = 100, pinned = true),
            session("s-3", "c-3", "Archived chat", updatedAt = 400, archived = true),
            session("s-4", "c-4", "Middle chat", updatedAt = 200),
        )
        val visible = visibleRecents(sessions).map { it.session.sessionId }
        assertEquals(listOf("s-2", "s-1", "s-4"), visible)
    }

    @Test
    fun searchFindsWordThatOnlyExistsInsideMessages() {
        val sessions = listOf(
            session("s-1", "c-1", "Build the login screen", updatedAt = 200),
            session("s-2", "c-2", "Fix the crash", updatedAt = 300),
        )
        val transcripts = mapOf(
            transcriptKey("p-1", "c-1") to listOf(
                ChatMessage(fromUser = true, text = "Build the login screen"),
                ChatMessage(fromUser = false, text = "Used a zebrawood gradient for the header"),
            ),
            transcriptKey("p-1", "c-2") to listOf(
                ChatMessage(fromUser = true, text = "Fix the crash"),
            ),
        )
        val hits = searchRecents(sessions, "zebrawood", transcripts)
        assertEquals(1, hits.size)
        assertEquals("s-1", hits[0].session.sessionId)
        assertTrue(hits[0].snippet.orEmpty().contains("zebrawood"))
    }

    @Test
    fun searchIncludesArchivedChatsAndNeedsEveryWord() {
        val sessions = listOf(
            session("s-1", "c-1", "Old billing work", updatedAt = 100, archived = true),
            session("s-2", "c-2", "Billing only", updatedAt = 300),
        )
        val transcripts = mapOf(
            transcriptKey("p-1", "c-1") to listOf(
                ChatMessage(fromUser = false, text = "Invoice totals now reconcile"),
            ),
            transcriptKey("p-1", "c-2") to listOf(
                ChatMessage(fromUser = false, text = "Billing page updated"),
            ),
        )
        // Archived chat found by a message word.
        val archivedHit = searchRecents(sessions, "reconcile", transcripts)
        assertEquals(listOf("s-1"), archivedHit.map { it.session.sessionId })
        // Every word must match somewhere: title word plus message word.
        val bothWords = searchRecents(sessions, "billing reconcile", transcripts)
        assertEquals(listOf("s-1"), bothWords.map { it.session.sessionId })
        // Blank query is default Recents: archived hidden again.
        val blank = searchRecents(sessions, "  ", transcripts)
        assertEquals(listOf("s-2"), blank.map { it.session.sessionId })
        assertNull(blank[0].snippet)
    }

    @Test
    fun pinAndArchivePersistForWholeChatAndSurviveNewRun() {
        val dir = tempFolder.newFolder("chat_flags")
        val controller = AgentSessionController(AgentSessionManager(dir))
        controller.startSession("s-1", "p-1", "Project One", "c-1", "First prompt")
        controller.completeSession("s-1")
        controller.startSession("s-2", "p-1", "Project One", "c-1", "Second prompt")
        controller.completeSession("s-2")
        controller.startSession("s-3", "p-1", "Project One", "c-2", "Other chat")
        controller.completeSession("s-3")

        val target = controller.history.value.first { it.sessionId == "s-1" }
        assertTrue(controller.setChatFlags(target, pinned = true, archived = true))

        // Both entries of chat c-1 changed, the other chat did not.
        val byId = controller.history.value.associateBy { it.sessionId }
        assertTrue(byId.getValue("s-1").pinned && byId.getValue("s-1").archived)
        assertTrue(byId.getValue("s-2").pinned && byId.getValue("s-2").archived)
        assertTrue(!byId.getValue("s-3").pinned && !byId.getValue("s-3").archived)

        // Flags survive on disk in a fresh controller.
        val reopened = AgentSessionController(AgentSessionManager(dir))
        assertTrue(reopened.history.value.first { it.sessionId == "s-2" }.pinned)

        // A new run in the same chat keeps the chat flags.
        reopened.startSession("s-4", "p-1", "Project One", "c-1", "Third prompt")
        reopened.completeSession("s-4")
        val newRun = reopened.history.value.first { it.sessionId == "s-4" }
        assertTrue(newRun.pinned && newRun.archived)

        // Unarchive and unpin clear them again for the whole chat.
        assertTrue(reopened.setChatFlags(newRun, pinned = false, archived = false))
        assertTrue(reopened.history.value.filter { it.chatId == "c-1" }.none { it.pinned || it.archived })
    }

    @Test
    fun exportTextCarriesRealMessagesAndAttachmentNames() {
        val messages = listOf(
            ChatMessage(
                fromUser = true,
                text = "Make the header blue",
                createdAt = Instant.parse("2027-01-02T05:00:00Z"),
                attachments = listOf(
                    ChatAttachment(
                        displayName = "mockup.png",
                        relativePath = "attachments/mockup.png",
                        mimeType = "image/png",
                        sizeBytes = 1234,
                    ),
                ),
            ),
            ChatMessage(
                fromUser = false,
                text = "Header is blue now",
                createdAt = Instant.parse("2027-01-02T05:01:00Z"),
            ),
        )
        val text = exportChatText("Blue header", "Project One", messages, ZoneId.of("UTC"))
        assertTrue(text.startsWith("# Blue header"))
        assertTrue(text.contains("Project: Project One"))
        assertTrue(text.contains("## You · 2027-01-02 05:00"))
        assertTrue(text.contains("Make the header blue"))
        assertTrue(text.contains("Attachment: mockup.png"))
        assertTrue(text.contains("## Conzyx · 2027-01-02 05:01"))
        assertTrue(text.contains("Header is blue now"))
    }

    @Test
    fun exportOfEmptyChatSaysSoAndFileNameIsSafe() {
        val text = exportChatText("Empty", "Project One", emptyList(), ZoneId.of("UTC"))
        assertTrue(text.contains("No messages in this chat yet."))
        assertEquals("Blue-header.md", exportChatFileName("Blue header!"))
        assertEquals("chat.md", exportChatFileName("   "))
        assertEquals("chat.md", exportChatFileName("../../"))
    }
}
