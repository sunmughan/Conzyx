package com.codeair.mhe.ui

import com.codeair.mhe.workspace.WorkspaceCheckpoint

/** Changes screen sections, in display order: files first, rollback separate below. */
enum class ChangesSection { FILES, ROLLBACK }

val changesSectionOrder: List<ChangesSection> =
    listOf(ChangesSection.FILES, ChangesSection.ROLLBACK)

/** Rollback list stays compact until the user asks for all checkpoints. */
const val CHECKPOINT_VISIBLE_LIMIT = 5

fun visibleCheckpoints(
    checkpoints: List<WorkspaceCheckpoint>,
    showAll: Boolean,
): List<WorkspaceCheckpoint> =
    if (showAll) checkpoints else checkpoints.take(CHECKPOINT_VISIBLE_LIMIT)

/**
 * Auto checkpoints are labelled "Pre-task baseline: <goal>". The shared
 * prefix ate the row width and hid the actual name, so show the goal part.
 */
fun checkpointDisplayLabel(label: String): String {
    val trimmed = label.trim()
    val prefix = "Pre-task baseline:"
    if (!trimmed.startsWith(prefix)) return trimmed.ifBlank { "Checkpoint" }
    return trimmed.removePrefix(prefix).trim().ifBlank { "Pre-task base" }
}
