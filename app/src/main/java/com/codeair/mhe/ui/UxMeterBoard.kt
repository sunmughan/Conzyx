package com.codeair.mhe.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.codeair.mhe.model.AgentKind
import com.codeair.mhe.model.ProviderKind
import com.codeair.mhe.model.ProviderUsage
import com.codeair.mhe.session.AgentSessionStatus
import com.codeair.mhe.session.PersistedAgentSession
import java.net.URI
import java.util.Locale

/*
 * Chat header usage meter, background task board, preview share rule and
 * the pricing facts page. One honesty rule across all of it: numbers and
 * claims come only from a provider report or from code and docs in this
 * repo. Unknown shows a dash, never an estimate.
 */

/** Compact token count. Null is unknown and shows a dash. */
fun formatTokenCount(tokens: Long?): String {
    if (tokens == null) return "—"
    return when {
        tokens < 1_000L -> tokens.toString()
        tokens < 1_000_000L -> trimDecimal(tokens / 1_000.0) + "k"
        else -> trimDecimal(tokens / 1_000_000.0) + "M"
    }
}

private fun trimDecimal(value: Double): String {
    val text = String.format(Locale.US, "%.1f", value)
    return text.removeSuffix(".0")
}

/** Provider reported cost in USD. Null is unknown and shows a dash.
 * Small real costs keep enough decimals to never read as zero. */
fun formatCostUsd(costUsd: Double?): String {
    if (costUsd == null) return "—"
    if (costUsd == 0.0) return "$0"
    val raw = String.format(Locale.US, "%.6f", costUsd)
    val trimmed = raw.trimEnd('0')
    val decimals = trimmed.substringAfter('.', "")
    val fixed = when {
        decimals.length >= 2 -> trimmed
        decimals.length == 1 -> trimmed + "0"
        else -> trimmed + "00"
    }
    return "$" + fixed
}

/** Header chip text: total tokens, plus cost only when reported. */
fun usageChipText(usage: ProviderUsage?): String {
    if (usage == null || usage.isEmpty) return "— tok"
    val tokens = formatTokenCount(usage.totalTokens) + " tok"
    return if (usage.costUsd != null) tokens + " · " + formatCostUsd(usage.costUsd) else tokens
}

/**
 * True when an AI task cannot start without a saved key. Antigravity
 * signs in with Google and the Claude subscription provider logs in, so
 * neither needs a key here. Every other provider needs the saved key;
 * exploring without one still leaves terminal, files and preview usable.
 */
fun needsApiKey(agent: AgentKind, provider: ProviderKind, hasSavedKey: Boolean): Boolean {
    if (hasSavedKey) return false
    if (agent == AgentKind.ANTIGRAVITY) return false
    if (provider == ProviderKind.CLAUDE) return false
    return true
}

/**
 * A preview link other people can open. Only a public http or https URL
 * counts: localhost, loopback, private network and .local addresses work
 * on this phone only, and sharing them would hand out a dead link.
 * Conzyx has no deploy route of its own, so no public link is ever
 * invented here; a tunnel or deployed URL the agent really started is
 * shareable as is.
 */
fun shareablePreviewUrl(url: String?): String? {
    val raw = url?.trim().orEmpty()
    if (raw.isBlank()) return null
    val uri = runCatching { URI(raw) }.getOrNull() ?: return null
    if (uri.scheme != "http" && uri.scheme != "https") return null
    if (uri.userInfo != null) return null
    val host = uri.host?.lowercase() ?: return null
    if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) return null
    if (host == "::1" || host == "0.0.0.0") return null
    val octets = host.split(".").map { it.toIntOrNull() }
    if (octets.size == 4 && octets.all { it != null }) {
        val a = octets[0]!!
        val b = octets[1]!!
        val privateRange = a == 127 || a == 10 || a == 0 ||
            (a == 172 && b in 16..31) || (a == 192 && b == 168) ||
            (a == 169 && b == 254)
        if (privateRange) return null
    }
    return raw
}

/** One row on the background task board. */
data class TaskBoardEntry(
    val sessionId: String,
    val projectId: String,
    val chatId: String,
    val title: String,
    val projectTitle: String,
    val status: AgentSessionStatus,
    val startedAt: Long,
    val updatedAt: Long,
)

/**
 * Board rows from the real persisted session history, running first then
 * newest finished. The active chat run is added only when history has no
 * running row for it yet, so one task never appears twice.
 */
fun buildTaskBoard(
    history: List<PersistedAgentSession>,
    activeRunning: Boolean,
    activeProjectId: String?,
    activeProjectTitle: String?,
    activeChatId: String?,
    activeTaskTitle: String?,
    nowMillis: Long,
): List<TaskBoardEntry> {
    val entries = history.map { session ->
        TaskBoardEntry(
            sessionId = session.sessionId,
            projectId = session.projectId,
            chatId = session.chatId,
            title = session.recentTitle.ifBlank { "Task" },
            projectTitle = session.projectTitle,
            status = session.status,
            startedAt = session.startedAt,
            updatedAt = session.updatedAt,
        )
    }.toMutableList()
    val activeCovered = entries.any {
        it.status == AgentSessionStatus.RUNNING &&
            it.projectId == activeProjectId && it.chatId == activeChatId
    }
    if (activeRunning && !activeCovered && activeProjectId != null && activeChatId != null) {
        entries.add(
            TaskBoardEntry(
                sessionId = "active-$activeChatId",
                projectId = activeProjectId,
                chatId = activeChatId,
                title = activeTaskTitle?.takeIf { it.isNotBlank() } ?: "Task",
                projectTitle = activeProjectTitle.orEmpty(),
                status = AgentSessionStatus.RUNNING,
                startedAt = nowMillis,
                updatedAt = nowMillis,
            ),
        )
    }
    return entries.sortedWith(
        compareBy<TaskBoardEntry> { if (it.status == AgentSessionStatus.RUNNING) 0 else 1 }
            .thenByDescending { it.updatedAt },
    )
}

