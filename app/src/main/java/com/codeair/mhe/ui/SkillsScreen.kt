package com.codeair.mhe.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.mcp.McpAuditEntry
import com.codeair.mhe.mcp.McpAuthType
import com.codeair.mhe.mcp.McpCatalogTemplate
import com.codeair.mhe.mcp.McpPermissionDecision
import com.codeair.mhe.mcp.McpServerInfo
import com.codeair.mhe.mcp.McpServerStartResult
import com.codeair.mhe.mcp.McpSessionState
import com.codeair.mhe.mcp.McpTransportType
import com.codeair.mhe.mcp.defaultRemoteCredentialName
import com.codeair.mhe.runtime.BUILTIN_SKILL_TEMPLATES
import com.codeair.mhe.runtime.BuiltinSkillTemplate
import com.codeair.mhe.runtime.McpToolCallResult
import com.codeair.mhe.runtime.McpToolDefinition
import com.codeair.mhe.runtime.SkillInfo
import com.codeair.mhe.runtime.SkillManager
import com.codeair.mhe.runtime.SkillScanReport
import com.codeair.mhe.runtime.SkillSearchResult
import com.codeair.mhe.ui.coordinators.McpToolApproval
import com.codeair.mhe.ui.theme.AstryxRadiusContainer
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
        "mcp" -> "MCP"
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

/** Appbar "{Server} MCP": a name that already ends in MCP stays as-is. */
private fun mcpDisplayName(server: McpServerInfo): String =
    server.name.takeIf { it.endsWith("MCP") } ?: "${server.name} MCP"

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

