package com.codeair.mhe.git.ui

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
import com.codeair.mhe.network.GitHubPullRequest
import com.codeair.mhe.network.GitHubRelease
import com.codeair.mhe.network.GitHubWorkflowRun
import com.codeair.mhe.network.PullRequestMergeMethod
import com.codeair.mhe.ui.theme.PocketGreen
import com.codeair.mhe.ui.theme.PocketOrange

private enum class GitStudioTab(val title: String, val icon: ImageVector) {
    STAGING("Staging & Changes", Icons.Default.Code),
    BRANCHES("Branches & Remotes", Icons.Default.CallMerge),
    COMMITS("Commit History", Icons.Default.History),
    GITHUB("GitHub Hub", Icons.Default.Share),
    AUTONOMOUS("Autonomous Issue-to-PR", Icons.Default.AutoAwesome)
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
    onStartAutonomousWorkflow: (issue: GitHubIssue) -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var viewingDiff by rememberSaveable { mutableStateOf(false) }

    if (viewingDiff) {
        val fileDiffs = remember(rawDiffOutput) { GitDiffParser.parse(rawDiffOutput) }
        GitDiffViewer(
            fileDiffs = fileDiffs,
            onClose = { viewingDiff = false }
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
                        Text(
                            text = when {
                                !statusInfo.isGitRepo -> "Not a git repository"
                                connectedRepo == null -> "No GitHub repo linked"
                                else -> connectedRepo
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                }
            } else {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp
            ) {
                GitStudioTab.entries.forEachIndexed { index, tab ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(tab.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(tab.icon, contentDescription = tab.title, modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            when (GitStudioTab.entries[selectedTab]) {
                GitStudioTab.STAGING -> StagingTab(
                    statusInfo = statusInfo,
                    onStageFile = onStageFile,
                    onStageAll = onStageAll,
                    onUnstageFile = onUnstageFile,
                    onUnstageAll = onUnstageAll,
                    onDiscardFile = onDiscardFile,
                    onDiscardAll = onDiscardAll,
                    onCommit = onCommit,
                    onViewDiff = { viewingDiff = true }
                )
                GitStudioTab.BRANCHES -> BranchesTab(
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
                GitStudioTab.COMMITS -> CommitsTab(
                    commits = commits,
                    onResetToCommit = onResetToCommit
                )
                GitStudioTab.GITHUB -> GitHubHubTab(
                    repo = connectedRepo,
                    issues = issues,
                    pullRequests = pullRequests,
                    workflowRuns = workflowRuns,
                    releases = releases,
                    onCreateIssue = onCreateIssue,
                    onMergePullRequest = onMergePullRequest
                )
                GitStudioTab.AUTONOMOUS -> AutonomousWorkflowTab(
                    issues = issues,
                    workflowState = workflowState,
                    onStartWorkflow = onStartAutonomousWorkflow
                )
                }
            }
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
                            }
                        },
                        enabled = newBranchName.isNotBlank()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                    }
                }
            }
        }

        item {
            Text("Branch picker (${filteredBranches.size} of ${branches.size})", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1)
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
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Checkpoints (${commits.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                    Text(
                        "No separate checkpoint list is passed to this screen, so each commit below is the restore point. Use Reset Here on a commit to restore it.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GitHubHubTab(
    repo: String?,
    issues: List<GitHubIssue>,
    pullRequests: List<GitHubPullRequest>,
    workflowRuns: List<GitHubWorkflowRun>,
    releases: List<GitHubRelease>,
    onCreateIssue: (String, String) -> Unit,
    onMergePullRequest: (Int, PullRequestMergeMethod) -> Unit
) {
    var subTab by rememberSaveable { mutableIntStateOf(0) }
    val subTabs = listOf(
        "Repos (1)", "PRs (${pullRequests.size})", "Issues (${issues.size})",
        "Workflows (${workflowRuns.size})", "Releases (${releases.size})"
    )

    // No linked repo means no other project's data here: empty on purpose.
    if (repo == null) {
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
            DirectGitHubImportCard()
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = subTab) {
            subTabs.forEachIndexed { idx, title ->
                Tab(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    text = { Text(title, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        when (subTab) {
            0 -> ReposSection(repo = repo)
            1 -> PullRequestsSection(pullRequests, onMergePullRequest)
            2 -> IssuesSection(issues, onCreateIssue)
            3 -> ActionsSection(workflowRuns)
            4 -> ReleasesSection(releases)
        }
    }
}

@Composable
private fun DirectGitHubImportCard() {
    Card(
        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Direct GitHub import", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
            Text(
                "Clone a GitHub repo from Projects → Import (ZIP, Git repo, or GitHub). No import action is wired into this screen, so import starts there.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReposSection(repo: String) {
    var repoQuery by rememberSaveable { mutableStateOf("") }
    // Only the connected repo is passed to this screen; there is no repo
    // list to load, so the search filters this one repo and never invents more.
    val shown = repoQuery.isBlank() || repo.contains(repoQuery, ignoreCase = true)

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

        if (shown) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(repo, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = PocketOrange.copy(alpha = 0.15f),
                                modifier = Modifier.border(1.dp, PocketOrange.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            ) {
                                Text(
                                    "Connected",
                                    color = PocketOrange,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text("1 repo accessible from this screen.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        } else {
            item {
                Text("No repos match \"$repoQuery\".", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }

        item { DirectGitHubImportCard() }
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
        item {
            Button(onClick = { showCreateDialog = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("New Issue", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    // No labels are loaded for issues (GitHubIssue carries none),
                    // so only the real state, author and comment count are shown.
                    Text(
                        "by ${issue.user} • ${issue.comments} comments" + if (issue.createdAt.isNotBlank()) " • ${issue.createdAt}" else "",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                    )
                    if (issue.body.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(issue.body, fontSize = 11.5.sp, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun PullRequestsSection(
    prs: List<GitHubPullRequest>,
    onMergePullRequest: (Int, PullRequestMergeMethod) -> Unit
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
                            Text(pr.state.uppercase(), color = if (pr.state == "open") Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                        }
                    }
                    // No diff stats are loaded for PRs (GitHubPullRequest
                    // carries none), so none are shown rather than invented.
                    Text("${pr.headBranch} → ${pr.baseBranch}", fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
                    Text("by ${pr.user}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    if (pr.body.isNotBlank()) {
                        Text(pr.body, fontSize = 11.5.sp, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    if (pr.state == "open") {
                        Button(
                            onClick = { onMergePullRequest(pr.number, PullRequestMergeMethod.SQUASH) },
                            modifier = Modifier.fillMaxWidth(),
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
        }

        items(runs, key = { it.id }) { run ->
            // Pass uses the orange accent, never green; Fail uses error.
            val badgeLabel = when (run.conclusion) {
                "success" -> "Pass"
                "failure", "cancelled" -> "Fail"
                else -> "Running"
            }
            val badgeBg = when (run.conclusion) {
                "success" -> PocketOrange
                "failure", "cancelled" -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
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
                        tint = if (run.conclusion == "success") PocketOrange else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${run.name} #${run.runNumber}", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                        Text("${run.event} on ${run.headBranch} • ${run.status} (${run.conclusion ?: "running"})", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = badgeBg
                    ) {
                        Text(
                            badgeLabel,
                            color = if (badgeBg == PocketOrange) Color.Black else Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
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