/**
 * Pricing and limits facts, each one traceable to this repo: the MIT
 * LICENSE file, README provider and requirement lines, and the meter
 * rule above. No Conzyx price, credit pack or free quota exists in code
 * or docs, so none is claimed here.
 */
val PRICING_FACTS: List<Pair<String, String>> = listOf(
    "The app" to "Conzyx is open source under the MIT license. The source is public and the app sells no AI credits.",
    "Your AI" to "Bring your own key or subscription. Conzyx never resells AI access, so AI cost is billed by your provider, not by Conzyx.",
    "Limits" to "Rate limits and usage caps come from your provider plan. Conzyx adds no cap of its own and cannot raise a provider cap.",
    "The meter" to "The chat header shows tokens and cost only when your provider reports them. A dash means not reported. Conzyx never estimates.",
    "No key yet" to "Explore first works without a key: terminal, files and preview run on the phone. AI tasks start after you add a key in Settings.",
    "Needs" to "ARM64 phone with Android 9 or newer. AI providers need network and your own key or subscription.",
)

/** Header meter chip. Icon and text sit as one group at exact centre. */
@Composable
fun UsageMeterChip(usage: ProviderUsage?, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.height(32.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 9.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    Icons.Default.Bolt,
                    contentDescription = "Usage",
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    usageChipText(usage),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
    Spacer(Modifier.width(4.dp))
}

/** Meter detail: reported numbers only, dash where unknown. */
@Composable
fun UsageDetailDialog(usage: ProviderUsage?, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Usage") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                UsageRow("Input", formatTokenCount(usage?.inputTokens))
                UsageRow("Output", formatTokenCount(usage?.outputTokens))
                UsageRow("Total", formatTokenCount(usage?.totalTokens))
                UsageRow("Cost", formatCostUsd(usage?.costUsd))
                Text(
                    "Only numbers your provider reported for this chat. " +
                        "A dash means not reported. Conzyx never estimates.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val source = usage?.source?.takeIf { it.isNotBlank() }
                if (source != null) {
                    Text(
                        "Reported by $source.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun UsageRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}

/**
 * Background task board: every running and recent task across projects,
 * from real session history. Task complete alerts already post through
 * NotificationCoordinator; the permission is asked only here, on this
 * screen, when the user taps Enable alerts.
 */
@Composable
fun TaskBoardDialog(
    entries: List<TaskBoardEntry>,
    onOpenEntry: (TaskBoardEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    fun alertsAllowed(): Boolean {
        val runtimeGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    var alertsOn by remember { mutableStateOf(alertsAllowed()) }
    val alertsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { alertsOn = alertsAllowed() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tasks") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!alertsOn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Get an alert when a task finishes.",
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    alertsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                                        )
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Text("Enable alerts", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
                if (entries.isEmpty()) {
                    Text(
                        "No tasks yet. Start one in chat and it shows here while it runs in the background.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(entries, key = { it.sessionId }) { entry ->
                            TaskBoardRow(entry) { onOpenEntry(entry) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun TaskBoardRow(entry: TaskBoardEntry, onClick: () -> Unit) {
    val icon: ImageVector
    val statusText: String
    when (entry.status) {
        AgentSessionStatus.RUNNING -> {
            icon = Icons.Default.Schedule
            statusText = "Running"
        }
        AgentSessionStatus.COMPLETED -> {
            icon = Icons.Default.CheckCircle
            statusText = "Done"
        }
        AgentSessionStatus.FAILED -> {
            icon = Icons.Default.Error
            statusText = "Failed"
        }
        AgentSessionStatus.INTERRUPTED -> {
            icon = Icons.Default.Schedule
            statusText = "Stopped"
        }
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                if (entry.status == AgentSessionStatus.RUNNING) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(icon, contentDescription = statusText, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    entry.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOf(entry.projectTitle, statusText)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Pricing and limits page body for Settings. Facts only, see PRICING_FACTS. */
@Composable
fun PricingFactsList() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PRICING_FACTS.forEach { (title, body) ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        body,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * First minute without a key: skip the key step and land in the app.
 * Honest about the split: terminal, files and preview work now, AI
 * tasks need the key later. No free AI is claimed anywhere here.
 */
@Composable
fun ExploreFirstBlock(onExploreFirst: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "No key yet? Terminal, files and preview work now. " +
                "AI tasks need your key, added later in Settings.",
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = onExploreFirst,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(13.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Explore first", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }
    }
}