/** Not-installed subtitle for the unified MCP list (HTML "MCP servers list"). */
private fun mcpNotInstalledSubtitle(template: McpCatalogTemplate): String = when (template.id) {
    "brave-search" -> "Not installed, needs an API key"
    "postgres" -> "Not installed, needs a database URL"
    else -> template.description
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
 * MCP is one purpose per screen: LIST is the installed servers, DETAIL is
 * one server, TOOLS is its tools, ADD is the three add paths and AUDIT is
 * the execution audit trail. Nothing is hidden: every section of the old
 * single screen lives on exactly one of these.
 */
internal enum class McpSubScreen { LIST, DETAIL, TOOLS, ADD, AUDIT }

/** Back goes to the servers list; LIST is the entry. Pure. */
internal fun mcpSubScreenParent(sub: McpSubScreen): McpSubScreen? = when (sub) {
    McpSubScreen.LIST -> null
    McpSubScreen.DETAIL, McpSubScreen.TOOLS, McpSubScreen.ADD, McpSubScreen.AUDIT -> McpSubScreen.LIST
}

/** Which add path is open inside the Add server screen, if any. */
private enum class McpAddSection { CATALOG, REMOTE }

/**
 * Back bar for a Skills/MCP sub-screen: one back arrow and a short title.
 * Every sub-screen shows this at the top so the way back is always visible.
 */
@Composable
private fun SkillsSubScreenBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** One row that opens a Skills/MCP sub-screen. Short label, chevron, nothing else. */
@Composable
private fun SkillsNavRow(title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(AstryxRadiusContainer),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkillsScreen(
    initialTab: Int = 0,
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
    mcpServers: List<McpServerInfo> = emptyList(),
    mcpCatalog: List<McpCatalogTemplate> = emptyList(),
    mcpTools: List<McpToolDefinition> = emptyList(),
    mcpAuditLogs: List<McpAuditEntry> = emptyList(),
    mcpBusy: Boolean = false,
    mcpMessage: String? = null,
    mcpServerStates: Map<String, McpSessionState> = emptyMap(),
    onStartMcpServer: suspend (McpServerInfo) -> McpServerStartResult =
        { McpServerStartResult(McpSessionState.FAILED, "MCP start is not connected yet") },
    onInstallMcpTemplate: (String) -> Unit = {},
    onInstallMcpTemplateWithSecrets: (String, Map<String, String>, Boolean) -> Unit = { _, _, _ -> },
    onInstallCustomMcp: (McpServerInfo, Map<String, String>) -> Unit = { _, _ -> },
    onToggleMcpServer: (String, Boolean) -> Unit = { _, _ -> },
    onRemoveMcpServer: (String) -> Unit = {},
    onDiscoverMcpTools: (McpServerInfo) -> Unit = {},
    onClearMcpAuditLogs: () -> Unit = {},
    onCheckMcpToolPermission: (String, String) -> McpPermissionDecision =
        { _, _ -> McpPermissionDecision(allowed = false, requiresPrompt = false, reason = "") },
    onRunMcpTool: (McpServerInfo, String, String, McpToolApproval) -> Unit = { _, _, _, _ -> },
    mcpRunResult: McpToolCallResult? = null,
    mcpRunTarget: String? = null,
    mcpRunRunning: Boolean = false,
    onClearMcpRunResult: () -> Unit = {},
    // Gap fix (drawer 2.8): set by the drawer MCP item; opens the MCP tab
    // once, then reports back so the request is cleared.
    openMcpTab: Boolean = false,
    onMcpTabOpened: () -> Unit = {},
    // §8.1: a standalone MCP root renders this screen with the MCP tab open.
    // §7.9–§7.12: folders, template install and real capabilities.
    skillFolders: Map<String, String> = emptyMap(),
    onInstallBuiltinSkill: (BuiltinSkillTemplate, String) -> Unit = { _, _ -> },
    onSetSkillFolder: (String, String) -> Unit = { _, _ -> },
    onSkillCapabilities: (String) -> List<String> = { emptyList() },
    activeAgentKindTitle: String = "",
    activeProjectName: String = "",
    // §8.10/§8.11: uptime, restart and remote test.
    mcpServerStartedAt: Map<String, Long> = emptyMap(),
    onRestartMcpServer: (McpServerInfo) -> Unit = {},
    onStopMcpServer: (String) -> Unit = {},
    onSaveMcpServerSecrets: (String, Map<String, String>) -> Unit = { _, _ -> },
    // MC-18: per-tool enable state lives in the permission manager; the
    // same toggle gates the agent path. Default keeps merge_pull_request
    // OFF before any policy exists.
    isMcpToolEnabled: (String, String) -> Boolean = { _, toolName -> toolName != "merge_pull_request" },
    onSetMcpToolEnabled: (String, String, Boolean) -> Unit = { _, _, _ -> },
    // First-use approval for a custom server (its tools cannot be
    // discovered until the user allows it once).
    onAllowMcpServer: (String) -> Unit = {},
    onTestRemoteMcp: suspend (McpServerInfo, Map<String, String>) -> String = { _, _ -> "Remote test is not connected yet" },
    onMcpToolRequiresConfirm: (String, String) -> Boolean = { _, _ -> false },
    activeProjectId: String? = null,
    onOpenDrawer: () -> Unit = {},
    onNewChat: () -> Unit = {},
) {
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    LaunchedEffect(openMcpTab) {
        if (openMcpTab) {
            selectedTab = 1
            onMcpTabOpened()
        }
    }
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
    var showAddCustomMcpDialog by rememberSaveable { mutableStateOf(false) }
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
    var secretTemplate by remember { mutableStateOf<McpCatalogTemplate?>(null) }
    var runDialogServer by remember { mutableStateOf<McpServerInfo?>(null) }
    var runDialogTool by remember { mutableStateOf<McpToolDefinition?>(null) }
    var detailSkill by remember { mutableStateOf<SkillInfo?>(null) }
    // One focused sub-screen at a time per tab (see [SkillSubScreen] /
    // [McpSubScreen]); the list is the entry, the bar goes back to it.
    var skillSub by rememberSaveable { mutableStateOf(SkillSubScreen.LIST) }
    var mcpSub by rememberSaveable { mutableStateOf(McpSubScreen.LIST) }
    var mcpAddSection by remember { mutableStateOf<McpAddSection?>(null) }
    // Which sub-screen a GitHub scan came from, so its report shows on
    // that screen (Find skills or Add skill) and nowhere else.
    var scanScreen by remember { mutableStateOf<SkillSubScreen?>(null) }
    var showAddFolderDialog by remember { mutableStateOf(false) }
    var mcpDetailServer by remember { mutableStateOf<McpServerInfo?>(null) }
    var mcpToolsServer by remember { mutableStateOf<McpServerInfo?>(null) }
    var secretServer by remember { mutableStateOf<McpServerInfo?>(null) }
    // MC-18: per-tool enable state lives in the permission manager, not
    // in this screen — the same toggle gates the agent path.
    fun isToolEnabled(serverId: String, toolName: String): Boolean =
        isMcpToolEnabled(serverId, toolName)
    // Back walks one level up; reaching the list clears the selection so
    // a stale server or skill never reopens on its own.
    fun backSkills() {
        val parent = skillSubScreenParent(skillSub) ?: SkillSubScreen.LIST
        skillSub = parent
        if (parent == SkillSubScreen.LIST) detailSkill = null
    }
    fun backMcp() {
        if (mcpSub == McpSubScreen.ADD && mcpAddSection != null) {
            mcpAddSection = null
            return
        }
        val parent = mcpSubScreenParent(mcpSub) ?: McpSubScreen.LIST
        mcpSub = parent
        if (parent == McpSubScreen.LIST) {
            mcpDetailServer = null
            mcpToolsServer = null
            mcpAddSection = null
        }
    }
    BackHandler(enabled = skillSub != SkillSubScreen.LIST || mcpSub != McpSubScreen.LIST) {
        if (selectedTab == 0) backSkills() else backMcp()
    }
    // A restored sub-screen without its selection (process death clears
    // the plain-remember selection) falls back to the list, as before.
    val effectiveSkillSub =
        if (skillSub == SkillSubScreen.DETAIL && detailSkill == null) SkillSubScreen.LIST else skillSub
    val effectiveMcpSub = when {
        mcpSub == McpSubScreen.DETAIL && mcpDetailServer == null -> McpSubScreen.LIST
        mcpSub == McpSubScreen.TOOLS && mcpToolsServer == null -> McpSubScreen.LIST
        else -> mcpSub
    }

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
                    menuItems = buildList {
                        if (selectedTab == 0 && skillSub != SkillSubScreen.LIST) add(HeaderMenuItem("Back") { backSkills() })
                        if (selectedTab == 1 && mcpSub != McpSubScreen.LIST) add(HeaderMenuItem("Back") { backMcp() })
                        if (selectedTab == 0 && skillSub == SkillSubScreen.LIST) {
                            add(HeaderMenuItem("Add skill") { skillSub = SkillSubScreen.ADD })
                        }
                        if (selectedTab == 0 && skillSub == SkillSubScreen.FOLDERS) {
                            add(HeaderMenuItem("Add folder") { showAddFolderDialog = true })
                        }
                        add(HeaderMenuItem("New chat") { onNewChat() })
                    },
                )
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0; skillSub = SkillSubScreen.LIST; detailSkill = null },
                        text = { Text("Agent Skills (${installed.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Default.Extension, contentDescription = null, Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1; mcpSub = McpSubScreen.LIST; mcpDetailServer = null; mcpToolsServer = null; mcpAddSection = null },
                        text = { Text("MCP Servers (${mcpServers.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Default.Terminal, contentDescription = null, Modifier.size(18.dp)) }
                    )
                }
            }
        },
    ) { padding ->
        if (selectedTab == 0) {
            // ==================== SKILLS TAB ====================
            // One focused screen at a time (see [SkillSubScreen]); the
            // list is the entry, every other screen has a back bar.
            when (effectiveSkillSub) {
                SkillSubScreen.DETAIL -> {
                    val selectedSkill = detailSkill
                    if (selectedSkill != null) {
                        Column(Modifier.fillMaxSize().padding(padding)) {
                            SkillsSubScreenBar(templateDisplayName(selectedSkill.name), onBack = { backSkills() })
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
                        SkillsSubScreenBar("Skill folders", onBack = { backSkills() })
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
                        contentPadding = PaddingValues(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item { SkillsSubScreenBar("Find skills", onBack = { backSkills() }) }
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
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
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
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(result.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(result.description, fontSize = 11.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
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
                        contentPadding = PaddingValues(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item { SkillsSubScreenBar("Add skill", onBack = { backSkills() }) }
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
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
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
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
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
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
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
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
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
                        contentPadding = PaddingValues(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item { SkillsSubScreenBar("Built-in templates", onBack = { backSkills() }) }
                        // §7.3–§7.8: the six built-in skill templates. Each installs
                        // a real SKILL.md that the agent actually gets as context.
                        items(BUILTIN_SKILL_TEMPLATES, key = { "template:${it.name}" }) { template ->
                            val isInstalled = installed.any { skill -> skill.name == template.name }
                            Card(
                                Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        // SK-4: a leading green icon on each row.
                                        Icon(
                                            Icons.Default.Extension,
                                            contentDescription = null,
                                            tint = PocketOrange,
                                            modifier = Modifier.size(28.dp),
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(templateDisplayName(template.name), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(template.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        ) {
                                            Text(
                                                template.folder,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (isInstalled) {
                                            Text("Installed", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                        } else {
                                            Button(
                                                onClick = { installTemplate = template },
                                                enabled = !busy,
                                                colors = pocketCtaColors(),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            ) { Text("Install", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                SkillSubScreen.UPDATES -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item { SkillsSubScreenBar("Skill updates", onBack = { backSkills() }) }
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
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
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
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
                                style = MaterialTheme.typography.titleMedium,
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
                    item { SkillsNavRow("Skill folders", "Organise skills into folders", onClick = { skillSub = SkillSubScreen.FOLDERS }) }
                    item { SkillsNavRow("Find skills", "Search GitHub for new skills", onClick = { skillSub = SkillSubScreen.FIND }) }
                    item { SkillsNavRow("Add skill", "GitHub URL, ZIP or folder", onClick = { skillSub = SkillSubScreen.ADD }) }
                    item { SkillsNavRow("Built-in templates", "Six ready-made skills", onClick = { skillSub = SkillSubScreen.TEMPLATES }) }
                    item { SkillsNavRow("Skill updates", "Auto-update and check now", onClick = { skillSub = SkillSubScreen.UPDATES }) }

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
        } else {
            // ==================== MCP PLATFORM TAB ====================
            // One focused screen at a time (see [McpSubScreen]); the
            // servers list is the entry, every other screen has a back bar.
            when (effectiveMcpSub) {
                McpSubScreen.TOOLS -> {
                    val toolsServer = mcpToolsServer
                    if (toolsServer != null) {
                        Column(Modifier.fillMaxSize().padding(padding)) {
                            SkillsSubScreenBar("Server tools", onBack = { backMcp() })
                            McpToolsScreen(
                                tools = mcpTools.filter { it.serverId == toolsServer.id },
                                busy = mcpBusy,
                                serverEnabled = toolsServer.enabled,
                                isToolEnabled = { toolName -> isToolEnabled(toolsServer.id, toolName) },
                                onToggleTool = { toolName, enabled -> onSetMcpToolEnabled(toolsServer.id, toolName, enabled) },
                                onDiscoverTools = { onDiscoverMcpTools(toolsServer) },
                                onRunTool = { tool ->
                                    runDialogServer = toolsServer
                                    runDialogTool = tool
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                McpSubScreen.DETAIL -> {
                    val detailServer = mcpDetailServer
                    if (detailServer != null) {
                        Column(Modifier.fillMaxSize().padding(padding)) {
                            SkillsSubScreenBar(mcpDisplayName(detailServer), onBack = { backMcp() })
                            // §8.10: real error count + last call from the audit log.
                            val serverLogs = mcpAuditLogs.filter { entry -> entry.serverId == detailServer.id }
                            val lastCall = serverLogs.maxByOrNull { entry -> entry.timestamp }?.let { entry ->
                                "${entry.toolName}, ${relativeTimeAgo(entry.timestamp)}"
                            }
                            McpServerDetailScreen(
                                server = detailServer,
                                tools = mcpTools.filter { it.serverId == detailServer.id },
                                busy = mcpBusy,
                                serverState = mcpServerStates[detailServer.id] ?: McpSessionState.IDLE,
                                onStart = onStartMcpServer,
                                onToggle = { onToggleMcpServer(detailServer.id, it) },
                                onStop = { onStopMcpServer(detailServer.id) },
                                onAllow = { onAllowMcpServer(detailServer.id) },
                                onAddSecret = { secretServer = detailServer },
                                onRestart = { onRestartMcpServer(detailServer) },
                                onRemove = { onRemoveMcpServer(detailServer.id); mcpDetailServer = null; mcpSub = McpSubScreen.LIST },
                                onOpenTools = { mcpToolsServer = detailServer; mcpSub = McpSubScreen.TOOLS },
                                startedAtMillis = mcpServerStartedAt[detailServer.id],
                                errorCount = serverLogs.count { entry -> !entry.success },
                                lastCallText = lastCall,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                McpSubScreen.ADD -> {
                    if (mcpAddSection == McpAddSection.REMOTE) {
                        Column(Modifier.fillMaxSize().padding(padding)) {
                            SkillsSubScreenBar("Remote server", onBack = { mcpAddSection = null })
                            RemoteMcpScreen(
                                activeProjectId = activeProjectId,
                                busy = mcpBusy,
                                onTestRemote = onTestRemoteMcp,
                                onAdd = { server, secrets ->
                                    onInstallCustomMcp(server, secrets)
                                    mcpAddSection = null
                                    mcpSub = McpSubScreen.LIST
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(padding),
                            contentPadding = PaddingValues(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item { SkillsSubScreenBar("Add server", onBack = { backMcp() }) }
                            item { SkillsNavRow("From catalog", "Install a ready-made server", onClick = { mcpAddSection = McpAddSection.CATALOG }) }
                            item { SkillsNavRow("Custom server", "Command, URL or local server", onClick = { showAddCustomMcpDialog = true }) }
                            item { SkillsNavRow("Remote server", "Connect a hosted server", onClick = { mcpAddSection = McpAddSection.REMOTE }) }
                            if (mcpAddSection == McpAddSection.CATALOG) {
                                item { Text("Catalog", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                                items(
                                    mcpCatalog.filter { template -> mcpServers.none { it.id == template.id } },
                                    key = { "catalog:${it.id}" },
                                ) { template ->
                                    McpServerListRow(
                                        name = template.name,
                                        subtitle = mcpNotInstalledSubtitle(template),
                                        isLive = false,
                                        onClick = {
                                            // Templates with required secrets ask for them
                                            // first; installing bare would only fail later.
                                            if (template.requiredEnv.isEmpty()) onInstallMcpTemplate(template.id)
                                            else secretTemplate = template
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                McpSubScreen.AUDIT -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item { SkillsSubScreenBar("Audit trail", onBack = { backMcp() }) }
                        if (mcpAuditLogs.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = onClearMcpAuditLogs) {
                                        Icon(Icons.Default.DeleteSweep, contentDescription = null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Clear", fontSize = 12.sp, color = MaterialTheme.colorScheme.error, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            items(mcpAuditLogs.take(20), key = { "audit:${it.id}" }) { entry ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("${entry.serverId} → ${entry.toolName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Text(
                                                if (entry.success) "SUCCESS (${entry.durationMs}ms)" else "ERROR",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (entry.success) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
                                            )
                                        }
                                        if (entry.argumentsJson != "{}") {
                                            Spacer(Modifier.height(2.dp))
                                            Text("Args: ${entry.argumentsJson}", fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (entry.resultPreview.isNotBlank()) {
                                            Spacer(Modifier.height(2.dp))
                                            Text("Result: ${entry.resultPreview}", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (entry.error != null) {
                                            Spacer(Modifier.height(2.dp))
                                            Text("Error: ${entry.error}", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        } else {
                            item {
                                Text(
                                    "No audit entries yet.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                McpSubScreen.LIST -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // MCP Status Banner if busy
                    if (mcpBusy || mcpMessage != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (mcpBusy) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(10.dp))
                                    }
                                    Text(
                                        mcpMessage ?: "Processing MCP request...",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    // MC-2: installed servers only — catalog templates live
                    // on Add server now. Never seeded (MC-1): installed means
                    // really installed, Off means really not installed.
                    item {
                        Text("Servers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    items(mcpServers, key = { "installed:${it.id}" }) { server ->
                        val isLive = (mcpServerStates[server.id] ?: McpSessionState.IDLE) == McpSessionState.RUNNING
                        McpServerListRow(
                            name = mcpDisplayName(server),
                            subtitle = server.description,
                            isLive = isLive,
                            onClick = { mcpDetailServer = server; mcpSub = McpSubScreen.DETAIL },
                        )
                    }
                    if (mcpServers.isEmpty() && !mcpBusy) {
                        item {
                            Text(
                                "No servers installed yet.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Sub-screen rows: one row per screen, nothing else here.
                    item { SkillsNavRow("Add server", "From catalog, custom or remote", onClick = { mcpSub = McpSubScreen.ADD }) }
                    item { SkillsNavRow("Audit trail", if (mcpAuditLogs.isEmpty()) "No entries yet" else "${mcpAuditLogs.size} entries", onClick = { mcpSub = McpSubScreen.AUDIT }) }
                }
                }
            }
        }
    }

    if (showAddCustomMcpDialog) {
        AddCustomMcpDialog(
            onDismiss = { showAddCustomMcpDialog = false },
            onAdd = { customServer, secrets ->
                onInstallCustomMcp(customServer, secrets)
                showAddCustomMcpDialog = false
            },
            activeProjectId = activeProjectId,
            onTestRemote = onTestRemoteMcp,
        )
    }

    // Catalog install for templates with required secrets: one field per
    // secret, asked BEFORE installing. Cancelling installs nothing.
    val pendingTemplate = secretTemplate
    if (pendingTemplate != null) {
        McpTemplateSecretsDialog(
            name = pendingTemplate.name,
            displayCommand = pendingTemplate.displayCommand ?: pendingTemplate.defaultCommand,
            requiredEnv = pendingTemplate.requiredEnv,
            onDismiss = { secretTemplate = null },
            onConfirm = { secrets, startAfterInstall ->
                onInstallMcpTemplateWithSecrets(pendingTemplate.id, secrets, startAfterInstall)
                secretTemplate = null
            }
        )
    }

    // Secret entry for an already-installed server (e.g. the seeded GitHub
    // token): values go to the credential store, never the registry JSON.
    val pendingSecretServer = secretServer
    if (pendingSecretServer != null) {
        McpTemplateSecretsDialog(
            name = pendingSecretServer.name,
            displayCommand = pendingSecretServer.command,
            requiredEnv = pendingSecretServer.secretEnvNames,
            showStartAfterInstall = false,
            onDismiss = { secretServer = null },
            onConfirm = { secrets, _ ->
                onSaveMcpServerSecrets(pendingSecretServer.id, secrets)
                secretServer = null
            }
        )
    }

    val pendingServer = runDialogServer
    val pendingTool = runDialogTool
    if (pendingServer != null && pendingTool != null) {
        McpRunToolDialog(
            server = pendingServer,
            tool = pendingTool,
            onDismiss = {
                runDialogServer = null
                runDialogTool = null
            },
            onCheckPermission = { onCheckMcpToolPermission(pendingServer.id, pendingTool.name) },
            onConfirm = { argsJson, approval ->
                onRunMcpTool(pendingServer, pendingTool.name, argsJson, approval)
                runDialogServer = null
                runDialogTool = null
            }
        )
    }

    if (mcpRunRunning || mcpRunResult != null) {
        AlertDialog(
            onDismissRequest = { if (!mcpRunRunning) onClearMcpRunResult() },
            title = { Text(mcpRunTarget ?: "Tool result") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (mcpRunRunning) {
                        Text("Running...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        val result = mcpRunResult
                        if (result != null) {
                            if (result.success) {
                                Text(
                                    result.content.ifBlank { "Done." },
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            } else {
                                Text(
                                    "Error: ${result.error ?: "unknown"}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Text(
                                "Finished in ${result.durationMs}ms",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onClearMcpRunResult, enabled = !mcpRunRunning) {
                    Text("Close", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        )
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

@Composable
private fun McpServerListRow(
    name: String,
    subtitle: String,
    isLive: Boolean,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    if (isLive) "Live" else "Off",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isLive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}

// MCP server detail as a full screen inside the MCP tab (MC-6/7/8/9/11):
// labelled Status row with uptime + green dot, Tools available chevron
// row, Last call row (real value or "No calls yet"), red filled Stop +
// dark Restart, dark Start server when stopped, and the "When stopped"
// note. The Enabled switch is kept from the old card: the only
// disable path. Remove stays as a text button below the note.
@Composable
private fun McpServerDetailScreen(
    server: McpServerInfo,
    tools: List<McpToolDefinition>,
    busy: Boolean,
    serverState: McpSessionState = McpSessionState.IDLE,
    onStart: suspend (McpServerInfo) -> McpServerStartResult = {
        McpServerStartResult(McpSessionState.FAILED, "MCP start is not connected yet")
    },
    onToggle: (Boolean) -> Unit,
    onStop: () -> Unit = {},
    onAllow: () -> Unit = {},
    onAddSecret: () -> Unit = {},
    onRestart: () -> Unit = {},
    onRemove: () -> Unit = {},
    onOpenTools: () -> Unit = {},
    startedAtMillis: Long? = null,
    errorCount: Int = 0,
    lastCallText: String? = null,
    modifier: Modifier = Modifier,
) {
    // Start outcome is local: the button shows Starting while the real
    // start runs, Running only when the session reports RUNNING, and Failed
    // with the real error otherwise. Before any tap, the session state
    // passed in (e.g. RUNNING after Discover) is what is shown.
    val scope = rememberCoroutineScope()
    var starting by remember(server.id) { mutableStateOf(false) }
    var startOutcome by remember(server.id) { mutableStateOf<McpServerStartResult?>(null) }
    val displayState = when {
        starting -> McpSessionState.STARTING
        startOutcome != null -> startOutcome!!.state
        else -> serverState
    }
    val isLive = displayState == McpSessionState.RUNNING
    val uptime = startedAtMillis?.let { formatUptimeDuration(System.currentTimeMillis() - it) }
    val statusText = when (displayState) {
        McpSessionState.RUNNING -> if (uptime != null) "Running for $uptime, $errorCount error${if (errorCount == 1) "" else "s"}"
            else "Running, $errorCount error${if (errorCount == 1) "" else "s"}"
        McpSessionState.STARTING, McpSessionState.INITIALIZING -> "Starting…"
        McpSessionState.FAILED -> "Failed to start" + (startOutcome?.error?.let { ": $it" } ?: "")
        else -> "Stopped"
    }
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Status row (MC-8): labelled, with a green dot while live.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("Status", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(statusText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (isLive) {
                Box(Modifier.size(8.dp).background(PocketGreen, CircleShape))
            }
        }
        // Tools available chevron row (MC-9): real discovered count only.
        Surface(
            onClick = onOpenTools,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("Tools available", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (tools.isNotEmpty()) "${tools.size} tools loaded for agents" else "No tools discovered yet",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        // Last call row (MC-10): real value, or "No calls yet".
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("Last call", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                lastCallText ?: "No calls yet",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // First-use approval for a custom server: its tools cannot be
        // discovered until the user allows it once. Built-in servers are
        // curated, so they never show this row.
        var serverAllowed by remember(server.id) { mutableStateOf(false) }
        if (!server.isBuiltIn && !serverAllowed) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("First-use approval", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Allow this server once so its tools can be discovered.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = { onAllow(); serverAllowed = true },
                    enabled = !busy,
                    colors = darkButtonColors(),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                ) {
                    Text("Allow", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Enabled", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Switch(checked = server.enabled, onCheckedChange = onToggle, enabled = !busy)
        }
        if (isLive) {
            // MC-7: red filled Stop + dark Restart. Stop halts the session
            // only — the server stays enabled, so Start stays available.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onStop,
                    enabled = !busy,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = redButtonColors(),
                    border = BorderStroke(1.dp, Color(0xFF4A1A1A)),
                ) {
                    Text("Stop", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onRestart,
                    enabled = !busy && server.enabled,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = darkButtonColors(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Text("Restart", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        } else {
            // MC-7: dark Start server when stopped.
            Button(
                onClick = {
                    scope.launch {
                        starting = true
                        startOutcome = onStart(server)
                        starting = false
                    }
                },
                enabled = !busy && server.enabled && !starting,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(8.dp),
                colors = darkButtonColors(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                if (starting) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, Modifier.size(16.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(if (starting) "Starting…" else "Start server", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            // A seeded server with required secrets (e.g. GitHub) fails
            // Start with "missing required credentials" — offer the secret
            // here instead of leaving it unstartable.
            if (server.secretEnvNames.isNotEmpty() &&
                startOutcome?.error?.contains("missing required credentials") == true
            ) {
                OutlinedButton(
                    onClick = onAddSecret,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                ) {
                    Text("Add secret", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Text("When stopped", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(
                "Agents lose ${server.name} tools right away. Local GitHub Studio access still works. Start brings the same tools back, no reinstall needed.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(
            onClick = onRemove,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Remove server", fontSize = 12.sp, color = MaterialTheme.colorScheme.error, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// MCP tools list as a full screen (MC-16/18): real discovered tools
// only — never hardcoded. Each tool has an enable toggle;
// merge_pull_request is OFF by default, the rest ON. The global confirm
// policy is untouched: a mutating tool still needs its confirm tap at
// run time, via the run dialog's permission check.
@Composable
private fun McpToolsScreen(
    tools: List<McpToolDefinition>,
    busy: Boolean,
    serverEnabled: Boolean,
    isToolEnabled: (String) -> Boolean,
    onToggleTool: (String, Boolean) -> Unit,
    onDiscoverTools: () -> Unit,
    onRunTool: (McpToolDefinition) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // MC-17: team runs do not exist in Conzyx, so they stay unlisted.
        Text(
            "Tools from this server that agents in other sections can also call: chat, terminal runs.",
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (tools.isEmpty()) {
            Text("No tools discovered yet.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                onClick = onDiscoverTools,
                enabled = !busy && serverEnabled,
                colors = pocketCtaColors(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("Discover tools", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            tools.forEach { tool ->
                val enabled = isToolEnabled(tool.name)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    tool.name,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                // HTML shows merge_pull_request with the
                                // confirm note as its subtitle while off.
                                val subtitle = if (tool.name == "merge_pull_request" && !enabled) {
                                    "Off by default, needs your confirm tap"
                                } else {
                                    tool.description
                                }
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        subtitle,
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = { onToggleTool(tool.name, it) },
                                enabled = !busy,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = { onRunTool(tool) },
                                enabled = !busy && serverEnabled && enabled,
                            ) {
                                Text("Run", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun McpRunToolDialog(
    server: McpServerInfo,
    tool: McpToolDefinition,
    onDismiss: () -> Unit,
    onCheckPermission: () -> McpPermissionDecision,
    onConfirm: (String, McpToolApproval) -> Unit
) {
    var argsText by remember { mutableStateOf("{\n\n}") }
    var confirming by remember { mutableStateOf(false) }
    var permissionError by remember { mutableStateOf<String?>(null) }

    fun tryRun(approval: McpToolApproval) {
        if (runCatching { JSONObject(argsText) }.isFailure) {
            permissionError = "Arguments must be valid JSON."
            return
        }
        val decision = onCheckPermission()
        if (!decision.allowed && !decision.requiresPrompt) {
            permissionError = "Tool not allowed: ${decision.reason}"
            return
        }
        if (decision.requiresPrompt && !confirming && approval == McpToolApproval.ONE_TIME) {
            confirming = true
            return
        }
        onConfirm(argsText, approval)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (confirming) "Confirm tool run" else "Run ${tool.name}") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (confirming) {
                    Text(
                        "This tool requires your confirmation before it can run on ${server.name}. " +
                            "Review the arguments, then choose how to approve it.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        argsText,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    if (tool.description.isNotBlank()) {
                        Text(tool.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedTextField(
                        value = argsText,
                        onValueChange = { argsText = it; permissionError = null },
                        label = { Text("Arguments (JSON)") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                        shape = RoundedCornerShape(10.dp),
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    )
                }
                if (permissionError != null) {
                    Text(permissionError!!, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (confirming) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { confirming = false }) { Text("Back", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    Button(onClick = { tryRun(McpToolApproval.ONE_TIME) }, colors = pocketCtaColors()) { Text("Allow once", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    Button(onClick = { tryRun(McpToolApproval.ALWAYS_ALLOW) }) { Text("Always allow", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            } else {
                Button(onClick = { tryRun(McpToolApproval.ONE_TIME) }, colors = pocketCtaColors()) { Text("Run", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    )
}

// Remote MCP as a full screen (MC-13/14/15): exactly the HTML fields,
// wired to the real add-server logic (test, then install on "Connected").
// Transport is SSE (the HTML example URL is an /sse endpoint); a token
// means Bearer auth, no token means no auth. The advanced custom-server
// dialog stays behind "Add Custom" for stdio servers.
@Composable
private fun RemoteMcpScreen(
    activeProjectId: String? = null,
    busy: Boolean = false,
    onTestRemote: suspend (McpServerInfo, Map<String, String>) -> String = { _, _ -> "Remote test is not connected yet" },
    onAdd: (McpServerInfo, Map<String, String>) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    var authHeaderName by rememberSaveable { mutableStateOf("Authorization") }
    var token by rememberSaveable { mutableStateOf("") }
    // MC-14: "Use in all projects" defaults OFF.
    var useInAllProjects by rememberSaveable { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun buildServer(): McpServerInfo {
        val serverId = "custom-" + System.currentTimeMillis()
        return McpServerInfo(
            id = serverId,
            name = name.trim().ifBlank { serverId },
            command = "",
            enabled = true,
            isBuiltIn = false,
            projectId = if (useInAllProjects) null else activeProjectId,
            transport = McpTransportType.SSE,
            remoteUrl = url.trim(),
            authType = if (token.isBlank()) McpAuthType.NONE else McpAuthType.BEARER,
            credentialName = if (token.isBlank()) null else defaultRemoteCredentialName(McpAuthType.BEARER),
            apiKeyHeaderName = authHeaderName.trim().ifBlank { "Authorization" },
        )
    }

    fun buildSecrets(): Map<String, String> =
        if (token.isBlank()) emptyMap()
        else mapOf(defaultRemoteCredentialName(McpAuthType.BEARER) to token)

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Connect to an MCP server hosted elsewhere.",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Server name") },
            placeholder = { Text("Team tools", fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = url,
            onValueChange = { url = it; testResult = null },
            label = { Text("Server URL") },
            placeholder = { Text("https://mcp.example.com/sse", fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = authHeaderName,
            onValueChange = { authHeaderName = it },
            label = { Text("Auth header name") },
            placeholder = { Text("Authorization", fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = token,
            onValueChange = { token = it; testResult = null },
            label = { Text("Auth token") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Use in all projects", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Switch(checked = useInAllProjects, onCheckedChange = { useInAllProjects = it })
        }
        Spacer(Modifier.height(4.dp))
        Button(
            onClick = {
                testing = true
                testResult = null
                val server = buildServer()
                val secrets = buildSecrets()
                scope.launch {
                    val result = onTestRemote(server, secrets)
                    testing = false
                    if (result.startsWith("Connected")) {
                        onAdd(server, secrets)
                    } else {
                        testResult = result
                    }
                }
            },
            enabled = !busy && !testing && url.trim().isNotBlank(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(8.dp),
            colors = pocketCtaColors(),
        ) {
            if (testing) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(6.dp))
            }
            Text(if (testing) "Testing…" else "Test and connect", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        testResult?.let { result ->
            Text(
                result,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/**
 * Secret entry step for a server with requiredEnv (catalog template or an
 * already-installed server). One field per required secret, shown BEFORE
 * installing (or before the first start, for an installed server); the
 * values go to the credential store via onConfirm, never into the
 * registry JSON. Cancelling dismisses without installing anything.
 */
@Composable
private fun McpTemplateSecretsDialog(
    name: String,
    displayCommand: String,
    requiredEnv: List<String>,
    showStartAfterInstall: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (Map<String, String>, Boolean) -> Unit
) {
    val values = remember(name, requiredEnv) {
        requiredEnv.associateWith { mutableStateOf("") }
    }
    // §8.9: start the server right after install when on (default on).
    var startAfterInstall by remember { mutableStateOf(true) }
    val complete = requiredEnv.all { values[it]?.value?.isNotBlank() == true }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(name, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "This server needs a secret before it can start. Conzyx asks for it here, at install time.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Server command",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    // MC-5: display only — the real execution command stays
                    // the catalog defaultCommand / installed command.
                    displayCommand,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                requiredEnv.forEach { secretName ->
                    val state = values.getValue(secretName)
                    OutlinedTextField(
                        value = state.value,
                        onValueChange = { state.value = it },
                        label = {
                            Text(
                                // MC-12: HTML label; Postgres takes a
                                // database URL, not an API key.
                                if (secretName == "POSTGRES_CONNECTION_STRING") "Database URL, required" else "API key, required",
                                fontSize = 11.sp,
                            )
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    "The key is stored encrypted for this server only. It is never shown in chat, logs or agent output.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (showStartAfterInstall) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Start after install", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Switch(checked = startAfterInstall, onCheckedChange = { startAfterInstall = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(requiredEnv.associateWith { values.getValue(it).value }, startAfterInstall) },
                enabled = complete,
                colors = pocketCtaColors(),
            ) {
                Text("Save & install", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    )
}

/**
 * Parses a `KEY=VAL, KEY2=VAL2` list into a map. Entries without `=` are
 * ignored; later entries win on duplicate keys. Pure, unit-tested.
 */
internal fun parseKeyValueList(text: String): Map<String, String> {
    val map = mutableMapOf<String, String>()
    text.split(",").map { it.trim() }.filter { it.contains("=") }.forEach {
        val parts = it.split("=", limit = 2)
        val key = parts[0].trim()
        if (key.isNotEmpty()) map[key] = parts[1].trim()
    }
    return map
}

@Composable
private fun AddCustomMcpDialog(
    onDismiss: () -> Unit,
    onAdd: (McpServerInfo, Map<String, String>) -> Unit,
    activeProjectId: String? = null,
    onTestRemote: suspend (McpServerInfo, Map<String, String>) -> String = { _, _ -> "Remote test is not connected yet" },
) {
    var id by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var command by remember { mutableStateOf("") }
    var argsText by remember { mutableStateOf("") }
    var envText by remember { mutableStateOf("") }
    var secretsText by remember { mutableStateOf("") }
    var remoteUrl by remember { mutableStateOf("") }
    var transport by remember { mutableStateOf(McpTransportType.STDIO) }
    var authType by remember { mutableStateOf(McpAuthType.NONE) }
    var credentialValue by remember { mutableStateOf("") }
    // §8.11: the auth header name (Authorization for bearer, X-API-Key
    // for API keys) and whether the server applies to all projects.
    var authHeaderName by remember { mutableStateOf("Authorization") }
    // MC-14: "Use in all projects" defaults OFF (HTML "Remote MCP fields").
    var useInAllProjects by remember { mutableStateOf(false) }
    var acknowledged by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val isRemote = transport != McpTransportType.STDIO

    // The server object the dialog would install, for the test round-trip.
    fun buildServer(): McpServerInfo {
        val serverId = id.ifBlank { "custom-" + System.currentTimeMillis() }
        val credentialName = if (isRemote && authType != McpAuthType.NONE) {
            defaultRemoteCredentialName(authType)
        } else null
        return McpServerInfo(
            id = serverId,
            name = name.ifBlank { id },
            command = if (isRemote) "" else command,
            args = if (isRemote) emptyList() else argsText.split(" ").map { it.trim() }.filter { it.isNotBlank() },
            env = if (isRemote) emptyMap() else parseKeyValueList(envText),
            secretEnvNames = if (isRemote) emptyList() else parseKeyValueList(secretsText).keys.toList(),
            enabled = true,
            isBuiltIn = false,
            projectId = if (useInAllProjects) null else activeProjectId,
            transport = transport,
            remoteUrl = remoteUrl.takeIf { it.isNotBlank() && isRemote },
            authType = if (isRemote) authType else McpAuthType.NONE,
            credentialName = credentialName,
            apiKeyHeaderName = authHeaderName.ifBlank { "Authorization" },
        )
    }

    fun buildSecrets(): Map<String, String> {
        val credentialName = if (isRemote && authType != McpAuthType.NONE) {
            defaultRemoteCredentialName(authType)
        } else null
        return if (credentialName != null) mapOf(credentialName to credentialValue) else parseKeyValueList(secretsText)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom MCP Server", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                // Medium: the dialog already scrolled; it also lifts above
                // the keyboard now so the lowest field stays reachable.
                modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Warning: this command will run on your device with the app's full privileges. Only add servers from sources you trust.",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                )
                OutlinedTextField(
                    value = id,
                    onValueChange = { id = it },
                    label = { Text("Server ID (e.g. my-server)", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Transport", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        McpTransportType.STDIO to "Stdio",
                        McpTransportType.SSE to "SSE",
                        McpTransportType.STREAMABLE_HTTP to "HTTP",
                    ).forEach { (option, label) ->
                        val selected = transport == option
                        if (selected) {
                            Button(
                                onClick = { transport = option },
                                modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(0.dp),
                            ) { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        } else {
                            OutlinedButton(
                                onClick = { transport = option },
                                modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(0.dp),
                            ) { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                }
                if (isRemote) {
                    OutlinedTextField(
                        value = remoteUrl,
                        onValueChange = { remoteUrl = it },
                        label = { Text("Server URL (https://…)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Authentication", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            McpAuthType.NONE to "None",
                            McpAuthType.BEARER to "Bearer",
                            McpAuthType.API_KEY_HEADER to "API key",
                        ).forEach { (option, label) ->
                            val selected = authType == option
                            if (selected) {
                                Button(
                                    onClick = { authType = option },
                                    modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(0.dp),
                                ) { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            } else {
                                OutlinedButton(
                                    onClick = { authType = option },
                                    modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(0.dp),
                                ) { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            }
                        }
                    }
                    if (authType != McpAuthType.NONE) {
                        OutlinedTextField(
                            value = credentialValue,
                            onValueChange = { credentialValue = it },
                            label = {
                                Text(
                                    if (authType == McpAuthType.BEARER) "Bearer token" else "API key",
                                    fontSize = 11.sp
                                )
                            },
                            singleLine = true,
                            // MC-15: the token is masked.
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = authHeaderName,
                            onValueChange = { authHeaderName = it },
                            label = { Text("Auth header name", fontSize = 11.sp) },
                            placeholder = { Text(if (authType == McpAuthType.BEARER) "Authorization" else "X-API-Key", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Stored encrypted in the credential store, never in the server config.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    // §8.11: project scope + a real connection test.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Use in all projects", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Switch(checked = useInAllProjects, onCheckedChange = { useInAllProjects = it })
                    }
                    // MC-15: green "Test and connect".
                    Button(
                        onClick = {
                            testing = true
                            testResult = null
                            scope.launch {
                                testResult = onTestRemote(buildServer(), buildSecrets())
                                testing = false
                            }
                        },
                        enabled = !testing && remoteUrl.isNotBlank() &&
                            (authType == McpAuthType.NONE || credentialValue.isNotBlank()),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = pocketCtaColors(),
                    ) {
                        if (testing) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (testing) "Testing…" else "Test and connect", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    testResult?.let { result ->
                        Text(
                            result,
                            fontSize = 11.5.sp,
                            color = if (result.startsWith("Connected")) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = command,
                        onValueChange = { command = it },
                        label = { Text("Executable Command (e.g. node, python, npx)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = argsText,
                        onValueChange = { argsText = it },
                        label = { Text("Arguments (space-separated)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = envText,
                        onValueChange = { envText = it },
                        label = { Text("Environment (KEY=VAL, comma-separated, non-secret only)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = secretsText,
                        onValueChange = { secretsText = it },
                        label = { Text("Secrets (KEY=VAL, comma-separated, stored encrypted)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Secrets are stored encrypted in the credential store, never in the server config. Do not put secrets in Environment above.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = acknowledged,
                        onCheckedChange = { acknowledged = it },
                    )
                    Text(
                        "I understand this command runs with the app's full privileges.",
                        fontSize = 12.sp,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(buildServer(), buildSecrets()) },
                enabled = acknowledged && if (isRemote) {
                    remoteUrl.isNotBlank() && (authType == McpAuthType.NONE || credentialValue.isNotBlank())
                } else {
                    command.isNotBlank()
                },
                colors = pocketCtaColors(),
            ) {
                Text("Add Server", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    )
}

// Skill detail as a full screen inside the Skills tab (SK-6/7/8):
// title-case title, the HTML lead, "What it can do" rows with white
// checks (GR-8), Builder / Tester / Conzyx project chips, and exactly
// two full-width buttons. Update / Export / Close and the folder and
// Enabled controls are gone from this screen: the folder is set at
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
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(templateDisplayName(skill.name), fontSize = 21.sp, fontWeight = FontWeight.Bold)
        if (lead.isNotBlank()) {
            Text(lead, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Text(
                        chip,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onUse,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(8.dp),
            colors = pocketCtaColors(),
        ) {
            Text("Use this skill", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
            onClick = onRemove,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(8.dp),
            colors = darkButtonColors(),
        ) {
            Text("Remove from project", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(folders, key = { "folder:$it" }) { folder ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(24.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(folder, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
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
                "Folders only organise skills. A skill gives the agent context and tools, it never runs code on its own.",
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            Modifier
                .padding(14.dp)
                .alpha(if (skill.enabled) 1f else 0.45f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // SK-4: a leading green icon on each row (HTML `.ic.g`).
                Icon(
                    Icons.Default.Extension,
                    contentDescription = null,
                    tint = PocketOrange,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    templateDisplayName(skill.name),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Switch(
                    checked = skill.enabled,
                    onCheckedChange = onToggleEnabled,
                    enabled = !busy,
                )
            }
            Text(skill.description, fontSize = 11.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
            Text(skill.source, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (updateAvailable && skill.source.startsWith("https://github.com/", ignoreCase = true)) {
                    TextButton(onClick = onUpdate, enabled = !busy) { Text("Update", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                TextButton(onClick = onExport, enabled = !busy) { Text("Export", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                IconButton(onClick = onRemove, enabled = !busy, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove skill", modifier = Modifier.size(18.dp))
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
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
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
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text("Install ${release.tag}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onInstall(folder) },
                    enabled = !busy,
                    colors = pocketCtaColors(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text("Install skill", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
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
