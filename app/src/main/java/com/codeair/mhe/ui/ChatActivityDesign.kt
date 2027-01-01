package com.codeair.mhe.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.model.ActivityItem
import com.codeair.mhe.model.ChatAttachment

/**
 * Chat activity design, Papa reference 1 Jan 2027 (FreeBuff style):
 * coloured icon at the left of every row, each tool its own colour,
 * "Working for 1m 35s" header, Ran tools / Thought / Read document /
 * Workspace rows that expand on tap, and the expanded detail inside a
 * rounded outline card. Attachment is a proper file card and opens in a
 * bottom sheet with the extracted text.
 */

enum class ActivityKind { THOUGHT, RAN_TOOLS, READ_DOCUMENT, WORKSPACE, OTHER }

data class ActivityGroup(
    val kind: ActivityKind,
    val label: String,
    val items: List<ActivityItem>,
)

private val toolTitles = setOf(
    "bash", "write", "edit", "notebookedit", "webfetch", "websearch",
    "task", "todowrite", "multiedit", "apply_patch", "exec", "shell",
)

internal fun activityKindOf(item: ActivityItem): ActivityKind {
    val title = item.title.trim()
    val bare = title.removePrefix("Running ").removeSuffix(" completed").trim()
    return when {
        bare.equals("Think", true) || bare.equals("Thought", true) ||
            bare.equals("Thinking", true) -> ActivityKind.THOUGHT
        bare.equals("Read", true) || bare.equals("Glob", true) ||
            bare.equals("Grep", true) ||
            bare.contains("read document", true) ||
            bare.contains("read file", true) -> ActivityKind.READ_DOCUMENT
        bare.contains("workspace", true) ||
            bare.equals("Preview ready", true) -> ActivityKind.WORKSPACE
        item.isCommand || title.startsWith("Running ") ||
            bare.lowercase() in toolTitles -> ActivityKind.RAN_TOOLS
        else -> ActivityKind.OTHER
    }
}

internal fun activityLabelOf(item: ActivityItem): String {
    val bare = item.title.removePrefix("Running ").removeSuffix(" completed").trim()
    return when {
        activityKindOf(item) == ActivityKind.THOUGHT -> "Thought"
        item.isCommand || bare.equals("Bash", true) -> "Run"
        bare.equals("Glob", true) || bare.equals("Grep", true) -> "Find files"
        bare.equals("Read", true) -> "Read"
        bare.contains("read document", true) -> "Read document"
        activityKindOf(item) == ActivityKind.WORKSPACE -> "Workspace"
        else -> bare.replaceFirstChar { it.uppercase() }
    }
}

/** One line, one step. Only back to back Thought items merge into one row. */
internal fun groupActivityItems(items: List<ActivityItem>): List<ActivityGroup> {
    val groups = mutableListOf<ActivityGroup>()
    for (item in items) {
        val kind = activityKindOf(item)
        val last = groups.lastOrNull()
        if (kind == ActivityKind.THOUGHT && last?.kind == ActivityKind.THOUGHT) {
            groups[groups.lastIndex] = last.copy(items = last.items + item)
        } else {
            groups += ActivityGroup(kind, activityLabelOf(item), listOf(item))
        }
    }
    return groups
}

/** Each row keeps its own colour, exactly like the reference. */
internal fun activityKindColor(kind: ActivityKind): Color = when (kind) {
    ActivityKind.THOUGHT -> Color(0xFF38BDF8)
    ActivityKind.RAN_TOOLS -> Color(0xFF38BDF8)
    ActivityKind.READ_DOCUMENT -> Color(0xFF34D399)
    ActivityKind.WORKSPACE -> Color(0xFF2DD4BF)
    ActivityKind.OTHER -> Color(0xFF60A5FA)
}

internal fun activityItemColor(item: ActivityItem): Color {
    val bare = item.title.removePrefix("Running ").removeSuffix(" completed").trim()
    return when {
        item.isCommand || bare.equals("Bash", true) -> Color(0xFFF59E0B)
        bare.equals("Write", true) || bare.equals("Edit", true) ||
            bare.equals("MultiEdit", true) || bare.equals("NotebookEdit", true) ->
            Color(0xFFFBBF24)
        bare.equals("Read", true) -> Color(0xFF34D399)
        bare.equals("Glob", true) || bare.equals("Grep", true) ||
            bare.equals("WebSearch", true) -> Color(0xFFFACC15)
        bare.contains("approval", true) -> Color(0xFFF59E0B)
        bare.contains("stopped", true) || bare.contains("failed", true) ||
            bare.contains("rejected", true) -> Color(0xFFF87171)
        bare.contains("completed", true) || bare.contains("answered", true) ->
            Color(0xFF4ADE80)
        else -> activityKindColor(activityKindOf(item))
    }
}

