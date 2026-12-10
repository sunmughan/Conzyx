@file:OptIn(ExperimentalMaterial3Api::class)

package com.codeair.mhe.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.data.AppPreferences
import com.codeair.mhe.network.GitHubClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.codeair.mhe.ui.theme.PocketGreen
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * My Tricks: small automations the user builds for themselves.
 * A trick is a stored recipe (template + optional target). Nothing here
 * pretends to run in the background: the daily report runs locally on
 * demand, watcher and reply tricks are armed recipes the user enables.
 */
enum class TrickTemplate(val label: String) {
    DAILY_REPORT("Daily report"),
    REPO_WATCHER("Repo watcher"),
    AUTO_REPLY("Auto reply"),
}

data class Trick(
    val id: String,
    val name: String,
    val description: String,
    val template: TrickTemplate,
    val enabled: Boolean,
    val runs: Int,
    val createdAtMillis: Long,
    val target: String = "",
    /** What starts the trick, e.g. "New pull request opened"; "" = not set. */
    val trigger: String = "",
    /** What the trick does, e.g. "Post a short summary in chat"; "" = not set. */
    val action: String = "",
    /** Steps saved from a chat that worked; empty for blank tricks. */
    val steps: List<String> = emptyList(),
) {
    val icon: ImageVector
        get() = when (template) {
            TrickTemplate.DAILY_REPORT -> Icons.Default.Description
            TrickTemplate.REPO_WATCHER -> Icons.Default.Visibility
            TrickTemplate.AUTO_REPLY -> Icons.Default.Reply
        }
}

internal val trickTriggers = listOf(
    "New pull request opened",
    "New issue opened",
    "Workflow run failed",
    "Every morning",
)

internal val trickActions = listOf(
    "Post a short summary in chat",
    "Reply and add a label",
    "Send a morning summary",
    "Flag the failure",
)

/** Template a trigger + action pair runs as. Morning summaries run locally; the rest are armed recipes. */
internal fun templateForTriggerAction(trigger: String, action: String): TrickTemplate = when {
    trigger == "Every morning" || action == "Send a morning summary" -> TrickTemplate.DAILY_REPORT
    trigger == "New pull request opened" || trigger == "Workflow run failed" -> TrickTemplate.REPO_WATCHER
    else -> TrickTemplate.AUTO_REPLY
}

/** Reverse of [templateForTriggerAction]: seed trigger/action when editing a trick of [template]. */
internal fun initialTriggerForTemplate(template: TrickTemplate): String = when (template) {
    TrickTemplate.DAILY_REPORT -> "Every morning"
    TrickTemplate.REPO_WATCHER -> "New pull request opened"
    TrickTemplate.AUTO_REPLY -> "New issue opened"
}

/** Reverse of [templateForTriggerAction]: seed trigger/action when editing a trick of [template]. */
internal fun initialActionForTemplate(template: TrickTemplate): String = when (template) {
    TrickTemplate.DAILY_REPORT -> "Send a morning summary"
    TrickTemplate.REPO_WATCHER -> "Post a short summary in chat"
    TrickTemplate.AUTO_REPLY -> "Reply and add a label"
}

internal data class TrickBadgeState(val name: String, val detail: String, val earned: Boolean)

/** Badge thresholds match the design: Starter 1, Builder 10, Master 25, streak badge 7 days. */
internal fun trickBadgeStates(trickCount: Int, streak: Int): List<TrickBadgeState> = listOf(
    TrickBadgeState("Trick Starter", "Built your first trick", trickCount >= 1),
    TrickBadgeState("Trick Builder", "Built 10 tricks", trickCount >= 10),
    TrickBadgeState("Trick Master", "Build 25 tricks", trickCount >= 25),
    TrickBadgeState("7 day trick streak", "Build a trick 7 days in a row", streak >= 7),
)

internal data class PastChat(
    val projectId: String,
    val projectName: String,
    val chatId: String,
    val title: String,
    val updatedAtMillis: Long,
)

private const val TRICKS_PREFS = "tricks_preferences"
private const val TRICKS_KEY = "tricks_json"
private const val RUN_DAYS_KEY = "trick_run_days_json"
private const val DAY_MILLIS = 86_400_000L

private fun epochDay(millis: Long): Long = millis / DAY_MILLIS

