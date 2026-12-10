package com.codeair.mhe.git.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.git.diff.GitDiffParser
import com.codeair.mhe.git.model.GitBranchInfo
import com.codeair.mhe.git.model.GitCommitInfo
import com.codeair.mhe.git.model.GitFileStatus
import com.codeair.mhe.git.model.GitResetMode
import com.codeair.mhe.git.model.GitStatusInfo
import com.codeair.mhe.git.workflow.WorkflowExecutionState
import com.codeair.mhe.git.workflow.WorkflowStage
import com.codeair.mhe.git.workflow.WorkflowStepStatus
import com.codeair.mhe.network.GitHubIssue
import com.codeair.mhe.network.GitHubPrStats
import com.codeair.mhe.network.GitHubPullRequest
import com.codeair.mhe.network.GitHubRelease
import com.codeair.mhe.network.GitHubRepository
import com.codeair.mhe.network.GitHubWorkflowRun
import com.codeair.mhe.network.PullRequestMergeMethod
import com.codeair.mhe.ui.GitHubAuthStatus
import com.codeair.mhe.ui.coordinators.github.RepoImportPreview
import com.codeair.mhe.ui.relativeTimeFromGithubIso
import com.codeair.mhe.ui.theme.PocketGreen
import com.codeair.mhe.ui.theme.PocketOrange
import com.codeair.mhe.workspace.WorkspaceCheckpoint
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

/** Top-level Studio tabs (§6.2): exactly the HTML's four. The old
 * staging/branches/history tabs live under Repos, where they belong. */
private enum class GitStudioTab(val title: String, val icon: ImageVector) {
    REPOS("Repos", Icons.Default.Code),
    WORKFLOWS("Workflows", Icons.Default.PlayArrow),
    PULL_REQUESTS("Pull requests", Icons.Default.CallMerge),
    ISSUES("Issues", Icons.Default.Error)
}

/** Sub-tabs of the Repos top tab: the repo list plus the local git work. */
private enum class ReposSubTab(val title: String) {
    REPOSITORIES("Repositories"),
    STAGING("Staging"),
    BRANCHES("Branches"),
    CHECKPOINTS("Checkpoints"),
    COMMITS("Commits"),
    RELEASES("Releases")
}

/** Sub-tabs of the Issues top tab. */
private enum class IssuesSubTab(val title: String) {
    ISSUES("Issues"),
    AUTONOMOUS("Autonomous")
}

