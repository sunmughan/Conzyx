package com.codeair.mhe.ui

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatGarbageRowsAuditTest {
    private fun source(path: String): String {
        val candidates = listOf(File(path), File("app/$path"), File("../$path"))
        return candidates.first { it.isFile }.readText()
    }

    @Test
    fun `chat shows reference step rows with working timer`() {
        // Papa reference 1 Jan 2027 supersedes the 30 Dec 2026 row removal:
        // one line per step, Thought, Run, Find files, Read, Workspace,
        // Working for timer live, Worked for total at the end.
        val pocket = source("src/main/java/com/codeair/mhe/ui/PocketDevApp.kt")
        val disclosure = pocket.substringAfter("private fun ClaudeActivityDisclosure(\n    items:")
            .substringBefore("@Composable\nprivate fun AnimatedThinkingDots(")
        assertTrue(disclosure.contains("ActivityRows("))
        assertTrue(disclosure.contains("\"Working for "))
        assertFalse(disclosure.contains("ActivityItem(\"Ran tools\""))
        assertFalse(disclosure.contains("ActivityItem(\"Read repo files\""))
        assertFalse(disclosure.contains("No tools run yet"))
        val workBlock = pocket.substringAfter("private fun WorkBlockCard(\n    message:")
            .substringBefore("@Composable\nprivate fun ClaudeActivityDisclosure(")
        assertTrue(workBlock.contains("ActivityRows("))
        assertTrue(workBlock.contains("\"Worked for "))
        val design = source("src/main/java/com/codeair/mhe/ui/ChatActivityDesign.kt")
        assertTrue(design.contains("horizontalScroll"))
        assertTrue(design.contains("AttachmentPreviewSheet"))
    }

    @Test
    fun `reconnect does not append chat garbage rows`() {
        val vm = source("src/main/java/com/codeair/mhe/ui/MainViewModel.kt")
        assertFalse(vm.contains("ActivityItem(\n                \"Connection interrupted\""))
        assertFalse(vm.contains("ActivityItem(\"Reconnecting\""))
    }

    @Test
    fun `saved api key falls back to any decryptable credential`() {
        val vault = source("src/main/java/com/codeair/mhe/data/ApiKeyVault.kt")
        assertTrue(vault.contains("return credentials(providerId).firstOrNull()?.secret"))
    }

    @Test
    fun `chat header is one compact strip and list starts below it`() {
        val pocket = source("src/main/java/com/codeair/mhe/ui/PocketDevApp.kt")
        val header = pocket.substringAfter("fun ConzyxHeader(\n    onMenuClick").substringBefore("private fun HeaderPageTitle(")
        assertTrue(header.contains(".height(48.dp)"))
        assertTrue(header.contains("Icons.Default.Menu"))
        assertTrue(header.contains("Icons.AutoMirrored.Filled.Chat"))
        assertTrue(header.contains("Icons.Default.MoreVert"))
        assertFalse(header.contains("ArrowBack"))
        assertFalse(header.contains("Icons.Default.GridView"))
        assertTrue(pocket.contains("contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp)"))
    }
}
