package com.codeair.mhe.voice

/**
 * Phase 5: voice commands.
 *
 * Speech recognition already dictates into the composer; this parser
 * lifts control phrases out of the transcript so a spoken "stop" stops
 * the running task instead of being sent to the agent as a prompt.
 * Matching is an exact normalized-phrase match: the whole transcript
 * must be one command phrase. A command word at the start of a longer
 * sentence ("stop the music", "status update") is dictation, never a
 * command, so dictation can never accidentally fire a command.
 */
sealed interface VoiceCommand {
    data object StopTask : VoiceCommand
    data object ResumeSession : VoiceCommand
    data object OpenCommandCenter : VoiceCommand
    data object ShowStatus : VoiceCommand
    data class Dictate(val text: String) : VoiceCommand
}

/** The six built-in commands on the Voice screen, in screen order. */
enum class VoiceScreenCommand {
    RUN_TESTS,
    SHOW_STATUS,
    STOP_RUN,
    SAVE_CHECKPOINT,
    OPEN_GITHUB,
    READ_LAST_ANSWER,
}

object VoiceCommandParser {
    private fun normalize(transcript: String): String =
        transcript.trim().lowercase()
            .replace("'", "")
            .replace(Regex("[.,!?;:]+$"), "")
            .replace(Regex("\\s+"), " ")

    /**
     * Exact-phrase match for the six Voice screen commands. Returns null
     * for anything else, so dictation never fires a screen command.
     */
    fun parseScreenCommand(transcript: String): VoiceScreenCommand? = when (normalize(transcript)) {
        "run the tests" -> VoiceScreenCommand.RUN_TESTS
        "show status" -> VoiceScreenCommand.SHOW_STATUS
        "stop the run" -> VoiceScreenCommand.STOP_RUN
        "save a checkpoint" -> VoiceScreenCommand.SAVE_CHECKPOINT
        "open github" -> VoiceScreenCommand.OPEN_GITHUB
        "read the last answer" -> VoiceScreenCommand.READ_LAST_ANSWER
        else -> null
    }

    private val commands: List<Pair<List<String>, VoiceCommand>> = listOf(
        listOf("stop the task", "stop task", "cancel the task", "cancel task", "stop") to
            VoiceCommand.StopTask,
        listOf("resume the session", "resume session", "resume the task", "resume task", "resume") to
            VoiceCommand.ResumeSession,
        listOf("open command center", "open the command center", "show command center", "command center") to
            VoiceCommand.OpenCommandCenter,
        listOf("show status", "what is the status", "whats the status", "status") to
            VoiceCommand.ShowStatus,
    )

    /**
     * Canonical phrase + what it does, shown in the in-app voice
     * commands list. One entry per command, in the order above.
     */
    val commandHelp: List<Pair<String, String>> = listOf(
        "Stop" to "Stops the running task",
        "Resume" to "Resumes an interrupted session",
        "Open command center" to "Opens the command center",
        "Show status" to "Shows the current task and session status",
    )

    /**
     * Parses a speech transcript. Anything that is not exactly one
     * command phrase comes back as [VoiceCommand.Dictate] with the
     * original text.
     */
    fun parse(transcript: String): VoiceCommand {
        val normalized = normalize(transcript)
        for ((phrases, command) in commands) {
            if (normalized in phrases) return command
        }
        return VoiceCommand.Dictate(transcript.trim())
    }
}