/** "48 MB, 1,248 files" style size for the import preview (§6.6). */
private fun formatImportSize(bytes: Long): String = when {
    bytes < 1_024 -> "$bytes B"
    bytes < 1_048_576 -> "%.1f KB".format(bytes / 1_024.0)
    bytes < 1_073_741_824 -> "%.1f MB".format(bytes / 1_048_576.0)
    else -> "%.2f GB".format(bytes / 1_073_741_824.0)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GitHubStudioScreen(
    statusInfo: GitStatusInfo,
    branches: List<GitBranchInfo>,
    commits: List<GitCommitInfo>,
    issues: List<GitHubIssue>,
    pullRequests: List<GitHubPullRequest>,
    workflowRuns: List<GitHubWorkflowRun>,
    releases: List<GitHubRelease>,
    workflowState: WorkflowExecutionState,
    connectedRepo: String?,
    rawDiffOutput: String,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onStageFile: (String) -> Unit,
    onStageAll: () -> Unit,
    onUnstageFile: (String) -> Unit,
    onUnstageAll: () -> Unit,
    onDiscardFile: (String) -> Unit,
    onDiscardAll: () -> Unit,
    onCommit: (message: String, amend: Boolean, signOff: Boolean) -> Unit,
    onCreateBranch: (branch: String) -> Unit,
    onCheckoutBranch: (branch: String) -> Unit,
    onDeleteBranch: (branch: String) -> Unit,
    onMergeBranch: (branch: String) -> Unit,
    onRebaseBranch: (upstream: String) -> Unit,
    onPush: () -> Unit,
    // Prompt semantics: onPush already means "confirmed" to the caller
    // (PocketDevApp passes confirmed=true), so when this is false the
    // Push button asks first and only calls onPush on confirm.
    allowGitPush: Boolean = false,
    onPull: () -> Unit,
    onResetToCommit: (hash: String, mode: GitResetMode) -> Unit,
    onCreateIssue: (title: String, body: String) -> Unit,
    onMergePullRequest: (prNumber: Int, method: PullRequestMergeMethod) -> Unit,
    onStartAutonomousWorkflow: (issue: GitHubIssue) -> Unit,
    // §6.1/§6.5: the real connected account and its real repo list.
    githubLogin: String? = null,
    githubAuthStatus: GitHubAuthStatus = GitHubAuthStatus.DISCONNECTED,
    repositories: List<GitHubRepository> = emptyList(),
    repositoriesLoading: Boolean = false,
    repositoriesMessage: String? = null,
    onRefreshRepositories: () -> Unit = {},
    // §6.4/§6.6: direct GitHub import.
    onImportGitHubRepo: (GitHubRepository, String, Boolean) -> Unit = { _, _, _ -> },
    onFetchRepoBranches: suspend (String) -> List<String> = { emptyList() },
    onFetchRepoPreview: suspend (String, String) -> RepoImportPreview? = { _, _ -> null },
    // §6.12: the real checkpoint list (not the commit log).
    checkpoints: List<WorkspaceCheckpoint> = emptyList(),
    onRestoreCheckpoint: (String) -> Unit = {},
    onCreateCheckpoint: (String) -> Unit = {},
    // §6.13: live diff/checks stats per PR number.
    prStats: Map<Int, GitHubPrStats> = emptyMap(),
    onOpenUrl: (String) -> Unit = {},
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var viewingDiff by rememberSaveable { mutableStateOf(false) }
    var showImport by rememberSaveable { mutableStateOf(false) }
    var importRepo by remember { mutableStateOf<GitHubRepository?>(null) }

    if (viewingDiff) {
        val fileDiffs = remember(rawDiffOutput) { GitDiffParser.parse(rawDiffOutput) }
        GitDiffViewer(
            fileDiffs = fileDiffs,
            onClose = { viewingDiff = false }
        )
        return
    }

    if (showImport) {
        DirectGitHubImportScreen(
            repositories = repositories,
            repositoriesLoading = repositoriesLoading,
            repositoriesMessage = repositoriesMessage,
            initialRepo = importRepo,
            onRefreshRepositories = onRefreshRepositories,
            onFetchBranches = onFetchRepoBranches,
            onFetchPreview = onFetchRepoPreview,
            onImport = { repo, branch, linkPushes ->
                showImport = false
                onImportGitHubRepo(repo, branch, linkPushes)
            },
            onBack = { showImport = false },
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("GitHub Studio", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            if (statusInfo.isGitRepo) {
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = PocketOrange.copy(alpha = 0.15f),
                                    modifier = Modifier.border(1.dp, PocketOrange.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                ) {
                                    Text(
                                        statusInfo.currentBranch,
                                        color = PocketOrange,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        // §6.1: the real account, the real repo count, the
                        // real live state — never a hardcoded "sunmughan / 12".
                        // The avatar initial and the Live badge live on this
                        // connection row, as in the HTML.
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (!githubLogin.isNullOrBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = PocketGreen,
                                    modifier = Modifier.size(18.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            githubLogin.first().uppercaseChar().toString(),
                                            color = Color.Black,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = when {
                                    githubLogin.isNullOrBlank() -> "Not connected to GitHub"
                                    repositoriesLoading -> "Connected as $githubLogin — Loading repositories…"
                                    else -> "Connected as $githubLogin — ${repositories.size} repos accessible"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (githubAuthStatus == GitHubAuthStatus.CONNECTED) {
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = PocketGreen
                                ) {
                                    Text(
                                        "Live",
                                        color = Color.Black,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewingDiff = true }) {
                        Icon(Icons.Default.Code, contentDescription = "View Diff")
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (!statusInfo.isGitRepo) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Not a git repository", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "This project folder has no git repo yet. Clone a repo or run git init in the terminal to use GitHub Studio.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { showImport = true },
                        colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Import a repo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
            // G1: the Studio home screen shows the latest runs above the
            // tab row (the full list stays under the Workflows tab).
            if (GitStudioTab.entries[selectedTab] == GitStudioTab.REPOS && workflowRuns.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Latest workflow runs", fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, softWrap = false)
                    workflowRuns.take(3).forEach { run -> WorkflowRunRow(run) }
                }
            }

            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp
            ) {
                GitStudioTab.entries.forEachIndexed { index, tab ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(tab.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (tab == GitStudioTab.PULL_REQUESTS) {
                                    // G9: the real open-PR count on the tab.
                                    val openCount = pullRequests.count { it.state == "open" }
                                    Spacer(Modifier.width(4.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            "$openCount open",
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.title, modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            when (GitStudioTab.entries[selectedTab]) {
                GitStudioTab.REPOS -> ReposTopTab(
                    repo = connectedRepo,
                    repositories = repositories,
                    repositoriesLoading = repositoriesLoading,
                    repositoriesMessage = repositoriesMessage,
                    onRefreshRepositories = onRefreshRepositories,
                    onImportRepo = { repo -> importRepo = repo; showImport = true },
                    onShowImport = { importRepo = null; showImport = true },
                    statusInfo = statusInfo,
                    branches = branches,
                    commits = commits,
                    checkpoints = checkpoints,
                    releases = releases,
                    onStageFile = onStageFile,
                    onStageAll = onStageAll,
                    onUnstageFile = onUnstageFile,
                    onUnstageAll = onUnstageAll,
                    onDiscardFile = onDiscardFile,
                    onDiscardAll = onDiscardAll,
                    onCommit = onCommit,
                    onViewDiff = { viewingDiff = true },
                    onCreateBranch = onCreateBranch,
                    onCheckoutBranch = onCheckoutBranch,
                    onDeleteBranch = onDeleteBranch,
                    onMergeBranch = onMergeBranch,
                    onRebaseBranch = onRebaseBranch,
                    onPush = onPush,
                    allowGitPush = allowGitPush,
                    onPull = onPull,
                    onResetToCommit = onResetToCommit,
                    onRestoreCheckpoint = onRestoreCheckpoint,
                    onCreateCheckpoint = onCreateCheckpoint,
                )
                GitStudioTab.WORKFLOWS -> ActionsSection(workflowRuns)
                GitStudioTab.PULL_REQUESTS -> {
                    if (connectedRepo == null) {
                        NoLinkedRepo(onImport = { showImport = true })
                    } else {
                        PullRequestsSection(
                            pullRequests,
                            prStats,
                            onMergePullRequest,
                            onOpenUrl,
                        )
                    }
                }
                GitStudioTab.ISSUES -> {
                    if (connectedRepo == null) {
                        NoLinkedRepo(onImport = { showImport = true })
                    } else {
                        IssuesTopTab(
                            issues = issues,
                            workflowState = workflowState,
                            onCreateIssue = onCreateIssue,
                            onStartWorkflow = onStartAutonomousWorkflow,
                        )
                    }
                }
                }
            }
        }
    }
}

/** Empty Hub state shared by the PRs and Issues top tabs: no linked repo, no data to show. */
@Composable
private fun NoLinkedRepo(onImport: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("No GitHub repo linked", fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
        Spacer(Modifier.height(8.dp))
        Text(
            "This project has no remote origin on github.com, so issues, PRs, Actions and releases stay empty here.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        DirectGitHubImportCard(onImport = onImport)
    }
}

/** Repos top tab (§6.2): the repo list plus the local git work underneath it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReposTopTab(
    repo: String?,
    repositories: List<GitHubRepository>,
    repositoriesLoading: Boolean,
    repositoriesMessage: String?,
    onRefreshRepositories: () -> Unit,
    onImportRepo: (GitHubRepository) -> Unit,
    onShowImport: () -> Unit,
    statusInfo: GitStatusInfo,
    branches: List<GitBranchInfo>,
    commits: List<GitCommitInfo>,
    checkpoints: List<WorkspaceCheckpoint>,
    releases: List<GitHubRelease>,
    onStageFile: (String) -> Unit,
    onStageAll: () -> Unit,
    onUnstageFile: (String) -> Unit,
    onUnstageAll: () -> Unit,
    onDiscardFile: (String) -> Unit,
    onDiscardAll: () -> Unit,
    onCommit: (String, Boolean, Boolean) -> Unit,
    onViewDiff: () -> Unit,
    onCreateBranch: (String) -> Unit,
    onCheckoutBranch: (String) -> Unit,
    onDeleteBranch: (String) -> Unit,
    onMergeBranch: (String) -> Unit,
    onRebaseBranch: (String) -> Unit,
    onPush: () -> Unit,
    allowGitPush: Boolean,
    onPull: () -> Unit,
    onResetToCommit: (String, GitResetMode) -> Unit,
    onRestoreCheckpoint: (String) -> Unit,
    onCreateCheckpoint: (String) -> Unit,
) {
    var subTab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = subTab, edgePadding = 12.dp) {
            ReposSubTab.entries.forEachIndexed { idx, tab ->
                Tab(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    text = { Text(tab.title, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }
        when (ReposSubTab.entries[subTab]) {
            ReposSubTab.REPOSITORIES -> ReposSection(
                repo = repo,
                repositories = repositories,
                repositoriesLoading = repositoriesLoading,
                repositoriesMessage = repositoriesMessage,
                onRefreshRepositories = onRefreshRepositories,
                onImportRepo = onImportRepo,
                onShowImport = onShowImport,
            )
            ReposSubTab.STAGING -> StagingTab(
                statusInfo = statusInfo,
                onStageFile = onStageFile,
                onStageAll = onStageAll,
                onUnstageFile = onUnstageFile,
                onUnstageAll = onUnstageAll,
                onDiscardFile = onDiscardFile,
                onDiscardAll = onDiscardAll,
                onCommit = onCommit,
                onViewDiff = onViewDiff
            )
            ReposSubTab.BRANCHES -> BranchesTab(
                branches = branches,
                currentBranch = statusInfo.currentBranch,
                onCreateBranch = onCreateBranch,
                onCheckoutBranch = onCheckoutBranch,
                onDeleteBranch = onDeleteBranch,
                onMergeBranch = onMergeBranch,
                onRebaseBranch = onRebaseBranch,
                onPush = onPush,
                allowGitPush = allowGitPush,
                onPull = onPull
            )
            ReposSubTab.CHECKPOINTS -> CheckpointsTab(
                checkpoints = checkpoints,
                onRestoreCheckpoint = onRestoreCheckpoint,
                onCreateCheckpoint = onCreateCheckpoint,
            )
            ReposSubTab.COMMITS -> CommitsTab(
                commits = commits,
                onResetToCommit = onResetToCommit
            )
            ReposSubTab.RELEASES -> ReleasesSection(releases)
        }
    }
}

/** Issues top tab (§6.2): the issue list plus the autonomous issue-to-PR engine. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IssuesTopTab(
    issues: List<GitHubIssue>,
    workflowState: WorkflowExecutionState,
    onCreateIssue: (String, String) -> Unit,
    onStartWorkflow: (GitHubIssue) -> Unit,
) {
    var subTab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = subTab, edgePadding = 12.dp) {
            IssuesSubTab.entries.forEachIndexed { idx, tab ->
                Tab(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    text = { Text(tab.title, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }
        when (IssuesSubTab.entries[subTab]) {
            IssuesSubTab.ISSUES -> IssuesSection(issues, onCreateIssue)
            IssuesSubTab.AUTONOMOUS -> AutonomousWorkflowTab(
                issues = issues,
                workflowState = workflowState,
                onStartWorkflow = onStartWorkflow
            )
        }
    }
}

@Composable
private fun StagingTab(
    statusInfo: GitStatusInfo,
    onStageFile: (String) -> Unit,
    onStageAll: () -> Unit,
    onUnstageFile: (String) -> Unit,
    onUnstageAll: () -> Unit,
    onDiscardFile: (String) -> Unit,
    onDiscardAll: () -> Unit,
    onCommit: (String, Boolean, Boolean) -> Unit,
    onViewDiff: () -> Unit
) {
    var commitMessage by rememberSaveable { mutableStateOf("") }
    var amend by rememberSaveable { mutableStateOf(false) }
    var signOff by rememberSaveable { mutableStateOf(false) }
    var fileQuery by rememberSaveable { mutableStateOf("") }
    val stagedFiles = statusInfo.stagedFiles.filter { it.path.contains(fileQuery, ignoreCase = true) }
    val worktreeFiles = (statusInfo.unstagedFiles + statusInfo.untrackedFiles)
        .filter { it.path.contains(fileQuery, ignoreCase = true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // File search filter
        item {
            OutlinedTextField(
                value = fileQuery,
                onValueChange = { fileQuery = it },
                label = { Text("Search files", maxLines = 1) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
        }

        // Commit Box
        item {
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Commit Composer", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    OutlinedTextField(
                        value = commitMessage,
                        onValueChange = { commitMessage = it },
                        label = { Text("Commit message") },
                        placeholder = { Text("feat: add new feature...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = amend, onCheckedChange = { amend = it })
                        Text("Amend", fontSize = 12.sp)
                        Spacer(Modifier.width(16.dp))
                        Checkbox(checked = signOff, onCheckedChange = { signOff = it })
                        Text("Sign-off (-s)", fontSize = 12.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (commitMessage.isNotBlank()) {
                                    onCommit(commitMessage, amend, signOff)
                                    commitMessage = ""
                                }
                            },
                            enabled = commitMessage.isNotBlank() || amend,
                            colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Commit", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(onClick = onViewDiff) {
                            Text("Diff", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Staged Files Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Staged Changes (${statusInfo.stagedFiles.size})", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                if (statusInfo.stagedFiles.isNotEmpty()) {
                    TextButton(onClick = onUnstageAll) {
                        Text("Unstage All", fontSize = 11.5.sp, maxLines = 1)
                    }
                }
            }
        }

        if (stagedFiles.isEmpty()) {
            item {
                Text(
                    if (fileQuery.isBlank()) "No changes staged." else "No staged files match \"$fileQuery\".",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                )
            }
        } else {
            items(stagedFiles) { file ->
                FileRowItem(
                    file = file,
                    actionLabel = "Unstage",
                    onAction = { onUnstageFile(file.path) }
                )
            }
        }

        // Unstaged & Untracked Files Section
        val unstagedTotal = statusInfo.unstagedFiles.size + statusInfo.untrackedFiles.size
        item {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Unstaged Changes ($unstagedTotal)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                if (unstagedTotal > 0) {
                    Row {
                        TextButton(onClick = onStageAll) {
                            Text("Stage All", fontSize = 11.5.sp, maxLines = 1)
                        }
                        TextButton(onClick = onDiscardAll) {
                            Text("Discard All", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.error, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (worktreeFiles.isEmpty()) {
            item {
                Text(
                    if (fileQuery.isBlank()) "Working tree clean." else "No files match \"$fileQuery\".",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                )
            }
        } else {
            items(worktreeFiles) { file ->
                FileRowItem(
                    file = file,
                    actionLabel = "Stage",
                    onAction = { onStageFile(file.path) },
                    onSecondaryAction = { onDiscardFile(file.path) }
                )
            }
        }
    }
}

@Composable
private fun FileRowItem(
    file: GitFileStatus,
    actionLabel: String,
    onAction: () -> Unit,
    onSecondaryAction: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = when {
                    file.isConflict -> MaterialTheme.colorScheme.error
                    file.isStaged -> PocketOrange
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            ) {
                Text(
                    text = if (file.isStaged) file.indexStatus.code else file.worktreeStatus.code,
                    color = if (file.isStaged) Color.Black else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(file.path, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))

            TextButton(onClick = onAction) {
                Text(actionLabel, fontSize = 11.sp)
            }
            if (onSecondaryAction != null) {
                IconButton(onClick = onSecondaryAction, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Discard", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun BranchesTab(
    branches: List<GitBranchInfo>,
    currentBranch: String,
    onCreateBranch: (String) -> Unit,
    onCheckoutBranch: (String) -> Unit,
    onDeleteBranch: (String) -> Unit,
    onMergeBranch: (String) -> Unit,
    onRebaseBranch: (String) -> Unit,
    onPush: () -> Unit,
    allowGitPush: Boolean = false,
    onPull: () -> Unit
) {
    var newBranchName by rememberSaveable { mutableStateOf("") }
    var showNewBranch by rememberSaveable { mutableStateOf(false) }
    var branchQuery by rememberSaveable { mutableStateOf("") }
    var selectedBranchForAction by remember { mutableStateOf<GitBranchInfo?>(null) }
    var showPushConfirm by remember { mutableStateOf(false) }
    val filteredBranches = branches.filter { it.name.contains(branchQuery, ignoreCase = true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = branchQuery,
                onValueChange = { branchQuery = it },
                label = { Text("Search branches", maxLines = 1) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onPull, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pull", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(onClick = { if (allowGitPush) onPush() else showPushConfirm = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Push", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item {
            Text("Branch picker (${filteredBranches.size} of ${branches.size})", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1)
        }

        item {
            Text(
                "Switching saves a checkpoint on the current branch first.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (filteredBranches.isEmpty()) {
            item {
                Text(
                    if (branchQuery.isBlank()) "No branches." else "No branches match \"$branchQuery\".",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                )
            }
        }

        items(filteredBranches) { branch ->
            val isCurrent = branch.isCurrent || branch.name == currentBranch
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CallMerge,
                        contentDescription = null,
                        tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(branch.name, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp, color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                            if (isCurrent) {
                                Spacer(Modifier.width(6.dp))
                                Text("(current)", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.Check, contentDescription = "Current branch", tint = PocketGreen, modifier = Modifier.size(14.dp))
                            }
                        }
                        if (!branch.latestCommitSubject.isNullOrBlank()) {
                            Text(branch.latestCommitSubject, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }

                    if (!isCurrent) {
                        TextButton(onClick = { onCheckoutBranch(branch.name) }) {
                            Text("Switch", fontSize = 11.sp, maxLines = 1)
                        }
                        IconButton(onClick = { onMergeBranch(branch.name) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.CallMerge, contentDescription = "Merge", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onDeleteBranch(branch.name) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // G11: creation lives at the bottom behind a dark "+ New branch"
        // button; the same inline field logic as before, just moved down.
        item {
            if (showNewBranch) {
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newBranchName,
                            onValueChange = { newBranchName = it },
                            label = { Text("New branch name") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (newBranchName.isNotBlank()) {
                                    onCreateBranch(newBranchName.trim())
                                    newBranchName = ""
                                    showNewBranch = false
                                }
                            },
                            enabled = newBranchName.isNotBlank()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                        }
                    }
                }
            } else {
                Button(
                    onClick = { showNewBranch = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+ New branch", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    // Prompt semantics: shown only while the push toggle is off; confirm
    // calls onPush, which the caller treats as a confirmed push.
    if (showPushConfirm) {
        AlertDialog(
            onDismissRequest = { showPushConfirm = false },
            title = { Text("Push commits to remote?") },
            text = { Text("Push the current branch's commits to the remote repository.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPushConfirm = false
                        onPush()
                    },
                ) { Text("Push", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
            dismissButton = {
                TextButton(onClick = { showPushConfirm = false }) { Text("Cancel", maxLines = 1) }
            },
        )
    }
}

@Composable
private fun CommitsTab(
    commits: List<GitCommitInfo>,
    onResetToCommit: (hash: String, mode: GitResetMode) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedCommitForReset by remember { mutableStateOf<GitCommitInfo?>(null) }

    val commitForReset = selectedCommitForReset
    if (commitForReset != null) {
        val target = commitForReset
        AlertDialog(
            onDismissRequest = { selectedCommitForReset = null },
            title = { Text("Reset Branch to ${target.shortHash}") },
            text = { Text("Choose reset mode to move HEAD to commit: ${target.message.take(60)}...") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetToCommit(target.hash, GitResetMode.SOFT)
                        selectedCommitForReset = null
                    }
                ) {
                    Text("Soft", maxLines = 1)
                }
            },
            dismissButton = {
                Row {
                    OutlinedButton(
                        onClick = {
                            onResetToCommit(target.hash, GitResetMode.MIXED)
                            selectedCommitForReset = null
                        }
                    ) {
                        Text("Mixed", maxLines = 1)
                    }
                    Spacer(Modifier.width(6.dp))
                    OutlinedButton(
                        onClick = {
                            onResetToCommit(target.hash, GitResetMode.HARD)
                            selectedCommitForReset = null
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Hard", maxLines = 1)
                    }
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Commit Log (${commits.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
        }

        items(commits, key = { it.hash }) { commit ->
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    commit.shortHash,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(commit.authorName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text(commit.formattedDate, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Text(commit.message, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = { clipboard.setText(AnnotatedString(commit.hash)) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Hash", modifier = Modifier.size(16.dp))
                        }
                        TextButton(onClick = { selectedCommitForReset = commit }) {
                            Text("Reset Here", fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectGitHubImportCard(onImport: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Direct GitHub import", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
            Text(
                "Import any GitHub repo straight into a Conzyx project. No zip files, no manual clone steps.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onImport,
                colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Import a repo", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * §6.5: every repo the connected account can access, from the real GitHub
 * API list — name, Private/Public, language, updated time, branch. The
 * connected repo is badged; tapping any repo opens the import screen for
 * it. An empty list shows the real load state, never a fake count.
 */
@Composable
private fun ReposSection(
    repo: String?,
    repositories: List<GitHubRepository>,
    repositoriesLoading: Boolean,
    repositoriesMessage: String?,
    onRefreshRepositories: () -> Unit,
    onImportRepo: (GitHubRepository) -> Unit,
    onShowImport: () -> Unit,
) {
    var repoQuery by rememberSaveable { mutableStateOf("") }
    val filtered = remember(repoQuery, repositories) {
        val q = repoQuery.trim()
        if (q.isBlank()) repositories
        else repositories.filter { it.fullName.contains(q, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = repoQuery,
                onValueChange = { repoQuery = it },
                label = { Text("Search repos", maxLines = 1) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (repositoriesLoading) "Loading repositories…"
                    else "${repositories.size} repos accessible",
                    fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRefreshRepositories, enabled = !repositoriesLoading) {
                    Text("Refresh", fontSize = 11.sp, maxLines = 1)
                }
            }
        }

        if (repositoriesLoading) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Loading repositories…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else if (repositories.isEmpty()) {
            item {
                Text(
                    repositoriesMessage ?: "No repositories loaded. Connect GitHub to list the repos your account can access.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (filtered.isEmpty()) {
            item {
                Text("No repos match \"$repoQuery\".", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        } else {
            items(filtered, key = { it.fullName }) { repository ->
                val isConnected = repo != null && repository.fullName.equals(repo, ignoreCase = true)
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    onClick = { onImportRepo(repository) },
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(repository.fullName, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = PocketOrange.copy(alpha = 0.15f),
                                modifier = Modifier.border(1.dp, PocketOrange.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            ) {
                                Text(
                                    if (isConnected) "Connected" else if (repository.private) "Private" else "Public",
                                    color = PocketOrange,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                            // G3: dark branch badge at the row end; the
                            // branch leaves the subtitle (the badge is it).
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    repository.defaultBranch,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            listOfNotNull(
                                if (repository.private) "Private" else "Public",
                                repository.language.takeIf { it.isNotBlank() },
                                "updated ${relativeTimeFromGithubIso(repository.updatedAt)}",
                            ).joinToString(" · "),
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                        )
                        if (repository.description.isNotBlank()) {
                            Text(repository.description, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
            }
        }

        item { DirectGitHubImportCard(onImport = onShowImport) }
    }
}

/**
 * §6.12: the real checkpoint list — newest first, numbered by recency
 * (Checkpoint N is the Nth saved checkpoint), with a working Restore per
 * row. This is the workspace checkpoint list, not the commit log.
 */
@Composable
private fun CheckpointsTab(
    checkpoints: List<WorkspaceCheckpoint>,
    onRestoreCheckpoint: (String) -> Unit,
    onCreateCheckpoint: (String) -> Unit,
) {
    var restoringId by remember { mutableStateOf<String?>(null) }
    val total = checkpoints.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Checkpoints ($total)", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                    Text(
                        "A checkpoint saves the full project state. Restore brings every file back to that point.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { onCreateCheckpoint("Manual checkpoint") },
                        colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("New checkpoint", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (checkpoints.isEmpty()) {
            item {
                Text("No checkpoints saved yet for this project.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        items(checkpoints, key = { it.id }) { checkpoint ->
            val index = checkpoints.indexOf(checkpoint)
            val number = total - index
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Checkpoint $number", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                        Text(checkpoint.formattedDate, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Text(checkpoint.label, fontSize = 12.sp, maxLines = 2)
                    Text("${checkpoint.fileCount} files", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = { restoringId = checkpoint.id },
                            enabled = restoringId == null,
                            colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                        ) {
                            Text("Restore", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    val target = restoringId?.let { id -> checkpoints.firstOrNull { it.id == id } }
    if (target != null) {
        val number = total - checkpoints.indexOf(target)
        AlertDialog(
            onDismissRequest = { restoringId = null },
            title = { Text("Restore Checkpoint $number?") },
            text = { Text("Every file in this project goes back to \"${target.label}\". Changes since then are lost unless they are committed.") },
            confirmButton = {
                Button(
                    onClick = {
                        restoringId = null
                        onRestoreCheckpoint(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                ) { Text("Restore", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
            dismissButton = {
                TextButton(onClick = { restoringId = null }) { Text("Cancel", maxLines = 1) }
            },
        )
    }
}

/**
 * §6.6: direct GitHub import. Repository picker (owner/repo from the real
 * accessible list), branch picker (real branches from GitHub), "Link future
 * pushes" toggle (keeps the origin remote so commits push to this repo;
 * off removes it right after the clone), real import size + file count,
 * "Ready" state, and the "Private repos stay private" note. Nothing here
 * is estimated: without a preview the button stays disabled.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DirectGitHubImportScreen(
    repositories: List<GitHubRepository>,
    repositoriesLoading: Boolean,
    repositoriesMessage: String?,
    initialRepo: GitHubRepository?,
    onRefreshRepositories: () -> Unit,
    onFetchBranches: suspend (String) -> List<String>,
    onFetchPreview: suspend (String, String) -> RepoImportPreview?,
    onImport: (GitHubRepository, String, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    var repoQuery by rememberSaveable { mutableStateOf("") }
    var selectedRepo by remember { mutableStateOf<GitHubRepository?>(initialRepo) }
    var branches by remember { mutableStateOf<List<String>>(emptyList()) }
    var branchesLoading by remember { mutableStateOf(false) }
    var selectedBranch by remember { mutableStateOf("") }
    var branchMenuOpen by remember { mutableStateOf(false) }
    var linkPushes by rememberSaveable { mutableStateOf(true) }
    var preview by remember { mutableStateOf<RepoImportPreview?>(null) }
    var previewLoading by remember { mutableStateOf(false) }
    var previewError by remember { mutableStateOf<String?>(null) }
    val filteredRepos = remember(repoQuery, repositories) {
        val q = repoQuery.trim()
        if (q.isBlank()) repositories
        else repositories.filter { it.fullName.contains(q, ignoreCase = true) }
    }

    // Branches load when the repo changes; the preview loads when the
    // repo or branch changes. Either failure leaves the previous preview
    // cleared and the error shown — never a stale or invented preview.
    LaunchedEffect(selectedRepo) {
        val repo = selectedRepo ?: return@LaunchedEffect
        branches = emptyList()
        selectedBranch = ""
        preview = null
        previewError = null
        branchesLoading = true
        branches = onFetchBranches(repo.fullName)
        branchesLoading = false
        selectedBranch = branches.firstOrNull { it == repo.defaultBranch } ?: branches.firstOrNull().orEmpty()
    }
    LaunchedEffect(selectedRepo, selectedBranch) {
        val repo = selectedRepo ?: return@LaunchedEffect
        if (selectedBranch.isBlank()) return@LaunchedEffect
        preview = null
        previewError = null
        previewLoading = true
        preview = runCatching { onFetchPreview(repo.fullName, selectedBranch) }.getOrNull()
        if (preview == null) previewError = "Could not load the import preview for ${repo.fullName}@$selectedBranch. Check the connection and try again."
        previewLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Import repo", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Import any GitHub repo straight into a Conzyx project. No zip files, no manual clone steps.",
                    fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Text("Repository", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            }
            item {
                OutlinedTextField(
                    value = repoQuery,
                    onValueChange = { repoQuery = it },
                    label = { Text("Search repos", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )
            }
            if (repositoriesLoading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Loading repositories…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else if (repositories.isEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            repositoriesMessage ?: "No repositories loaded. Connect GitHub to list the repos your account can access.",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = onRefreshRepositories, modifier = Modifier.fillMaxWidth()) {
                            Text("Refresh repositories", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } else {
                items(filteredRepos, key = { it.fullName }) { repository ->
                    val selected = selectedRepo?.fullName == repository.fullName
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = { selectedRepo = repository },
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(repository.fullName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                                Text(
                                    "${if (repository.private) "Private" else "Public"} · ${repository.defaultBranch}" +
                                        (repository.language.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            val repo = selectedRepo
            if (repo != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Branch", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        if (branchesLoading) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Loading branches…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else if (branches.isEmpty()) {
                            Text("No branches loaded for ${repo.fullName}.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Box {
                                OutlinedButton(
                                    onClick = { branchMenuOpen = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(selectedBranch.ifBlank { "Select a branch" }, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                }
                                DropdownMenu(expanded = branchMenuOpen, onDismissRequest = { branchMenuOpen = false }) {
                                    branches.forEach { branch ->
                                        DropdownMenuItem(
                                            text = { Text(branch, fontSize = 12.sp) },
                                            onClick = {
                                                selectedBranch = branch
                                                branchMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = linkPushes, onCheckedChange = { linkPushes = it })
                        Column {
                            Text("Link future pushes", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(
                                if (linkPushes) "Commits from Conzyx go to this repo."
                                else "The origin remote is removed after import, so nothing pushes to GitHub.",
                                fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            when {
                                previewLoading -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Loading import preview…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                previewError != null -> Text(previewError!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                preview != null -> {
                                    val p = preview!!
                                    Text(
                                        "Import size ${formatImportSize(p.sizeBytes)}, ${"%,d".format(p.fileCount)} files" +
                                            if (p.truncated) " (at least — GitHub truncated the tree)" else "",
                                        fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2
                                    )
                                    if (p.language.isNotBlank()) {
                                        Text("Language: ${p.language}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    // G4: Ready is a badge chip, not green text.
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = PocketGreen
                                    ) {
                                        Text(
                                            "Ready",
                                            color = Color.Black,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                else -> Text("Select a branch to preview the import.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = { onImport(repo, selectedBranch, linkPushes) },
                        enabled = preview != null && selectedBranch.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Import from GitHub", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                item {
                    Text(
                        "Uses your connected GitHub account. Private repos stay private.",
                        fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun IssuesSection(issues: List<GitHubIssue>, onCreateIssue: (String, String) -> Unit) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newBody by remember { mutableStateOf("") }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Open New GitHub Issue") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newBody,
                        onValueChange = { newBody = it },
                        label = { Text("Description") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newTitle.isNotBlank()) {
                            onCreateIssue(newTitle, newBody)
                            showCreateDialog = false
                            newTitle = ""
                            newBody = ""
                        }
                    }
                ) {
                    Text("Submit Issue", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel", maxLines = 1) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // G10: creation is inline on the sheet — a title field plus a
        // green "Create issue" button that posts directly. The dialog
        // below is now unreachable (nothing opens it any more); it is
        // left in place, unused, per the fix brief.
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text("New issue title", maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )
                Button(
                    onClick = {
                        if (newTitle.isNotBlank()) {
                            onCreateIssue(newTitle, "")
                            newTitle = ""
                        }
                    },
                    enabled = newTitle.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Create issue", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    "Issues post to the linked GitHub repo with your account.",
                    fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (issues.isEmpty()) {
            item {
                Text("No issues loaded for this repo.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }

        items(issues, key = { it.number }) { issue ->
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (issue.state == "open") PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Text(
                                "#${issue.number} ${issue.state.uppercase()}",
                                color = if (issue.state == "open") Color.Black else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(issue.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "by ${issue.user} • ${issue.comments} comments" + if (issue.createdAt.isNotBlank()) " • ${issue.createdAt}" else "",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                    )
                    if (issue.labels.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            issue.labels.forEach { label ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                ) {
                                    Text(
                                        label,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (issue.body.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(issue.body, fontSize = 11.5.sp, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/**
 * §6.13: PR cards with real diff stats (+N/−N), real checks status and an
 * "Open PR" button. Stats come from the PR detail + combined-status calls
 * in the refresh; a PR whose calls failed shows no stats row at all.
 */
@Composable
private fun PullRequestsSection(
    prs: List<GitHubPullRequest>,
    prStats: Map<Int, GitHubPrStats>,
    onMergePullRequest: (Int, PullRequestMergeMethod) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (prs.isEmpty()) {
            item {
                Text("No pull requests loaded for this repo.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }

        items(prs, key = { it.number }) { pr ->
            val stats = prStats[pr.number]
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("#${pr.number} ${pr.title}", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (pr.state == "open") PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Text(
                                if (stats?.merged == true) "MERGED" else pr.state.uppercase(),
                                color = if (pr.state == "open") Color.Black else Color.White,
                                fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text("${pr.headBranch} → ${pr.baseBranch}", fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
                    Text("by ${pr.user}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    if (pr.body.isNotBlank()) {
                        Text(pr.body, fontSize = 11.5.sp, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (stats != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (stats.additions != null && stats.deletions != null) {
                                // G9: the diff is a dark badge, not plain text.
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        "+${stats.additions}, −${stats.deletions}",
                                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            val checksText = when {
                                stats.merged -> "Merged"
                                stats.checksState == "success" -> "Checks pass"
                                stats.checksState == "pending" -> "${stats.checksTotal ?: 0} checks running"
                                stats.checksState == "failure" || stats.checksState == "error" -> "Checks failing"
                                stats.checksState != null -> "Checks ${stats.checksState}"
                                else -> null
                            }
                            if (checksText != null) {
                                // G9: "Checks pass" is a green badge.
                                val (checksBg, checksFg) = when {
                                    stats.merged -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurface
                                    stats.checksState == "success" -> PocketGreen to Color.Black
                                    stats.checksState == "pending" -> PocketOrange to Color.Black
                                    stats.checksState == "failure" || stats.checksState == "error" -> MaterialTheme.colorScheme.error to Color.White
                                    else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurface
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = checksBg
                                ) {
                                    Text(
                                        checksText,
                                        fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                        color = checksFg,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (pr.htmlUrl.isNotBlank()) {
                            // G9: small filled "Open PR" button, not outlined.
                            Button(
                                onClick = { onOpenUrl(pr.htmlUrl) },
                                colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Open PR", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (pr.state == "open") {
                            Button(
                                onClick = { onMergePullRequest(pr.number, PullRequestMergeMethod.SQUASH) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Squash & Merge", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionsSection(runs: List<GitHubWorkflowRun>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (runs.isEmpty()) {
            item {
                Text("No workflow runs loaded for this repo.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        } else {
            item {
                Text("Latest workflow runs", fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, softWrap = false)
            }
        }

        items(runs, key = { it.id }) { run ->
            WorkflowRunRow(run)
        }
    }
}

/**
 * One workflow run row (G1/G2): green Pass badge, Fail stays error, and
 * the subtitle is "Run <n> passed, <duration>" from the run's real
 * created/updated timestamps — never a hardcoded example.
 */
@Composable
private fun WorkflowRunRow(run: GitHubWorkflowRun) {
    val badgeLabel = when (run.conclusion) {
        "success" -> "Pass"
        "failure", "cancelled" -> "Fail"
        else -> "Running"
    }
    val badgeBg = when (run.conclusion) {
        "success" -> PocketGreen
        "failure", "cancelled" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val duration = formatWorkflowRunDuration(run)
    val subtitle = when (run.conclusion) {
        "success" -> "Run ${run.runNumber} passed" + (duration?.let { ", $it" } ?: "")
        "failure", "cancelled" -> "Run ${run.runNumber} failed" + (duration?.let { ", $it" } ?: "")
        else -> "Run ${run.runNumber} " + when (run.status) {
            "in_progress" -> "running"
            "queued" -> "queued"
            else -> run.status
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (run.conclusion == "success") Icons.Default.CheckCircle else Icons.Default.Error,
                contentDescription = null,
                tint = if (run.conclusion == "success") PocketGreen else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("${run.name} #${run.runNumber}", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = badgeBg
            ) {
                Text(
                    badgeLabel,
                    color = if (badgeBg == PocketGreen) Color.Black else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}

/** "1m 12s" from a run's real created/updated timestamps; null when either is missing or unparseable. */
private fun formatWorkflowRunDuration(run: GitHubWorkflowRun): String? {
    val start = runCatching { java.time.Instant.parse(run.createdAt) }.getOrNull() ?: return null
    val end = runCatching { java.time.Instant.parse(run.updatedAt) }.getOrNull() ?: return null
    val seconds = java.time.Duration.between(start, end).seconds
    if (seconds < 0) return null
    return when {
        seconds < 60 -> "${seconds}s"
        seconds < 3600 -> "${seconds / 60}m ${seconds % 60}s"
        else -> "${seconds / 3600}h ${(seconds % 3600) / 60}m"
    }
}

@Composable
private fun ReleasesSection(releases: List<GitHubRelease>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (releases.isEmpty()) {
            item {
                Text("No releases for this repo.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }

        items(releases) { rel ->
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(rel.name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1)
                    Text("Tag: ${rel.tagName} • ${rel.publishedAt}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (rel.body.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(rel.body, fontSize = 11.5.sp, maxLines = 3)
                    }
                }
            }
        }
    }
}

@Composable
private fun AutonomousWorkflowTab(
    issues: List<GitHubIssue>,
    workflowState: WorkflowExecutionState,
    onStartWorkflow: (GitHubIssue) -> Unit
) {
    var selectedIssue by remember { mutableStateOf<GitHubIssue?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Autonomous Issue-to-PR Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Executes the full cycle: Issue → Understand → Branch → Implement → Build → Test → Fix → Commit → Push → PR",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!workflowState.isRunning && workflowState.currentStage != WorkflowStage.COMPLETED) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Select Target Issue", fontWeight = FontWeight.Bold, maxLines = 1)
                        if (issues.isEmpty()) {
                            Text("No open issues found.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            issues.filter { it.state == "open" }.forEach { issue ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedIssue = issue },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selectedIssue?.number == issue.number) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                ) {
                                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("#${issue.number} ${issue.title}", fontSize = 12.5.sp, color = if (selectedIssue?.number == issue.number) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                        if (selectedIssue?.number == issue.number) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { selectedIssue?.let { onStartWorkflow(it) } },
                            enabled = selectedIssue != null,
                            colors = ButtonDefaults.buttonColors(containerColor = PocketGreen, contentColor = Color.Black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Start Autonomous Issue Fix", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        if (workflowState.steps.isNotEmpty()) {
            item {
                Text("Autonomous Execution Pipeline", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            items(workflowState.steps) { step ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = when (step.status) {
                            WorkflowStepStatus.SUCCESS -> PocketOrange.copy(alpha = 0.12f)
                            WorkflowStepStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            WorkflowStepStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surface
                        },
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        when (step.status) {
                            WorkflowStepStatus.IN_PROGRESS -> CircularProgressIndicator(modifier = Modifier.size(16.dp))
                            WorkflowStepStatus.SUCCESS -> Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PocketOrange, modifier = Modifier.size(18.dp))
                            WorkflowStepStatus.FAILED -> Icon(Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            else -> Box(modifier = Modifier.size(18.dp).background(Color.Gray.copy(alpha = 0.3f), CircleShape))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(step.title, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text(step.detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (workflowState.prUrl != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = PocketOrange.copy(alpha = 0.15f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Autonomous Workflow Completed!", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("Pull Request: ${workflowState.prUrl}", fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}
