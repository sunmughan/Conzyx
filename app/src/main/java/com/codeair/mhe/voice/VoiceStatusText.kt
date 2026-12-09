package com.codeair.mhe.voice

/**
 * Spoken status text for the Voice ShowStatus screen, built from the real
 * current run state. Same sentence shape as the design:
 * "Builder is running. Step 3 of 5, workflow check in progress.
 *  One minute eight seconds elapsed. No errors so far."
 * Nothing is invented: a missing step, elapsed time or error count drops
 * its clause instead of being guessed.
 */
data class RunStatusInput(
    val agentTitle: String,
    val isRunning: Boolean,
    /** 1-based current step, null when the run has no step list. */
    val stepIndex: Int? = null,
    val stepTotal: Int? = null,
    val stepName: String? = null,
    val elapsedMillis: Long? = null,
    val errorCount: Int = 0,
)

fun buildSpokenStatus(input: RunStatusInput): String {
    val errors = when (input.errorCount) {
        0 -> "No errors so far."
        1 -> "One error so far."
        else -> "${numberToWords(input.errorCount)} errors so far."
    }
    if (!input.isRunning) return "${input.agentTitle} is idle. No run is active. $errors"
    val parts = mutableListOf("${input.agentTitle} is running.")
    val stepIndex = input.stepIndex
    val stepTotal = input.stepTotal
    if (stepIndex != null && stepTotal != null && stepTotal > 0) {
        val step = input.stepName?.trim()?.takeIf { it.isNotBlank() }
            ?.replaceFirstChar { it.lowercaseChar() }
        parts += if (step != null) {
            "Step $stepIndex of $stepTotal, $step in progress."
        } else {
            "Step $stepIndex of $stepTotal."
        }
    }
    input.elapsedMillis?.let { parts += "${formatSpokenDuration(it)} elapsed." }
    parts += errors
    return parts.joinToString(" ")
}

/** "One minute eight seconds", "Forty-two seconds", "Zero seconds". */
fun formatSpokenDuration(millis: Long): String {
    val totalSeconds = (millis.coerceAtLeast(0L) / 1000).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val minutePart = when (minutes) {
        0 -> null
        1 -> "One minute"
        else -> "${numberToWords(minutes)} minutes"
    }
    // Mid-sentence the seconds word is lowercase ("One minute eight
    // seconds"); standing alone it keeps its capital ("Forty-two seconds").
    val secondPart = when {
        seconds == 0 && minutes > 0 -> null
        seconds == 1 -> "One second"
        else -> "${numberToWords(seconds)} seconds"
    }?.let { if (minutePart != null) it.replaceFirstChar { c -> c.lowercaseChar() } else it }
    return listOfNotNull(minutePart, secondPart).joinToString(" ").ifBlank { "Zero seconds" }
}

/** Words for 0..99; larger numbers fall back to digits. */
fun numberToWords(n: Int): String {
    if (n < 0 || n > 99) return n.toString()
    val ones = listOf(
        "Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen",
    )
    if (n < 20) return ones[n]
    val tens = listOf("", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety")
    val ten = tens[n / 10]
    val one = n % 10
    return if (one == 0) ten else "$ten-${ones[one].lowercase()}"
}
