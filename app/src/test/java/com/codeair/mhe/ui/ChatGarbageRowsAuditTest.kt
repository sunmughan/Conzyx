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
    fun `chat shows one thinking row and no synthesized garbage rows`() {
        val pocket = source("src/main/java/com/codeair/mhe/ui/PocketDevApp.kt")
        val disclosure = pocket.substringAfter("private fun ClaudeActivityDisclosure(\n    items:")
            .substringBefore("@Composable\nprivate fun AnimatedThinkingDots(")
        assertTrue(disclosure.contains("Thinking ·"))
        assertFalse(disclosure.contains("ActivityItem(\"Thought\""))
        assertFalse(disclosure.contains("ActivityItem(\"Ran tools\""))
        assertFalse(disclosure.contains("ActivityItem(\"Read repo files\""))
        assertFalse(disclosure.contains("ActivityItem(\"Ran GitHub workflow\""))
        assertFalse(disclosure.contains("No tools run yet"))
        assertFalse(disclosure.contains("No repo files read yet"))
        assertFalse(disclosure.contains("No workflow run started yet"))
        val workBlock = pocket.substringAfter("private fun WorkBlockCard(\n    message:")
            .substringBefore("@Composable\nprivate fun ClaudeActivityDisclosure(")
        assertFalse(workBlock.contains("Task stopped · Worked"))
        assertFalse(workBlock.contains("Task completed · Worked"))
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
