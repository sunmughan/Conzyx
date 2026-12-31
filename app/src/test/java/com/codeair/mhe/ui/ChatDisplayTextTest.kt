package com.codeair.mhe.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ChatDisplayTextTest {

    @Test
    fun `raw tool call block never renders in chat`() {
        val raw = """
            <tool_call>
            <function=bash>
            <parameter=command>
            pwd && ls -la
            </parameter>
            </function>
            </tool_call>
        """.trimIndent()
        val clean = cleanAssistantChatText(raw)
        assertEquals("Thinking", clean)
        assertFalse(clean.contains("tool_call"))
        assertFalse(clean.contains("pwd"))
    }

    @Test
    fun `clean text around a raw tool call survives`() {
        val mixed = "Checking the project now.\n<tool_call><function=bash>" +
            "<parameter=command>ls</parameter></function></tool_call>\nDone."
        assertEquals("Checking the project now.\n\nDone.", cleanAssistantChatText(mixed))
    }

    @Test
    fun `unfinished streaming tool call is cut`() {
        val streaming = "Working on it.\n<tool_call>\n<function=bash>\n<parameter=command>pwd"
        assertEquals("Working on it.", cleanAssistantChatText(streaming))
    }

    @Test
    fun `normal assistant text is untouched`() {
        assertEquals(
            "Hi! Tell me what you want to build or change.",
            cleanAssistantChatText("Hi! Tell me what you want to build or change."),
        )
    }
}