internal fun activityKindIcon(kind: ActivityKind): ImageVector = when (kind) {
    ActivityKind.THOUGHT -> Icons.Default.AutoAwesome
    ActivityKind.RAN_TOOLS -> Icons.Default.AutoAwesome
    ActivityKind.READ_DOCUMENT -> Icons.Default.Power
    ActivityKind.WORKSPACE -> Icons.Default.Cloud
    ActivityKind.OTHER -> Icons.Default.AutoAwesome
}

internal fun activityItemIcon(item: ActivityItem): ImageVector {
    val bare = item.title.removePrefix("Running ").removeSuffix(" completed").trim()
    return when {
        item.isCommand || bare.equals("Bash", true) -> Icons.Default.Terminal
        bare.equals("Write", true) || bare.equals("Edit", true) ||
            bare.equals("MultiEdit", true) || bare.equals("NotebookEdit", true) ->
            Icons.Default.Edit
        bare.equals("Read", true) -> Icons.Default.Description
        bare.equals("Glob", true) || bare.equals("Grep", true) ||
            bare.equals("WebSearch", true) -> Icons.Default.Search
        else -> activityKindIcon(activityKindOf(item))
    }
}

internal fun formatWorkDuration(totalSeconds: Long): String = when {
    totalSeconds >= 3_600 -> "${totalSeconds / 3_600}h ${(totalSeconds % 3_600) / 60}m"
    totalSeconds >= 60 -> "${totalSeconds / 60}m ${totalSeconds % 60}s"
    else -> "${totalSeconds}s"
}

internal fun activitySummary(items: List<ActivityItem>): String? {
    var commands = 0
    var reads = 0
    var finds = 0
    var writes = 0
    for (item in items) {
        val bare = item.title.removePrefix("Running ").removeSuffix(" completed").trim()
        when {
            item.isCommand || bare.equals("Bash", true) -> commands++
            bare.equals("Read", true) -> reads++
            bare.equals("Glob", true) || bare.equals("Grep", true) -> finds++
            bare.equals("Write", true) || bare.equals("Edit", true) ||
                bare.equals("MultiEdit", true) -> writes++
        }
    }
    val parts = mutableListOf<String>()
    if (commands > 0) parts += "ran $commands command${if (commands == 1) "" else "s"}"
    if (reads > 0) parts += "read $reads file${if (reads == 1) "" else "s"}"
    if (finds > 0) parts += "found files"
    if (writes > 0) parts += "edited $writes file${if (writes == 1) "" else "s"}"
    if (parts.isEmpty()) return null
    return "Ran tools, " + parts.joinToString(", ")
}

@Composable
internal fun ActivityRows(
    items: List<ActivityItem>,
    headerText: String?,
    isRunning: Boolean,
    modifier: Modifier = Modifier,
) {
    val groups = remember(items) { groupActivityItems(items) }
    if (groups.isEmpty() && headerText == null) return
    Column(modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
        if (headerText != null) {
            Text(
                headerText,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 6.dp),
            )
        }
        activitySummary(items)?.let { summary ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.AutoAwesome,
                    null,
                    Modifier.size(20.dp),
                    tint = Color(0xFF38BDF8),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    summary,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        groups.forEach { group ->
            ActivityGroupRow(group = group, isRunning = isRunning)
        }
    }
}