class TricksStore(private val context: Context) {
    private val prefs = context.getSharedPreferences(TRICKS_PREFS, Context.MODE_PRIVATE)

    fun loadTricks(): List<Trick> {
        val raw = prefs.getString(TRICKS_KEY, null) ?: return seedTricks()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                Trick(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    description = obj.optString("description", ""),
                    template = runCatching { TrickTemplate.valueOf(obj.optString("template", "DAILY_REPORT")) }.getOrDefault(TrickTemplate.DAILY_REPORT),
                    enabled = obj.optBoolean("enabled", true),
                    runs = obj.optInt("runs", 0),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                    target = obj.optString("target", ""),
                    trigger = obj.optString("trigger", ""),
                    action = obj.optString("action", ""),
                    steps = obj.optJSONArray("steps")?.let { arr ->
                        List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
                    } ?: emptyList(),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveTricks(tricks: List<Trick>) {
        val arr = JSONArray()
        tricks.forEach { trick ->
            arr.put(
                JSONObject()
                    .put("id", trick.id)
                    .put("name", trick.name)
                    .put("description", trick.description)
                    .put("template", trick.template.name)
                    .put("enabled", trick.enabled)
                    .put("runs", trick.runs)
                    .put("createdAtMillis", trick.createdAtMillis)
                    .put("target", trick.target)
                    .put("trigger", trick.trigger)
                    .put("action", trick.action)
                    .put("steps", JSONArray().apply { trick.steps.forEach { put(it) } }),
            )
        }
        prefs.edit().putString(TRICKS_KEY, arr.toString()).apply()
    }

    fun loadRunDays(): Set<Long> {
        val raw = prefs.getString(RUN_DAYS_KEY, null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i -> arr.getLong(i) }.toSet()
        }.getOrDefault(emptySet())
    }

    fun recordRunDay(day: Long) {
        val days = loadRunDays() + day
        val arr = JSONArray()
        days.forEach { arr.put(it) }
        prefs.edit().putString(RUN_DAYS_KEY, arr.toString()).apply()
    }

    private fun seedTricks(): List<Trick> {
        val now = System.currentTimeMillis()
        val seeded = listOf(
            Trick(
                id = "trick-auto-reply",
                name = "Auto reply trick",
                description = "Replies to new issues and adds labels",
                template = TrickTemplate.AUTO_REPLY,
                enabled = true,
                runs = 0,
                createdAtMillis = now,
            ),
            Trick(
                id = "trick-repo-watcher",
                name = "Repo watcher trick",
                description = "Flags failing workflows right away",
                template = TrickTemplate.REPO_WATCHER,
                enabled = true,
                runs = 0,
                createdAtMillis = now,
            ),
            Trick(
                id = "trick-daily-report",
                name = "Daily report trick",
                description = "Sends a morning summary of runs",
                template = TrickTemplate.DAILY_REPORT,
                enabled = true,
                runs = 0,
                createdAtMillis = now,
            ),
        )
        saveTricks(seeded)
        return seeded
    }
}

internal fun currentStreak(runDays: Set<Long>): Int {
    var day = epochDay(System.currentTimeMillis())
    if (day !in runDays) day -= 1
    var streak = 0
    while (day in runDays) {
        streak += 1
        day -= 1
    }
    return streak
}

internal fun weekDays(): List<Long> {
    val cal = Calendar.getInstance()
    cal.firstDayOfWeek = Calendar.MONDAY
    cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return List(7) { index ->
        val dayCal = cal.clone() as Calendar
        dayCal.add(Calendar.DAY_OF_YEAR, index)
        epochDay(dayCal.timeInMillis)
    }
}

internal val weekDayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

internal val weekDayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

/** Streak celebration as a full screen, matching the design: orange
 * gradient card, big streak number, weekday chips with day names and a
 * ✓ under done days, real progress toward Trick Master, green Continue. */
@Composable
private fun StreakCelebrationScreen(
    streak: Int,
    tricksBuilt: Int,
    runDays: Set<Long>,
    onContinue: () -> Unit,
) {
    val days = weekDays()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(listOf(Color(0xFFFF9A3D), Color(0xFFF79009))),
                    shape = RoundedCornerShape(20.dp),
                )
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("🔥 TRICK STREAK", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, softWrap = false)
                Text("$streak", fontSize = 84.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, softWrap = false)
                Text("$streak Day Trick Streak!", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, softWrap = false)
                Text(
                    "You built a trick with Conzyx $streak ${if (streak == 1) "day" else "days"} in a row.",
                    fontSize = 13.sp,
                    color = Color.White,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    days.forEachIndexed { index, day ->
                        val ran = day in runDays
                        Column(
                            Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(weekDayNames[index], fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, softWrap = false)
                            Box(
                                modifier = Modifier.size(30.dp)
                                    .background(
                                        color = Color.White.copy(alpha = if (ran) 0.35f else 0.15f),
                                        shape = RoundedCornerShape(8.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (ran) Text("✓", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
        Text("Tricks built $tricksBuilt of 25 for Trick Master", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        LinearProgressIndicator(
            progress = { (tricksBuilt / 25f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFFF79009),
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
        ) {
            Text("Continue", maxLines = 1, softWrap = false)
        }
        Text(
            if (tricksBuilt < 25) "Next badge: Trick Master at 25 tricks built." else "Trick Master earned.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(millis))

@Composable
fun TricksScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { TricksStore(context) }
    var tricks by remember { mutableStateOf(store.loadTricks()) }
    var runDays by remember { mutableStateOf(store.loadRunDays()) }
    var route by rememberSaveable { mutableStateOf("list") }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var editId by rememberSaveable { mutableStateOf<String?>(null) }
    var celebrationStreak by remember { mutableStateOf<Int?>(null) }
    var reportText by remember { mutableStateOf<String?>(null) }
    var reportTitle by remember { mutableStateOf("Daily report") }

    fun refresh() {
        tricks = store.loadTricks()
        runDays = store.loadRunDays()
    }

    fun updateTrick(updated: Trick) {
        store.saveTricks(tricks.map { if (it.id == updated.id) updated else it })
        refresh()
    }

    fun runDailyReport(trick: Trick) {
        val today = epochDay(System.currentTimeMillis())
        val isNewStreakDay = today !in runDays
        val projects = runCatching { AppPreferences(context).loadProjects() }.getOrDefault(emptyList())
        val date = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date())
        val lines = buildString {
            append("Daily report - $date\n")
            append("Projects: ${projects.size}\n")
            projects.forEach { append("- ${it.name}\n") }
            append("Tricks built: ${tricks.size}")
        }
        store.recordRunDay(today)
        updateTrick(trick.copy(runs = trick.runs + 1))
        reportTitle = "Daily report"
        reportText = lines
        if (isNewStreakDay) celebrationStreak = currentStreak(store.loadRunDays())
    }

    // Repo watcher "Try it": a real on-demand check of the trick's repo
    // workflows (unauthenticated, so public repos only). With no repo
    // picked there is nothing to check — open the detail instead.
    fun checkRepoWatcher(trick: Trick) {
        val repo = trick.target.trim()
        if (repo.isBlank() || !repo.contains("/")) {
            detailId = trick.id
            route = "detail"
            return
        }
        scope.launch(Dispatchers.IO) {
            val today = epochDay(System.currentTimeMillis())
            val isNewStreakDay = today !in store.loadRunDays()
            val result = runCatching { GitHubClient().listWorkflowRuns("", repo) }.getOrNull()
            val text = when {
                result == null -> "Could not reach GitHub for $repo. Check the repo name and network, then try again."
                result.isEmpty() -> "No workflow runs found for $repo."
                else -> {
                    val failing = result.filter { it.conclusion == "failure" }
                    val latest = result.maxByOrNull { it.runNumber }
                    buildString {
                        append("Repo watcher — $repo\n")
                        latest?.let {
                            append("Latest run: ${it.name} — ${it.status}${it.conclusion?.let { c -> ", $c" } ?: ""}\n")
                        }
                        append("Failing runs: ${failing.size} of ${result.size}")
                    }
                }
            }
            store.recordRunDay(today)
            updateTrick(trick.copy(runs = trick.runs + 1))
            reportTitle = "Repo watcher"
            reportText = text
            if (isNewStreakDay) celebrationStreak = currentStreak(store.loadRunDays())
        }
    }

    BackHandler(enabled = celebrationStreak != null) { celebrationStreak = null }
    BackHandler(enabled = celebrationStreak == null && route != "list") { route = "list" }

    reportText?.let { text ->
        AlertDialog(
            onDismissRequest = { reportText = null },
            title = { Text(reportTitle, maxLines = 1, softWrap = false) },
            text = { Text(text) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share daily report"))
                        reportText = null
                    },
                ) { Text("Share", maxLines = 1, softWrap = false) }
            },
            dismissButton = {
                TextButton(onClick = { reportText = null }) {
                    Text("Close", maxLines = 1, softWrap = false)
                }
            },
        )
    }

    // Streak celebration is a full screen, replacing the list while shown.
    if (celebrationStreak != null) {
        StreakCelebrationScreen(
            streak = celebrationStreak!!,
            tricksBuilt = tricks.size,
            runDays = runDays,
            onContinue = { celebrationStreak = null },
        )
    } else when (route) {
        "detail" -> {
            val trick = tricks.firstOrNull { it.id == detailId }
            if (trick == null) {
                route = "list"
            } else {
                TrickDetailScreen(
                    trick = trick,
                    onBack = { route = "list" },
                    onToggle = { enabled -> updateTrick(trick.copy(enabled = enabled)) },
                    onRun = { runDailyReport(trick) },
                    onEdit = { editId = trick.id; route = "edit" },
                    onDelete = {
                        store.saveTricks(tricks.filter { it.id != trick.id })
                        refresh()
                        route = "list"
                    },
                )
            }
        }
        "edit" -> {
            val trick = tricks.firstOrNull { it.id == editId }
            if (trick == null) {
                route = "list"
            } else {
                BuildTrickScreen(
                    onBack = { route = "detail" },
                    initialName = trick.name,
                    initialTemplate = trick.template,
                    initialTarget = trick.target,
                    submitLabel = "Save changes",
                    onCreate = { name, template, target, _, _, _ ->
                        updateTrick(
                            trick.copy(
                                name = name.trim(),
                                template = template,
                                target = target.trim(),
                                description = when (template) {
                                    TrickTemplate.DAILY_REPORT -> "Sends a morning summary of runs"
                                    TrickTemplate.REPO_WATCHER -> "Flags failing workflows right away"
                                    TrickTemplate.AUTO_REPLY -> "Replies to new issues and adds labels"
                                },
                            ),
                        )
                        route = "detail"
                    },
                )
            }
        }
        "build" -> {
            BuildTrickScreen(
                onBack = { route = "list" },
                onCreate = { name, template, target, trigger, action, steps ->
                    val created = Trick(
                        id = UUID.randomUUID().toString(),
                        name = name.trim(),
                        description = if (steps.isNotEmpty()) {
                            "Saved from a chat that worked."
                        } else when (template) {
                            TrickTemplate.DAILY_REPORT -> "Sends a morning summary of runs"
                            TrickTemplate.REPO_WATCHER -> "Flags failing workflows right away"
                            TrickTemplate.AUTO_REPLY -> "Replies to new issues and adds labels"
                        },
                        template = template,
                        enabled = true,
                        runs = 0,
                        createdAtMillis = System.currentTimeMillis(),
                        target = target.trim(),
                        trigger = trigger,
                        action = action,
                        steps = steps,
                    )
                    store.saveTricks(tricks + created)
                    refresh()
                    // Building on a consecutive day is what the streak
                    // celebrates, so it fires here, not only on a report run.
                    val today = epochDay(System.currentTimeMillis())
                    if (today !in runDays) {
                        store.recordRunDay(today)
                        refresh()
                        celebrationStreak = currentStreak(store.loadRunDays())
                    }
                    route = "list"
                },
            )
        }
        else -> {
            TricksListScreen(
                tricks = tricks,
                runDays = runDays,
                projectCount = runCatching { AppPreferences(context).loadProjects().size }.getOrDefault(0),
                onOpenTrick = { id ->
                    detailId = id
                    route = "detail"
                },
                onTryTrick = { trick ->
                    // "Try it" runs the tapped trick's own action: the daily
                    // report builds a report, the repo watcher checks the
                    // repo's workflows now. Auto reply has no safe on-demand
                    // run, so it opens the detail instead.
                    when (trick.template) {
                        TrickTemplate.DAILY_REPORT -> runDailyReport(trick)
                        TrickTemplate.REPO_WATCHER -> checkRepoWatcher(trick)
                        TrickTemplate.AUTO_REPLY -> {
                            detailId = trick.id
                            route = "detail"
                        }
                    }
                },
                onBuild = { route = "build" },
            )
        }
    }
}

@Composable
private fun TricksListScreen(
    tricks: List<Trick>,
    runDays: Set<Long>,
    projectCount: Int,
    onOpenTrick: (String) -> Unit,
    onTryTrick: (Trick) -> Unit,
    onBuild: () -> Unit,
) {
    val streak = currentStreak(runDays)
    // Trick of the day is pinned to the Repo watcher trick, not rotated.
    val trickOfTheDay = tricks.firstOrNull { it.template == TrickTemplate.REPO_WATCHER }
    val days = weekDays()
    val today = epochDay(System.currentTimeMillis())

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("My Tricks", maxLines = 1, softWrap = false) },
            actions = {
                IconButton(onClick = onBuild) {
                    Icon(Icons.Default.Add, contentDescription = "Build a new trick", tint = PocketGreen)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Tricks built", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            Text("${tricks.size}", fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            Text("Across $projectCount ${if (projectCount == 1) "project" else "projects"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Trick streak", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            Text("🔥 $streak ${if (streak == 1) "day" else "days"}", fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            Text("Build again tomorrow", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    days.forEachIndexed { index, day ->
                        val ran = day in runDays
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .background(
                                    color = if (ran) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(9.dp),
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (day == today && !ran) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(9.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                weekDayLetters[index],
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (ran) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            trickOfTheDay?.let { trick ->
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Trick of the day", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            Spacer(Modifier.height(4.dp))
                            Text(trick.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            Text(
                                "Watches your repo and flags failing workflows the moment they break.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.clickable { onTryTrick(trick) },
                                ) {
                                    Text(
                                        "Try it",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                val badges = trickBadgeStates(tricks.size, streak)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Trick badges", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        badges.take(2).forEach { badge ->
                            TrickBadge(badge, modifier = Modifier.weight(1f))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        badges.drop(2).forEach { badge ->
                            TrickBadge(badge, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            item {
                Text("My Tricks", fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }

            items(tricks, key = { it.id }) { trick ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().clickable { onOpenTrick(trick.id) },
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(trick.icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(trick.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            Text(trick.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        // Badge only: enable/disable lives on the detail
                        // screen's Active toggle.
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Text(
                                if (trick.enabled) "Live" else "Paused",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onBuild,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                ) {
                    Text("Build a new trick", maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun TrickBadge(badge: TrickBadgeState, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (badge.earned) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier,
    ) {
        Column(
            Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (badge.earned) PocketGreen else MaterialTheme.colorScheme.surfaceVariant,
                border = if (badge.earned) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Text(
                    if (badge.earned) "Earned" else "Locked",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (badge.earned) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!badge.earned) {
                    Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    badge.name,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (badge.earned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                badge.detail,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrickDetailScreen(
    trick: Trick,
    onBack: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete trick?", maxLines = 1, softWrap = false) },
            text = { Text("This removes ${trick.name}. You can build it again later.") },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDelete() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", maxLines = 1, softWrap = false)
                }
            },
        )
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Trick detail", maxLines = 1, softWrap = false)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Text(
                            if (trick.enabled) "Live" else "Off",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(trick.icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(trick.template.label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                Text(trick.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (trick.template == TrickTemplate.AUTO_REPLY) {
                                "Replies to new GitHub issues with a first response and labels, so nothing waits unanswered."
                            } else {
                                trick.description
                            },
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        // Live badge is neutral grey, not green.
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Text(
                                if (trick.enabled) "Live" else "Off",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
            // How it works (10.34): the real trigger and action for this
            // template. Watcher and reply tricks are armed recipes — their
            // trigger is what would fire them, not a run that already ran.
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("How it works", fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        val trigger = trick.trigger.ifBlank {
                            when (trick.template) {
                                TrickTemplate.DAILY_REPORT -> "You run it from Tricks"
                                TrickTemplate.REPO_WATCHER -> "Repo ${trick.target.ifBlank { "you pick" }} changes"
                                TrickTemplate.AUTO_REPLY -> "New issue opened in Conzyx"
                            }
                        }
                        val action = trick.action.ifBlank {
                            when (trick.template) {
                                TrickTemplate.DAILY_REPORT -> "Builds a short report of your projects for today"
                                TrickTemplate.REPO_WATCHER -> "Tells you when the repo changes"
                                TrickTemplate.AUTO_REPLY -> "Posts a reply and adds a label"
                            }
                        }
                        val builtWith = if (trick.template == TrickTemplate.AUTO_REPLY) {
                            "GitHub MCP and Builder agent"
                        } else {
                            "${trick.template.label} template, runs on this device"
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Trigger", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            Text(trigger, fontSize = 14.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Action", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            Text(action, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Built with", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            Text(
                                builtWith,
                                fontSize = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(start = 8.dp),
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Runs so far", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                // No error counter is stored for tricks, so
                                // none is claimed — only the real run count.
                                Text(
                                    if (trick.runs == 0) "No runs yet" else "${trick.runs} runs",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                if (trick.enabled) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    ) {
                                        Text(
                                            "Active",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (trick.trigger.isNotBlank() || trick.action.isNotBlank() || trick.steps.isNotEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("How it works", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            if (trick.trigger.isNotBlank()) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Trigger", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                    Text(trick.trigger, fontSize = 13.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (trick.action.isNotBlank()) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Action", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                    Text(trick.action, fontSize = 13.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (trick.steps.isNotEmpty()) {
                                Text("Saved steps", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                trick.steps.forEachIndexed { index, step ->
                                    Text("${index + 1}. $step", fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Active", fontSize = 14.sp, maxLines = 1, softWrap = false)
                            Switch(checked = trick.enabled, onCheckedChange = onToggle)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Runs", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            Text("${trick.runs}", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Created", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            Text(formatDate(trick.createdAtMillis), fontSize = 14.sp, maxLines = 1, softWrap = false)
                        }
                        if (trick.target.isNotBlank()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Watching", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                Text(trick.target, fontSize = 14.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            // shortcut: only the daily report runs locally today. Watcher and
            // reply tricks are armed recipes; their execution is the next step.
            if (trick.template == TrickTemplate.DAILY_REPORT) {
                item {
                    Button(
                        onClick = onRun,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                    ) {
                        Text("Run this trick", maxLines = 1, softWrap = false)
                    }
                }
            }
            item {
                Button(
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Text("Edit trick", maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.height(4.dp))
            }
            item {
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete trick", color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun BuildTrickScreen(
    onBack: () -> Unit,
    onCreate: (name: String, template: TrickTemplate, target: String, trigger: String, action: String, steps: List<String>) -> Unit,
    initialName: String = "PR summary trick",
    initialTemplate: TrickTemplate = TrickTemplate.REPO_WATCHER,
    initialTarget: String = "",
    submitLabel: String = "Save trick",
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf(initialName) }
    var startFrom by rememberSaveable { mutableStateOf("chat") }
    var trigger by rememberSaveable { mutableStateOf(initialTriggerForTemplate(initialTemplate)) }
    var action by rememberSaveable { mutableStateOf(initialActionForTemplate(initialTemplate)) }
    var target by rememberSaveable { mutableStateOf(initialTarget) }
    var saveHint by rememberSaveable { mutableStateOf<String?>(null) }
    var pastChats by remember { mutableStateOf<List<PastChat>>(emptyList()) }
    var selectedChat by remember { mutableStateOf<PastChat?>(null) }
    var selectedChatSteps by remember { mutableStateOf<List<String>>(emptyList()) }
    var showChatPicker by remember { mutableStateOf(false) }
    var showTriggerPicker by remember { mutableStateOf(false) }
    var showActionPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        pastChats = withContext(Dispatchers.IO) {
            val prefs = AppPreferences(context)
            prefs.loadProjects().flatMap { project ->
                prefs.loadProjectChats(project.id).map { chat ->
                    PastChat(project.id, project.name, chat.id, chat.title, chat.updatedAtMillis)
                }
            }.sortedByDescending { it.updatedAtMillis }.take(20)
        }
        // Repo field starts with the current project: the most recently
        // used project, from the chats just loaded.
        if (target.isBlank()) {
            pastChats.firstOrNull()?.let { target = it.projectName }
        }
    }

    fun pickChat(chat: PastChat) {
        selectedChat = chat
        showChatPicker = false
        selectedChatSteps = emptyList()
        scope.launch(Dispatchers.IO) {
            val messages = AppPreferences(context).loadMessages(chat.projectId, chat.chatId)
            selectedChatSteps = messages
                .filter { it.fromUser }
                .map { it.text.trim() }
                .filter { it.isNotBlank() }
                .take(10)
        }
    }

    if (showChatPicker) {
        AlertDialog(
            onDismissRequest = { showChatPicker = false },
            title = { Text("Choose a chat", maxLines = 1, softWrap = false) },
            text = {
                if (pastChats.isEmpty()) {
                    Text("No past chats yet — start a chat first.")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 350.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(pastChats, key = { it.projectId + "/" + it.chatId }) { chat ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth().clickable { pickChat(chat) },
                            ) {
                                Column(Modifier.padding(11.dp)) {
                                    Text(chat.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                    Text(chat.projectName, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChatPicker = false }) { Text("Cancel", maxLines = 1, softWrap = false) }
            },
        )
    }
    if (showTriggerPicker) {
        AlertDialog(
            onDismissRequest = { showTriggerPicker = false },
            title = { Text("Trigger", maxLines = 1, softWrap = false) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    trickTriggers.forEach { option ->
                        Row(
                            Modifier.fillMaxWidth().clickable { trigger = option; showTriggerPicker = false }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = trigger == option, onClick = { trigger = option; showTriggerPicker = false })
                            Spacer(Modifier.width(8.dp))
                            Text(option, fontSize = 14.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTriggerPicker = false }) { Text("Cancel", maxLines = 1, softWrap = false) }
            },
        )
    }
    if (showActionPicker) {
        AlertDialog(
            onDismissRequest = { showActionPicker = false },
            title = { Text("Action", maxLines = 1, softWrap = false) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    trickActions.forEach { option ->
                        Row(
                            Modifier.fillMaxWidth().clickable { action = option; showActionPicker = false }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = action == option, onClick = { action = option; showActionPicker = false })
                            Spacer(Modifier.width(8.dp))
                            Text(option, fontSize = 14.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showActionPicker = false }) { Text("Cancel", maxLines = 1, softWrap = false) }
            },
        )
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(if (initialName.isNotBlank()) "Edit trick" else "Build a trick", maxLines = 1, softWrap = false) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "Turn a repeated task into a trick you can run again in one tap.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Trick name", maxLines = 1, softWrap = false) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Text("Start from", fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (startFrom == "chat") MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().clickable { startFrom = "chat" },
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                            if (startFrom == "chat") Text("✓", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("A chat that worked", fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            Text("Save the steps as a trick", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (startFrom == "blank") MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().clickable { startFrom = "blank" },
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                            if (startFrom == "blank") Text("✓", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Blank trick", fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            Text("Pick a trigger and an action", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (startFrom == "chat") {
                item {
                    if (pastChats.isEmpty()) {
                        Text(
                            "No past chats yet — start a chat first.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable { showChatPicker = true },
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Chat that worked", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                    Text(
                                        selectedChat?.let { "${it.projectName} · ${it.title}" } ?: "Choose a chat",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (selectedChatSteps.isNotEmpty()) {
                                        Text(
                                            "${selectedChatSteps.size} steps saved",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                                Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().clickable { showTriggerPicker = true },
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Trigger", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            Text(trigger, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().clickable { showActionPicker = true },
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Action", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            Text(action, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (trigger != "Every morning") {
                item {
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it },
                        label = { Text("Repo owner/name", maxLines = 1, softWrap = false) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                Button(
                    onClick = {
                        // Enabled by default; validate on tap instead.
                        when {
                            name.isBlank() -> saveHint = "Enter a trick name first."
                            startFrom == "chat" && selectedChat == null -> saveHint = "Choose a chat first, or start from a blank trick."
                            else -> {
                                saveHint = null
                                onCreate(
                                    name,
                                    templateForTriggerAction(trigger, action),
                                    target,
                                    trigger,
                                    action,
                                    if (startFrom == "chat") selectedChatSteps else emptyList(),
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                ) {
                    Text(submitLabel, maxLines = 1, softWrap = false)
                }
                saveHint?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Saved tricks appear in My Tricks and count toward your badges.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
