package com.codeair.mhe.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.data.AppPreferences
import com.codeair.mhe.model.Project
import com.codeair.mhe.model.ProjectChat
import com.codeair.mhe.runtime.SkillInfo
import com.codeair.mhe.ui.theme.PocketGreen
import com.codeair.mhe.workspace.GlobalSearchEngine
import com.codeair.mhe.workspace.SearchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class MoreDestination { SEARCH, OFFLINE_CI, NOTIFICATIONS, SECURITY }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoreScaffold(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        if (subtitle != null) {
                            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding -> content(padding) }
}

@Composable
private fun MoreFooter(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 12.dp),
    )
}

@Composable
private fun MoreGroupHeader(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
    )
}

@Composable
private fun MoreRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ---- Hub -------------------------------------------------------------------

@Composable
fun MoreHubScreen(
    paletteAvailable: Boolean,
    onOpen: (MoreDestination) -> Unit,
    onOpenPalette: () -> Unit,
    onBack: () -> Unit,
) {
    MoreScaffold(title = "More", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                MoreRow("Search", "Search projects, chats, files and skills", Icons.Default.Search) { onOpen(MoreDestination.SEARCH) }
            }
            item {
                MoreRow(
                    "Quick open",
                    if (paletteAvailable) "Jump to any file, action, skill or screen" else "Open a project first to use Quick open",
                    Icons.Default.MoreHoriz,
                ) { if (paletteAvailable) onOpenPalette() }
            }
            item {
                MoreRow("Offline CI bundle", "Pack the app so checks run with no network", Icons.Default.Terminal) { onOpen(MoreDestination.OFFLINE_CI) }
            }
            item {
                MoreRow("Smart notifications", "Grouped run alerts, and alerts when you are needed", Icons.Default.Notifications) { onOpen(MoreDestination.NOTIFICATIONS) }
            }
            item {
                MoreRow("Security check", "Every agent tool call passes one security check", Icons.Default.Security) { onOpen(MoreDestination.SECURITY) }
            }
        }
    }
}

// ---- 1. Search screen ------------------------------------------------------

