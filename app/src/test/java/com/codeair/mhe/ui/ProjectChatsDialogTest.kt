package com.codeair.mhe.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Papa correction 29 Dec 2026: every project header carries a visible
 * chat plus icon button. Tapping it opens the Project chats dialog.
 * New conversation, switch, rename and delete stay reachable inside
 * that dialog in the workspace and in a read only project.
 */
class ProjectChatsDialogTest {

    private val source =
        File("src/main/java/com/codeair/mhe/ui/PocketDevApp.kt").readText()
    private val viewModel =
        File("src/main/java/com/codeair/mhe/ui/MainViewModel.kt").readText()

    @Test
    fun `chat plus icon button opens the project chats dialog`() {
        // Chat bubble with a plus badge, labelled for accessibility.
        assertTrue(source.contains("Icons.AutoMirrored.Filled.Chat"))
        assertTrue(source.contains("contentDescription = \"Project chats\""))
        assertTrue(source.contains("chatPlusIcon: Boolean = false"))
        // Workspace and read only headers both use the icon button and
        // both open the dialog instead of creating a chat directly.
        assertEquals(2, Regex("chatPlusIcon = true").findAll(source).count())
        assertEquals(2, Regex("onNewChat = \\{ showChats = true \\}").findAll(source).count())
        assertEquals(2, Regex("ChatSwitcherDialog\\(").findAll(source).count() - 1)
        assertFalse(source.contains("HeaderMenuItem(\"Project chats\")"))
        // Papa order 30 Dec 2026: no back icon in the header. Right
        // side left to right is chat plus, three dot menu.
        val headerStart = source.indexOf("fun ConzyxHeader(")
        val headerEnd = source.indexOf("private fun HeaderPageTitle(", headerStart)
        assertTrue(headerStart >= 0 && headerEnd > headerStart)
        val header = source.substring(headerStart, headerEnd)
        assertFalse(header.contains("ArrowBack"))
        val chatPlusIndex = header.indexOf("contentDescription = \"Project chats\"")
        val threeDotIndex = header.indexOf("contentDescription = \"More options\"")
        assertTrue(chatPlusIndex >= 0)
        assertTrue(threeDotIndex > chatPlusIndex)
    }

    @Test
    fun `dialog creates a new chat in the same project and switches chats`() {
        val start = source.indexOf("private fun ChatSwitcherDialog(")
        assertTrue("dialog not found", start >= 0)
        val dialog = source.substring(start, source.indexOf("private fun FilesTab(", start))
        assertTrue(dialog.contains("Text(\"Project chats\")"))
        assertTrue(dialog.contains("Text(\"New chat\")"))
        assertTrue(dialog.contains("Button(onClick = onCreate"))
        assertTrue(dialog.contains("\"Current chat\""))
        assertTrue(dialog.contains("onSwitch(chat.id)"))
        assertTrue(dialog.contains("contentDescription = \"Rename chat\""))
        assertTrue(dialog.contains("contentDescription = \"Delete chat\""))
        // Workspace wiring: create and switch land back on the chat tab.
        assertTrue(source.contains("onCreateChat()"))
        assertTrue(source.contains("onSwitchChat(chatId)"))
        assertTrue(source.contains("onRename = onRenameChat"))
        assertTrue(source.contains("onDelete = onDeleteChat"))
        // Read only wiring: new chat opens that same project, switch,
        // rename and delete stay reachable from the same dialog.
        assertTrue(source.contains("onSwitchChat = viewModel::switchReadOnlyChat"))
        assertTrue(source.contains("onRenameChat = viewModel::renameReadOnlyChat"))
        assertTrue(source.contains("onDeleteChat = viewModel::deleteReadOnlyChat"))
        assertTrue(viewModel.contains("fun renameReadOnlyChat("))
        assertTrue(viewModel.contains("fun deleteReadOnlyChat("))
    }
}