@Composable
private fun ActivityGroupRow(group: ActivityGroup, isRunning: Boolean) {
    var expanded by remember(group.kind, group.label) { mutableStateOf(false) }
    val running = isRunning && group.items.any { !it.isComplete }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clickable { expanded = !expanded }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val firstItem = group.items.firstOrNull()
            Icon(
                firstItem?.let { activityItemIcon(it) } ?: activityKindIcon(group.kind),
                null,
                Modifier.size(20.dp),
                tint = firstItem?.let { activityItemColor(it) }
                    ?: activityKindColor(group.kind),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                group.label,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            val inlineDetail = group.items.firstOrNull()
                ?.takeIf { group.kind != ActivityKind.THOUGHT }
                ?.detail?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            if (inlineDetail.isNotBlank()) {
                Spacer(Modifier.width(10.dp))
                Text(
                    inlineDetail,
                    Modifier.weight(1f),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            if (running) {
                CircularProgressIndicator(
                    Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = firstItem?.let { activityItemColor(it) } ?: activityKindColor(group.kind),
                )
                Spacer(Modifier.width(8.dp))
            }
            Icon(
                if (expanded) Icons.Default.KeyboardArrowDown
                else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                if (expanded) "Collapse" else "Expand",
                Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                Modifier.padding(start = 32.dp, end = 0.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (group.kind == ActivityKind.THOUGHT) {
                    SelectionContainer {
                        Text(
                            group.items.joinToString("\n\n") {
                                it.detail.ifBlank { it.title }
                            },
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    group.items.forEach { item ->
                        ActivityDetailCard(item = item, showName = group.items.size > 1)
                    }
                }
            }
        }
    }
}

/** Expanded detail inside a rounded outline card, like the reference. */
@Composable
private fun ActivityDetailCard(item: ActivityItem, showName: Boolean) {
    val detail = item.detail.ifBlank { item.title }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            if (showName) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        activityItemIcon(item),
                        null,
                        Modifier.size(16.dp),
                        tint = activityItemColor(item),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        item.title.removePrefix("Running ").removeSuffix(" completed"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
            // Papa reference: the outline card scrolls left right, a long
            // line is never cut, scroll sideways to read the whole thing.
            SelectionContainer {
                Text(
                    detail,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = FontFamily.Monospace,
                    softWrap = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                )
            }
        }
    }
}

internal fun attachmentExtensionLabel(attachment: ChatAttachment): String {
    val ext = attachment.displayName.substringAfterLast('.', "")
        .takeIf { it.isNotBlank() && it.length <= 5 }
    if (ext != null) return ext.uppercase()
    return when {
        attachment.mimeType.startsWith("image/") -> "IMG"
        attachment.mimeType == "application/pdf" -> "PDF"
        else -> "FILE"
    }
}

internal fun isPreviewableText(attachment: ChatAttachment): Boolean {
    if (attachment.mimeType.startsWith("text/")) return true
    val ext = attachment.displayName.substringAfterLast('.', "").lowercase()
    return ext in setOf(
        "md", "txt", "log", "json", "kt", "java", "py", "js", "ts", "tsx",
        "jsx", "html", "css", "xml", "csv", "yml", "yaml", "toml", "sh",
        "gradle", "properties", "gitignore",
    )
}

internal fun formatAttachmentSize(bytes: Long): String = when {
    bytes >= 1_000_000 -> String.format("%.1f MB", bytes / 1_000_000.0)
    bytes >= 1_000 -> String.format("%.1f KB", bytes / 1_000.0)
    else -> "$bytes B"
}

/**
 * File card like the reference: big icon and extension centred as one
 * group on top, file name row at the bottom, outline all around.
 */
@Composable
internal fun AttachmentCard(
    attachment: ChatAttachment,
    onOpen: (() -> Unit)?,
    onSave: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier
            .widthIn(min = 180.dp, max = 240.dp)
            .then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            Box(
                Modifier.fillMaxWidth().height(84.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        if (attachment.mimeType.startsWith("image/")) Icons.Default.Image
                        else Icons.Default.Description,
                        null,
                        Modifier.size(28.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        attachmentExtensionLabel(attachment),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onRemove != null) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.align(Alignment.TopEnd).size(40.dp),
                    ) {
                        Text("✕", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.Description,
                    null,
                    Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        attachment.displayName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        formatAttachmentSize(attachment.sizeBytes),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onSave != null) {
                    IconButton(onClick = onSave, modifier = Modifier.size(40.dp)) {
                        Text("⬇", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/**
 * Bottom sheet preview like the reference: drag handle, file name,
 * "Extracted text" label, then the real file text scrollable inside.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AttachmentPreviewSheet(
    attachment: ChatAttachment,
    loadText: suspend (ChatAttachment) -> String,
    onOpenExternal: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var text by remember(attachment.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(attachment.id) {
        text = runCatching { loadText(attachment) }
            .getOrElse { "Preview could not be read." }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                attachment.displayName,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Extracted text",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            val loaded = text
            if (loaded == null) {
                Box(
                    Modifier.fillMaxWidth().height(160.dp),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator(Modifier.size(28.dp)) }
            } else {
                SelectionContainer {
                    Text(
                        loaded,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState()),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Close")
                }
                Button(onClick = onOpenExternal, modifier = Modifier.weight(1f)) {
                    Text("Open file")
                }
            }
        }
    }
}
