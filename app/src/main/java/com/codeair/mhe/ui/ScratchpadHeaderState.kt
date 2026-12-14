package com.codeair.mhe.ui

import com.codeair.mhe.model.ScratchpadItem
import com.codeair.mhe.model.TaskStatus

/** The header pill label. No dot, count, or status text is ever appended. */
const val SCRATCHPAD_PILL_LABEL = "Scratchpad"

enum class ScratchpadHeaderVisibility {
    HIDDEN,
    ACTIVE,
    COMPLETED_HIGHLIGHT,
}

/**
 * Modes controls the mode pills below and the Scratchpad pill above
 * together: one toggle shows both, the next toggle hides both.
 */
data class ModesControlsVisibility(
    val showModePills: Boolean,
    val showScratchpad: Boolean,
)

fun modesControlsVisibility(modesVisible: Boolean): ModesControlsVisibility =
    ModesControlsVisibility(
        showModePills = modesVisible,
        showScratchpad = modesVisible,
    )

fun scratchpadHeaderVisibility(
    items: List<ScratchpadItem>,
    isRunning: Boolean,
    modesVisible: Boolean,
    dismissed: Boolean,
): ScratchpadHeaderVisibility {
    if (!modesControlsVisibility(modesVisible).showScratchpad) {
        return ScratchpadHeaderVisibility.HIDDEN
    }
    if (dismissed || items.isEmpty()) return ScratchpadHeaderVisibility.HIDDEN
    if (!isRunning && items.all { it.status == TaskStatus.FINISHED }) {
        return ScratchpadHeaderVisibility.COMPLETED_HIGHLIGHT
    }
    val ongoingIncomplete = isRunning || items.any {
        it.status == TaskStatus.RUNNING || it.status == TaskStatus.PENDING
    }
    return if (ongoingIncomplete) {
        ScratchpadHeaderVisibility.ACTIVE
    } else {
        ScratchpadHeaderVisibility.HIDDEN
    }
}

/** Identifies one task list so dismissing it never hides the next one. */
fun scratchpadDismissalKey(items: List<ScratchpadItem>): String =
    items.joinToString(separator = "|") { "${it.id}:${it.status}" }
