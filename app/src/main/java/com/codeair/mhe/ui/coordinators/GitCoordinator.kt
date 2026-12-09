package com.codeair.mhe.ui.coordinators

import com.codeair.mhe.data.AppPreferences
import com.codeair.mhe.git.model.GitResetMode
import com.codeair.mhe.git.workflow.WorkflowExecutionState
import com.codeair.mhe.model.Project
import com.codeair.mhe.network.GitHubClient
import com.codeair.mhe.network.PullRequestMergeMethod
import com.codeair.mhe.runtime.RuntimeInstaller
import com.codeair.mhe.ui.GitHubAuthStatus
import com.codeair.mhe.ui.repoFullNameFromRemoteUrl
import com.codeair.mhe.ui.sanitizeTerminalOutput
import com.codeair.mhe.workspace.GitDomainController
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Manual git-push prompt gate. The Settings toggles in "Permissions &
 * Safety" are mirrored from [com.codeair.mhe.security.PermissionPolicyEngine]
 * into [com.codeair.mhe.ui.AppUiState] (allowGitPush / allowFileDeletion) by
 * SecurityCoordinator; they default to off. The toggle label says "require
 * prompt", and the engine's own default decision for GIT_PUSH is
 * allowed=false, requiresPrompt=true — so off means PROMPT, not refuse:
 * toggle on = push without prompting, toggle off = the UI asks first and
 * re-invokes with confirmed=true. [gitPush] signals "confirmation needed"
 * by returning the [GIT_PUSH_CONFIRM_REQUIRED_PREFIX] message through its
 * existing (Boolean, String) -> Unit callback, without touching git.
 */
internal const val GIT_PUSH_CONFIRM_REQUIRED_PREFIX = "CONFIRM_REQUIRED:"

/** Pure gate decision: a manual push needs a confirmation prompt exactly when the toggle is off and the user has not confirmed yet. */
internal fun gitPushNeedsConfirmation(allowGitPush: Boolean, confirmed: Boolean): Boolean =
    !allowGitPush && !confirmed

/** True when a gitPush result message carries the needs-confirmation signal. */
internal fun isGitPushConfirmationRequired(message: String): Boolean =
    message.startsWith(GIT_PUSH_CONFIRM_REQUIRED_PREFIX)

/**
 * Guardrail "No push to main without a passing workflow run" (agent
 * detail): the latest workflow run for the branch decides. Pure; the
 * API lists newest first, so the first run for the branch is the latest.
 * UNKNOWN means no run data at all (not linked, offline, or no runs yet)
 * — the push then needs an explicit confirmation instead of silently
 * proceeding. NOTE: this gates UI-initiated pushes through [GitCoordinator.gitPush];
 * an agent pushing from the shell bypasses it (see report).
 */
internal enum class MainPushGate { ALLOWED, BLOCKED, UNKNOWN }

internal fun mainPushGateDecision(
    runs: List<com.codeair.mhe.network.GitHubWorkflowRun>,
    branch: String,
): Pair<MainPushGate, String?> {
    val latest = runs.firstOrNull { it.headBranch == branch } ?: return MainPushGate.UNKNOWN to
        "No workflow run found for $branch yet — push without a passing workflow run?"
    if (latest.status != "completed") return MainPushGate.BLOCKED to
        "Workflow run #${latest.runNumber} on $branch is still ${latest.status} — push is blocked until it passes."
    if (latest.conclusion == "success") return MainPushGate.ALLOWED to null
    return MainPushGate.BLOCKED to
        "Workflow run #${latest.runNumber} on $branch ${latest.conclusion ?: "did not pass"} — push is blocked until a run passes."
}

/**
 * Git domain coordinator (Milestone 1).
 *
 * Explicit owner of the Git state machine: workspace Git commands, the Git
 * Studio panel (status/branches/commits/diff), GitHub issues/PRs/releases,
 * the GitHub device-flow sign-in, and repository cloning. All Git execution
 * goes through the real [GitDomainController]; GitHub API calls go through
 * the real [GitHubClient]. Results are honest — failures surface with the
 * real error, never fake success.
 *
 * The M0-hardened autonomous issue workflow
 * ([MainViewModel.startAutonomousIssueWorkflow]) stays in the ViewModel: it
 * orchestrates the agent-session core, which is a Milestone 6/10 concern.
 *
 * Extracted from `MainViewModel`; the ViewModel delegates to this coordinator
 * so its public API is unchanged.
 */
