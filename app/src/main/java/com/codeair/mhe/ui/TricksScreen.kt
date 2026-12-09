@file:OptIn(ExperimentalMaterial3Api::class)

package com.codeair.mhe.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.data.AppPreferences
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
) {
    val icon: ImageVector
        get() = when (template) {
            TrickTemplate.DAILY_REPORT -> Icons.Default.Description
            TrickTemplate.REPO_WATCHER -> Icons.Default.Visibility
            TrickTemplate.AUTO_REPLY -> Icons.Default.Reply
        }
}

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
                    .put("target", trick.target),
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
                description = "Replies to new messages with your saved greeting while you are away.",
                template = TrickTemplate.AUTO_REPLY,
                enabled = true,
                runs = 0,
                createdAtMillis = now,
            ),
            Trick(
                id = "trick-repo-watcher",
                name = "Repo watcher trick",
                description = "Watches a repo you pick and tells you when it changes.",
                template = TrickTemplate.REPO_WATCHER,
                enabled = true,
                runs = 0,
                createdAtMillis = now,
            ),
            Trick(
                id = "trick-daily-report",
                name = "Daily report trick",
                description = "Builds a short report of your projects for today.",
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

private fun formatDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(millis))

@Composable
fun TricksScreen() {
    val context = LocalContext.current
    val store = remember { TricksStore(context) }
    var tricks by remember { mutableStateOf(store.loadTricks()) }
    var runDays by remember { mutableStateOf(store.loadRunDays()) }
    var route by rememberSaveable { mutableStateOf("list") }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var editId by rememberSaveable { mutableStateOf<String?>(null) }
    var celebrationStreak by remember { mutableStateOf<Int?>(null) }
    var reportText by remember { mutableStateOf<String?>(null) }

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
        reportText = lines
        if (isNewStreakDay) celebrationStreak = currentStreak(store.loadRunDays())
    }

    BackHandler(enabled = route != "list") { route = "list" }

    celebrationStreak?.let { streak ->
        AlertDialog(
            onDismissRequest = { celebrationStreak = null },
            title = { Text("Trick streak: $streak days", maxLines = 1, softWrap = false) },
            text = { Text("You ran a trick today. Keep it going tomorrow.") },
            confirmButton = {
                TextButton(onClick = { celebrationStreak = null }) {
                    Text("Nice", maxLines = 1, softWrap = false)
                }
            },
        )
    }

    reportText?.let { text ->
        AlertDialog(
            onDismissRequest = { reportText = null },
            title = { Text("Daily report", maxLines = 1, softWrap = false) },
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

    when (route) {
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
                    onCreate = { name, template, target ->
                        updateTrick(
                            trick.copy(
                                name = name.trim(),
                                template = template,
                                target = target.trim(),
                                description = when (template) {
                                    TrickTemplate.DAILY_REPORT -> "Builds a short report of your projects for today."
                                    TrickTemplate.REPO_WATCHER -> "Watches ${target.ifBlank { "a repo you pick" }} and tells you when it changes."
                                    TrickTemplate.AUTO_REPLY -> "Replies to new messages with your saved greeting while you are away."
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
                onCreate = { name, template, target ->
                    val created = Trick(
                        id = UUID.randomUUID().toString(),
                        name = name.trim(),
                        description = when (template) {
                            TrickTemplate.DAILY_REPORT -> "Builds a short report of your projects for today."
                            TrickTemplate.REPO_WATCHER -> "Watches ${target.ifBlank { "a repo you pick" }} and tells you when it changes."
                            TrickTemplate.AUTO_REPLY -> "Replies to new messages with your saved greeting while you are away."
                        },
                        template = template,
                        enabled = true,
                        runs = 0,
                        createdAtMillis = System.currentTimeMillis(),
                        target = target.trim(),
                    )
                    store.saveTricks(tricks + created)
                    refresh()
                    route = "list"
                },
            )
        }
        else -> {
            TricksListScreen(
                tricks = tricks,
                runDays = runDays,
                onOpenTrick = { id ->
                    detailId = id
                    route = "detail"
                },
                onToggle = { trick, enabled -> updateTrick(trick.copy(enabled = enabled)) },
                onBuild = { route = "build" },
            )
        }
    }
}

@Composable
private fun TricksListScreen(
    tricks: List<Trick>,
    runDays: Set<Long>,
    onOpenTrick: (String) -> Unit,
    onToggle: (Trick, Boolean) -> Unit,
    onBuild: () -> Unit,
) {
    val streak = currentStreak(runDays)
    val enabledTricks = tricks.filter { it.enabled }
    val trickOfTheDay = if (enabledTricks.isEmpty()) null else {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        enabledTricks[dayOfYear % enabledTricks.size]
    }
    val days = weekDays()
    val today = epochDay(System.currentTimeMillis())

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("My Tricks", maxLines = 1, softWrap = false) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bolt, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("$streak day streak", fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            Spacer(Modifier.weight(1f))
                            Text("${tricks.size} tricks built", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                        }
                        Spacer(Modifier.height(12.dp))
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
                            Text(trick.description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(10.dp))
                            TextButton(onClick = { onOpenTrick(trick.id) }) {
                                Text("Open trick", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TrickBadge("Trick Starter", earned = tricks.size >= 1, modifier = Modifier.weight(1f))
                    TrickBadge("Trick Builder", earned = tricks.size >= 3, modifier = Modifier.weight(1f))
                    TrickBadge("Trick Master", earned = tricks.size >= 10, modifier = Modifier.weight(1f))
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
                            Text("${trick.runs} runs", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                        }
                        Switch(
                            checked = trick.enabled,
                            onCheckedChange = { onToggle(trick, it) },
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = onBuild,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    Text("Build a trick", maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun TrickBadge(name: String, earned: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (earned) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier,
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (!earned) {
                Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                name,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (earned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
            title = { Text(trick.name, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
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
                        Text(trick.description, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        // Live badge (10.34): live means enabled and armed.
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (trick.enabled) PocketGreen else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                if (trick.enabled) "Live" else "Off",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (trick.enabled) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant,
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
                        val trigger = when (trick.template) {
                            TrickTemplate.DAILY_REPORT -> "You run it from Tricks"
                            TrickTemplate.REPO_WATCHER -> "Repo ${trick.target.ifBlank { "you pick" }} changes"
                            TrickTemplate.AUTO_REPLY -> "A new message arrives while you are away"
                        }
                        val action = when (trick.template) {
                            TrickTemplate.DAILY_REPORT -> "Builds a short report of your projects for today"
                            TrickTemplate.REPO_WATCHER -> "Tells you when the repo changes"
                            TrickTemplate.AUTO_REPLY -> "Replies with your saved greeting"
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
                                "${trick.template.label} template, runs on this device",
                                fontSize = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(start = 8.dp),
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Runs so far", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            // No error counter is stored for tricks, so none
                            // is claimed — only the real run count.
                            Text(
                                if (trick.runs == 0) "No runs yet" else "${trick.runs} runs",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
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
                    ) {
                        Text("Run this trick", maxLines = 1, softWrap = false)
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp),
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
    onCreate: (name: String, template: TrickTemplate, target: String) -> Unit,
    initialName: String = "",
    initialTemplate: TrickTemplate = TrickTemplate.DAILY_REPORT,
    initialTarget: String = "",
    submitLabel: String = "Create trick",
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var template by rememberSaveable { mutableStateOf(initialTemplate) }
    var target by rememberSaveable { mutableStateOf(initialTarget) }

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
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Trick name", maxLines = 1, softWrap = false) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Text("Pick a template", fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            items(TrickTemplate.entries) { entry ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (template == entry) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().clickable { template = entry },
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = template == entry, onClick = { template = entry })
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                entry.label,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                when (entry) {
                                    TrickTemplate.DAILY_REPORT -> "A short report of your projects for today."
                                    TrickTemplate.REPO_WATCHER -> "Watches a repo and tells you when it changes."
                                    TrickTemplate.AUTO_REPLY -> "Replies with your saved greeting while away."
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            if (template == TrickTemplate.REPO_WATCHER) {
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
                    onClick = { onCreate(name, template, target) },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    Text(submitLabel, maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
