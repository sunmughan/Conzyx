package com.codeair.mhe.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserTest {

    @Test
    fun `stop phrases stop the task`() {
        assertEquals(VoiceCommand.StopTask, VoiceCommandParser.parse("stop"))
        assertEquals(VoiceCommand.StopTask, VoiceCommandParser.parse("Stop the task"))
        assertEquals(VoiceCommand.StopTask, VoiceCommandParser.parse("cancel task."))
    }

    @Test
    fun `a command word starting a longer sentence is dictation, never a command`() {
        // Word-boundary / exact-phrase match: the whole transcript must be
        // the command. "stop the music" must not stop a task.
        assertEquals(
            VoiceCommand.Dictate("stop the music"),
            VoiceCommandParser.parse("stop the music"),
        )
        assertEquals(
            VoiceCommand.Dictate("stop the task please"),
            VoiceCommandParser.parse("stop the task please"),
        )
        assertEquals(
            VoiceCommand.Dictate("stop the task now"),
            VoiceCommandParser.parse("stop the task now"),
        )
        assertEquals(
            VoiceCommand.Dictate("status update"),
            VoiceCommandParser.parse("status update"),
        )
        assertEquals(
            VoiceCommand.Dictate("resume the meeting"),
            VoiceCommandParser.parse("resume the meeting"),
        )
        assertEquals(
            VoiceCommand.Dictate("open command center please"),
            VoiceCommandParser.parse("open command center please"),
        )
        assertEquals(
            VoiceCommand.Dictate("show status now"),
            VoiceCommandParser.parse("show status now"),
        )
    }

    @Test
    fun `resume phrases resume the session`() {
        assertEquals(VoiceCommand.ResumeSession, VoiceCommandParser.parse("resume"))
        assertEquals(VoiceCommand.ResumeSession, VoiceCommandParser.parse("Resume session"))
    }

    @Test
    fun `command center phrases open it`() {
        assertEquals(VoiceCommand.OpenCommandCenter, VoiceCommandParser.parse("open command center"))
        assertEquals(VoiceCommand.OpenCommandCenter, VoiceCommandParser.parse("command center"))
    }

    @Test
    fun `status phrases show status`() {
        assertEquals(VoiceCommand.ShowStatus, VoiceCommandParser.parse("status"))
        assertEquals(VoiceCommand.ShowStatus, VoiceCommandParser.parse("What's the status?"))
        assertEquals(VoiceCommand.ShowStatus, VoiceCommandParser.parse("show status"))
    }

    @Test
    fun `screen commands match the six Voice screen phrases`() {
        assertEquals(VoiceScreenCommand.RUN_TESTS, VoiceCommandParser.parseScreenCommand("Run the tests"))
        assertEquals(VoiceScreenCommand.SHOW_STATUS, VoiceCommandParser.parseScreenCommand("show status"))
        assertEquals(VoiceScreenCommand.STOP_RUN, VoiceCommandParser.parseScreenCommand("Stop the run."))
        assertEquals(VoiceScreenCommand.SAVE_CHECKPOINT, VoiceCommandParser.parseScreenCommand("save a checkpoint"))
        assertEquals(VoiceScreenCommand.OPEN_GITHUB, VoiceCommandParser.parseScreenCommand("Open GitHub"))
        assertEquals(VoiceScreenCommand.READ_LAST_ANSWER, VoiceCommandParser.parseScreenCommand("read the last answer"))
    }

    @Test
    fun `a longer sentence is not a screen command`() {
        assertEquals(null, VoiceCommandParser.parseScreenCommand("run the tests now"))
        assertEquals(null, VoiceCommandParser.parseScreenCommand("please show status"))
    }

    @Test
    fun `anything else is dictation with original text`() {
        val parsed = VoiceCommandParser.parse("  Fix the login bug. ")
        assertTrue(parsed is VoiceCommand.Dictate)
        assertEquals("Fix the login bug.", (parsed as VoiceCommand.Dictate).text)
        assertEquals(
            VoiceCommand.Dictate("add a settings screen"),
            VoiceCommandParser.parse("add a settings screen"),
        )
    }
}
