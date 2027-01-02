package com.codeair.mhe.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.runtime.BUILTIN_SKILL_TEMPLATES
import com.codeair.mhe.runtime.BuiltinSkillTemplate
import com.codeair.mhe.runtime.SkillInfo
import com.codeair.mhe.runtime.SkillManager
import com.codeair.mhe.runtime.SkillScanReport
import com.codeair.mhe.runtime.SkillSearchResult
import com.codeair.mhe.ui.theme.PocketGreen
import com.codeair.mhe.ui.theme.PocketOrange
import kotlinx.coroutines.launch
import org.json.JSONObject

// Green (#7ED957) lives ONLY on primary CTA buttons, nowhere else:
// status chips, headers and decorative elements stay white/grey.
/** Template cards show the title-case name ("GitHub Workflow Engine"), never the slug. */
private fun templateDisplayName(slug: String): String = slug.split("-").joinToString(" ") { word ->
    when (word) {
        "github" -> "GitHub"
        else -> word.replaceFirstChar(Char::titlecase)
    }
}

@Composable
private fun pocketCtaColors() = ButtonDefaults.buttonColors(
    containerColor = PocketOrange,
    contentColor = Color.Black,
)

/** HTML `.btn.dark` (#1e1e1e, white text): Cancel, Restart, Start server, Remove. */
@Composable
private fun darkButtonColors() = ButtonDefaults.buttonColors(
    containerColor = Color(0xFF1E1E1E),
    contentColor = Color.White,
)

/** HTML `.btn.red` (#2a1010 fill, #ff5252 text): Stop. */
@Composable
private fun redButtonColors() = ButtonDefaults.buttonColors(
    containerColor = Color(0xFF2A1010),
    contentColor = Color(0xFFFF5252),
)


/** Folder subtitle with the real skill count and the HTML suffix. */
private fun folderSubtitle(folder: String, count: Int): String {
    val n = if (count == 1) "1 skill" else "$count skills"
    return when (folder) {
        "Coding" -> "$n, cap ${SkillManager.MAX_SKILLS_PER_FOLDER} per folder"
        "GitHub" -> "$n, workflows and PRs"
        "Automation" -> "$n, Meta bridge and posting"
        "Voice" -> "$n, commands and status"
        else -> "$n, cap ${SkillManager.MAX_SKILLS_PER_FOLDER} per folder"
    }
}


/**
 * Skills is one purpose per screen: LIST is the installed list, DETAIL is
 * one skill, FOLDERS is the folder list, FIND is GitHub search, ADD is
 * the three import paths, TEMPLATES is the six built-in templates and
 * UPDATES is auto-update plus check-now. Nothing is hidden: every section
 * of the old single screen lives on exactly one of these.
 */
internal enum class SkillSubScreen { LIST, DETAIL, FOLDERS, FIND, ADD, TEMPLATES, UPDATES }

/** Back goes to the list; LIST is the entry. Pure. */
internal fun skillSubScreenParent(sub: SkillSubScreen): SkillSubScreen? = when (sub) {
    SkillSubScreen.LIST -> null
    SkillSubScreen.DETAIL, SkillSubScreen.FOLDERS, SkillSubScreen.FIND,
    SkillSubScreen.ADD, SkillSubScreen.TEMPLATES, SkillSubScreen.UPDATES -> SkillSubScreen.LIST
}


/**
 * One compact row that opens a Skills sub-screen. Icon, title and
 * subtitle sit as one group at the exact vertical centre with equal
 * space above and below; the row is 52dp, never a tall stacked card.
 */