class GitCoordinator(
    private val host: CoordinatorHost,
    private val gitDomainController: GitDomainController,
    private val gitHubClient: GitHubClient,
    private val installer: RuntimeInstaller,
    private val preferences: AppPreferences,
    private val workspaceRootFor: (Project) -> File,
    private val refreshProjectFiles: () -> Unit,
    private val openProject: (Project) -> Unit,
) {
    // ---------- Workspace Git commands ----------

    fun runWorkspaceGitCommand(args: List<String>, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val project = host.state().activeProject ?: return onResult(false, "No active project")
        val workspace = workspaceRootFor(project)
        host.scope.launch {
            val result = withContext(Dispatchers.IO) {
                gitDomainController.executeGit(args, workspace, "/workspace/${project.slug}")
            }
            if (!result.success && result.output.isNotBlank()) {
                host.updateState { it.copy(toastMessage = "Git: ${result.output}") }
            }
            onResult(result.success, result.output)
        }
    }

    fun gitStatus(onResult: (String) -> Unit) {
        val project = host.state().activeProject ?: return onResult("No active project")
        val workspace = workspaceRootFor(project)
        host.scope.launch {
            val res = withContext(Dispatchers.IO) {
                gitDomainController.status(workspace, "/workspace/${project.slug}")
            }
            onResult(res.output)
        }
    }

    fun gitDiff(onResult: (String) -> Unit) {
        val project = host.state().activeProject ?: return onResult("No active project")
        val workspace = workspaceRootFor(project)
        host.scope.launch {
            val res = withContext(Dispatchers.IO) {
                gitDomainController.diff(workspace, "/workspace/${project.slug}")
            }
            onResult(res.output)
        }
    }

    fun gitBranchList(onResult: (List<String>) -> Unit) {
        val project = host.state().activeProject ?: return onResult(emptyList())
        val workspace = workspaceRootFor(project)
        host.scope.launch {
            val branches = withContext(Dispatchers.IO) {
                gitDomainController.branchList(workspace, "/workspace/${project.slug}")
            }
            onResult(branches)
        }
    }

    fun gitCheckout(branch: String, createNew: Boolean = false, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val project = host.state().activeProject ?: return onResult(false, "No active project")
        val workspace = workspaceRootFor(project)
        host.scope.launch {
            val res = withContext(Dispatchers.IO) {
                gitDomainController.checkout(workspace, branch, createNew, "/workspace/${project.slug}")
            }
            if (res.success) {
                host.updateState { it.copy(toastMessage = "Checked out $branch") }
                refreshProjectFiles()
            } else if (res.output.isNotBlank()) {
                host.updateState { it.copy(toastMessage = "Git: ${res.output}") }
            }
            onResult(res.success, res.output)
        }
    }

    fun gitCommit(message: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val project = host.state().activeProject ?: return onResult(false, "No active project")
        val workspace = workspaceRootFor(project)
        host.scope.launch {
            val res = withContext(Dispatchers.IO) {
                gitDomainController.commit(workspace, message, "/workspace/${project.slug}")
            }
            if (res.success) {
                host.updateState { it.copy(toastMessage = "Committed: $message") }
                refreshProjectFiles()
            } else if (res.output.isNotBlank()) {
                host.updateState { it.copy(toastMessage = "Git: ${res.output}") }
            }
            onResult(res.success, res.output)
        }
    }

    fun gitPush(remote: String = "origin", branch: String = "", confirmed: Boolean = false, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val project = host.state().activeProject ?: return onResult(false, "No active project")
        if (gitPushNeedsConfirmation(host.state().allowGitPush, confirmed)) {
            return onResult(false, "${GIT_PUSH_CONFIRM_REQUIRED_PREFIX}Push commits to remote?")
        }
        val workspace = workspaceRootFor(project)
        host.scope.launch {
            // Guardrail: pushes to main/master need a passing workflow run.
            val effectiveBranch = branch.ifBlank { host.state().gitStatusInfo.currentBranch }
            if (effectiveBranch == "main" || effectiveBranch == "master") {
                val (gate, message) = withContext(Dispatchers.IO) { checkMainPushGate(project, effectiveBranch) }
                if (gate == MainPushGate.BLOCKED) return@launch onResult(false, message ?: "Push to $effectiveBranch is blocked: no passing workflow run.")
                if (gate == MainPushGate.UNKNOWN && !confirmed) {
                    return@launch onResult(false, "${GIT_PUSH_CONFIRM_REQUIRED_PREFIX}${message}")
                }
            }
            val res = withContext(Dispatchers.IO) {
                gitDomainController.push(workspace, remote, branch, "/workspace/${project.slug}")
            }
            if (res.success) {
                host.updateState { it.copy(toastMessage = "Git push successful") }
            } else if (res.output.isNotBlank()) {
                host.updateState { it.copy(toastMessage = "Git: ${res.output}") }
            }
            onResult(res.success, res.output)
        }
    }

    /** Fetches the latest workflow runs for the linked repo and applies the main-branch push gate. */
    private fun checkMainPushGate(project: Project, branch: String): Pair<MainPushGate, String?> {
        val workspace = workspaceRootFor(project)
        val repoFullName = runCatching {
            val remoteRes = gitDomainController.executeGit(
                listOf("config", "--get", "remote.origin.url"),
                workspace,
                "/workspace/${project.slug}",
            )
            remoteRes.output.trim()
                .takeIf { remoteRes.success && it.isNotBlank() }
                ?.let { repoFullNameFromRemoteUrl(it) }
        }.getOrNull() ?: return MainPushGate.UNKNOWN to
            "No GitHub repo linked for this project — push without a passing workflow run?"
        val runs = if (preferences.githubLogin.isNotBlank()) {
            runCatching { gitHubClient.listWorkflowRuns("", repoFullName) }.getOrDefault(emptyList())
        } else emptyList()
        return mainPushGateDecision(runs, branch)
    }

    /** Reads `git config --get remote.origin.url` for the active project; null when there is no project or no remote. */
    fun gitRemoteOriginUrl(onResult: (String?) -> Unit = {}) {
        val project = host.state().activeProject ?: return onResult(null)
        val workspace = workspaceRootFor(project)
        host.scope.launch {
            val res = withContext(Dispatchers.IO) {
                gitDomainController.executeGit(listOf("config", "--get", "remote.origin.url"), workspace, "/workspace/${project.slug}")
            }
            onResult(res.output.trim().takeIf { res.success && it.isNotBlank() })
        }
    }

    fun gitPull(remote: String = "origin", branch: String = "", onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val project = host.state().activeProject ?: return onResult(false, "No active project")
        val workspace = workspaceRootFor(project)
        host.scope.launch {
            val res = withContext(Dispatchers.IO) {
                gitDomainController.pull(workspace, remote, branch, "/workspace/${project.slug}")
            }
            if (res.success) {
                host.updateState { it.copy(toastMessage = "Git pull successful") }
                refreshProjectFiles()
            } else if (res.output.isNotBlank()) {
                host.updateState { it.copy(toastMessage = "Git: ${res.output}") }
            }
            onResult(res.success, res.output)
        }
    }

    // ---------- Git Studio ----------

    /** Drops every git field, so a previous project's data is never shown under another project. */
    fun clearGitStudioState() {
        host.updateState {
            it.copy(
                gitStatusInfo = com.codeair.mhe.git.model.GitStatusInfo(),
                gitBranches = emptyList(),
                gitCommits = emptyList(),
                gitRawDiff = "",
                gitConnectedRepo = null,
                gitProjectId = null,
                gitIssues = emptyList(),
                gitPullRequests = emptyList(),
                gitPrStats = emptyMap(),
                gitCheckpoints = emptyList(),
                gitWorkflowRuns = emptyList(),
                gitReleases = emptyList(),
                gitWorkflowState = WorkflowExecutionState(),
            )
        }
    }

    fun refreshGitStudio(targetDirectory: File? = null) {
        val project = host.state().activeProject
        val dir = targetDirectory ?: project?.let { workspaceRootFor(it) } ?: return
        val projectId = project?.id
        host.scope.launch(Dispatchers.IO) {
            val status = gitDomainController.getStatusInfo(dir)
            val branches = gitDomainController.listBranchesDetailed(dir)
            val commits = gitDomainController.log(dir, limit = 40)
            val rawDiff = gitDomainController.rawDiff(dir, staged = false).output
            // The repo is whatever THIS folder's origin points at. No
            // directory-name guessing and never another repo as fallback:
            // no origin means no linked repo, and the Hub stays empty.
            val remoteRes = gitDomainController.executeGit(
                listOf("config", "--get", "remote.origin.url"),
                dir,
                project?.let { "/workspace/${it.slug}" } ?: "",
            )
            val repoFullName = remoteRes.output.trim()
                .takeIf { remoteRes.success && it.isNotBlank() }
                ?.let { repoFullNameFromRemoteUrl(it) }

            val issues = if (repoFullName != null && preferences.githubLogin.isNotBlank()) {
                runCatching { gitHubClient.issues("", repoFullName) }.getOrDefault(emptyList())
            } else emptyList()

            val prs = if (repoFullName != null && preferences.githubLogin.isNotBlank()) {
                runCatching { gitHubClient.pullRequests("", repoFullName) }.getOrDefault(emptyList())
            } else emptyList()

            // §6.13: per-PR diff stats + checks rollup for the PR cards.
            // Two extra calls per open PR, capped at 10 so a long PR list
            // cannot stall the refresh; a failed call leaves that PR
            // without stats instead of inventing them.
            val prStats = if (repoFullName != null && preferences.githubLogin.isNotBlank()) {
                prs.filter { it.state == "open" }.take(10).mapNotNull { pr ->
                    runCatching {
                        val detail = gitHubClient.getPullRequest("", repoFullName, pr.number)
                        val status = runCatching {
                            gitHubClient.getCombinedStatus("", repoFullName, detail.headSha)
                        }.getOrNull()
                        pr.number to com.codeair.mhe.network.GitHubPrStats(
                            number = pr.number,
                            additions = detail.additions,
                            deletions = detail.deletions,
                            checksState = status?.state,
                            checksTotal = status?.totalCount,
                            merged = detail.merged,
                        )
                    }.getOrNull()
                }.toMap()
            } else emptyMap()

            val runs = if (repoFullName != null && preferences.githubLogin.isNotBlank()) {
                runCatching { gitHubClient.listWorkflowRuns("", repoFullName) }.getOrDefault(emptyList())
            } else emptyList()

            val releases = if (repoFullName != null && preferences.githubLogin.isNotBlank()) {
                runCatching { gitHubClient.listReleases("", repoFullName) }.getOrDefault(emptyList())
            } else emptyList()

            host.updateState { current ->
                // A slow refresh for the old project must not overwrite the
                // new project's state after a switch.
                if (current.activeProject?.id != projectId) current else current.copy(
                    gitStatusInfo = status,
                    gitBranches = branches,
                    gitCommits = commits,
                    gitRawDiff = rawDiff,
                    gitConnectedRepo = repoFullName,
                    gitProjectId = projectId,
                    gitIssues = issues,
                    gitPullRequests = prs,
                    gitPrStats = prStats,
                    gitWorkflowRuns = runs,
                    gitReleases = releases
                )
            }
        }
    }

    fun gitStageFile(path: String, targetDirectory: File? = null) {
        val dir = targetDirectory ?: host.state().activeProject?.let { workspaceRootFor(it) } ?: return
        gitDomainController.stageFile(dir, path)
        refreshGitStudio(dir)
    }

    fun gitStageAll(targetDirectory: File? = null) {
        val dir = targetDirectory ?: host.state().activeProject?.let { workspaceRootFor(it) } ?: return
        gitDomainController.stageAll(dir)
        refreshGitStudio(dir)
    }

    fun gitUnstageFile(path: String, targetDirectory: File? = null) {
        val dir = targetDirectory ?: host.state().activeProject?.let { workspaceRootFor(it) } ?: return
        gitDomainController.unstageFile(dir, path)
        refreshGitStudio(dir)
    }

    fun gitUnstageAll(targetDirectory: File? = null) {
        val dir = targetDirectory ?: host.state().activeProject?.let { workspaceRootFor(it) } ?: return
        gitDomainController.unstageAll(dir)
        refreshGitStudio(dir)
    }

    fun gitDiscardFile(path: String, targetDirectory: File? = null) {
        val dir = targetDirectory ?: host.state().activeProject?.let { workspaceRootFor(it) } ?: return
        gitDomainController.discardFile(dir, path)
        refreshGitStudio(dir)
    }

    fun gitDiscardAll(targetDirectory: File? = null) {
        val dir = targetDirectory ?: host.state().activeProject?.let { workspaceRootFor(it) } ?: return
        gitDomainController.discardAll(dir)
        refreshGitStudio(dir)
    }

    fun gitCommitDetailed(message: String, amend: Boolean = false, signOff: Boolean = false, targetDirectory: File? = null) {
        val dir = targetDirectory ?: host.state().activeProject?.let { workspaceRootFor(it) } ?: return
        val res = gitDomainController.commitDetailed(dir, message, amend, signOff)
        host.updateState { it.copy(toastMessage = if (res.success) "Committed successfully" else res.errorMessage ?: "Commit failed") }
        refreshGitStudio(dir)
    }

    /**
     * §6.11: commits exactly [paths] (the moved file plus the files whose
     * imports were updated) in one commit. Unlike `gitCommit` this never
     * stages the whole tree, so unrelated changes stay uncommitted.
     * Returns a short human message for the toast.
     */
    fun commitPaths(paths: List<String>, message: String, targetDirectory: File? = null): String {
        val dir = targetDirectory ?: host.state().activeProject?.let { workspaceRootFor(it) }
            ?: return "Moved, but no project is open to commit in"
        for (path in paths) {
            val staged = gitDomainController.stageFile(dir, path)
            if (!staged.success) return "Moved, imports updated, commit failed: ${staged.errorMessage ?: "could not stage $path"}"
        }
        val res = gitDomainController.commitDetailed(dir, message)
        if (res.success) refreshGitStudio(dir)
        return if (res.success) "Moved and committed" else "Moved, imports updated, commit failed: ${res.errorMessage ?: "unknown error"}"
    }

    fun gitCreateBranch(name: String, targetDirectory: File? = null) {
        val dir = targetDirectory ?: host.state().activeProject?.let { workspaceRootFor(it) } ?: return
        val res = gitDomainController.checkout(dir, name, createNew = true)
        host.updateState { it.copy(toastMessage = if (res.success) "Created branch $name" else res.errorMessage ?: "Failed to create branch") }
        refreshGitStudio(dir)
    }

    fun gitCheckoutBranch(name: String, targetDirectory: File? = null) {
        val dir = targetDirectory ?: host.state().activeProject?.let { workspaceRootFor(it) } ?: return
        val res = gitDomainController.checkout(dir, name, createNew = false)
        host.updateState { it.copy(toastMessage = if (res.success) "Switched to branch $name" else res.errorMessage ?: "Failed to switch branch") }
        refreshGitStudio(dir)
    }

    fun gitDeleteBranch(name: String, targetDirectory: File? = null) {
        val dir = targetDirectory ?: host.state().activeProject?.let { workspaceRootFor(it) } ?: return
        val res = gitDomainController.deleteBranch(dir, name, force = true)
        host.updateState { it.copy(toastMessage = if (res.success) "Deleted branch $name" else res.errorMessage ?: "Failed to delete branch") }
        refreshGitStudio(dir)
    }

    fun gitMergeBranch(branch: String, targetDirectory: File? = null) {
        val dir = targetDirectory ?: host.state().activeProject?.let { workspaceRootFor(it) } ?: return
        val res = gitDomainController.merge(dir, branch)
        host.updateState { it.copy(toastMessage = if (res.success) "Merged $branch successfully" else res.errorMessage ?: "Merge conflicts or failure") }
        refreshGitStudio(dir)
    }

    fun gitRebaseBranch(upstream: String, targetDirectory: File? = null) {
        val dir = targetDirectory ?: host.state().activeProject?.let { workspaceRootFor(it) } ?: return
        val res = gitDomainController.rebase(dir, upstream)
        host.updateState { it.copy(toastMessage = if (res.success) "Rebased onto $upstream" else res.errorMessage ?: "Rebase conflicts or failure") }
        refreshGitStudio(dir)
    }

    fun gitResetBranch(hash: String, mode: GitResetMode, targetDirectory: File? = null) {
        val dir = targetDirectory ?: host.state().activeProject?.let { workspaceRootFor(it) } ?: return
        val res = gitDomainController.reset(dir, hash, mode)
        host.updateState { it.copy(toastMessage = if (res.success) "Reset to $hash (${mode.name})" else res.errorMessage ?: "Reset failed") }
        refreshGitStudio(dir)
    }

    // ---------- GitHub issues / PRs ----------

    fun createGitHubIssue(title: String, body: String = "") {
        val repo = host.state().gitConnectedRepo ?: return
        host.scope.launch(Dispatchers.IO) {
            try {
                val issue = gitHubClient.createIssue("", repo, title, body)
                host.updateState { it.copy(gitIssues = listOf(issue) + it.gitIssues, toastMessage = "Created Issue #${issue.number}") }
            } catch (e: Exception) {
                host.updateState { it.copy(toastMessage = "Failed to create issue: ${e.message}") }
            }
        }
    }

    fun mergeGitHubPullRequest(prNumber: Int, method: PullRequestMergeMethod = PullRequestMergeMethod.SQUASH) {
        val repo = host.state().gitConnectedRepo ?: return
        host.scope.launch(Dispatchers.IO) {
            try {
                val result = gitHubClient.mergePullRequest("", repo, prNumber, method = method)
                host.updateState {
                    it.copy(
                        toastMessage = if (result.merged) "PR #$prNumber merged successfully!" else "Merge failed: ${result.message}"
                    )
                }
                refreshGitStudio()
            } catch (e: Exception) {
                host.updateState { it.copy(toastMessage = "Merge failed: ${e.message}") }
            }
        }
    }
}