@Composable
fun MoreSearchScreen(
    projects: List<Project>,
    chats: List<ProjectChat>,
    skills: List<SkillInfo>,
    workspaceDir: File?,
    activeProjectName: String?,
    onOpenFile: (path: String, line: Int) -> Unit,
    onOpenChat: (chatId: String) -> Unit,
    onOpenProject: (project: Project) -> Unit,
    onOpenSkills: () -> Unit,
    onBack: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var contentSearch by remember { mutableStateOf<SearchResult?>(null) }
    var contentSearching by remember { mutableStateOf(false) }
    LaunchedEffect(query, workspaceDir) {
        if (query.isBlank() || workspaceDir == null) {
            contentSearch = null
            contentSearching = false
            return@LaunchedEffect
        }
        contentSearching = true
        contentSearch = withContext(Dispatchers.IO) {
            GlobalSearchEngine.search(workspaceDir, query)
        }
        contentSearching = false
    }
    val nowMillis = remember { System.currentTimeMillis() }
    // Latest checkpoint per project, from the real snapshot index on disk.
    val context = LocalContext.current
    var checkpointByProject by remember { mutableStateOf<Map<String, CheckpointSummary>>(emptyMap()) }
    LaunchedEffect(projects) {
        val filesDir = context.filesDir
        checkpointByProject = withContext(Dispatchers.IO) {
            projects.mapNotNull { project ->
                latestCheckpointInfo(filesDir, project.id)?.let { project.id to it }
            }.toMap()
        }
    }
    val groups = remember(query, projects, chats, skills, contentSearch) {
        groupMoreSearch(query, projects, chats, contentSearch?.matches.orEmpty(), skills)
    }
    val fileGroups = remember(groups.files) { groups.files.groupBy { it.filePath } }

    MoreScaffold(title = "Search", onBack = onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search projects, chats, files, skills") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Clear search") }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = searchFieldColors(),
            )
            if (query.isBlank()) {
                Text(
                    "Type to search the current project.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
                return@Column
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                if (groups.projects.isNotEmpty()) {
                    item { MoreGroupHeader("Projects") }
                    items(groups.projects, key = { "project_${it.id}" }) { project ->
                        val checkpoint = checkpointByProject[project.id]
                        MoreRow(
                            title = project.name,
                            subtitle = checkpoint?.let {
                                "Checkpoint ${it.count}, ${relativeTimeLabel(nowMillis, it.latestMillis)}"
                            } ?: "Updated ${relativeTimeLabel(nowMillis, project.updatedAtMillis)}",
                            icon = Icons.Default.Folder,
                        ) { onOpenProject(project) }
                        Spacer(Modifier.height(6.dp))
                    }
                }
                if (groups.chats.isNotEmpty()) {
                    item { MoreGroupHeader("Chats") }
                    items(groups.chats, key = { "chat_${it.id}" }) { chat ->
                        MoreRow(
                            title = chat.title,
                            subtitle = "Chat in ${activeProjectName ?: "project"}, ${relativeTimeLabel(nowMillis, chat.updatedAtMillis)}",
                            icon = Icons.Default.History,
                        ) { onOpenChat(chat.id) }
                        Spacer(Modifier.height(6.dp))
                    }
                }
                if (fileGroups.isNotEmpty()) {
                    item { MoreGroupHeader("Files") }
                    items(fileGroups.entries.toList(), key = { "file_${it.key}" }) { (path, matches) ->
                        Surface(
                            onClick = { onOpenFile(path, matches.first().lineNumber) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(6.dp))
                                    Text(path, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                }
                                Text(
                                    "${groups.contentHits} content hits across the project",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
                if (groups.skills.isNotEmpty()) {
                    item { MoreGroupHeader("Skills") }
                    items(groups.skills, key = { "skill_${it.name}" }) { skill ->
                        MoreRow(
                            title = skill.name,
                            subtitle = "Installed skill",
                            icon = Icons.Default.Extension,
                        ) { onOpenSkills() }
                        Spacer(Modifier.height(6.dp))
                    }
                }
                if (groups.projects.isEmpty() && groups.chats.isEmpty() && fileGroups.isEmpty() && groups.skills.isEmpty() && !contentSearching) {
                    item {
                        Text(
                            "No matches for \"$query\".",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                }
            }
            Text(
                text = if (workspaceDir == null) {
                    "Open a project to search file contents."
                } else {
                    "${groups.contentHits} content hits across the project" +
                        if (contentSearch?.isTruncated == true) " (truncated)" else ""
                },
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    }
}

// ---- 3. Offline CI bundle --------------------------------------------------

@Composable
fun OfflineCiBundleScreen(
    steps: List<OfflineBundleStep>,
    onBack: () -> Unit,
    canRunChecks: Boolean = false,
    onRunChecks: () -> Unit = {},
    canSaveReport: Boolean = false,
    onSaveReport: () -> Unit = {},
) {
    MoreScaffold(title = "Offline CI bundle", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                Text(
                    "One step in the offline CI bundle. It packs the app so checks can run with no network.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            items(steps, key = { it.number }) { step ->
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.size(32.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (step.state == BundleStepState.DONE) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface)
                                } else {
                                    Text("${step.number}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(step.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            Text(step.detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        // State as a badge chip: orange Live, ✓ for done,
                        // dark number badge while pending.
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (step.state == BundleStepState.IN_PROGRESS) Color(0xFFF79009) else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (step.state == BundleStepState.IN_PROGRESS) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Text(
                                text = when (step.state) {
                                    BundleStepState.DONE -> "✓"
                                    BundleStepState.IN_PROGRESS -> "Live"
                                    BundleStepState.PENDING -> "${step.number}"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (step.state == BundleStepState.IN_PROGRESS) Color.Black else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    // No real pack progress is tracked, so an in-progress
                    // step gets an indeterminate bar, never a made-up %.
                    if (step.state == BundleStepState.IN_PROGRESS) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().padding(start = 44.dp, top = 8.dp),
                            color = Color(0xFFF79009),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }
            item {
                // Steps 3-4 are real actions, not placeholders: Run checks
                // executes the project's detected test command in the
                // terminal and records the run; Save report writes it to a
                // file in the project.
                Button(
                    onClick = onRunChecks,
                    enabled = canRunChecks,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                ) {
                    Text("Run offline checks", maxLines = 1, softWrap = false)
                }
                if (!canRunChecks) {
                    Text(
                        "Open a project with a test command to run checks.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                OutlinedButton(
                    onClick = onSaveReport,
                    enabled = canSaveReport,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    Text("Save report", maxLines = 1, softWrap = false)
                }
            }
            item {
                MoreFooter("If the bundle step fails, the run stops and shows the exact file that failed to pack.")
            }
        }
    }
}

// ---- 4. Smart notifications ------------------------------------------------

@Composable
fun SmartNotificationsScreen(
    runTitle: String?,
    runDetail: String?,
    runTimeLabel: String?,
    runUpdates: List<RunStepUpdate>,
    needsYouTitle: String?,
    needsYouDetail: String?,
    needsYouTimeLabel: String?,
    onOpenRun: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember { AppPreferences(context) }
    var groupSteps by rememberSaveable { mutableStateOf(prefs.groupStepUpdates) }
    val groupedLines = remember(runUpdates, groupSteps) { groupRunUpdates(runUpdates, groupSteps) }

    MoreScaffold(title = "Smart notifications", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            if (runTitle == null) {
                item {
                    Text(
                        "No run has happened yet. Run summaries and alerts will appear here after the first agent run.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Run summary", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (runTimeLabel != null) {
                                    Text(runTimeLabel, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                }
                            }
                            Text(runTitle, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            if (runDetail != null) {
                                Text(runDetail, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                            groupedLines.forEach { line ->
                                Text(line, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            if (needsYouTitle != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Needs you", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (needsYouTimeLabel != null) {
                                    Text(needsYouTimeLabel, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(needsYouTitle, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            }
                            if (needsYouDetail != null) {
                                Text(needsYouDetail, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                                Button(
                                    onClick = onOpenRun,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                                ) {
                                    Text("Open run", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Group step updates", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    Switch(
                        checked = groupSteps,
                        onCheckedChange = { checked ->
                            groupSteps = checked
                            prefs.groupStepUpdates = checked
                        },
                    )
                }
                MoreFooter("Smart notifications send one grouped alert for a run, and a separate alert only when the agent truly needs you.")
            }
        }
    }
}

// ---- 5. Security gateway ---------------------------------------------------

@Composable
fun SecurityGatewayScreen(rows: List<GatewayCheckRow>, blockedCount: Int, onBack: () -> Unit) {
    MoreScaffold(title = "Security check", subtitle = "Security gateway", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(28.dp))
                        }
                    }
                    Text(
                        "Security gateway",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        "Every agent tool call passes one security check before it runs.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            items(rows, key = { it.title }) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(row.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        Text(row.detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(8.dp))
                    // Verdict as a badge chip: orange for Blocked, dark for Pass.
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (row.verdict == "Blocked") Color(0xFFF79009) else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (row.verdict == "Blocked") null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Text(
                            text = row.verdict,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (row.verdict == "Blocked") Color.Black else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            item {
                Text(
                    "$blockedCount blocked call${if (blockedCount == 1) "" else "s"} in the audit log.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                MoreFooter("Blocked calls show the reason here and in the run trace, so nothing fails quietly.")
            }
        }
    }
}