@Composable
private fun SkillsNavRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = PocketOrange, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 10.5.sp, lineHeight = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkillsScreen(
    installed: List<SkillInfo>,
    results: List<SkillSearchResult>,
    busy: Boolean,
    message: String?,
    skillUpdates: Set<String> = emptySet(),
    onSearch: (String) -> Unit,
    onImportGitHub: (String) -> Unit,
    onScanGitHub: (String) -> Unit = {},
    scanReport: SkillScanReport? = null,
    scanBusy: Boolean = false,
    onInstallScanned: (Boolean) -> Unit = {},
    onDismissScan: () -> Unit = {},
    onImportZip: (Uri) -> Unit,
    onImportFolder: (Uri) -> Unit = {},
    onRemove: (String) -> Unit,
    onToggleSkill: (String, Boolean) -> Unit = { _, _ -> },
    onCheckUpdates: () -> Unit = {},
    onUpdate: (String) -> Unit = {},
    // Phase 4: export an installed skill as a portable zip; exportUri fires
    // the share sheet once, then onExportShared clears it.
    onExport: (String) -> Unit = {},
    exportUri: Uri? = null,
    onExportShared: () -> Unit = {},
    autoUpdateEnabled: Boolean = true,
    onToggleAutoUpdate: (Boolean) -> Unit = {},
    // §7.9–§7.12: folders, template install and real capabilities.
    skillFolders: Map<String, String> = emptyMap(),
    onInstallBuiltinSkill: (BuiltinSkillTemplate, String) -> Unit = { _, _ -> },
    onSetSkillFolder: (String, String) -> Unit = { _, _ -> },
    onSkillCapabilities: (String) -> List<String> = { emptyList() },
    activeAgentKindTitle: String = "",
    activeProjectName: String = "",
    activeProjectId: String? = null,
    onOpenDrawer: () -> Unit = {},
    onNewChat: () -> Unit = {},
) {
    var query by rememberSaveable { mutableStateOf("") }
    // The entry search box filters the installed list only: name,
    // description and source, case-insensitive. GitHub search has its
    // own box on the Find skills screen (githubQuery).
    val filteredInstalled = remember(query, installed) {
        val q = query.trim()
        if (q.isBlank()) installed
        else installed.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.description.contains(q, ignoreCase = true) ||
                it.source.contains(q, ignoreCase = true)
        }
    }
    var githubUrl by rememberSaveable { mutableStateOf("") }
    var githubQuery by rememberSaveable { mutableStateOf("") }
    var installTemplate by remember { mutableStateOf<BuiltinSkillTemplate?>(null) }
    // §7.10: real per-folder counts from the persisted folder map.
    val folderCounts = remember(installed, skillFolders) {
        installed.groupingBy { skillFolders[it.name] ?: SkillManager.DEFAULT_SKILL_FOLDER }.eachCount()
    }
    // Folders the user created with the folders screen "+". Empty folders
    // live here until a skill is filed into one; filing persists the
    // folder in the skill-folders map via onSetSkillFolder /
    // onInstallBuiltinSkill, so it survives a restart from then on.
    var customFolders by rememberSaveable { mutableStateOf(listOf<String>()) }
    val foldersShown = remember(folderCounts, customFolders) {
        (listOf("Coding", "GitHub", "Automation", "Voice") + folderCounts.keys + customFolders).distinct()
    }
    var detailSkill by remember { mutableStateOf<SkillInfo?>(null) }
    // One focused sub-screen at a time (see [SkillSubScreen]);
    // the list is the entry, the bar goes back to it.
    var skillSub by rememberSaveable { mutableStateOf(SkillSubScreen.LIST) }
    // Which sub-screen a GitHub scan came from, so its report shows on
    // that screen (Find skills or Add skill) and nowhere else.
    var scanScreen by remember { mutableStateOf<SkillSubScreen?>(null) }
    var showAddFolderDialog by remember { mutableStateOf(false) }
    // Back walks one level up; reaching the list clears the selection so
    // a stale skill never reopens on its own.
    fun backSkills() {
        val parent = skillSubScreenParent(skillSub) ?: SkillSubScreen.LIST
        skillSub = parent
        if (parent == SkillSubScreen.LIST) detailSkill = null
    }
    BackHandler(enabled = skillSub != SkillSubScreen.LIST) { backSkills() }
    // A restored sub-screen without its selection (process death clears
    // the plain-remember selection) falls back to the list, as before.
    val effectiveSkillSub =
        if (skillSub == SkillSubScreen.DETAIL && detailSkill == null) SkillSubScreen.LIST else skillSub

    val zipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onImportZip)
    }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let(onImportFolder)
    }

    // Phase 4: an exported skill zip arrives as a share URI; fire the
    // share sheet once, then clear it so it is never shared twice.
    val context = LocalContext.current
    LaunchedEffect(exportUri) {
        exportUri?.let { uri ->
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, "Share skill"))
            onExportShared()
        }
    }

    Scaffold(
        topBar = {
            Column {
                ConzyxHeader(
                    onMenuClick = onOpenDrawer,
                    title = when (effectiveSkillSub) {
                        SkillSubScreen.LIST -> "Skills"
                        SkillSubScreen.DETAIL -> detailSkill?.let { templateDisplayName(it.name) }
                        SkillSubScreen.FOLDERS -> "Skill folders"
                        SkillSubScreen.FIND -> "Find skills"
                        SkillSubScreen.ADD -> "Add skill"
                        SkillSubScreen.TEMPLATES -> "Built-in templates"
                        SkillSubScreen.UPDATES -> "Skill updates"
                    },
                    menuItems = buildList {
                        if (skillSub == SkillSubScreen.LIST) {
                            add(HeaderMenuItem("Add skill") { skillSub = SkillSubScreen.ADD })
                        }
                        if (skillSub == SkillSubScreen.FOLDERS) {
                            add(HeaderMenuItem("Add folder") { showAddFolderDialog = true })
                        }
                        add(HeaderMenuItem("New chat") { onNewChat() })
                    },
                    onBack = if (effectiveSkillSub != SkillSubScreen.LIST) {
                        { backSkills() }
                    } else {
                        null
                    },
                )
            }
        },
    ) { padding ->
            // list is the entry, every other screen has a back bar.
            when (effectiveSkillSub) {
                SkillSubScreen.DETAIL -> {
                    val selectedSkill = detailSkill
                    if (selectedSkill != null) {
                        Column(Modifier.fillMaxSize().padding(padding)) {
                            SkillDetailScreen(
                                skill = selectedSkill,
                                busy = busy,
                                onUse = { onToggleSkill(selectedSkill.name, true) },
                                onRemove = { onRemove(selectedSkill.name); detailSkill = null; skillSub = SkillSubScreen.LIST },
                                capabilities = onSkillCapabilities(selectedSkill.name),
                                template = BUILTIN_SKILL_TEMPLATES.firstOrNull { it.name == selectedSkill.name },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                SkillSubScreen.FOLDERS -> {
                    Column(Modifier.fillMaxSize().padding(padding)) {
                        SkillFoldersScreen(
                            folders = foldersShown,
                            folderCounts = folderCounts,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                SkillSubScreen.FIND -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // GitHub search has its own box here; the entry
                        // box filters installed skills only.
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = githubQuery,
                                    onValueChange = { githubQuery = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Default.Search, null, Modifier.size(18.dp)) },
                                    placeholder = { Text("Search skills, try workflow", fontSize = 12.sp) },
                                )
                                Button(
                                    onClick = { onSearch(githubQuery) },
                                    enabled = githubQuery.trim().length >= 2 && !busy,
                                    modifier = Modifier.fillMaxWidth().height(40.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = pocketCtaColors(),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                ) {
                                    if (busy) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    } else {
                                        Icon(Icons.Default.Search, null, Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("Search skills", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        // Scan report for a scan started from this screen.
                        if (scanReport != null && scanScreen == SkillSubScreen.FIND) {
                            item {
                                SkillScanReportCard(
                                    report = scanReport,
                                    busy = busy,
                                    onInstall = { onInstallScanned(false); scanScreen = null },
                                    onInstallRelease = { onInstallScanned(true); scanScreen = null },
                                    onDismiss = { onDismissScan(); scanScreen = null },
                                )
                            }
                        }
                        if (results.isNotEmpty()) {
                            item { Text("GitHub results", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                            items(results, key = { it.repositoryUrl }) { result ->
                                Card(
                                    Modifier.fillMaxWidth(),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                ) {
                                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(result.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(result.description, fontSize = 10.5.sp, lineHeight = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(result.repositoryUrl, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Button(
                                            onClick = { scanScreen = SkillSubScreen.FIND; onScanGitHub(result.repositoryUrl) },
                                            enabled = !busy && !scanBusy,
                                            colors = pocketCtaColors(),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        ) { Text("Scan", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    }
                                }
                            }
                        }
                        if (!busy && results.isEmpty()) {
                            item {
                                Text(
                                    text = if (githubQuery.isBlank()) "Search GitHub for reusable skills." else "No GitHub skills found for \"$githubQuery\"",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                SkillSubScreen.ADD -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // GitHub URL: scan the repo before installing, or
                        // import it directly.
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("GitHub URL", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                OutlinedTextField(
                                    value = githubUrl,
                                    onValueChange = { githubUrl = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Default.CloudDownload, null, Modifier.size(18.dp)) },
                                    placeholder = { Text("https://github.com/owner/skill-repository", fontSize = 12.sp) },
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            scanScreen = SkillSubScreen.ADD
                                            onScanGitHub(githubUrl)
                                            githubUrl = ""
                                        },
                                        enabled = githubUrl.startsWith("https://github.com/") && !busy && !scanBusy,
                                        modifier = Modifier.weight(1f).height(40.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = pocketCtaColors(),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    ) {
                                        if (scanBusy) {
                                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        } else {
                                            Text("Scan URL", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onImportGitHub(githubUrl)
                                            githubUrl = ""
                                        },
                                        enabled = githubUrl.startsWith("https://github.com/") && !busy && !scanBusy,
                                        modifier = Modifier.weight(1f).height(40.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    ) {
                                        Text("Import directly", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        // Scan report for a scan started from this screen.
                        if (scanReport != null && scanScreen == SkillSubScreen.ADD) {
                            item {
                                SkillScanReportCard(
                                    report = scanReport,
                                    busy = busy,
                                    onInstall = { onInstallScanned(false); scanScreen = null },
                                    onInstallRelease = { onInstallScanned(true); scanScreen = null },
                                    onDismiss = { onDismissScan(); scanScreen = null },
                                )
                            }
                        }
                        // ZIP package or local folder.
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { zipLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f).height(40.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                ) {
                                    Icon(Icons.Default.FileUpload, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Upload ZIP", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { folderLauncher.launch(null) },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f).height(40.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                ) {
                                    Icon(Icons.Default.FolderOpen, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Pick Folder", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                SkillSubScreen.TEMPLATES -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // §7.3–§7.8: the six built-in skill templates. Each installs
                        // a real SKILL.md that the agent actually gets as context.
                        items(BUILTIN_SKILL_TEMPLATES, key = { "template:${it.name}" }) { template ->
                            val isInstalled = installed.any { skill -> skill.name == template.name }
                            Card(
                                Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            ) {
                                // One compact row: icon and text centred as
                                // one group, small Install button at the
                                // side, no stacked bottom pill row.
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Default.Extension,
                                        contentDescription = null,
                                        tint = PocketOrange,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                templateDisplayName(template.name),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                lineHeight = 15.sp,
                                                modifier = Modifier.weight(1f, fill = false),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            ) {
                                                Text(
                                                    template.folder,
                                                    fontSize = 9.5.sp,
                                                    lineHeight = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                        Text(
                                            template.description,
                                            fontSize = 10.5.sp,
                                            lineHeight = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    if (isInstalled) {
                                        Text("Installed", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    } else {
                                        Button(
                                            onClick = { installTemplate = template },
                                            enabled = !busy,
                                            modifier = Modifier.height(32.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = pocketCtaColors(),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        ) { Text("Install", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    }
                                }
                            }
                        }
                    }
                }
                SkillSubScreen.UPDATES -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Auto-update skills", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                                            Text("Automatically keep installed skills up to date", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = autoUpdateEnabled,
                                            onCheckedChange = onToggleAutoUpdate,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onCheckUpdates,
                                        enabled = !busy,
                                        modifier = Modifier.fillMaxWidth().height(40.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    ) {
                                        if (busy) {
                                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Default.Refresh, null, Modifier.size(16.dp))
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text("Check updates", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    message?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary) }
                                }
                            }
                        }
                    }
                }
                SkillSubScreen.LIST -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Installed filter only; GitHub search lives on Find skills.
                    item {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Default.Search, null, Modifier.size(18.dp)) },
                            placeholder = { Text("Search installed skills", fontSize = 12.sp) },
                        )
                    }

                    // 3. Installed skills.
                    if (installed.isNotEmpty()) {
                        item {
                            Text(
                                if (query.isBlank()) "Installed Agent Skills (${installed.size})"
                                else "Installed Agent Skills (${filteredInstalled.size} of ${installed.size})",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (filteredInstalled.isEmpty()) {
                            item {
                                Text(
                                    "No installed skills match \"$query\"",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            items(filteredInstalled, key = { it.name }) { skill ->
                                SkillCard(
                                    skill = skill,
                                    updateAvailable = skill.name in skillUpdates,
                                    busy = busy,
                                    onClick = { detailSkill = skill; skillSub = SkillSubScreen.DETAIL },
                                    onUpdate = { onUpdate(skill.name) },
                                    onRemove = { onRemove(skill.name) },
                                    onToggleEnabled = { onToggleSkill(skill.name, it) },
                                    onExport = { onExport(skill.name) },
                                )
                            }
                        }
                    }

                    // Sub-screen rows: one row per screen, nothing else here.
                    item { SkillsNavRow("Skill folders", "Organise skills into folders", Icons.Default.FolderOpen, onClick = { skillSub = SkillSubScreen.FOLDERS }) }
                    item { SkillsNavRow("Find skills", "Search GitHub for new skills", Icons.Default.Search, onClick = { skillSub = SkillSubScreen.FIND }) }
                    item { SkillsNavRow("Add skill", "GitHub URL, ZIP or folder", Icons.Default.FileUpload, onClick = { skillSub = SkillSubScreen.ADD }) }
                    item { SkillsNavRow("Built-in templates", "Six ready-made skills", Icons.Default.Extension, onClick = { skillSub = SkillSubScreen.TEMPLATES }) }
                    item { SkillsNavRow("Skill updates", "Auto-update and check now", Icons.Default.Refresh, onClick = { skillSub = SkillSubScreen.UPDATES }) }

                    // Empty installed list: the nav rows above are the way in.
                    if (!busy && installed.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (query.isNotBlank()) "No skills found for \"$query\"" else "No skills installed yet",
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "Find skills or add one from the rows above.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
                }
            }
    }

    // SK-9: add-folder dialog (green "+" on the Skill folders screen).
    if (showAddFolderDialog) {
        AddSkillFolderDialog(
            existing = foldersShown,
            onDismiss = { showAddFolderDialog = false },
            onCreate = { name ->
                if (name !in foldersShown) customFolders = customFolders + name
                showAddFolderDialog = false
            },
        )
    }

    // §7.12: install dialog for a built-in template.
    val templateToInstall = installTemplate
    if (templateToInstall != null) {
        BuiltinSkillInstallDialog(
            template = templateToInstall,
            folders = foldersShown,
            busy = busy,
            onDismiss = { installTemplate = null },
            onInstall = { folder ->
                onInstallBuiltinSkill(templateToInstall, folder)
                installTemplate = null
            },
        )
    }
}

// install, and enable toggles from the list switch.
@Composable
private fun SkillDetailScreen(
    skill: SkillInfo,
    busy: Boolean,
    onUse: () -> Unit,
    onRemove: () -> Unit,
    capabilities: List<String> = emptyList(),
    template: BuiltinSkillTemplate? = null,
    modifier: Modifier = Modifier,
) {
    // HTML "Skill detail" rows when the template has them; otherwise the
    // real SKILL.md bullets as title-only rows. Nothing is hardcoded.
    val rows: List<Pair<String, String>> = template?.detailCapabilities
        ?.takeIf { it.isNotEmpty() }
        ?: capabilities.map { it to "" }
    val lead = template?.detailLead?.takeIf { it.isNotBlank() }
        ?: template?.description?.takeIf { it.isNotBlank() }
        ?: skill.description
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(templateDisplayName(skill.name), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (lead.isNotBlank()) {
            Text(lead, fontSize = 12.5.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (rows.isNotEmpty()) {
            Text("What it can do", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            rows.forEach { (title, subtitle) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        if (subtitle.isNotBlank()) {
                            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    // GR-8: white check tile (HTML `.check.on`), never green.
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = Color.White,
                    ) {
                        Text(
                            "✓",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
        Text("Used by", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Builder", "Tester", "Conzyx project").forEach { chip ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Text(
                        chip,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onUse,
                enabled = !busy,
                modifier = Modifier.weight(1f).height(40.dp),
                shape = RoundedCornerShape(8.dp),
                colors = pocketCtaColors(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            ) {
                Text("Use skill", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = onRemove,
                enabled = !busy,
                modifier = Modifier.weight(1f).height(40.dp),
                shape = RoundedCornerShape(8.dp),
                colors = darkButtonColors(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            ) {
                Text("Remove", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// Skill folders screen (SK-9): the HTML rows with real counts and
// subtitles, plus the folders note. Rows are display-only; a
// folder-detail screen is not in scope.
@Composable
private fun SkillFoldersScreen(
    folders: List<String>,
    folderCounts: Map<String, Int>,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(folders, key = { "folder:$it" }) { folder ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = PocketOrange, modifier = Modifier.size(20.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(folder, fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            folderSubtitle(folder, folderCounts[folder] ?: 0),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item {
            Text(
                "Folders organise skills.",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// SK-9: a simple name field that creates a real folder (it joins the
// folder list and the install folder picker at once).
@Composable
private fun AddSkillFolderDialog(
    existing: List<String>,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    val trimmed = name.trim()
    val valid = trimmed.isNotEmpty() && trimmed !in existing
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add folder", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Folder name") },
                    placeholder = { Text("e.g. Research", fontSize = 12.sp) },
                    isError = name.isNotBlank() && !valid,
                )
                if (name.isNotBlank() && !valid) {
                    Text(
                        "A folder with this name already exists.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(trimmed) }, enabled = valid, colors = pocketCtaColors()) {
                Text("Create folder", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", maxLines = 1) }
        },
    )
}

@Composable
private fun SkillCard(
    skill: SkillInfo,
    updateAvailable: Boolean,
    busy: Boolean,
    onClick: () -> Unit = {},
    onUpdate: () -> Unit,
    onRemove: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onExport: () -> Unit = {},
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            Modifier
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .alpha(if (skill.enabled) 1f else 0.45f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Extension,
                    contentDescription = null,
                    tint = PocketOrange,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Text(
                        templateDisplayName(skill.name),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        lineHeight = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        skill.description,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(6.dp))
                Switch(
                    checked = skill.enabled,
                    onCheckedChange = onToggleEnabled,
                    enabled = !busy,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(32.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    skill.source,
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (updateAvailable && skill.source.startsWith("https://github.com/", ignoreCase = true)) {
                    TextButton(
                        onClick = onUpdate,
                        enabled = !busy,
                        modifier = Modifier.height(32.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) { Text("Update", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                TextButton(
                    onClick = onExport,
                    enabled = !busy,
                    modifier = Modifier.height(32.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) { Text("Export", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                IconButton(onClick = onRemove, enabled = !busy, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove skill", modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

@Composable
private fun SkillScanReportCard(
    report: SkillScanReport,
    busy: Boolean,
    onInstall: () -> Unit,
    onInstallRelease: () -> Unit,
    onDismiss: () -> Unit,
) {
    val verdictColor = if (report.isSkill) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, verdictColor.copy(alpha = 0.4f)),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (report.isSkill) Icons.Default.CheckCircle else Icons.Default.Warning,
                    null,
                    tint = verdictColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Scan report", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        if (report.isSkill) "Real skill: ${report.skills.size} skill(s) found" else "Not a skill repository",
                        fontSize = 11.sp,
                        color = verdictColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Dismiss scan", modifier = Modifier.size(16.dp))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(report.repoName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                if (report.repoDescription.isNotBlank()) {
                    Text(report.repoDescription, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    "Branch ${report.defaultBranch} · ${report.stars} stars",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (report.skills.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Skills found", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    report.skills.forEach { skill ->
                        Column(Modifier.padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text("• ${skill.name}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(skill.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            report.release?.let { release ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Latest release", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Text(
                        "${release.tag} (${release.name})" + if (release.newerThanBranch) " · newer than ${report.defaultBranch}" else " · same as ${report.defaultBranch}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (report.suggestions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Suggested improvements", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    report.suggestions.forEach { suggestion ->
                        Text("• $suggestion", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (report.warnings.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    report.warnings.forEach { warning ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(warning, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            if (report.isSkill) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onInstall,
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = pocketCtaColors(),
                    ) {
                        Text("Install", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    val release = report.release
                    if (release != null && release.newerThanBranch) {
                        OutlinedButton(
                            onClick = onInstallRelease,
                            enabled = !busy,
                            modifier = Modifier.weight(1f).height(40.dp),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text("Release", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

/**
 * §7.12: install dialog for a built-in skill template. The access list is
 * the template's real list; the folder picker files the skill into one of
 * the real folders; the scope is "All agents in Conzyx" because skills
 * reach every agent run through the shared prompt context — there is no
 * per-agent scope to pick.
 */
@Composable
private fun BuiltinSkillInstallDialog(
    template: BuiltinSkillTemplate,
    folders: List<String>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onInstall: (String) -> Unit,
) {
    var folder by rememberSaveable { mutableStateOf(template.folder) }
    var folderMenuOpen by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Install ${templateDisplayName(template.name)}", fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 2) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    template.installLead.ifBlank { template.description },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Needs access to", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                template.access.forEach { item ->
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("•", fontSize = 12.sp)
                        Text(item, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    }
                }
                Text("Add to folder", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Box {
                    OutlinedButton(onClick = { folderMenuOpen = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Text(folder, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    AnimatedDropdownMenu(expanded = folderMenuOpen, onDismissRequest = { folderMenuOpen = false }) {
                        folders.forEach { candidate ->
                            DropdownMenuItem(
                                text = { Text(candidate, fontSize = 12.sp, maxLines = 1) },
                                onClick = { folder = candidate; folderMenuOpen = false },
                            )
                        }
                    }
                }
                // SK-13: no scope switch — skills always reach every
                // agent run through the shared prompt context, so the
                // scope is stated, not picked.
                Text("Enabled for all agents in Conzyx", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onInstall(folder) },
                    enabled = !busy,
                    colors = pocketCtaColors(),
                    modifier = Modifier.weight(1f).height(40.dp),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text("Install", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(40.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = darkButtonColors(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Text("Cancel", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        dismissButton = {},
    )
}
