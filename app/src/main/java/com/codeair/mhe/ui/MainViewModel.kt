package com.codeair.mhe.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.os.SystemClock
import android.os.Build
import android.system.Os
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.documentfile.provider.DocumentFile
import com.codeair.mhe.files.SharedExport
import com.codeair.mhe.agent.AgentChatController
import com.codeair.mhe.browser.AgentBrowserAttachState
import com.codeair.mhe.browser.BrowserControlState
import com.codeair.mhe.browser.BrowserRamProbe
import com.codeair.mhe.browser.BrowserWindowManager
import com.codeair.mhe.browser.clearAgentBrowserAttachState
import com.codeair.mhe.browser.clearBrowserControlState
import com.codeair.mhe.browser.controlAfterStop
import com.codeair.mhe.browser.controlAfterTakeOver
import com.codeair.mhe.browser.readAgentBrowserAttachState
import com.codeair.mhe.browser.readBrowserControlState
import com.codeair.mhe.browser.refreshWebViewTargetFile
import com.codeair.mhe.browser.writeBrowserControlState
import com.codeair.mhe.agent.SharedContent
import com.codeair.mhe.agent.ShareIntentParser
import com.codeair.mhe.BuildConfig
import com.codeair.mhe.AppCrashLogger
import com.codeair.mhe.data.ApiKeyVault
import com.codeair.mhe.data.ApiKeyInfo
import com.codeair.mhe.data.AppPreferences
import com.codeair.mhe.ui.coordinators.github.RepoImportPreview
import com.codeair.mhe.core.result.OperationResult
import com.codeair.mhe.core.result.OperationStatus
import com.codeair.mhe.runtime.TestResultParser
import com.codeair.mhe.session.SelfHealingLoop
import com.codeair.mhe.model.ActivityItem
import com.codeair.mhe.model.AgentKind
import com.codeair.mhe.model.ChangeItem
import com.codeair.mhe.model.ChatMessage
import com.codeair.mhe.model.ChatAttachment
import com.codeair.mhe.model.ProviderUsage
import com.codeair.mhe.model.QueuedPrompt
import com.codeair.mhe.model.enqueuePrompt
import com.codeair.mhe.model.dequeuePrompt
import com.codeair.mhe.model.removeQueuedPrompt
import com.codeair.mhe.model.moveQueuedPrompt
import com.codeair.mhe.model.shouldDrainPromptQueue
import com.codeair.mhe.model.selectAgentState
import com.codeair.mhe.model.RoleAgent
import com.codeair.mhe.model.TeamRunState
import com.codeair.mhe.model.builtinRoleAgents
import com.codeair.mhe.model.customRoleAgentsFromJson
import com.codeair.mhe.model.customRoleAgentsToJson
import com.codeair.mhe.model.newCustomRoleAgent
import com.codeair.mhe.model.roleRunPrompt
import com.codeair.mhe.model.teamRoleOrder
import com.codeair.mhe.model.teamStepStarted
import com.codeair.mhe.model.teamStepSettled
import com.codeair.mhe.model.teamStopped
import com.codeair.mhe.model.ExecutionMode
import com.codeair.mhe.model.ActiveRoadmap
import com.codeair.mhe.model.RoadmapComment
import com.codeair.mhe.model.RoadmapStep
import com.codeair.mhe.model.ScratchpadItem
import com.codeair.mhe.model.StepStatus
import com.codeair.mhe.model.TaskStatus
import com.codeair.mhe.model.DevStack
import com.codeair.mhe.model.Project
import com.codeair.mhe.model.ProjectKind
import com.codeair.mhe.model.ProjectChat
import com.codeair.mhe.model.ProviderKind
import com.codeair.mhe.model.ProviderProfile
import com.codeair.mhe.model.RuntimeEvent
import com.codeair.mhe.model.ToolRequest
import com.codeair.mhe.model.WorkspaceEntry
import com.codeair.mhe.model.projectSlug
import com.codeair.mhe.model.generateQuickChatIdentity
import com.codeair.mhe.model.providerProtocolForAgent
import com.codeair.mhe.network.ConnectionValidation
import com.codeair.mhe.network.ModelDiscoveryResult
import com.codeair.mhe.network.ProviderApiClient
import com.codeair.mhe.network.GitHubRepository
import com.codeair.mhe.runtime.ClaudeRuntimeBridge
import com.codeair.mhe.runtime.CodexRuntimeBridge
import com.codeair.mhe.runtime.CustomAgentBridge
import com.codeair.mhe.runtime.DshRuntimeBridge
import com.codeair.mhe.runtime.AgentRegistry
import com.codeair.mhe.runtime.AgentUpdateInfo
import com.codeair.mhe.runtime.AntigravityAuthController
import com.codeair.mhe.runtime.AntigravityAuthState
import com.codeair.mhe.runtime.AntigravityAuthStatus
import com.codeair.mhe.runtime.downloadFailureMessage
import com.codeair.mhe.runtime.AntigravityRuntimeBridge
import com.codeair.mhe.runtime.NativeSpawnProcess
import com.codeair.mhe.runtime.RuntimeInstallProgress
import com.codeair.mhe.runtime.RuntimeInstallEvent
import com.codeair.mhe.runtime.RuntimeInstaller
import com.codeair.mhe.runtime.RuntimeSetupController
import com.codeair.mhe.runtime.RuntimeSetupService
import com.codeair.mhe.runtime.readTailText
import com.codeair.mhe.runtime.truncateHeadAndTail
import com.codeair.mhe.runtime.supportsArm64Runtime
import com.codeair.mhe.runtime.RuntimeFailureClassifier
import com.codeair.mhe.runtime.WorkspaceCheckpoints
import com.codeair.mhe.workspace.MoveImportUpdater
import com.codeair.mhe.workspace.deleteTreeWithoutFollowingSymlinks
import com.codeair.mhe.runtime.ProjectIndex
import com.codeair.mhe.runtime.ContextEngine
import com.codeair.mhe.runtime.RuntimeRetryPolicy
import com.codeair.mhe.runtime.SkillInfo
import com.codeair.mhe.runtime.SkillScanReport
import com.codeair.mhe.runtime.SkillManager
import com.codeair.mhe.runtime.SkillSearchResult
import com.codeair.mhe.runtime.SkillSlashCommand
import com.codeair.mhe.runtime.parseSkillSlashCommand
import com.codeair.mhe.runtime.skillDefaultTask
import com.codeair.mhe.runtime.skillDisabledText
import com.codeair.mhe.runtime.skillLoadedText
import com.codeair.mhe.runtime.skillNotFoundText
import com.codeair.mhe.runtime.skillSlashHelpText
import com.codeair.mhe.runtime.skillSlashListText
import com.codeair.mhe.runtime.AndroidAppInstaller
import com.codeair.mhe.runtime.NotificationCoordinator
import com.codeair.mhe.runtime.ProjectBridgePool
import com.codeair.mhe.runtime.RuntimeExecutionService
import com.codeair.mhe.runtime.formatDurationText
import com.codeair.mhe.MobileHarnessApplication
import com.codeair.mhe.update.AppUpdateInfo
import com.codeair.mhe.update.AppUpdater
import java.io.File
import java.io.RandomAccessFile
import java.net.UnknownHostException
import java.net.URI
import java.nio.file.Files
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.codeair.mhe.ui.coordinators.isClaudeRuntimeMetadata
import com.codeair.mhe.ui.coordinators.guestRootFor
import org.json.JSONArray
import org.json.JSONObject

enum class StartupStage { CHECKING, SETUP_REQUIRED, INSTALLING, MODEL_SETUP, INITIALIZING, READY, ERROR }

enum class ApiPingStatus { IDLE, PINGING, OK, FAILED }
enum class AppUpdateStatus { AVAILABLE, PERMISSION_REQUIRED, DOWNLOADING, READY_TO_INSTALL, INSTALLING, ERROR }
enum class GitHubAuthStatus { DISCONNECTED, STARTING, AWAITING_USER, CONNECTED, ERROR }

data class TerminalOutputLine(
    val id: String = java.util.UUID.randomUUID().toString(),
    val command: String,
    val output: String,
    val exitCode: Int = 0,
    /** Wall-clock start of the command; null for lines recorded before timestamps existed. */
    val startedAtMillis: Long? = null,
)

data class TerminalSessionTab(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val isRunning: Boolean = false,
    val cwd: String = "/workspace",
    val lines: List<TerminalOutputLine> = emptyList(),
)

private val ANSI_TERMINAL_SEQUENCE = Regex("\\u001B(?:\\][^\\u0007]*(?:\\u0007|\\u001B\\\\)|\\[[0-?]*[ -/]*[@-~]|[()][A-Z0-9])")

internal fun sanitizeTerminalOutput(text: String): String = text
    .replace(ANSI_TERMINAL_SEQUENCE, "")
    .filter { it == '\n' || it == '\r' || it == '\t' || it.code >= 0x20 }

private val ANTIGRAVITY_MODEL_EFFORT = Regex("^(.*)-(low|medium|high)$")

private fun antigravityEffortFromModel(model: String): String? =
    ANTIGRAVITY_MODEL_EFFORT.matchEntire(model)?.groupValues?.get(2)

private fun antigravityModelWithEffort(model: String, effort: String): String? {
    val match = ANTIGRAVITY_MODEL_EFFORT.matchEntire(model) ?: return null
    return "${match.groupValues[1]}-$effort"
}

private data class RuntimeRetryRequest(
    val runtime: com.codeair.mhe.runtime.RuntimeBridge,
    val project: Project,
    val prompt: String,
    val history: List<ChatMessage>,
    val provider: ProviderProfile,
)

private data class TranscriptWrite(
    val projectId: String,
    val chatId: String,
    val messages: List<ChatMessage>,
)

/**
 * QA H29: the startup cleanup policy — a quick project is empty (and
 * safe to delete) only when it has no user messages AND no user files.
 * Non-quick projects are never cleaned. Pure function so the policy is
 * unit-tested directly; the scan itself needs disk I/O.
 */
internal fun isEmptyQuickProject(kind: ProjectKind, userMessages: Int, userFiles: Int): Boolean =
    kind == ProjectKind.QUICK_PROJECT && userMessages == 0 && userFiles == 0

/**
 * QA Medium: the agent-update-check message. A failed check must never
 * report "up to date": with no updates and any failed check, the message
 * says the check could not complete; partial failures are appended to
 * the updates line so a found update is not hidden either.
 */
internal fun agentUpdatesCheckMessage(
    updates: Map<AgentKind, AgentUpdateInfo>,
    failedChecks: List<AgentKind>,
): String {
    val failedSuffix = if (failedChecks.isNotEmpty()) {
        " · Could not check ${failedChecks.joinToString { it.title }}"
    } else {
        ""
    }
    return if (updates.isEmpty()) {
        if (failedChecks.isEmpty()) "All installed agents are up to date"
        else "Could not check for agent updates$failedSuffix"
    } else {
        "${updates.size} agent update${if (updates.size == 1) "" else "s"} available$failedSuffix"
    }
}

private data class ImportedZipProject(
    val project: Project,
    val sourceAttachment: ChatAttachment,
)

/**
 * QA H1 (Check Runtime Health): point-in-time runtime health, every field
 * from a live check — storage from the runtime health controller, rootfs
 * from the rootfs integrity verifier, memory from the app-process Runtime.
 */
data class RuntimeHealthSnapshot(
    val storageStatus: String = "Unknown",
    val storageMessage: String? = null,
    val storageUsableBytes: Long = 0L,
    val storageTotalBytes: Long = 0L,
    val rootfsStatus: String = "Unknown",
    val rootfsMissingPaths: List<String> = emptyList(),
    val rootfsCorruptedPaths: List<String> = emptyList(),
    val memoryUsedBytes: Long = 0L,
    val memoryMaxBytes: Long = 0L,
)

data class AppUiState(
    val startupStage: StartupStage = StartupStage.CHECKING,
    val startupProgress: Float = 0f,
    val startupMessage: String = "Checking this device…",
    val startupBytes: Pair<Long, Long>? = null,
    val startupSpeedBytesPerSec: Long = 0L,
    val startupLogs: List<String> = emptyList(),
    val startupIndeterminate: Boolean = false,
    val startupError: String? = null,
    val startupErrorIsOffline: Boolean = false,
    // Failing core checks behind a SETUP_REQUIRED gate (from
    // missingCoreChecks()), so the setup screen names what is missing
    // instead of showing a generic prompt. Empty when installed.
    val startupMissingChecks: List<String> = emptyList(),
    val showDetailedSetupProgress: Boolean = false,
    val onboardingComplete: Boolean = false,
    val onboardingStep: Int = 1,
    val onboardingProviderKind: ProviderKind? = null,
    val onboardingAgentKind: AgentKind? = null,
    val backgroundSetupComplete: Boolean = false,
    val appTourCompleted: Boolean = false,
    val showAppTour: Boolean = false,
    val provider: ProviderProfile = ProviderProfile(ProviderKind.ANTHROPIC),
    val activeApiKeyName: String? = null,
    val themeMode: com.codeair.mhe.ui.theme.AppThemeMode = com.codeair.mhe.ui.theme.AppThemeMode.DARK,
    val apiPingStatus: ApiPingStatus = ApiPingStatus.IDLE,
    val apiPingMessage: String? = null,
    val projects: List<Project> = emptyList(),
    val projectImporting: Boolean = false,
    val projectImportMessage: String? = null,
    val gitCloneRunning: Boolean = false,
    val gitCloneMessage: String? = null,
    /** Branch + auto-checkpoints the New-project dialog chose for an Import-from-GitHub clone; consumed once by the clone. */
    val pendingCloneBranch: String? = null,
    val pendingCloneAutoCheckpoints: Boolean = true,
    val githubAuthStatus: GitHubAuthStatus = GitHubAuthStatus.DISCONNECTED,
    val githubLogin: String? = null,
    val githubUserCode: String? = null,
    val githubVerificationUri: String? = null,
    val githubMessage: String? = null,
    // Real GitHub CLI download/install progress: fraction, bytes, speed.
    val githubInstallFraction: Float? = null,
    val githubDownloadedBytes: Long? = null,
    val githubTotalBytes: Long? = null,
    val githubBytesPerSecond: Long? = null,
    val githubRepositories: List<GitHubRepository> = emptyList(),
    val githubRepositoriesLoading: Boolean = false,
    val activeProject: Project? = null,
    val workspaceVisible: Boolean = false,
    /** More hub "Quick open" bumps this; WorkspaceScreen opens the palette. */
    val paletteRequest: Int = 0,
    /** One-shot requests from Settings → Integrations: open the workspace
     * and show the Meta bridge dialog / Studio tab / voice commands list.
     * Consumed by WorkspaceScreen; never a persisted preference. */
    val requestMetaDialog: Boolean = false,
    val requestStudioTab: Boolean = false,
    val readOnlyProject: Project? = null,
    val readOnlyProjectChats: List<ProjectChat> = emptyList(),
    val readOnlyChatId: String? = null,
    val readOnlyMessages: List<ChatMessage> = emptyList(),
    val projectChats: List<ProjectChat> = emptyList(),
    val activeChatId: String? = null,
    val workspaceFiles: List<WorkspaceEntry> = emptyList(),
    val androidProjectDetected: Boolean = false,
    val filesLoading: Boolean = false,
    // Medium: file-list load failure used to look identical to "empty
    // project" (and left filesLoading stuck on). Non-null = the last
    // refresh failed; the Files tab shows it with a Retry button.
    val filesError: String? = null,
    val openedFilePath: String? = null,
    val openedFileContent: String? = null,
    val openEditorTabs: List<String> = emptyList(),
    val fileContentLoading: Boolean = false,
    // Milestone 2 — persistent editor buffers: restored cursor/scroll per file,
    // split-editor state, and the set of tabs with unsaved changes.
    val editorViewStates: Map<String, com.codeair.mhe.editor.EditorViewState> = emptyMap(),
    val editorSplitState: com.codeair.mhe.editor.EditorSplitState =
        com.codeair.mhe.editor.EditorSplitState(),
    val editorDirtyPaths: Set<String> = emptySet(),
    val messages: List<ChatMessage> = listOf(
        ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change."),
    ),
    val pendingAttachments: List<ChatAttachment> = emptyList(),
    // P2c: text from a share received from another app, waiting for the
    // composer to pick it up. Null once consumed.
    val sharedTextPrefill: String? = null,
    // P1 prompt queue (2026-11-11): follow-ups typed while a task runs in
    // THIS chat, waiting to auto-start when it finishes cleanly. Per-chat
    // only — a queue never follows the user into another chat.
    val queuedPrompts: List<QueuedPrompt> = emptyList(),
    val pendingApproval: ToolRequest? = null,
    val changes: List<ChangeItem> = emptyList(),
    val activity: List<ActivityItem> = emptyList(),
    val liveProcess: List<ActivityItem> = emptyList(),
    val liveThinking: Boolean = false,
    val activeThinkingBlockId: Long? = null,
    val taskStartedAtMillis: Long? = null,
    val taskFinishedAtMillis: Long? = null,
    val workSegmentStartedAtMillis: Long? = null,
    val currentTaskRequest: String? = null,
    val previewReady: Boolean = false,
    val previewUrl: String? = null,
    /** Provider reported usage for the active chat meter. Null shows a dash. */
    val providerUsage: ProviderUsage? = null,
    val isRunning: Boolean = false,
    val streamingMessageId: String? = null,
    val activeSessionId: String? = null,
    val interruptedSession: com.codeair.mhe.session.PersistedAgentSession? = null,
    // Phase 5 (mobile command center): archived session history, newest
    // first, fed by AgentSessionController so the list stays live.
    val sessionHistory: List<com.codeair.mhe.session.PersistedAgentSession> = emptyList(),
    val runtimeRecoveryStatus: String? = null,
    val runtimeRecoveryAttempt: Int = 0,
    val runtimeRecoveryCanResume: Boolean = false,
    val skills: List<SkillInfo> = emptyList(),
    val skillSearchResults: List<SkillSearchResult> = emptyList(),
    val skillsBusy: Boolean = false,
    val skillsMessage: String? = null,
    // Phase 4: share URI for an exported skill zip; cleared after the
    // share sheet fires so it is never shared twice.
    val skillsExportUri: Uri? = null,
    val skillUpdates: Set<String> = emptySet(),
    val skillScanReport: SkillScanReport? = null,
    val skillScanBusy: Boolean = false,
    /** Skill name → folder (§7.10); unassigned skills live in "Coding" until moved. */
    val skillFolders: Map<String, String> = emptyMap(),
    val toastMessage: String? = null,
    val projectTerminalLines: List<TerminalOutputLine> = emptyList(),
    val projectTerminalLiveOutput: String = "",
    val projectTerminalRunning: Boolean = false,
    val projectTerminalStartedAtMillis: Long? = null,
    val projectTerminalCwd: String = "/workspace",
    val projectTerminalCommand: String? = null,
    val projectTerminalDraft: String? = null,
    val pendingTerminalCommand: String? = null,
    val activeTerminalSessionId: String = "term-1",
    val terminalSessions: List<TerminalSessionTab> = listOf(TerminalSessionTab(id = "term-1", title = "Terminal 1")),
    /** Projects whose agent terminal is running right now, by project id. */
    val agentTerminalRunningProjects: Set<String> = emptySet(),
    /** Projects whose agent terminal finished while not on screen. */
    val agentTerminalDoneProjects: Set<String> = emptySet(),
    /** Project whose live terminal panel shows inside chat. No tab jump. */
    val agentTerminalPanelProjectId: String? = null,
    val agentTerminalExitCode: Int? = null,
    val suggestedProjectRoot: String? = null,
    val selectedDevStacks: Set<DevStack> = emptySet(),
    val installedDevStacks: Set<DevStack> = emptySet(),
    val autoUpdateToolsAndSkills: Boolean = true,
    val autoUpdatingToolsOrSkills: Boolean = false,
    val toolsAutoUpdateMessage: String? = null,
    val devStackInstalling: DevStack? = null,
    val devStackRemoving: Boolean = false,
    val devStackMessage: String? = null,
    val devStackProgress: Float = 0f,
    val devStackBytes: Pair<Long, Long>? = null,
    val devStackBytesPerSecond: Long? = null,
    val agentKind: AgentKind = AgentKind.CLAUDE_CODE,
    val primaryAgentKind: AgentKind = AgentKind.CLAUDE_CODE,
    /** User-added role agents (built-ins come from RoleAgents.kt). */
    val customRoleAgents: List<RoleAgent> = emptyList(),
    /** The active team run, if any; null when no team is running or finished. */
    val teamRun: TeamRunState? = null,
    val installedAgentVersions: Map<AgentKind, String> = emptyMap(),
    val agentInstalling: AgentKind? = null,
    val agentMessage: String? = null,
    val agentProgress: Float = 0f,
    val agentDownloadedBytes: Long? = null,
    val agentTotalBytes: Long? = null,
    val agentBytesPerSecond: Long? = null,
    val agentInstallFailedKind: AgentKind? = null,
    val agentUpdates: Map<AgentKind, AgentUpdateInfo> = emptyMap(),
    val agentUpdatesChecking: Boolean = false,
    val agentUpdatesChecked: Boolean = false,
    val agentUpdatesCheckError: String? = null,
    val agentUpdating: AgentKind? = null,
    val agentUpdateMessage: String? = null,
    val agentUpdateProgress: Float = 0f,
    val agentUpdateDownloadedBytes: Long? = null,
    val agentUpdateTotalBytes: Long? = null,
    val agentUpdateBytesPerSecond: Long? = null,
    val agentUpdateFailedKind: AgentKind? = null,
    val antigravityAuth: AntigravityAuthState = AntigravityAuthState(),
    val antigravityModel: String = "",
    val antigravityEffort: String = "high",
    val antigravityModels: List<String> = emptyList(),
    val antigravityModelsLoading: Boolean = false,
    val geminiApiMode: Boolean = false,
    val geminiApiKeySaved: Boolean = false,
    val geminiApiModel: String = com.codeair.mhe.data.GEMINI_API_DEFAULT_MODEL,
    val androidBuildRunning: Boolean = false,
    val androidBuildMessage: String? = null,
    val appUpdate: AppUpdateInfo? = null,
    val appUpdateStatus: AppUpdateStatus? = null,
    val appUpdateDownloadedBytes: Long = 0L,
    val appUpdateTotalBytes: Long = -1L,
    val appUpdateBytesPerSecond: Long? = null,
    val appUpdateError: String? = null,
    val executionMode: ExecutionMode = ExecutionMode.UNIFIED,
    val activeRoadmap: ActiveRoadmap? = null,
    val scratchpadItems: List<ScratchpadItem> = emptyList(),
    val scratchpadExpanded: Boolean = false,
    val orchestratorSnapshot: com.codeair.mhe.session.OrchestratorSnapshot? = null,
    val lastTaskOutcome: TaskOutcome? = null,
    val acknowledgedBannerEventKeys: Set<String> = emptySet(),
    val emergencyKillSwitchActive: Boolean = false,
    val allowShellExec: Boolean = true,
    /** True when terminal access is off for the active project (global/project DENY or kill switch). */
    val terminalAccessBlocked: Boolean = false,
    val allowNetworkAccess: Boolean = true,
    val allowFileDeletion: Boolean = false,
    val allowGitPush: Boolean = false,
    val allowApkInstall: Boolean = false,
    val allowExternalServices: Boolean = false,
    val allowAccessEnv: Boolean = false,
    /** Per-tool Allow/Ask/Deny (Read/Edit/Command/Browser) from Settings. */
    val toolPermissions: com.codeair.mhe.security.ToolPermissionSettings =
        com.codeair.mhe.security.ToolPermissionSettings(),
    val securityAuditLogs: List<com.codeair.mhe.security.SecurityAuditEntry> = emptyList(),
    val gitStatusInfo: com.codeair.mhe.git.model.GitStatusInfo = com.codeair.mhe.git.model.GitStatusInfo(),
    val gitBranches: List<com.codeair.mhe.git.model.GitBranchInfo> = emptyList(),
    val gitCommits: List<com.codeair.mhe.git.model.GitCommitInfo> = emptyList(),
    val gitRawDiff: String = "",
    val gitWorkflowState: com.codeair.mhe.git.workflow.WorkflowExecutionState = com.codeair.mhe.git.workflow.WorkflowExecutionState(),
    val gitWorkflowRuns: List<com.codeair.mhe.network.GitHubWorkflowRun> = emptyList(),
    val gitReleases: List<com.codeair.mhe.network.GitHubRelease> = emptyList(),
    val gitIssues: List<com.codeair.mhe.network.GitHubIssue> = emptyList(),
    val gitPullRequests: List<com.codeair.mhe.network.GitHubPullRequest> = emptyList(),
    /** Live diff/checks stats per PR number (§6.13); absent when that PR's detail call failed. */
    val gitPrStats: Map<Int, com.codeair.mhe.network.GitHubPrStats> = emptyMap(),
    /** Real workspace checkpoints for the active project (§6.12), newest first. */
    val gitCheckpoints: List<com.codeair.mhe.workspace.WorkspaceCheckpoint> = emptyList(),
    /** Ordinal of the checkpoint the last editor save was covered by (§6.10/§9.4); null before any save. */
    val lastEditorCheckpointNumber: Int? = null,
    val gitConnectedRepo: String? = null,
    // Project that owns the git fields above; null when they hold no
    // project's data. A switch clears them before the new refresh lands,
    // so one project's branches never show under another project.
    val gitProjectId: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val vault = ApiKeyVault(application)
    private val preferences = AppPreferences(application)
    private val reconciledOnboardingComplete = preferences.reconcileOnboardingComplete().also {
        preferences.prepareStepSetup()
    }
    private val geminiApiStore = com.codeair.mhe.data.GeminiApiStore(application)
    // One shared policy engine: the Settings toggles/kill switch and the
    // agent bridges must observe the same in-memory state. (Previously the
    // Claude bridge built its own engine, so the kill switch in Settings
    // could never reach it.)
    val permissionPolicyEngine = com.codeair.mhe.security.PermissionPolicyEngine(application)
    // The single safety gateway: kill switch + path audit +
    // policy engine. It is constructed and used (not decorative): it is the
    // choke point for Claude Code's per-tool approvals and the
    // session-start gates. Guest tool paths are rooted at /workspace/<slug>,
    // so per-project containment resolves the guest root from the project
    // id; a missing root fails closed inside the path auditor. APK installs
    // carry no project, so the app-private updates dir is their allowed
    // root: the OTA updater downloads the update APK there.
    val safetyGateway = com.codeair.mhe.security.SafetyGateway(
        policyEngine = permissionPolicyEngine,
        workspaceRoot = null,
        workspaceRootResolver = { slug ->
            slug?.takeIf { it.isNotBlank() }?.let { File("/workspace/$it") }
        },
        apkInstallRoot = File(application.filesDir, "updates"),
        // Issue 9: older builds kept the update APK in the app's own
        // external files updates dir; that folder is app-owned too.
        apkInstallRoots = listOfNotNull(
            application.getExternalFilesDir(null)?.let { File(it, "updates") },
        ),
    )


    // Phase 4: rotates the vault's active key when a provider rejects the
    // current one (401/403/429/quota). The coordinator decides whether the
    // failure is a key failure and which key is next; the vault owns
    // activation. A null return means there is nothing else to try.
    private val apiKeyFailoverCoordinator = com.codeair.mhe.data.ApiKeyFailoverCoordinator()
    private fun rotateApiKey(providerId: String, reason: String): String? {
        val credentials = vault.credentials(providerId)
        return apiKeyFailoverCoordinator.rotate(credentials, { id -> vault.activate(providerId, id) }, reason)?.secret
    }
    private val claudeRuntime = ClaudeRuntimeBridge(application, { profile -> vault.get(profile.kind.name) }, safetyGateway)
    private val dshRuntime = DshRuntimeBridge(application, { profile -> vault.get(profile.kind.name) }, safetyGateway)
    private val installer = RuntimeInstaller(application)
    private var agentInstallJob: Job? = null
    private var agentUpdateJob: Job? = null
    private val antigravityRuntime = AntigravityRuntimeBridge(
        application,
        model = { _state.value.antigravityModel },
        effort = { _state.value.antigravityEffort },
        conversationId = { projectId ->
            _state.value.activeChatId?.let { preferences.loadAgentConversation(AgentKind.ANTIGRAVITY, projectId, it) }
        },
        saveConversationId = { projectId, id ->
            _state.value.activeChatId?.let { preferences.saveAgentConversation(AgentKind.ANTIGRAVITY, projectId, it, id) }
        },
        safetyGateway = safetyGateway,
        geminiApiConfig = { currentGeminiApiConfig() },
    )
    private fun currentGeminiApiConfig(): com.codeair.mhe.runtime.GeminiApiConfig? {
        val key = geminiApiStore.getApiKey()
        return if (geminiApiStore.apiModeEnabled && !key.isNullOrBlank()) {
            com.codeair.mhe.runtime.GeminiApiConfig(key, geminiApiStore.apiModel)
        } else null
    }
    private val customRuntime = CustomAgentBridge(
        secretFor = { profile -> vault.get(profile.kind.name) },
        rotateKey = ::rotateApiKey,
        context = application,
        safetyGateway = safetyGateway,
    )
    private val codexRuntime = CodexRuntimeBridge(application, { profile -> vault.get(profile.kind.name) }, safetyGateway)
    private val agentRegistry = AgentRegistry.builtIns(claudeRuntime, dshRuntime, antigravityRuntime, customRuntime, codexRuntime)
    private fun createRuntimeBridge(kind: AgentKind, interactiveApprovals: Boolean = true): com.codeair.mhe.runtime.RuntimeBridge =
        when (kind) {
            AgentKind.CLAUDE_CODE -> ClaudeRuntimeBridge(getApplication<Application>(), { profile -> vault.get(profile.kind.name) }, safetyGateway)
            AgentKind.DEEPSEEK_HARNESS -> DshRuntimeBridge(
                getApplication<Application>(),
                { profile -> vault.get(profile.kind.name) },
                safetyGateway,
                interactiveApprovals = interactiveApprovals,
            )
            AgentKind.ANTIGRAVITY -> AntigravityRuntimeBridge(
                getApplication<Application>(),
                model = { _state.value.antigravityModel },
                effort = { _state.value.antigravityEffort },
                conversationId = { projectId ->
                    _state.value.activeChatId?.let { preferences.loadAgentConversation(AgentKind.ANTIGRAVITY, projectId, it) }
                },
                saveConversationId = { projectId, id ->
                    _state.value.activeChatId?.let { preferences.saveAgentConversation(AgentKind.ANTIGRAVITY, projectId, it, id) }
                },
                safetyGateway = safetyGateway,
                interactiveApprovals = interactiveApprovals,
                geminiApiConfig = { currentGeminiApiConfig() },
            )
            AgentKind.CUSTOM -> CustomAgentBridge(
                secretFor = { profile -> vault.get(profile.kind.name) },
                rotateKey = ::rotateApiKey,
                context = getApplication<Application>(),
                safetyGateway = safetyGateway,
            )
            AgentKind.CODEX -> CodexRuntimeBridge(getApplication<Application>(), { profile -> vault.get(profile.kind.name) }, safetyGateway)
        }
    private val projectBridgePool = ProjectBridgePool { kind -> createRuntimeBridge(kind) }
    private fun sessionBridge(projectId: String, kind: AgentKind = _state.value.agentKind): com.codeair.mhe.runtime.RuntimeBridge {
        val rootPath = _state.value.projects.firstOrNull { it.id == projectId }?.rootPath.orEmpty()
        return projectBridgePool.getOrCreate(projectId, kind, rootPath, viewModelScope) { pid, event -> onRuntimeEvent(pid, event) }
    }
    private val providerApi = ProviderApiClient()
    private val skillManager = SkillManager(application)
    private val editorCheckpoints = WorkspaceCheckpoints(application.filesDir)
    val sessionManager = com.codeair.mhe.session.AgentSessionManager(application)
    val checkpointManager = com.codeair.mhe.workspace.WorkspaceCheckpointManager(application.filesDir)
    val runtimeHealthController = com.codeair.mhe.runtime.RuntimeHealthController(application)
    val agentSessionController = com.codeair.mhe.session.AgentSessionController(sessionManager)
    val terminalSessionController = com.codeair.mhe.terminal.TerminalSessionController()
    val agentChatController = com.codeair.mhe.agent.AgentChatController()
    val gitDomainController = com.codeair.mhe.workspace.GitDomainController { args, workingDir, guestPath ->
        if (!installer.isInstalled()) return@GitDomainController 1 to "Linux runtime is not ready."
        // Crashlytics fix: close the check-then-use gap; the throwing call
        // sat outside the try below, so a core that vanished mid-call crashed.
        val installed = installer.installedRuntimeOrNull()
            ?: return@GitDomainController 1 to "Linux runtime is not ready."
        val outputFile = File(getApplication<Application>().cacheDir, "git-op-${System.nanoTime()}.log")
        try {
            val process = installer.process(
                installed.proot,
                installed.rootfs,
                workingDir,
                mapOf("GIT_TERMINAL_PROMPT" to "0"),
                listOf("git") + args,
                guestWorkspacePath = guestPath,
                outputFile = outputFile,
            )
            val exitCode = process.waitFor()
            val out = outputFile.readTailText(MAX_PROCESS_OUTPUT_BYTES).trim()
            exitCode to out
        } finally {
            outputFile.delete()
        }
    }
    val appErrorCoordinator = com.codeair.mhe.runtime.AppErrorCoordinator()
    val projectWorkspaceController = com.codeair.mhe.workspace.ProjectWorkspaceController(application)
    val fileOperationsController = com.codeair.mhe.workspace.FileOperationsController()
    val projectMemoryStore = com.codeair.mhe.runtime.ProjectMemoryStore(application.filesDir)
    val agentOrchestrator = com.codeair.mhe.session.AgentOrchestrator(
        checkpointManager,
        projectMemoryStore,
        autoCheckpointsEnabled = { preferences.autoCheckpointsEnabled },
    )
    val gitHubClient = com.codeair.mhe.network.GitHubClient()
    val gitWorkflowEngine = com.codeair.mhe.git.workflow.GitHubWorkflowEngine(
        gitDomainController,
        gitHubClient,
        com.codeair.mhe.security.GitSafetyAdapter(safetyGateway)
    )
    private val projectIndex = ProjectIndex(application.filesDir)
    private val contextEngine = ContextEngine(projectIndex, projectMemoryStore)
    private val runtimeRetryPolicy = RuntimeRetryPolicy()
    private val projectSessionStates = MutableStateFlow<Map<String, ProjectSessionState>>(emptyMap())
    private val sessionRuntimeRequests = ConcurrentHashMap<String, RuntimeRetryRequest>()
    private val sessionProjects = ConcurrentHashMap<String, String>()
    // Multi-chat concurrency (2026-10-24): sessionId -> owning chatId, and
    // live state stashed per chatId when the user leaves a running chat.
    // ChatIds are UUIDs, globally unique, so the stash is keyed by chatId
    // alone. The old single-active-session machinery (runningSessions +
    // sessionStartQueue + the max-agents start gate) is removed: user
    // sessions now start unthrottled in any chat and any project.
    private val sessionChats = ConcurrentHashMap<String, String>()
    // Execution mode per live session: registered with the safety gateway
    // at task start so Plan mode denies edits at the tool choke point, and
    // kept here for the post-run Plan rollback guard.
    private val sessionModes = ConcurrentHashMap<String, ExecutionMode>()
    private val planRollbackDone = ConcurrentHashMap.newKeySet<String>()
    private val chatLiveStash = ConcurrentHashMap<String, ProjectSessionState>()
    private data class SessionRecoveryState(var job: Job? = null, var attempt: Int = 0, var startedAtMillis: Long? = null)
    private val sessionRecoveryStates = ConcurrentHashMap<String, SessionRecoveryState>()
    private val pendingAssistantDeltas = ConcurrentHashMap<String, StringBuilder>()
    private val roadmapParseAttempts = ConcurrentHashMap.newKeySet<String>()
    private val assistantDeltaFlushJobs = ConcurrentHashMap<String, Job>()
    private val lastAssistantDeltaPersistAtMillis = ConcurrentHashMap<String, Long>()
    private val failedApiKeyIds = mutableSetOf<String>()
    @Volatile private var lastOpenedAntigravityAuthUrl: String? = null
    private fun appUpdater(): AppUpdater = AppUpdater(
        context = getApplication(),
        manifestUrlOverride = preferences.updateManifestUrlOverride.ifBlank {
            if (BuildConfig.DEBUG) preferences.debugUpdateManifestUrl else ""
        },
        authToken = preferences.updateAuthToken,
    )
    // Sessions killed by Stop or by switching agents. Their bridges may still
    // emit late events (a Custom HTTP stream finishing after the switch);
    // those events must never leak into the new agent's chat.
    private val ignoredSessionIds = mutableSetOf<String>()
    // Transcript persistence queue. Bounded with DROP_OLDEST (QA H27): the
    // old UNLIMITED channel let writes pile up in memory forever once the
    // consumer died. Dropping is safe here because every write is a FULL
    // snapshot — an older queued snapshot for a chat is superseded by a
    // newer one for the same chat, and the consumer collapses the queue
    // to the latest snapshot per chat before writing.
    private val transcriptWrites = Channel<TranscriptWrite>(
        capacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    // Throttle for the "transcript save failed" toast: a stuck disk must
    // not spam a toast on every queued write.
    private var lastTranscriptSaveErrorToastAtMillis = 0L

    private val maxInMemoryMessages = 200
    private val initialAgentKind = AgentKind.fromStored(preferences.agentKind)
    private val initialPrimaryAgentKind = preferences.primaryAgentKind
        .takeIf(String::isNotBlank)
        ?.let(AgentKind::fromStored)
        ?: initialAgentKind

    // Startup must never die before Compose can render. Android Keystore state can
    // become temporarily unavailable/corrupt after OS upgrades, restore operations,
    // or an interrupted app reinstall. Treat provider/secret hydration as recoverable
    // state and let the UI continue into setup instead of crashing in MainViewModel's
    // constructor during the system splash screen.
    private val initialProvider: ProviderProfile = runCatching {
        preferences.loadProvider(vault, initialAgentKind)
    }.getOrElse {
        ProviderProfile(
            kind = if (initialAgentKind == AgentKind.DEEPSEEK_HARNESS) {
                ProviderKind.DEEPSEEK
            } else {
                ProviderKind.ANTHROPIC
            },
            hasSecret = false,
        )
    }

    private val initialActiveApiKeyName: String? = runCatching {
        vault.list(initialProvider.kind.name).firstOrNull(ApiKeyInfo::isActive)?.name
    }.getOrNull()

    private val antigravityAuthController = AntigravityAuthController(
        application,
        preferences.antigravitySignedIn,
        preferences.antigravityAccountEmail,
    ) { signedIn, email ->
        preferences.antigravitySignedIn = signedIn
        preferences.antigravityAccountEmail = email.orEmpty()
        if (!signedIn) preferences.clearAgentConversations(AgentKind.ANTIGRAVITY)
    }
    private val isWarmReady = preferences.runtimeSetupComplete && reconciledOnboardingComplete
    private val initialProjects = preferences.loadProjects()
    private val initialActiveProject = if (isWarmReady) {
        preferences.lastActiveProjectId?.let { lastId -> initialProjects.firstOrNull { it.id == lastId } }
    } else null
    private val initialChats = initialActiveProject?.let { proj ->
        preferences.loadProjectChats(proj.id).ifEmpty {
            listOf(ProjectChat(title = "Main chat"))
        }
    } ?: emptyList()
    private val initialActiveChatId = initialActiveProject?.let { proj ->
        val lastChatId = preferences.getLastActiveChatId(proj.id)
        (initialChats.firstOrNull { it.id == lastChatId } ?: initialChats.firstOrNull())?.id
    }
    private val initialMessages = (if (initialActiveProject != null && initialActiveChatId != null) {
        agentChatController.compactSystemMessageDumps(
            preferences.loadMessages(initialActiveProject.id, initialActiveChatId),
        ).ifEmpty {
            listOf(ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change."))
        }
    } else {
        listOf(ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change."))
    }).let { loaded ->
        RoadmapParser.attachParsedRoadmaps(loaded, ExecutionMode.fromStored(preferences.executionMode))
    }
    private val initialActiveRoadmap = initialMessages.mapNotNull { it.roadmap }.lastOrNull()
    private val initialScratchpad = deriveScratchpadItems(initialActiveRoadmap, emptyList(), false)

    private val _state = MutableStateFlow(
        AppUiState(
            startupStage = if (isWarmReady) StartupStage.READY else StartupStage.CHECKING,
            startupProgress = if (isWarmReady) 1f else 0f,
            onboardingComplete = reconciledOnboardingComplete,
            onboardingStep = preferences.onboardingStep,
            onboardingProviderKind = preferences.onboardingProviderKind,
            onboardingAgentKind = preferences.onboardingAgentKind,
            backgroundSetupComplete = preferences.backgroundSetupComplete,
            appTourCompleted = preferences.appTourCompleted,
            showAppTour = isWarmReady && !preferences.appTourCompleted,
            agentKind = initialAgentKind,
            primaryAgentKind = initialPrimaryAgentKind,
            provider = initialProvider,
            activeApiKeyName = initialActiveApiKeyName,
            antigravityAuth = AntigravityAuthState(
                status = if (preferences.antigravitySignedIn) AntigravityAuthStatus.SIGNED_IN else AntigravityAuthStatus.SIGNED_OUT,
                message = preferences.antigravityAccountEmail.takeIf(String::isNotBlank)?.let { "Connected as $it" },
                accountEmail = preferences.antigravityAccountEmail.takeIf(String::isNotBlank),
            ),
            antigravityModel = preferences.antigravityModel,
            antigravityEffort = preferences.antigravityEffort,
            geminiApiMode = geminiApiStore.apiModeEnabled,
            geminiApiKeySaved = geminiApiStore.hasApiKey(),
            geminiApiModel = geminiApiStore.apiModel,
            themeMode = runCatching { com.codeair.mhe.ui.theme.AppThemeMode.valueOf(preferences.themeMode.uppercase()) }
                .getOrDefault(com.codeair.mhe.ui.theme.AppThemeMode.DARK),
            projects = initialProjects,
            activeProject = initialActiveProject,
            // Launch always lands on Home: the last project stays set (so
            // Home shows it and Recents/Projects can reopen it) but the
            // workspace only opens when the user taps a project.
            workspaceVisible = false,
            projectChats = initialChats,
            activeChatId = initialActiveChatId,
            messages = initialMessages,
            acknowledgedBannerEventKeys = preferences.acknowledgedBannerEventKeys,
            activeRoadmap = initialActiveRoadmap,
            scratchpadItems = initialScratchpad,
            githubAuthStatus = GitHubAuthStatus.DISCONNECTED,
            githubLogin = preferences.githubLogin.takeIf(String::isNotBlank),
            skills = skillManager.installed(),
            autoUpdateToolsAndSkills = preferences.autoUpdateToolsAndSkills,
            selectedDevStacks = preferences.selectedDevStacks.mapNotNull { name ->
                runCatching { DevStack.valueOf(name) }.getOrNull()
            }.toSet() + DevStack.WEB,
            executionMode = ExecutionMode.fromStored(preferences.executionMode),
        ),
    )

    // ---- Milestone 1: moved above init — the init block deletes stale terminal history. ----
    private val coordinatorHost = com.codeair.mhe.ui.coordinators.CoordinatorHost(
        appContext = getApplication(),
        scope = viewModelScope,
        state = { _state.value },
        updateState = { transform -> _state.update(transform) },
        showToast = { message -> showToast(message) },
    )

    private val terminalCoordinator =
        com.codeair.mhe.ui.coordinators.TerminalCoordinator(
            host = coordinatorHost,
            installer = installer,
            terminalSessionController = terminalSessionController,
            workspaceRootFor = { project -> projectWorkspaceRoot(project) },
            refreshProjectFiles = { refreshProjectFiles() },
        )
    // ---- Moved above init: refreshGitHubConnection() is launched from init via
    // ---- Dispatchers.Main.immediate, which runs synchronously before later properties initialize.
    private val gitHubAuthCoordinator =
        com.codeair.mhe.ui.coordinators.github.GitHubAuthCoordinator(
            host = coordinatorHost,
            gitHubClient = gitHubClient,
            installer = installer,
            preferences = preferences,
            workspaceRootFor = { project -> projectWorkspaceRoot(project) },
            openProject = { project -> openProject(project) },
        )
    // ---- Moved above init: init block calls refreshPermissionPolicies() /
    // ---- refreshPermissionPolicies() synchronously via Dispatchers.Main.immediate,
    // ---- which runs before later-declared properties initialize.
    private val securityCoordinator =
        com.codeair.mhe.ui.coordinators.SecurityCoordinator(
            host = coordinatorHost,
            permissionPolicyEngine = permissionPolicyEngine,
            stopTask = { stopTask() },
        )
    init {
        AppCrashLogger.log("MainViewModel.init entered")
        // GitHub's official CLI owns its OAuth credential. Remove credentials from
        // the retired custom OAuth implementation and discover the real CLI status.
        runCatching { vault.remove(LEGACY_GITHUB_TOKEN_KEY) }
        viewModelScope.launch { refreshGitHubConnection() }
        viewModelScope.launch {
            gitWorkflowEngine.state.collect { wfState ->
                _state.update { it.copy(gitWorkflowState = wfState) }
            }
        }
        viewModelScope.launch {
            agentSessionController.history.collect { history ->
                _state.update { it.copy(sessionHistory = history) }
            }
        }
        runCatching { RuntimeSetupController.restore(application) }
        val storageHealth = runtimeHealthController.checkStorageHealth()
        if (storageHealth is com.codeair.mhe.runtime.StorageHealthResult.Critical) {
            _state.update { it.copy(toastMessage = storageHealth.message) }
        }
        val rootfsIntegrity = runtimeHealthController.verifyRootfsIntegrity()
        if (rootfsIntegrity is com.codeair.mhe.runtime.RootfsIntegrityResult.Corrupted) {
            AppCrashLogger.log("Rootfs corruption detected: ${rootfsIntegrity.reason}")
            _state.update { it.copy(toastMessage = "Runtime warning: ${rootfsIntegrity.reason}") }
        }
        val interrupted = sessionManager.checkInterruptedSessions()
        if (interrupted.isNotEmpty()) {
            val best = interrupted.firstOrNull { it.projectId == preferences.lastActiveProjectId }
                ?: interrupted.first()
            _state.update { it.copy(interruptedSession = best) }
            projectSessionStates.update { states ->
                var updated = states
                interrupted.groupBy { it.projectId }.forEach { (pid, sessions) ->
                    val latest = sessions.maxByOrNull { it.updatedAt } ?: return@forEach
                    val existing = updated[pid] ?: ProjectSessionState(projectId = pid)
                    updated = updated + (pid to existing.copy(interruptedSession = latest))
                }
                updated
            }
        }
        refreshPermissionPolicies()
        _state.update { it.copy(customRoleAgents = customRoleAgentsFromJson(preferences.customRoleAgentsJson)) }
        viewModelScope.launch {
            agentOrchestrator.snapshot.collect { orchSnapshot ->
                // Banner-leak guard: the orchestrator snapshot is shared
                // across projects, so only forward it when it belongs to
                // the project currently on screen; otherwise clear it, so
                // viewing project B never shows project A's live banner.
                _state.update {
                    it.copy(
                        orchestratorSnapshot =
                            if (agentOrchestrator.currentProjectId() == it.activeProject?.id) orchSnapshot else null,
                    )
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            runtimeHealthController.cleanupOrphanArtifacts()
            com.codeair.mhe.workspace.SafeFileOps.cleanStaleTempFiles(application.filesDir)
            for (write in transcriptWrites) {
                // Collapse: if more writes are already queued, keep only the
                // latest snapshot per (project, chat) — older full snapshots
                // for the same chat are superseded, so writing them is pure
                // wasted O(n) I/O (QA H28). One write per chat per drain.
                val pending = mutableListOf(write)
                while (true) {
                    pending.add(transcriptWrites.tryReceive().getOrNull() ?: break)
                }
                val latestPerChat = pending
                    .groupBy { it.projectId to it.chatId }
                    .mapValues { it.value.last() }
                    .values
                for (collapsed in latestPerChat) {
                    // QA H27: one I/O error used to kill this whole consumer
                    // loop (no try/catch), after which writes piled up in
                    // memory forever and the user lost everything since the
                    // failure with no error shown. A failed write is now
                    // logged, surfaced (throttled toast), and the loop keeps
                    // consuming — the next write retries persistence.
                    runCatching {
                        preferences.saveMessages(collapsed.projectId, collapsed.chatId, collapsed.messages)
                    }.onFailure { error ->
                        com.codeair.mhe.AppCrashLogger.log(
                            "Transcript save failed for ${collapsed.projectId}/${collapsed.chatId}: ${error.message}"
                        )
                        val now = System.currentTimeMillis()
                        if (now - lastTranscriptSaveErrorToastAtMillis > 30_000L) {
                            lastTranscriptSaveErrorToastAtMillis = now
                            _state.update {
                                it.copy(toastMessage = "Could not save chat transcript: ${error.message?.take(120) ?: "storage error"}. New messages may be lost — free up storage and reopen the chat.")
                            }
                        }
                    }
                }
            }
        }
        viewModelScope.launch { dshRuntime.events.collect(::onRuntimeEvent) }
        viewModelScope.launch { antigravityRuntime.events.collect(::onRuntimeEvent) }
        viewModelScope.launch { customRuntime.events.collect(::onRuntimeEvent) }
        viewModelScope.launch { codexRuntime.events.collect(::onRuntimeEvent) }
        viewModelScope.launch {
            antigravityAuthController.state.collect { auth ->
                _state.update { it.copy(antigravityAuth = auth) }
                auth.authorizationUrl?.takeIf { it != lastOpenedAntigravityAuthUrl }?.let { url ->
                    lastOpenedAntigravityAuthUrl = url
                    runCatching {
                        getApplication<Application>().startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }.onFailure {
                        _state.update { state -> state.copy(toastMessage = "Could not open the browser. Copy the sign-in URL instead.") }
                    }
                }
            }
        }
        // No sign-in process is spawned at startup: the controller
        // restores a saved session from the credential on disk, and a
        // genuinely expired session reconnects in place on tap. The old
        // auto-login left an agy process waiting for a code, which then
        // swallowed every reconnect tap until the app was restarted.
        if (!preferences.legacySeededCredentialRemoved) {
            vault.remove(ProviderKind.CUSTOM.name)
            preferences.legacySeededCredentialRemoved = true
            _state.update { current ->
                if (current.provider.kind == ProviderKind.CUSTOM) {
                    current.copy(provider = current.provider.copy(hasSecret = false))
                } else current
            }
        }
        if (
            BuildConfig.TEST_OPENROUTER_API_KEY.isNotBlank() &&
            preferences.testProviderDefaultsVersion < TEST_PROVIDER_DEFAULTS_VERSION
        ) {
            val testProvider = ProviderProfile(
                kind = ProviderKind.CUSTOM,
                baseUrl = TEST_OPENROUTER_BASE_URL,
                model = TEST_OPENROUTER_MODEL,
                hasSecret = true,
            )
            vault.put(ProviderKind.CUSTOM.name, BuildConfig.TEST_OPENROUTER_API_KEY)
            preferences.saveProvider(testProvider, _state.value.agentKind, markOnboardingComplete = false)
            preferences.testProviderDefaultsVersion = TEST_PROVIDER_DEFAULTS_VERSION
            _state.update { it.copy(provider = testProvider) }
        }

        // QA H29: the startup cleanup + warm restore used to run
        // synchronously on the main thread at the end of init: a SECOND
        // full loadProjects, loadMessages for EVERY chat of EVERY quick
        // project, and a full workspace walk per project — cold-start
        // jank / ANR on large transcripts. It now runs on
        // Dispatchers.IO and reuses the project list already loaded for
        // the initial state (no second loadProjects). The active project
        // is never cleaned, and each candidate is re-checked against the
        // current active project before deletion, so a project opened
        // while the scan runs cannot be wiped under the user.
        viewModelScope.launch(Dispatchers.IO) {
            val deletedIds = mutableListOf<String>()
            for (project in initialProjects) {
                if (project.kind != ProjectKind.QUICK_PROJECT) continue
                if (project.id == initialActiveProject?.id) continue
                if (_state.value.activeProject?.id == project.id) continue
                val chats = preferences.loadProjectChats(project.id)
                val userMessages = chats.sumOf { preferences.loadMessages(project.id, it.id).count { m -> m.fromUser } }
                val workspaceDir = File(application.filesDir, "workspaces/${project.id}")
                val userFiles = if (workspaceDir.isDirectory) {
                    workspaceDir.walkTopDown().filter { file ->
                        file.isFile && !file.name.startsWith(".claude") && file.name != ".pocket-dev-stacks.json"
                    }.count()
                } else 0
                if (!isEmptyQuickProject(project.kind, userMessages, userFiles)) continue
                // Re-check: the user may have opened this project while the
                // scan was running.
                if (_state.value.activeProject?.id == project.id) continue
                workspaceDir.deleteRecursively()
                terminalCoordinator.deleteTerminalHistory(project.id)
                preferences.deleteProjectChats(project.id)
                deletedIds.add(project.id)
            }
            if (deletedIds.isNotEmpty()) {
                // Apply to CURRENT state (not the stale initial list) so a
                // project created while the scan ran is never wiped.
                _state.update { current ->
                    current.copy(projects = current.projects.filter { it.id !in deletedIds })
                }
                preferences.saveProjects(_state.value.projects)
            }
            if (isWarmReady && initialActiveProject != null) {
                configureBridgeRoots(initialActiveProject.id, initialActiveProject.rootPath)
                val terminal = loadProjectTerminal(initialActiveProject)
                _state.update {
                    it.copy(
                        projectTerminalLines = terminal.lines,
                        projectTerminalCwd = terminal.cwd,
                    )
                }
                refreshProjectFiles()
            }
        }
        // CDP live tab (Fix 3c): the WebView discovery refresh used to live
        // in PreviewTab composition, so it stopped the moment the user left
        // for the Chat tab and the agent could no longer find the tab. It
        // now runs here, at app level, for the active project.
        viewModelScope.launch { agentBrowserDiscoveryLoop() }
    }

    val state: StateFlow<AppUiState> = _state.asStateFlow()

    /** Latest agent-attach state for the active project's browser tab; PreviewTab renders the banner from this. */
    private val _agentBrowserDrive = MutableStateFlow<AgentBrowserAttachState?>(null)
    val agentBrowserDrive: StateFlow<AgentBrowserAttachState?> = _agentBrowserDrive.asStateFlow()

    /** Take Over / Stop state; null means the agent may drive. */
    private val _browserControl = MutableStateFlow<BrowserControlState?>(null)
    val browserControl: StateFlow<BrowserControlState?> = _browserControl.asStateFlow()

    private var agentBrowserRootfsTmp: java.io.File? = null

    private fun agentBrowserTmpDir(): java.io.File? {
        agentBrowserRootfsTmp?.takeIf { it.isDirectory }?.let { return it }
        val rootfs = runCatching { installer.installedRuntimeOrNull()?.rootfs }.getOrNull() ?: return null
        return java.io.File(rootfs, "tmp").also { agentBrowserRootfsTmp = it }
    }

    private suspend fun CoroutineScope.agentBrowserDiscoveryLoop() {
        while (isActive) {
            try {
                // Meta Automation is standalone: refresh discovery even
                // with no project open (null key = unkeyed discovery file).
                val projectKey = _state.value.activeProject?.slug
                if (preferences.agentBrowserDriveEnabled) {
                    withContext(Dispatchers.IO) {
                        agentBrowserTmpDir()?.let { tmp ->
                            refreshWebViewTargetFile(
                                tmp,
                                BrowserWindowManager.activeUrl(),
                                projectKey,
                                BrowserRamProbe.maxWindows(getApplication<Application>()),
                            )
                            _agentBrowserDrive.value = readAgentBrowserAttachState(tmp, projectKey)
                            _browserControl.value = readBrowserControlState(tmp, projectKey)
                        }
                    }
                } else {
                    _agentBrowserDrive.value = null
                    _browserControl.value = null
                }
            } catch (_: Exception) {
            }
            delay(2_500L)
        }
    }

    /**
     * User takes over: pause the agent via the control file the guest CLI
     * checks before every command. The attach state stays, so Resume
     * hands the same tab straight back.
     */
    fun takeOverBrowserTab() {
        if (_agentBrowserDrive.value == null && _browserControl.value == null) return
        val projectKey = _state.value.activeProject?.slug
        val control = controlAfterTakeOver(_agentBrowserDrive.value, System.currentTimeMillis())
        runCatching {
            agentBrowserTmpDir()?.let { tmp ->
                writeBrowserControlState(tmp, projectKey, control)
                if (projectKey != null) writeBrowserControlState(tmp, null, control)
            }
        }
        BrowserWindowManager.stopAllLoading()
        _browserControl.value = control
    }

    /** Stop: detach the agent and refuse even a fresh attach until Resume. */
    fun stopBrowserTab() {
        val projectKey = _state.value.activeProject?.slug
        val control = controlAfterStop(
            _agentBrowserDrive.value,
            _browserControl.value,
            System.currentTimeMillis(),
        )
        runCatching {
            agentBrowserTmpDir()?.let { tmp ->
                writeBrowserControlState(tmp, projectKey, control)
                if (projectKey != null) writeBrowserControlState(tmp, null, control)
                clearAgentBrowserAttachState(tmp, projectKey)
                clearAgentBrowserAttachState(tmp, null)
            }
        }
        BrowserWindowManager.stopAllLoading()
        _agentBrowserDrive.value = null
        _browserControl.value = control
    }

    /** Resume: clear the control file so agent commands run again. */
    fun resumeBrowserTab() {
        val projectKey = _state.value.activeProject?.slug
        runCatching {
            agentBrowserTmpDir()?.let { tmp ->
                clearBrowserControlState(tmp, projectKey)
                clearBrowserControlState(tmp, null)
            }
        }
        _browserControl.value = null
    }

    // ---- Milestone 1: domain coordinators extracted from this ViewModel. ----
    // Each coordinator owns one domain's operations and state machine;
    // MainViewModel keeps a stable public API by delegating to them.
    private val visualCoordinator =
        com.codeair.mhe.ui.coordinators.VisualCoordinator(
            host = coordinatorHost,
            workspaceRootFor = { project -> projectWorkspaceRoot(project) },
            sendPrompt = { prompt -> sendPrompt(prompt) },
        )
    private val skillsCoordinator =
        com.codeair.mhe.ui.coordinators.SkillsCoordinator(
            host = coordinatorHost,
            skillManager = skillManager,
            installer = installer,
            preferences = preferences,
        )
    private val gitCoordinator =
        com.codeair.mhe.ui.coordinators.GitCoordinator(
            host = coordinatorHost,
            gitDomainController = gitDomainController,
            gitHubClient = gitHubClient,
            installer = installer,
            preferences = preferences,
            workspaceRootFor = { project -> projectWorkspaceRoot(project) },
            refreshProjectFiles = { refreshProjectFiles() },
            openProject = { project -> openProject(project) },
        )
    private val projectsCoordinator =
        com.codeair.mhe.ui.coordinators.ProjectsCoordinator(
            host = coordinatorHost,
            preferences = preferences,
            projectWorkspaceController = projectWorkspaceController,
            fileOperationsController = fileOperationsController,
            editorCheckpoints = editorCheckpoints,
            checkpointManager = checkpointManager,
            workspaceRootFor = { project -> projectWorkspaceRoot(project) },
            openProject = { project -> openProject(project) },
            refreshProjectFiles = { refreshProjectFiles() },
        )
    private val editorCoordinator =
        com.codeair.mhe.ui.coordinators.EditorCoordinator(
            host = coordinatorHost,
            preferences = preferences,
            fileOperationsController = fileOperationsController,
            editorCheckpoints = editorCheckpoints,
            checkpointManager = checkpointManager,
            workspaceRootFor = { project -> projectWorkspaceRoot(project) },
        )
    private val runtimeCoordinator =
        com.codeair.mhe.ui.coordinators.RuntimeCoordinator(
            host = coordinatorHost,
            installer = installer,
            preferences = preferences,
            vault = vault,
            appUpdater = { appUpdater() },
            pingApi = { pingApi() },
            autoUpdateToolsAndSkills = { autoUpdateToolsAndSkills() },
            openProject = { project -> openProject(project) },
            selectAgent = { kind -> selectAgent(kind) },
            refreshActiveApiKey = { kind -> refreshActiveApiKey(kind) },
            safetyGateway = safetyGateway,
        )

    val visualConsoleLogs: StateFlow<List<com.codeair.mhe.visual.ConsoleLogEntry>> = visualCoordinator.visualConsoleLogs
    val visualNetworkLogs: StateFlow<List<com.codeair.mhe.visual.NetworkLogEntry>> = visualCoordinator.visualNetworkLogs
    val inspectedDomElement: StateFlow<com.codeair.mhe.visual.DomElementInfo?> = visualCoordinator.inspectedDomElement
    val visualSnapshots: StateFlow<List<com.codeair.mhe.visual.VisualSnapshot>> = visualCoordinator.visualSnapshots
    val visualComparisonPair: StateFlow<com.codeair.mhe.visual.VisualComparisonPair?> = visualCoordinator.visualComparisonPair
    val activeViewportPreset: StateFlow<com.codeair.mhe.visual.ViewportPreset> = visualCoordinator.activeViewportPreset
    val detectedPortInfos: StateFlow<List<com.codeair.mhe.visual.LocalhostPortInfo>> = visualCoordinator.detectedPortInfos
    val detectedLocalhostPorts: StateFlow<List<Int>> = visualCoordinator.detectedLocalhostPorts
    val terminalLines: StateFlow<List<TerminalOutputLine>> = terminalCoordinator.terminalLines
    val isTerminalRunning: StateFlow<Boolean> = terminalCoordinator.isTerminalRunning
    val terminalLiveOutput: StateFlow<String> = terminalCoordinator.terminalLiveOutput
    val terminalCurrentCommand: StateFlow<String?> = terminalCoordinator.terminalCurrentCommand

    /**
     * Milestone 1: checks a project's workspace against the supported resource
     * budgets (file count, total size). Returns SUCCESS when within budget,
     * FAILED with an actionable message naming the exceeded budget otherwise.
     */
    fun checkProjectResources(projectRoot: File): com.codeair.mhe.core.result.OperationResult {
        return com.codeair.mhe.core.resources.ResourceGate().checkProject(
            projectRoot,
            com.codeair.mhe.core.resources.AndroidResourceProbe(getApplication()),
        )
    }

    // ---- Milestone 1: terminal domain moved to TerminalCoordinator. ----
    fun runTerminalCommand(cmd: String) =
        terminalCoordinator.runTerminalCommand(cmd)

    fun sendTerminalInput(text: String) =
        terminalCoordinator.sendTerminalInput(text)

    fun interruptTerminalCommand() =
        terminalCoordinator.interruptTerminalCommand()

    fun stopTerminalCommand() =
        terminalCoordinator.stopTerminalCommand()

    fun clearTerminal() =
        terminalCoordinator.clearTerminal()

    fun requestProjectTerminalCommand(command: String) =
        terminalCoordinator.requestProjectTerminalCommand(command)

    fun prepareProjectTerminalCommand(command: String) =
        terminalCoordinator.prepareProjectTerminalCommand(command)

    fun consumeProjectTerminalDraft() =
        terminalCoordinator.consumeProjectTerminalDraft()

    /** One agent terminal per project, keyed by project id. */
    private val agentTerminalSync = com.codeair.mhe.terminal.AgentTerminalSync()

    /** Embedded panel input goes to the same agent process, else the session. */
    fun sendAgentTerminalInput(text: String) {
        val projectId = _state.value.activeProject?.id ?: return
        val bridge = sessionBridge(projectId, AgentKind.CUSTOM) as? CustomAgentBridge
        if (bridge?.sendShellInput(text) != true) {
            terminalCoordinator.sendProjectTerminalInput(text)
        }
    }

    fun stopAgentTerminal() {
        val projectId = _state.value.activeProject?.id ?: return
        (sessionBridge(projectId, AgentKind.CUSTOM) as? CustomAgentBridge)?.stopShell()
        terminalCoordinator.stopProjectTerminalCommand()
    }

    private fun isShellTool(toolName: String): Boolean =
        toolName.equals("bash", true) || toolName.equals("run_shell", true) ||
            toolName.equals("shell", true)

    /**
     * Chat to terminal sync for one agent bash call. Same project on
     * screen: jump to its terminal and show the live command. Another
     * project: badge only, screen never yanked. Completion records the
     * line in that project's own terminal and returns focus to chat
     * when the user is viewing that terminal.
     */
    private fun onAgentTerminalEvent(projectId: String, event: RuntimeEvent) {
        val activeProjectId = _state.value.activeProject?.id
        when (event) {
            is RuntimeEvent.ToolStarted -> if (isShellTool(event.toolName)) {
                val nav = agentTerminalSync.onCommandStarted(projectId, event.detail, activeProjectId)
                _state.update { current ->
                    current.copy(
                        agentTerminalRunningProjects = agentTerminalSync.runningProjects(),
                        agentTerminalDoneProjects = agentTerminalSync.doneProjects(),
                        agentTerminalPanelProjectId = if (
                            nav == com.codeair.mhe.terminal.AgentTerminalNav.SHOW_PANEL
                        ) projectId else current.agentTerminalPanelProjectId,
                        agentTerminalExitCode = if (projectId == activeProjectId) {
                            null
                        } else current.agentTerminalExitCode,
                        projectTerminalRunning = if (projectId == activeProjectId) {
                            true
                        } else current.projectTerminalRunning,
                        projectTerminalCommand = if (projectId == activeProjectId) {
                            event.detail
                        } else current.projectTerminalCommand,
                        projectTerminalStartedAtMillis = if (projectId == activeProjectId) {
                            System.currentTimeMillis()
                        } else current.projectTerminalStartedAtMillis,
                        toastMessage = if (nav == com.codeair.mhe.terminal.AgentTerminalNav.BADGE_ONLY) {
                            "Terminal running in another project"
                        } else current.toastMessage,
                    )
                }
            }
            is RuntimeEvent.ToolOutput -> if (isShellTool(event.toolName) && !event.isFinal) {
                agentTerminalSync.onOutput(projectId, event.output)
                if (projectId == activeProjectId) {
                    _state.update {
                        it.copy(
                            projectTerminalLiveOutput = event.output,
                            projectTerminalRunning = true,
                            projectTerminalCommand = event.command,
                            agentTerminalPanelProjectId = projectId,
                        )
                    }
                }
            } else if (isShellTool(event.toolName)) {
                agentTerminalSync.onOutput(projectId, event.output)
                _state.value.projects.firstOrNull { it.id == projectId }?.let { project ->
                    terminalCoordinator.recordAgentTerminalLine(project, event.command, event.output)
                }
                agentTerminalSync.onCompleted(
                    projectId,
                    activeProjectId,
                    viewingTerminal = projectId == activeProjectId,
                )
                _state.update { current ->
                    current.copy(
                        agentTerminalRunningProjects = agentTerminalSync.runningProjects(),
                        agentTerminalDoneProjects = agentTerminalSync.doneProjects(),
                        agentTerminalPanelProjectId = if (projectId == activeProjectId) {
                            projectId
                        } else current.agentTerminalPanelProjectId,
                        agentTerminalExitCode = if (projectId == activeProjectId) {
                            if (event.output.startsWith("exit=0")) 0 else 1
                        } else current.agentTerminalExitCode,
                    )
                }
            }
            else -> Unit
        }
    }

    fun openProjectTerminal() =
        terminalCoordinator.openProjectTerminal()

    fun confirmProjectTerminalCommand() =
        terminalCoordinator.confirmProjectTerminalCommand()

    fun cancelProjectTerminalCommand() =
        terminalCoordinator.cancelProjectTerminalCommand()

    fun stopProjectTerminalCommand() =
        terminalCoordinator.stopProjectTerminalCommand()

    fun sendProjectTerminalInput(text: String) =
        terminalCoordinator.sendProjectTerminalInput(text)

    fun interruptProjectTerminalCommand() =
        terminalCoordinator.interruptProjectTerminalCommand()

    fun clearProjectTerminal() =
        terminalCoordinator.clearProjectTerminal()

    fun createTerminalSession() =
        terminalCoordinator.createTerminalSession()

    fun selectTerminalSession(sessionId: String) =
        terminalCoordinator.selectTerminalSession(sessionId)

    fun closeTerminalSession(sessionId: String) =
        terminalCoordinator.closeTerminalSession(sessionId)

    private fun loadProjectTerminal(project: Project) =
        terminalCoordinator.loadProjectTerminal(project)
    fun activeProjectWorkspaceRoot(): File? = _state.value.activeProject?.let { projectWorkspaceRoot(it) }

    fun projectWorkspaceRoot(project: Project): File {
        val base = File(getApplication<Application>().filesDir, "workspaces/${project.id}")
            .apply { mkdirs() }
            .canonicalFile
        if (project.rootPath.isBlank()) return base
        val selected = File(base, project.rootPath).canonicalFile
        require(selected.toPath().startsWith(base.toPath())) { "Unsafe project root" }
        return selected.apply { mkdirs() }
    }

    fun buildAndRunAndroidApp() {
        val project = _state.value.activeProject ?: return
        if (_state.value.androidBuildRunning) return
        if (!installer.isStackInstalled(DevStack.ANDROID)) {
            _state.update {
                it.copy(toastMessage = "Android build tools are not installed. Add Android in Settings → Development stacks.")
            }
            return
        }
        val storage = runtimeHealthController.checkStorageHealth(com.codeair.mhe.runtime.RuntimeHealthController.MIN_BUILD_STORAGE_BYTES)
        if (storage is com.codeair.mhe.runtime.StorageHealthResult.Critical) {
            _state.update { it.copy(toastMessage = storage.message) }
            return
        }
        if (_state.value.isRunning) {
            _state.update { it.copy(toastMessage = "Wait for Claude to finish creating the project before building.") }
            return
        }
        if (_state.value.projectTerminalRunning) {
            _state.update { it.copy(toastMessage = "Wait for the project terminal command to finish before building.") }
            return
        }
        _state.update { it.copy(androidBuildRunning = true, androidBuildMessage = "Building debug APK…", toastMessage = null) }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val installed = installer.installedRuntime()
                val workspace = findAndroidGradleProjectRoot(projectWorkspaceRoot(project))
                    ?: error("No Android Gradle project found yet. Ask Claude to create it, then wait for the task to finish.")
                val process = installer.process(
                    installed.proot, installed.rootfs, workspace, emptyMap(),
                    listOf(
                        "/usr/bin/bash", "-lc",
                        "gradle --init-script /root/.gradle/init.d/pocketdev-android.gradle " +
                            "-Pandroid.aapt2FromMavenOverride=/root/android-sdk/build-tools/35.0.0/aapt2 " +
                            "--no-daemon assembleDebug --console=plain",
                    ),
                    guestRootFor(project),
                )
                val exitCode = process.waitFor()
                val rawBuildOutput = (process as? NativeSpawnProcess)?.outputFile?.readTailText(MAX_PROCESS_OUTPUT_BYTES).orEmpty()
                val buildOutput = truncateHeadAndTail(rawBuildOutput, maxHeadLines = 10, maxTailLines = 30, maxTotalLines = 50)
                check(exitCode == 0) {
                    buildOutput.trim().takeLast(2_000).ifBlank { "Gradle build failed (exit code $exitCode)" }
                }
                val apk = workspace.walkTopDown()
                    .filter { it.isFile && it.extension.equals("apk", ignoreCase = true) && it.path.contains("/outputs/apk/debug/") }
                    .maxByOrNull(File::lastModified)
                    ?: error("Gradle finished but no debug APK was found")
                AndroidAppInstaller.install(getApplication(), apk, safetyGateway)
            }.onSuccess {
                withContext(Dispatchers.Main) {
                    _state.update {
                        it.copy(
                            androidBuildRunning = false,
                            androidBuildMessage = "APK sent to Android installer",
                            toastMessage = "APK built. Complete Android's install prompt.",
                        )
                    }
                }
            }.onFailure { error ->
                withContext(Dispatchers.Main) {
                    _state.update { it.copy(androidBuildRunning = false, androidBuildMessage = null, toastMessage = error.message ?: "Could not build APK") }
                }
            }
        }
    }

    private fun findAndroidGradleProjectRoot(workspace: File): File? {
        val settingsNames = setOf("settings.gradle", "settings.gradle.kts", "settings.gradle.dcl")
        return workspace.walkTopDown()
            .maxDepth(4)
            .filter { it.isFile && it.name in settingsNames }
            .mapNotNull(File::getParentFile)
            .sortedBy { it.absolutePath.length }
            .firstOrNull { root ->
                root.walkTopDown()
                    .maxDepth(4)
                    .any { it.isFile && it.invariantSeparatorsPath.endsWith("src/main/AndroidManifest.xml") }
            }
    }

    private fun requiresAndroidToolchain(command: String): Boolean =
        Regex("(?m)(^|[;&|]\\s*)(?:\\./)?gradle(?:w)?(?:\\s|$)", RegexOption.IGNORE_CASE).containsMatchIn(command)


    fun toggleTheme() {
        val next = if (_state.value.themeMode == com.codeair.mhe.ui.theme.AppThemeMode.DARK) {
            com.codeair.mhe.ui.theme.AppThemeMode.LIGHT
        } else {
            com.codeair.mhe.ui.theme.AppThemeMode.DARK
        }
        setThemeMode(next)
    }

    fun setThemeMode(mode: com.codeair.mhe.ui.theme.AppThemeMode) {
        preferences.themeMode = mode.name.lowercase()
        _state.update { it.copy(themeMode = mode) }
    }

    // ---- Milestone 1: security domain moved to SecurityCoordinator. ----
    fun engageEmergencyKillSwitch(reason: String = "User requested emergency stop") =
        securityCoordinator.engageEmergencyKillSwitch(reason)

    fun resetEmergencyKillSwitch() =
        securityCoordinator.resetEmergencyKillSwitch()

    fun isEmergencyKillSwitchEngaged(): Boolean =
        securityCoordinator.isEmergencyKillSwitchEngaged()

    fun refreshPermissionPolicies() =
        securityCoordinator.refreshPermissionPolicies()

    fun updatePermissionPolicy(category: com.codeair.mhe.security.PermissionCategory, allowed: Boolean) =
        securityCoordinator.updatePermissionPolicy(category, allowed)

    fun updateToolPermission(
        category: com.codeair.mhe.security.ToolCategory,
        permission: com.codeair.mhe.security.ToolPermission,
    ) = securityCoordinator.updateToolPermission(category, permission)

    fun loadSecurityAuditLogs(limit: Int = 200) =
        securityCoordinator.loadSecurityAuditLogs(limit)

    fun searchSecurityAuditLogs(
        query: String = "",
        category: com.codeair.mhe.security.PermissionCategory? = null,
        decision: com.codeair.mhe.security.AuditDecision? = null,
        limit: Int = 200
    ) = securityCoordinator.searchSecurityAuditLogs(query, category, decision, limit)

    fun clearSecurityAuditLogs() =
        securityCoordinator.clearSecurityAuditLogs()
    // A vault throw here used to kill the app during composition: these
    // getters run inside remember() blocks on the main thread (AgentScreen
    // and the post-setup home screen), so a legacy-migration keystore
    // failure after Continue threw the app out right after setup
    // completed. A failed read degrades to empty, never a throw.
    fun getSavedApiKey(kind: ProviderKind): String = runCatching { vault.get(kind.name) }.getOrNull().orEmpty()

    fun getSavedApiKeys(kind: ProviderKind): List<ApiKeyInfo> = runCatching { vault.list(kind.name) }.getOrDefault(emptyList())

    fun addApiKey(kind: ProviderKind, name: String, secret: String): List<ApiKeyInfo> {
        vault.add(kind.name, name, secret)
        val keys = vault.list(kind.name)
        refreshActiveApiKey(kind)
        return keys
    }

    fun activateApiKey(kind: ProviderKind, keyId: String): List<ApiKeyInfo> {
        vault.activate(kind.name, keyId)
        refreshActiveApiKey(kind)
        return vault.list(kind.name)
    }

    fun removeApiKey(kind: ProviderKind, keyId: String): List<ApiKeyInfo> {
        vault.remove(kind.name, keyId)
        refreshActiveApiKey(kind)
        return vault.list(kind.name)
    }

    private fun refreshActiveApiKey(kind: ProviderKind) {
        if (_state.value.provider.kind != kind) return
        // Vault reads must never kill the caller (finishOnboarding
        // wraps this, but key-management callers do not).
        val keys = runCatching { vault.list(kind.name) }.getOrDefault(emptyList())
        _state.update { current ->
            current.copy(
                activeApiKeyName = keys.firstOrNull(ApiKeyInfo::isActive)?.name,
                provider = current.provider.copy(hasSecret = keys.isNotEmpty()),
            )
        }
    }

    /** Keeps both agent bridges mapped to the same workspace root; the active one is used. */
    private fun configureBridgeRoots(projectId: String, rootPath: String) {
        claudeRuntime.configureProjectRoot(projectId, rootPath)
        dshRuntime.configureProjectRoot(projectId, rootPath)
        antigravityRuntime.configureProjectRoot(projectId, rootPath)
        codexRuntime.configureProjectRoot(projectId, rootPath)
    }

    init {
        runtimeCoordinator.startSetupSnapshotCollection()
        viewModelScope.launch { claudeRuntime.events.collect(::onRuntimeEvent) }
        runtimeCoordinator.startBootstrap()
    }

    // ---- Milestone 1: runtime domain moved to RuntimeCoordinator. ----
    // (bootstrap is now started via runtimeCoordinator.startBootstrap() from init)

    fun startRuntimeSetup() =
        runtimeCoordinator.startRuntimeSetup()

    fun cancelRuntimeSetup() =
        runtimeCoordinator.cancelRuntimeSetup()

    fun retryStartup() =
        runtimeCoordinator.retryStartup()

    fun backToSetup() =
        runtimeCoordinator.backToSetup()




    fun checkForAppUpdate(force: Boolean = false) =
        runtimeCoordinator.checkForAppUpdate(force)

    /** Set or update the in-app update channel / manifest URL. */
    fun setUpdateManifestUrl(url: String) =
        runtimeCoordinator.setUpdateManifestUrl(url)

    /** Reset the in-app update manifest URL to the default release channel. */
    fun clearUpdateManifestUrl() =
        runtimeCoordinator.clearUpdateManifestUrl()

    /** Set or update the private GitHub Personal Access Token or Deploy Token. */
    fun setUpdateAuthToken(token: String) =
        runtimeCoordinator.setUpdateAuthToken(token)

    fun updateManifestUrl(): String =
        runtimeCoordinator.updateManifestUrl()
    fun updateAuthToken(): String =
        runtimeCoordinator.updateAuthToken()

    /** Debug builds only: persist a manifest URL override and re-check immediately. */
    fun setDebugUpdateManifestUrl(url: String) =
        runtimeCoordinator.setDebugUpdateManifestUrl(url)

    /** Debug builds only: clear the manifest URL override and re-check the default channel. */
    fun clearDebugUpdateManifestUrl() =
        runtimeCoordinator.clearDebugUpdateManifestUrl()

    /** Debug builds only: the currently-active manifest URL override (empty = default). */
    fun debugUpdateManifestUrl(): String =
        runtimeCoordinator.debugUpdateManifestUrl()

    fun installAppUpdate() =
        runtimeCoordinator.installAppUpdate()

    fun cancelAppUpdateDownload() =
        runtimeCoordinator.cancelAppUpdateDownload()

    fun dismissAppUpdateError() =
        runtimeCoordinator.dismissAppUpdateError()



    fun finishOnboarding(profile: ProviderProfile, secret: String) =
        runtimeCoordinator.finishOnboarding(profile, secret)

    fun finishAntigravityOnboarding() =
        runtimeCoordinator.finishAntigravityOnboarding()

    /** First run without a key: dashboard, terminal, files and preview
     * work now; AI tasks wait for a key added in Settings. */
    fun exploreWithoutApiKey() =
        runtimeCoordinator.exploreWithoutApiKey()

    /** Lets first-run users escape a provider/login failure without losing saved credentials. */

    fun chooseOnboardingAgent(kind: AgentKind) =
        runtimeCoordinator.chooseOnboardingAgent(kind)

    fun saveOnboardingProgress(step: Int, provider: ProviderKind, agent: AgentKind) {
        preferences.saveOnboardingProgress(step, provider, agent)
        _state.update {
            it.copy(
                onboardingStep = preferences.onboardingStep,
                onboardingProviderKind = provider,
                onboardingAgentKind = agent,
            )
        }
    }

    fun backToProviderSetup() = runtimeCoordinator.backToProviderSetup()

    fun updateProvider(profile: ProviderProfile, secret: String) =
        runtimeCoordinator.updateProvider(profile, secret)

    fun finishBackgroundSetup() =
        runtimeCoordinator.finishBackgroundSetup()

    fun finishAppTour() =
        runtimeCoordinator.finishAppTour()

    fun replayAppTour() =
        runtimeCoordinator.replayAppTour()

    /** Called from the first-launch setup screen; persists the agent choice for setup and Settings. */
    fun refreshInstalledAgents() {
        viewModelScope.launch(Dispatchers.IO) {
            val versions = runCatching { installer.installedAgentVersions() }.getOrDefault(emptyMap())
            _state.update { it.copy(installedAgentVersions = versions) }
        }
    }

    fun selectAgent(kind: AgentKind) {
        // The setup screen renders onboardingAgentKind first. A tap must
        // move that field too, in state and in preferences, or the old
        // row stays visibly selected while the active agent changed
        // underneath. Both fields move together, always.
        val selection = selectAgentState(kind)
        preferences.onboardingAgentKind = selection.onboardingAgentKind
        if (_state.value.agentKind == kind) {
            if (_state.value.onboardingAgentKind != kind) {
                _state.update { it.copy(onboardingAgentKind = selection.onboardingAgentKind) }
            }
            return
        }
        // Switching agents is instant: tapping another agent stops the current
        // session (if any) and activates the tapped one. No Stop-first step,
        // no restart, no stuck flag.
        if (_state.value.isRunning) {
            stopTask()
        }
        val selectingInitialAgent = !preferences.runtimeSetupComplete
        preferences.agentKind = kind.stableId
        if (selectingInitialAgent) preferences.primaryAgentKind = kind.stableId
        _state.update { current ->
            if (preferences.hasSavedProviderProfile()) {
                preferences.saveProvider(current.provider, current.agentKind, markOnboardingComplete = false)
            }
            // The provider reload must never kill the agent switch: it
            // reads the secure vault on the UI thread, and a keystore
            // throw here used to force-stop the app on the agent tap
            // (the "Use another coding agent" path). On failure the
            // previous provider is kept and the choice step lets the user
            // pick a valid provider for the new agent (its Continue stays
            // disabled until the selection belongs to that agent's list).
            val provider = runCatching { preferences.loadProvider(vault, kind) }.getOrElse { current.provider }
            current.copy(
                agentKind = selection.agentKind,
                onboardingAgentKind = selection.onboardingAgentKind,
                primaryAgentKind = if (selectingInitialAgent) kind else current.primaryAgentKind,
                provider = provider,
                // vault.list runs on the UI thread inside this state
                // update; a keystore throw here used to crash the agent
                // tap outright. A failed lookup only clears the active
                // key name; the agent switch itself still applies.
                activeApiKeyName = runCatching {
                    vault.list(provider.kind.name).firstOrNull(ApiKeyInfo::isActive)?.name
                }.getOrNull(),
                // Ping results belong to the previous agent; never leak them across.
                apiPingStatus = ApiPingStatus.IDLE,
                apiPingMessage = null,
            )
        }
        refreshInstalledAgents()
    }

    /**
     * Agents screen Run: select the agent, open the project chat and start
     * a real agent turn with a starter prompt, so Run executes end to end
     * instead of only navigating. With no project open there is genuinely
     * nothing to run.
     */
    fun runAgent(kind: AgentKind) {
        selectAgent(kind)
        val project = state.value.activeProject
        if (project == null) {
            showToast("Open a project first to run the agent in its chat")
            return
        }
        openProject(project)
        sendPrompt("Review this project and tell me what you can help with, then suggest the most useful next step.")
    }

    /**
     * Runs a role agent: the role's provider is selected, then its
     * instructions + task are sent as the prompt in the active project's
     * chat. The role is recorded on the session, so the detail screen
     * shows real per-role runs. Runs on the active provider when the
     * role names none.
     */
    fun runRoleAgent(role: RoleAgent, task: String = "") {
        val provider = role.provider ?: state.value.agentKind
        selectAgent(provider)
        val project = state.value.activeProject
        if (project == null) {
            showToast("Open a project first to run the agent in its chat")
            return
        }
        openProject(project)
        sendPrompt(roleRunPrompt(role, task), roleId = role.id)
    }

    /** Same as [runRoleAgent], plus the run keeps going when the app backgrounds (foreground service). */
    fun runRoleAgentInBackground(role: RoleAgent, task: String = "") {
        runRoleAgent(role, task)
        if (state.value.activeProject != null && state.value.isRunning) {
            showToast("Running in the background — the run continues if you leave the app.")
        }
    }

    /** Same as [runAgent], plus the run keeps going when the app backgrounds (foreground service). */
    fun runAgentInBackground(kind: AgentKind) {
        runAgent(kind)
        if (state.value.activeProject != null && state.value.isRunning) {
            showToast("Running in the background — the run continues if you leave the app.")
        }
    }

    fun addCustomRoleAgent(name: String, description: String, provider: AgentKind?, instructions: String) {
        if (name.isBlank()) {
            showToast("Give the agent a name")
            return
        }
        val role = newCustomRoleAgent(name, description, provider, instructions)
        val updated = state.value.customRoleAgents + role
        preferences.customRoleAgentsJson = customRoleAgentsToJson(updated)
        _state.update { it.copy(customRoleAgents = updated, toastMessage = "${role.name} added") }
    }

    fun removeCustomRoleAgent(roleId: String) {
        val updated = state.value.customRoleAgents.filterNot { it.id == roleId }
        preferences.customRoleAgentsJson = customRoleAgentsToJson(updated)
        _state.update { it.copy(customRoleAgents = updated) }
    }

    fun allRoleAgents(): List<RoleAgent> = builtinRoleAgents() + state.value.customRoleAgents

    /**
     * Team execution (HTML §4.19): Builder → Tester → Reviewer, in order,
     * on the same repo and checkpoint, through the existing single-agent
     * orchestrator. The Builder step starts now; Tester and Reviewer are
     * queued in the per-chat prompt queue, which only drains on a clean
     * finish — so the steps genuinely run one after another. If a step
     * fails or is stopped, the queue holds and the team stalls honestly
     * instead of pretending the later steps ran.
     */
    fun startTeamRun(task: String) {
        val project = state.value.activeProject
        if (project == null) {
            showToast("Open a project first to run the team in its chat")
            return
        }
        if (state.value.isRunning) {
            showToast("Stop the current run before starting the team")
            return
        }
        if (state.value.teamRun?.active == true) return
        val trimmed = task.trim().ifBlank { "Ship the next change" }
        val team = com.codeair.mhe.model.startTeamRun(trimmed)
        _state.update { it.copy(teamRun = team) }
        openProject(project)
        val roles = teamRoleOrder()
        val builder = roles[0]
        // Queue the later steps first so they can only start after Builder finishes.
        roles.drop(1).forEach { role ->
            enqueuePromptForActiveChat(
                roleRunPrompt(role, trimmed),
                emptyList(),
                roleId = role.id,
                teamRoleId = role.id,
            )
        }
        sendPrompt(roleRunPrompt(builder, trimmed), roleId = builder.id, teamRoleId = builder.id)
    }

    /** Stops the team run: the live step is stopped and queued steps are dropped, never run. */
    fun stopTeamRun() {
        if (state.value.teamRun == null) return
        cancelTeamPrompts()
        if (state.value.isRunning) stopTask()
        // stopTask already finishes the team when one is active; this only
        // covers the case where no step was running (e.g. queued only).
        _state.update { current ->
            val team = current.teamRun
            current.copy(teamRun = if (team != null && team.active) teamStopped(team, System.currentTimeMillis()) else team)
        }
    }

    /** Drops any queued team-step prompts so a stopped team can never resume by itself. */
    private fun cancelTeamPrompts() {
        val current = state.value
        val project = current.activeProject ?: return
        val chatId = current.activeChatId ?: return
        val remaining = current.queuedPrompts.filter { it.teamRoleId == null }
        if (remaining.size == current.queuedPrompts.size) return
        _state.update { it.copy(queuedPrompts = remaining) }
        persistQueuedPrompts(project.id, chatId, remaining)
    }

    /** Opens the chat the team run lives in (the active project's chat). */
    fun openTeamChat() {
        val project = state.value.activeProject
        if (project == null) {
            showToast("No team chat yet — open a project first")
            return
        }
        openProject(project)
    }

    /** Posts the terminal log as a message in the active project's chat (no agent run is started). */
    fun shareTerminalLogToChat(logText: String) {
        val project = state.value.activeProject
        if (project == null) {
            showToast("Open a project first to share into its chat")
            return
        }
        if (state.value.activeChatId == null) return
        _state.update { current ->
            current.copy(messages = current.messages + ChatMessage(fromUser = true, text = logText))
        }
        persistMessages(includeLiveProcess = false)
        showToast("Terminal log shared to chat")
    }

    /** Installs the other agent on demand (Settings) with live progress, then switches to it. */
    fun installAgent(kind: AgentKind) {
        if (_state.value.agentInstalling != null) return
        if (_state.value.isRunning) {
            _state.update { it.copy(toastMessage = "Stop the current agent before switching.") }
            return
        }
        // isAgentInstalled walks the guest filesystem on the calling
        // thread; a throw there must never kill the tap. On failure we
        // fall through to the install flow, which re-checks safely.
        if (runCatching { installer.isAgentInstalled(kind) }.getOrDefault(false)) {
            selectAgent(kind)
            return
        }
        _state.update {
            it.copy(
                agentInstalling = kind,
                agentMessage = "Preparing ${kind.title}…",
                agentProgress = 0f,
                agentDownloadedBytes = null,
                agentTotalBytes = null,
                agentBytesPerSecond = null,
                agentInstallFailedKind = null,
            )
        }
        agentInstallJob?.cancel()
        val installJob = viewModelScope.launch {
            var sampleBytes = 0L
            var sampleAt = SystemClock.elapsedRealtime()
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    agentRegistry.require(kind).install(installer) { progress ->
                        val now = SystemClock.elapsedRealtime()
                        val bytes = progress.downloadedBytes
                        val elapsed = now - sampleAt
                        val speed = if (bytes != null && elapsed >= 500L) {
                            ((bytes - sampleBytes).coerceAtLeast(0L) * 1_000L / elapsed.coerceAtLeast(1L)).also {
                                sampleBytes = bytes
                                sampleAt = now
                            }
                        } else _state.value.agentBytesPerSecond
                        _state.update { current ->
                            current.copy(
                                agentMessage = progress.message,
                                agentProgress = progress.fraction.coerceIn(0f, 1f),
                                agentDownloadedBytes = bytes ?: current.agentDownloadedBytes,
                                agentTotalBytes = progress.totalBytes ?: current.agentTotalBytes,
                                agentBytesPerSecond = speed,
                            )
                        }
                    }
                }
            }
            if (!isActive) return@launch
            result.onSuccess {
                if (kind == AgentKind.DEEPSEEK_HARNESS) preferences.dshVersion = installer.dshVersion
                selectAgent(kind)
            }
            _state.update { current ->
                current.copy(
                    installedAgentVersions = installer.installedAgentVersions(),
                    agentInstalling = null,
                    agentProgress = 0f,
                    agentDownloadedBytes = null,
                    agentTotalBytes = null,
                    agentBytesPerSecond = null,
                    agentInstallFailedKind = if (result.isFailure) kind else null,
                    agentMessage = result.fold(
                        onSuccess = { "${kind.title} is ready" },
                        onFailure = { error -> downloadFailureMessage(error.message, "Install") },
                    ),
                )
            }
        }
        agentInstallJob = installJob
        installJob.invokeOnCompletion { if (agentInstallJob === installJob) agentInstallJob = null }
    }

    fun cancelAgentInstall() {
        agentInstallJob?.cancel(CancellationException("Agent install cancelled"))
        agentInstallJob = null
        installer.cancelActiveDownloads()
        _state.update {
            it.copy(
                agentInstalling = null,
                agentProgress = 0f,
                agentDownloadedBytes = null,
                agentTotalBytes = null,
                agentBytesPerSecond = null,
                agentMessage = "Install cancelled",
            )
        }
    }

    fun checkAgentUpdates() {
        if (_state.value.agentUpdatesChecking || _state.value.agentUpdating != null || _state.value.isRunning) return
        _state.update { it.copy(agentUpdatesChecking = true, agentUpdateMessage = "Checking official agent releases…", agentUpdatesCheckError = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { installer.checkAgentUpdates() } }
            _state.update {
                it.copy(
                    agentUpdates = result.getOrNull()?.updates.orEmpty(),
                    agentUpdatesChecking = false,
                    agentUpdatesChecked = true,
                    agentUpdatesCheckError = result.exceptionOrNull()?.message?.take(200)
                        ?: result.getOrNull()?.failedChecks?.takeIf { failed -> failed.isNotEmpty() }
                            ?.let { failed -> "Could not check updates for ${failed.joinToString { kind -> kind.title }}" },
                    agentUpdateMessage = result.fold(
                        onSuccess = { check -> agentUpdatesCheckMessage(check.updates, check.failedChecks) },
                        onFailure = { error -> error.message?.take(200) ?: "Could not check agent updates" },
                    ),
                )
            }
        }
    }

    fun updateAgent(kind: AgentKind) {
        val update = _state.value.agentUpdates[kind] ?: return
        if (_state.value.agentUpdating != null || _state.value.agentInstalling != null || _state.value.isRunning) return
        _state.update {
            it.copy(
                agentUpdating = kind,
                agentUpdateMessage = "Preparing ${kind.title} ${update.latestVersion}…",
                agentUpdateProgress = 0f,
                agentUpdateDownloadedBytes = null,
                agentUpdateTotalBytes = null,
                agentUpdateBytesPerSecond = null,
                agentUpdateFailedKind = null,
            )
        }
        agentUpdateJob?.cancel()
        val updateJob = viewModelScope.launch {
            var sampleBytes = 0L
            var sampleAt = SystemClock.elapsedRealtime()
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    installer.updateAgent(kind, update.latestVersion) { progress ->
                        val now = SystemClock.elapsedRealtime()
                        val bytes = progress.downloadedBytes
                        val elapsed = now - sampleAt
                        val speed = if (bytes != null && elapsed >= 500L) {
                            ((bytes - sampleBytes).coerceAtLeast(0L) * 1_000L / elapsed.coerceAtLeast(1L)).also {
                                sampleBytes = bytes
                                sampleAt = now
                            }
                        } else _state.value.agentUpdateBytesPerSecond
                        _state.update {
                            it.copy(
                                agentUpdateMessage = progress.message,
                                agentUpdateProgress = progress.fraction.coerceIn(0f, 1f),
                                agentUpdateDownloadedBytes = bytes ?: it.agentUpdateDownloadedBytes,
                                agentUpdateTotalBytes = progress.totalBytes ?: it.agentUpdateTotalBytes,
                                agentUpdateBytesPerSecond = speed,
                            )
                        }
                    }
                }
            }
            if (!isActive) return@launch
            _state.update { current ->
                current.copy(
                    installedAgentVersions = installer.installedAgentVersions(),
                    agentUpdates = if (result.isSuccess) current.agentUpdates - kind else current.agentUpdates,
                    agentUpdating = null,
                    agentUpdateFailedKind = if (result.isFailure) kind else null,
                    agentUpdateMessage = result.fold(
                        onSuccess = { "${kind.title} updated to ${update.latestVersion}" },
                        onFailure = { error -> downloadFailureMessage(error.message, "Update") },
                    ),
                    agentUpdateProgress = if (result.isSuccess) 1f else 0f,
                    agentUpdateDownloadedBytes = null,
                    agentUpdateTotalBytes = null,
                    agentUpdateBytesPerSecond = null,
                )
            }
        }
        agentUpdateJob = updateJob
        updateJob.invokeOnCompletion { if (agentUpdateJob === updateJob) agentUpdateJob = null }
    }

    fun cancelAgentUpdate() {
        agentUpdateJob?.cancel(CancellationException("Agent update cancelled"))
        agentUpdateJob = null
        installer.cancelActiveDownloads()
        _state.update {
            it.copy(
                agentUpdating = null,
                agentUpdateProgress = 0f,
                agentUpdateDownloadedBytes = null,
                agentUpdateTotalBytes = null,
                agentUpdateBytesPerSecond = null,
                agentUpdateMessage = "Update cancelled",
            )
        }
    }

    fun startAntigravityLogin() {
        // Issue 12: never fail silently. If sign-in cannot start now,
        // say why on screen instead of swallowing the tap.
        if (_state.value.agentInstalling != null || _state.value.isRunning) {
            _state.update {
                it.copy(toastMessage = "Wait for the current task to finish, then tap Sign in.")
            }
            return
        }
        lastOpenedAntigravityAuthUrl = null
        viewModelScope.launch {
            runCatching { antigravityAuthController.beginLogin() }
                .onFailure {
                    _state.update {
                        it.copy(toastMessage = "Sign-in failed. Tap Sign in to try again.")
                    }
                }
        }
    }

    fun submitAntigravityCode(code: String) {
        runCatching { antigravityAuthController.submitCode(code) }
            .onFailure { error -> _state.update { it.copy(toastMessage = error.message ?: "Could not submit the code") } }
    }

    fun logoutAntigravity() {
        viewModelScope.launch {
            runCatching { antigravityAuthController.logout() }
                .onFailure {
                    _state.update {
                        it.copy(toastMessage = "Sign-out failed. Tap Sign out to try again.")
                    }
                }
        }
    }

    fun startAntigravityAddAccount() {
        if (_state.value.agentInstalling != null || _state.value.isRunning) {
            _state.update {
                it.copy(toastMessage = "Wait for the current task to finish, then tap Add account.")
            }
            return
        }
        lastOpenedAntigravityAuthUrl = null
        viewModelScope.launch {
            runCatching { antigravityAuthController.beginAddAccount() }
                .onFailure {
                    _state.update {
                        it.copy(toastMessage = "Sign-in failed. Tap Sign in to try again.")
                    }
                }
        }
    }

    fun switchAntigravityAccount(email: String) {
        val success = antigravityAuthController.activateAccount(email)
        _state.update {
            it.copy(
                toastMessage = if (success) {
                    "Switched to $email"
                } else {
                    "That account needs sign-in again. Tap Sign in."
                },
            )
        }
    }

    fun removeAntigravityAccount(email: String) {
        viewModelScope.launch {
            runCatching { antigravityAuthController.removeAccount(email) }
                .onSuccess {
                    _state.update { it.copy(toastMessage = "Removed $email") }
                }
                .onFailure {
                    _state.update {
                        it.copy(toastMessage = "Account could not be removed. Try again.")
                    }
                }
        }
    }

    fun toggleAntigravityAutoRoundRobin(enabled: Boolean) {
        preferences.antigravityAutoRoundRobin = enabled
        antigravityAuthController.setAutoRoundRobin(enabled)
    }

    fun setAntigravityModel(model: String) {
        preferences.antigravityModel = model
        val modelEffort = antigravityEffortFromModel(model)
        if (modelEffort != null) preferences.antigravityEffort = modelEffort
        _state.update {
            it.copy(
                antigravityModel = model,
                antigravityEffort = modelEffort ?: it.antigravityEffort,
            )
        }
    }

    fun setGeminiApiMode(enabled: Boolean) {
        geminiApiStore.apiModeEnabled = enabled
        _state.update { it.copy(geminiApiMode = enabled) }
    }

    fun saveGeminiApiKey(key: String) {
        if (key.isBlank()) return
        geminiApiStore.setApiKey(key)
        _state.update { it.copy(geminiApiKeySaved = true) }
    }

    fun clearGeminiApiKey() {
        geminiApiStore.clearApiKey()
        _state.update { it.copy(geminiApiKeySaved = false) }
    }

    fun setGeminiApiModel(model: String) {
        if (com.codeair.mhe.data.GEMINI_API_MODELS.none { it.first == model }) return
        geminiApiStore.apiModel = model
        _state.update { it.copy(geminiApiModel = model) }
    }

    fun setAntigravityEffort(effort: String) {
        if (effort !in setOf("low", "medium", "high")) return
        val current = _state.value
        val matchingModel = antigravityModelWithEffort(current.antigravityModel, effort)
            ?.takeIf { candidate -> current.antigravityModels.isEmpty() || candidate in current.antigravityModels }
        if (current.antigravityModel.isNotBlank() &&
            antigravityEffortFromModel(current.antigravityModel) != null &&
            matchingModel == null
        ) {
            _state.update { it.copy(toastMessage = "This model does not offer ${effort.replaceFirstChar(Char::uppercase)} reasoning") }
            return
        }
        preferences.antigravityEffort = effort
        matchingModel?.let { preferences.antigravityModel = it }
        _state.update {
            it.copy(
                antigravityEffort = effort,
                antigravityModel = matchingModel ?: it.antigravityModel,
            )
        }
    }

    fun refreshAntigravityModels() {
        if (_state.value.antigravityModelsLoading || !installer.isAgentInstalled(AgentKind.ANTIGRAVITY)) return
        _state.update { it.copy(antigravityModelsLoading = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val runtime = installer.installedRuntime()
                val workspace = File(getApplication<Application>().filesDir, "workspaces/antigravity-models").apply { mkdirs() }
                val process = installer.process(
                    runtime.proot,
                    runtime.rootfs,
                    workspace,
                    emptyMap(),
                    listOf(com.codeair.mhe.runtime.RuntimeInstaller.AGY_GUEST_PATH, "models"),
                    guestWorkspacePath = "/workspace/antigravity-models",
                    emulateHardLinks = false,
                    extraBinds = installer.antigravityCredentialBinds(),
                )
                while (process.isAlive) delay(50)
                check(process.waitFor() == 0) { "Could not list Antigravity models" }
                val output = (process as? NativeSpawnProcess)?.outputFile?.readTailText(MAX_PROCESS_OUTPUT_BYTES).orEmpty()
                output.lineSequence()
                    .map { sanitizeTerminalOutput(it).trim() }
                    .mapNotNull { line -> line.split(Regex("\\s+"), limit = 2).firstOrNull() }
                    .filter { it.matches(Regex("[a-z0-9][a-z0-9._-]+")) }
                    .distinct()
                    .toList()
                    .also { check(it.isNotEmpty()) { "Antigravity returned no models" } }
            }
            withContext(Dispatchers.Main) {
                _state.update { current ->
                    result.fold(
                        onSuccess = { models ->
                            val preferred = antigravityModelWithEffort(
                                current.antigravityModel,
                                current.antigravityEffort,
                            )?.takeIf(models::contains)
                            val selected = preferred
                                ?: current.antigravityModel.takeIf(models::contains)
                                ?: models.first()
                            val selectedEffort = antigravityEffortFromModel(selected) ?: current.antigravityEffort
                            preferences.antigravityModel = selected
                            preferences.antigravityEffort = selectedEffort
                            current.copy(
                                antigravityModelsLoading = false,
                                antigravityModels = models,
                                antigravityModel = selected,
                                antigravityEffort = selectedEffort,
                            )
                        },
                        onFailure = { error -> current.copy(
                            antigravityModelsLoading = false,
                            toastMessage = error.message ?: "Could not load Antigravity models",
                        ) },
                    )
                }
            }
        }
    }

    /** Called from the first-launch tool picker; persists the choice for setup and Settings. */
    fun toggleDevStack(stack: DevStack) =
        runtimeCoordinator.toggleDevStack(stack)

    /** Installs one development stack on demand (Settings) with live progress. */
    fun installDevStack(stack: DevStack) =
        runtimeCoordinator.installDevStack(stack)

    /** Updates an installed optional toolchain in place. */
    fun updateDevStack(stack: DevStack) =
        runtimeCoordinator.updateDevStack(stack)

    /** Removes an optional toolchain after the Settings confirmation dialog. */
    fun removeDevStack(stack: DevStack) =
        runtimeCoordinator.removeDevStack(stack)

    suspend fun discoverModels(profile: ProviderProfile, secret: String): ModelDiscoveryResult {
        // A vault throw here (legacy-migration keystore failure on the
        // device) used to escape this suspend call and kill the setup
        // process from the "Find available models" button, exactly like
        // the pingApi throw fixed in v3.5.4. A failed vault read degrades
        // to "no saved secret", never a throw.
        val key = secret.ifBlank { runCatching { vault.get(profile.kind.name) }.getOrNull().orEmpty() }
        return providerApi.discoverModels(profile.baseUrl, key, providerProtocolForAgent(profile, _state.value.agentKind), profile.customHeaderMap)
    }

    suspend fun validateProvider(
        profile: ProviderProfile,
        secret: String,
        models: List<com.codeair.mhe.network.DiscoveredModel>,
    ): ConnectionValidation {
        // Same vault-throw guard as discoverModels: the credentials
        // Continue button catches its own call, but other callers must
        // never see a vault throw either.
        val key = secret.ifBlank { runCatching { vault.get(profile.kind.name) }.getOrNull().orEmpty() }
        return providerApi.validate(
            profile.baseUrl,
            profile.model,
            key,
            providerProtocolForAgent(profile, _state.value.agentKind),
            models,
            profile.openRouterProviderOrder,
            profile.openRouterAllowFallbacks,
            profile.customHeaderMap,
        )
    }

    fun pingApi() {
        if (_state.value.agentKind == AgentKind.ANTIGRAVITY) {
            testAntigravityConnection()
            return
        }
        val profile = _state.value.provider
        if (profile.baseUrl.isBlank() || profile.model.isBlank()) return
        if (_state.value.apiPingStatus == ApiPingStatus.PINGING) return
        _state.update { it.copy(apiPingStatus = ApiPingStatus.PINGING, apiPingMessage = "Sending a minimal test request…") }
        viewModelScope.launch {
            // This coroutine runs on EVERY configure-AI Continue tap
            // (finishOnboarding) and every warm boot (initializeRuntime).
            // It used to be unguarded: a vault throw here (keystore failure
            // on the device, e.g. the legacy-migration path in ApiKeyVault)
            // escaped the coroutine and killed the app process right after
            // Continue. A failed ping must never kill setup; it only marks
            // the ping failed and the user can retry from the main screen.
            try {
                val key = vault.get(profile.kind.name).orEmpty()
                val result = providerApi.validate(
                    profile.baseUrl,
                    profile.model,
                    key,
                    providerProtocolForAgent(profile, _state.value.agentKind),
                    emptyList(),
                    profile.openRouterProviderOrder,
                    profile.openRouterAllowFallbacks,
                    profile.customHeaderMap,
                )
                when (result) {
                    is ConnectionValidation.Success -> _state.update {
                        it.copy(apiPingStatus = ApiPingStatus.OK, apiPingMessage = "API responded successfully")
                    }
                    is ConnectionValidation.Failure -> _state.update {
                        it.copy(apiPingStatus = ApiPingStatus.FAILED, apiPingMessage = result.message)
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _state.update {
                    it.copy(
                        apiPingStatus = ApiPingStatus.FAILED,
                        apiPingMessage = "API check failed: ${error.message?.take(120) ?: "Unknown error"}",
                    )
                }
            }
        }
    }

    /** Sends a tiny hello to the agy CLI to prove it actually answers. Silent timeout inside. */
    fun testAntigravityConnection() {
        if (_state.value.agentKind != AgentKind.ANTIGRAVITY) return
        if (_state.value.apiPingStatus == ApiPingStatus.PINGING) return
        val apiConfig = currentGeminiApiConfig()
        if (apiConfig != null) {
            _state.update {
                it.copy(apiPingStatus = ApiPingStatus.PINGING, apiPingMessage = "Testing Gemini API…")
            }
            viewModelScope.launch {
                runCatching {
                    com.codeair.mhe.runtime.GeminiApiClient().probe(apiConfig.apiKey, apiConfig.model)
                }.onSuccess {
                    _state.update {
                        it.copy(apiPingStatus = ApiPingStatus.OK, apiPingMessage = "Gemini API is working!")
                    }
                }.onFailure { error ->
                    _state.update {
                        it.copy(
                            apiPingStatus = ApiPingStatus.FAILED,
                            apiPingMessage = error.message.orEmpty().ifBlank { "Gemini API test failed." },
                        )
                    }
                }
            }
            return
        }
        if (_state.value.antigravityAuth.status != AntigravityAuthStatus.SIGNED_IN) {
            _state.update {
                it.copy(
                    apiPingStatus = ApiPingStatus.FAILED,
                    apiPingMessage = "Antigravity needs Google sign-in",
                )
            }
            return
        }
        _state.update { it.copy(apiPingStatus = ApiPingStatus.PINGING, apiPingMessage = "Saying hello to Antigravity…") }
        viewModelScope.launch {
            val result = runCatching { antigravityRuntime.hello() }
            result.onSuccess {
                _state.update {
                    it.copy(
                        apiPingStatus = ApiPingStatus.OK,
                        apiPingMessage = "Antigravity is Working!",
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(apiPingStatus = ApiPingStatus.FAILED, apiPingMessage = helloFailureMessage(error.message.orEmpty()))
                }
            }
        }
    }

    private fun helloFailureMessage(raw: String): String {
        val value = raw.replace(Regex("\\s+"), " ").trim()
        return when {
            value.contains("not installed", true) -> "Antigravity CLI is not installed. Install it from the Coding agent section."
            value.contains("sign-in", true) || value.contains("not signed in", true) ||
                value.contains("authentication", true) -> "Antigravity needs Google sign-in. Reconnect from the Google connection section."
            value.contains("did not answer", true) -> "Antigravity did not answer. Try again."
            value.isBlank() -> "Antigravity did not answer. Try again."
            else -> value.take(200)
        }
    }

    fun openProject(project: Project) {
        val current = _state.value
        if (current.activeProject?.id == project.id) {
            _state.update {
                it.copy(
                    workspaceVisible = true,
                    readOnlyProject = null,
                    readOnlyProjectChats = emptyList(),
                    readOnlyChatId = null,
                    readOnlyMessages = emptyList(),
                )
            }
            return
        }
        stashActiveChat()
        // Never show the previous project's git data under this project.
        clearGitStudioState()
        preferences.lastActiveProjectId = project.id
        val terminal = loadProjectTerminal(project)
        // Milestone 2: restore the persisted editor session (dirty buffers,
        // cursor/scroll, split state) before the UI reads tab state.
        editorCoordinator.restoreEditorSession(project)
        val savedTabs = preferences.getOpenEditorTabs(project.id)
        val initialOpenedPath = savedTabs.firstOrNull()
        val suggestedRoot = if (project.rootPath.isBlank()) detectNestedProjectRoot(project) else null
        val chats = preferences.loadProjectChats(project.id).ifEmpty {
            listOf(ProjectChat(title = "Main chat")).also { preferences.saveProjectChats(project.id, it) }
        }
        val lastChatId = preferences.getLastActiveChatId(project.id)
        val activeChat = chats.firstOrNull { it.id == lastChatId } ?: chats.first()
        preferences.setLastActiveChatId(project.id, activeChat.id)
        val saved = preferences.loadMessages(project.id, activeChat.id)
        val msgs = agentChatController.compactSystemMessageDumps(saved)
            .ifEmpty { listOf(ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change.")) }
        val loadedRoadmap = msgs.mapNotNull { it.roadmap }.lastOrNull()
        val loadedScratchpad = deriveScratchpadItems(loadedRoadmap, emptyList(), false)
        val slice = projectSessionStates.value[project.id]
        _state.update {
            it.copy(
                activeProject = project,
                workspaceVisible = true,
                readOnlyProject = null,
                readOnlyProjectChats = emptyList(),
                readOnlyChatId = null,
                readOnlyMessages = emptyList(),
                projectChats = chats,
                activeChatId = activeChat.id,
                messages = slice?.messages?.takeIf { m -> m.isNotEmpty() } ?: msgs,
                pendingApproval = slice?.pendingApproval,
                activeRoadmap = slice?.activeRoadmap ?: loadedRoadmap,
                scratchpadItems = slice?.scratchpadItems ?: loadedScratchpad,
                liveProcess = slice?.liveProcess ?: emptyList(),
                liveThinking = slice?.liveThinking ?: false,
                activeThinkingBlockId = slice?.activeThinkingBlockId,
                taskStartedAtMillis = slice?.taskStartedAtMillis,
                taskFinishedAtMillis = slice?.taskFinishedAtMillis,
                workSegmentStartedAtMillis = slice?.workSegmentStartedAtMillis,
                currentTaskRequest = slice?.currentTaskRequest,
                changes = slice?.changes ?: emptyList(),
                activity = slice?.activity ?: emptyList(),
                isRunning = slice?.isRunning ?: false,
                streamingMessageId = slice?.streamingMessageId,
                activeSessionId = slice?.activeSessionId,
                interruptedSession = slice?.interruptedSession,
                runtimeRecoveryStatus = slice?.runtimeRecoveryStatus,
                runtimeRecoveryAttempt = slice?.runtimeRecoveryAttempt ?: 0,
                runtimeRecoveryCanResume = slice?.runtimeRecoveryCanResume ?: false,
                lastTaskOutcome = slice?.lastTaskOutcome,
                workspaceFiles = emptyList(),
                androidProjectDetected = false,
                filesLoading = true,
                openedFilePath = initialOpenedPath,
                openedFileContent = null,
                openEditorTabs = savedTabs,
                fileContentLoading = initialOpenedPath != null,
                projectTerminalLines = terminal.lines,
                projectTerminalLiveOutput = "",
                projectTerminalRunning = false,
                projectTerminalCwd = terminal.cwd,
                projectTerminalCommand = null,
                projectTerminalDraft = null,
                pendingTerminalCommand = null,
                // Milestone 2: restore persisted terminal session tabs.
                terminalSessions = terminal.sessions.ifEmpty {
                    listOf(TerminalSessionTab(id = "term-1", title = "Terminal 1"))
                },
                activeTerminalSessionId = terminal.activeSessionId
                    ?: terminal.sessions.firstOrNull()?.id ?: "term-1",
                suggestedProjectRoot = suggestedRoot,
                previewReady = slice?.previewReady ?: false,
                previewUrl = slice?.previewUrl,
                providerUsage = slice?.providerUsage,
                pendingAttachments = emptyList(),
                // P1: the queue follows the slice when the project was left
                // mid-run, else it comes off disk with the transcript.
                queuedPrompts = slice?.queuedPrompts ?: preferences.loadQueuedPrompts(project.id, activeChat.id),
            )
        }
        // The per-chat stash is fresher than the project slice (background
        // events update the stash while this project is away), so it wins
        // for the last-active chat, including a still-running task.
        chatLiveStash[activeChat.id]?.let { stash ->
            _state.update { applyChatSliceToState(it, stash, activeChat.id) }
        }
        // Resume this project's live orchestrator banner immediately instead
        // of waiting for the next emission; a foreign project's snapshot is
        // never shown here (see the collect guard above).
        _state.update {
            it.copy(
                orchestratorSnapshot =
                    if (agentOrchestrator.currentProjectId() == project.id) agentOrchestrator.snapshot.value else null,
            )
        }
        slice?.pendingOrchestratorTransition?.let { transition ->
            agentOrchestrator.transition(transition.state, transition.stepTitle, transition.details)
            agentOrchestrator.saveState(getApplication<Application>().filesDir, project.id)
            projectSessionStates.update { states ->
                states + (project.id to (states[project.id] ?: ProjectSessionState(project.id)).copy(pendingOrchestratorTransition = null))
            }
        } ?: run {
            agentOrchestrator.restoreActiveSession(project.id, getApplication<Application>().filesDir)
        }
        if (initialOpenedPath != null) {
            loadFileContent(project, initialOpenedPath)
        }
        refreshProjectFiles()
        viewModelScope.launch {
            val pending = sessionBridge(project.id).loadPendingChanges(project.id)
            if (_state.value.activeProject?.id == project.id) _state.update { it.copy(changes = pending) }
        }
        applyPendingShare()
        refreshGitStudio()
        refreshPermissionPolicies()
    }

    /** Leave the workspace for a root screen; the project stays active so
     * it can be reopened from Projects or Recents. */
    fun hideWorkspace() {
        _state.update { it.copy(workspaceVisible = false) }
    }

    fun closeProject() {
        preferences.lastActiveProjectId = null
        val active = _state.value.activeProject
        persistMessages()
        if (_state.value.isRunning || _state.value.projectTerminalRunning) {
            _state.update {
                it.copy(
                    workspaceVisible = false,
                    toastMessage = if (it.isRunning) {
                        "Task continues in the background"
                    } else {
                        "Terminal command continues in the background"
                    },
                )
            }
            return
        }

        if (active != null) {
            val chats = preferences.loadProjectChats(active.id)
            val userMessages = chats.sumOf { preferences.loadMessages(active.id, it.id).count { m -> m.fromUser } }
            val workspaceDir = File(getApplication<Application>().filesDir, "workspaces/${active.id}")
            val userFiles = if (workspaceDir.isDirectory) {
                workspaceDir.walkTopDown().filter { file ->
                    file.isFile && !file.name.startsWith(".claude") && file.name != ".pocket-dev-stacks.json"
                }.count()
            } else 0

            if (userMessages == 0 && userFiles == 0 && !_state.value.isRunning && !_state.value.projectTerminalRunning) {
                // Unused empty project; delete immediately so it does not clutter the project list.
                _state.update { current -> current.copy(projects = current.projects.filterNot { it.id == active.id }) }
                preferences.saveProjects(_state.value.projects)
                viewModelScope.launch(Dispatchers.IO) {
                    workspaceDir.deleteRecursively()
                    terminalCoordinator.deleteTerminalHistory(active.id)
                    preferences.deleteProjectChats(active.id)
                }
            }
        }

        // No active project left: drop its git data too.
        clearGitStudioState()
        _state.update {
            it.copy(
                activeProject = null,
                workspaceVisible = false,
                projectChats = emptyList(),
                activeChatId = null,
                changes = emptyList(),
                workspaceFiles = emptyList(),
                androidProjectDetected = false,
                filesLoading = false,
                openedFilePath = null,
                openedFileContent = null,
                openEditorTabs = emptyList(),
                fileContentLoading = false,
                isRunning = false,
                streamingMessageId = null,
                activeSessionId = null,
                pendingApproval = null,
                projectTerminalLines = emptyList(),
                projectTerminalLiveOutput = "",
                projectTerminalRunning = false,
                projectTerminalCwd = "/workspace",
                projectTerminalCommand = null,
                projectTerminalDraft = null,
                pendingTerminalCommand = null,
                suggestedProjectRoot = null,
                previewReady = false,
                previewUrl = null,
                pendingAttachments = emptyList(),
                queuedPrompts = emptyList(),
            )
        }
    }

    fun closeReadOnlyProject() {
        _state.update {
            it.copy(
                readOnlyProject = null,
                readOnlyProjectChats = emptyList(),
                readOnlyChatId = null,
                readOnlyMessages = emptyList(),
            )
        }
    }

    fun switchReadOnlyChat(chatId: String) {
        val project = _state.value.readOnlyProject ?: return
        if (_state.value.readOnlyProjectChats.none { it.id == chatId }) return
        _state.update {
            it.copy(
                readOnlyChatId = chatId,
                readOnlyMessages = preferences.loadMessages(project.id, chatId),
            )
        }
    }

    fun renameReadOnlyChat(chatId: String, newTitle: String) {
        val project = _state.value.readOnlyProject ?: return
        val trimmed = newTitle.trim()
        if (trimmed.isBlank()) return
        preferences.renameProjectChat(project.id, chatId, trimmed)
        _state.update { current ->
            current.copy(
                readOnlyProjectChats = current.readOnlyProjectChats.map {
                    if (it.id == chatId) it.copy(title = trimmed) else it
                },
            )
        }
    }

    fun deleteReadOnlyChat(chatId: String) {
        val project = _state.value.readOnlyProject ?: return
        if (_state.value.readOnlyProjectChats.size <= 1) return
        preferences.deleteProjectChat(project.id, chatId)
        val remainingChats = preferences.loadProjectChats(project.id)
        val nextChat = if (_state.value.readOnlyChatId == chatId) {
            remainingChats.firstOrNull()
        } else {
            remainingChats.firstOrNull { it.id == _state.value.readOnlyChatId }
        } ?: return
        _state.update {
            it.copy(
                readOnlyProjectChats = remainingChats,
                readOnlyChatId = nextChat.id,
                readOnlyMessages = preferences.loadMessages(project.id, nextChat.id),
            )
        }
    }

    fun activateReadOnlyProject() {
        val project = _state.value.readOnlyProject ?: return
        closeReadOnlyProject()
        openProject(project)
    }

    /** Header New chat on a read-only project: open that same project and create the chat directly. */
    fun openReadOnlyProjectNewChat() {
        val project = _state.value.readOnlyProject ?: return
        closeReadOnlyProject()
        openProject(project)
        createChat()
    }

    /** Routes a notification tap into the existing project workspace instead of creating a second navigation stack. */
    fun handleNotificationRoute(route: String?) {
        val normalized = route?.trim().orEmpty()
        if (normalized.isBlank()) return

        if (normalized.startsWith("browser:") || normalized.startsWith("http://") || normalized.startsWith("https://")) {
            val targetUrl = normalized.removePrefix("browser:").trim()
            if (targetUrl.isNotBlank()) {
                val hasProject = _state.value.activeProject != null
                if (!hasProject) {
                    val defaultProj = _state.value.projects.firstOrNull()
                    if (defaultProj != null) {
                        openProject(defaultProj)
                    } else {
                        createQuickProject()
                    }
                }
                _state.update {
                    it.copy(
                        previewReady = true,
                        previewUrl = targetUrl,
                        workspaceVisible = true,
                    )
                }
            }
            return
        }

        val segments = normalized.trim('/').split('/').filter(String::isNotBlank)
        val slug = segments.getOrNull(1).takeIf { segments.firstOrNull() == "project" }
        if (slug == null) return
        val project = _state.value.projects.firstOrNull { it.slug == slug }
        if (project == null) {
            _state.update { it.copy(toastMessage = "The project from this notification is no longer available") }
            return
        }
        openProject(project)
    }
    fun consumeToast() = _state.update { it.copy(toastMessage = null) }
    fun showToast(message: String) = _state.update { it.copy(toastMessage = message) }

    /** More hub "Quick open": WorkspaceScreen opens the palette on the bump. */
    fun requestPalette() = _state.update { it.copy(paletteRequest = it.paletteRequest + 1) }

    /** Settings → Integrations: open the workspace on the Meta bridge dialog. */
    fun requestMetaDialog() = _state.update { it.copy(requestMetaDialog = true) }

    fun consumeMetaDialogRequest() = _state.update { it.copy(requestMetaDialog = false) }

    /** Settings → Integrations: open the workspace on the GitHub Studio tab. */
    fun requestStudioTab() = _state.update { it.copy(requestStudioTab = true) }

    fun consumeStudioTabRequest() = _state.update { it.copy(requestStudioTab = false) }

    /** Settings → Integrations: open the workspace on the voice commands list. */


    fun createProject(
        name: String,
        folderUri: Uri? = null,
        defaultBranch: String = "main",
        autoCheckpoints: Boolean = true,
        skillTemplate: String = "",
    ) {
        if (!com.codeair.mhe.model.canCreateProject(_state.value.onboardingComplete)) return
        if (name.isBlank() && folderUri == null) return
        if (folderUri != null) {
            _state.update { it.copy(projectImporting = true, projectImportMessage = "Creating project and binding folder…") }
            viewModelScope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val app = getApplication<Application>()
                        val documentFile = DocumentFile.fromTreeUri(app, folderUri)
                        val folderName = documentFile?.name?.trim()?.takeIf { it.isNotBlank() } ?: "Project"
                        val effectiveName = if (name.isNotBlank()) name.trim() else folderName
                        val baseSlug = projectSlug(effectiveName)
                        val usedSlugs = _state.value.projects.mapTo(mutableSetOf()) { it.slug }
                        val slug = generateSequence(1) { it + 1 }
                            .map { number -> if (number == 1) baseSlug else "$baseSlug-$number" }
                            .first { it !in usedSlugs }
                        val projectId = UUID.randomUUID().toString()
                        val destination = File(app.filesDir, "workspaces/$projectId").apply { mkdirs() }
                        val copiedCount = copyTreeToDirectory(folderUri, destination)
                        val preliminary = Project(
                            id = projectId,
                            name = effectiveName,
                            description = "Imported from device storage",
                            language = "General",
                            slug = slug,
                            defaultBranch = defaultBranch.ifBlank { "main" },
                            autoCheckpoints = autoCheckpoints,
                            skillTemplate = skillTemplate,
                        )
                        val nestedRoot = detectNestedProjectRoot(preliminary)
                        val projectRoot = nestedRoot?.let { File(destination, it) } ?: destination
                        val metadata = detectImportedProjectMetadata(projectRoot)
                        val project = preliminary.copy(
                            description = metadata.first.ifBlank { "Local device repository" },
                            language = metadata.second.ifBlank { "General" },
                            rootPath = nestedRoot.orEmpty(),
                        )
                        project to copiedCount
                    }
                }
                result.onSuccess { (project, count) ->
                    val firstChat = ProjectChat(title = "New chat")
                    preferences.saveProjectChats(project.id, listOf(firstChat))
                    _state.update { current ->
                        current.copy(
                            projects = listOf(project) + current.projects,
                            projectImporting = false,
                            projectImportMessage = null,
                            toastMessage = "${project.name} created ($count files bound)",
                        )
                    }
                    preferences.saveProjects(_state.value.projects)
                    openProject(project)
                }.onFailure { error ->
                    _state.update {
                        it.copy(
                            projectImporting = false,
                            projectImportMessage = null,
                            toastMessage = "Project creation failed: ${error.message?.take(180) ?: "Unknown error"}",
                        )
                    }
                }
            }
            return
        }
        val baseSlug = projectSlug(name)
        val usedSlugs = _state.value.projects.mapTo(mutableSetOf()) { it.slug }
        val slug = generateSequence(1) { it + 1 }
            .map { number -> if (number == 1) baseSlug else "$baseSlug-$number" }
            .first { it !in usedSlugs }
        val project = Project(
            name = name.trim(),
            description = "Starter web project",
            language = "TypeScript",
            slug = slug,
            defaultBranch = defaultBranch.ifBlank { "main" },
            autoCheckpoints = autoCheckpoints,
            skillTemplate = skillTemplate,
        )

        val current = _state.value
        if (current.isRunning || current.projectTerminalRunning) {
            // A new project always opens fresh, even while another task
            // runs: openProject stashes the running chat, which keeps
            // running in the background; the user never lands back in
            // the old project.
            File(getApplication<Application>().filesDir, "workspaces/${project.id}").mkdirs()
            val firstChat = ProjectChat(title = "New chat")
            preferences.saveProjectChats(project.id, listOf(firstChat))
            val projects = listOf(project) + current.projects
            preferences.saveProjects(projects)
            _state.update { it.copy(projects = projects) }
            openProject(project)
            return
        }

        configureBridgeRoots(project.id, project.rootPath)
        val guestRoot = guestRootFor(project)
        // A fresh project has no git data; clear any previous project's.
        clearGitStudioState()
        _state.update {
            it.copy(
                projects = listOf(project) + it.projects,
                activeProject = project,
                workspaceVisible = true,
                messages = listOf(ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change.")),
                liveProcess = emptyList(),
                liveThinking = false,
                taskStartedAtMillis = null,
                taskFinishedAtMillis = null,
                changes = emptyList(),
                workspaceFiles = emptyList(),
                androidProjectDetected = false,
                filesLoading = true,
                projectTerminalLines = emptyList(),
                projectTerminalLiveOutput = "",
                projectTerminalRunning = false,
                projectTerminalCwd = guestRoot,
                projectTerminalCommand = null,
                projectTerminalDraft = null,
                pendingTerminalCommand = null,
                suggestedProjectRoot = null,
                previewReady = false,
                previewUrl = null,
            )
        }
        preferences.saveProjects(_state.value.projects)
        File(getApplication<Application>().filesDir, "workspaces/${project.id}").mkdirs()
        val firstChat = ProjectChat(title = "New chat")
        preferences.saveProjectChats(project.id, listOf(firstChat))
        _state.update { it.copy(projectChats = listOf(firstChat), activeChatId = firstChat.id) }
        refreshProjectFiles()
        refreshGitStudio()
    }

    // ---- Milestone 1: project lifecycle moved to ProjectsCoordinator. ----
    fun createQuickProject() {
        if (!com.codeair.mhe.model.canCreateProject(_state.value.onboardingComplete)) return
        projectsCoordinator.createQuickProject()
    }

    /** Home screen: start a quick project with the typed prompt already in
     * its composer (the share-prefill path applies it when the project opens). */
    fun startQuickProjectWithPrompt(prompt: String) {
        pendingShare = SharedContent(text = prompt, uriStrings = emptyList())
        createQuickProject()
    }

    /** Offline CI bundle (More → Offline CI): run the active project's
     * detected test command in the project terminal and record the run,
     * so step 3 reports a real check instead of a placeholder. Returns a
     * status line for the toast. */
    fun runOfflineChecks(): String {
        val dir = activeProjectWorkspaceRoot()
            ?: return "No project open."
        val command = detectPaletteBuildCommand(dir, true)
            ?: return "No test command detected for this project."
        preferences.offlineCheckCommand = command
        preferences.offlineCheckAtMillis = System.currentTimeMillis()
        preferences.offlineCheckRunning = true
        requestProjectTerminalCommand(command)
        return "Running $command in the project terminal."
    }

    /** Offline CI bundle: write the last recorded check run to
     * offline-ci-report.txt in the project and record it, so step 4 is a
     * real saved report. Returns a status line for the toast. */
    fun saveOfflineCheckReport(): String {
        val dir = activeProjectWorkspaceRoot()
            ?: return "No project open."
        val atMillis = preferences.offlineCheckAtMillis
        if (atMillis <= 0L) return "Run the offline checks first."
        val command = preferences.offlineCheckCommand.ifBlank { "tests" }
        val date = java.text.SimpleDateFormat("d MMM yyyy HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(atMillis))
        val text = "Offline CI report - $date\nProject: ${_state.value.activeProject?.name.orEmpty()}\n" +
            "Check command: $command\nStarted: $date\n"
        val written = runCatching {
            java.io.File(dir, "offline-ci-report.txt").writeText(text)
            true
        }.getOrDefault(false)
        if (!written) return "Could not save the report."
        preferences.offlineReportAtMillis = System.currentTimeMillis()
        return "Report saved to offline-ci-report.txt."
    }

    fun importZipProject(uri: Uri) {
        if (_state.value.projectImporting || _state.value.isRunning || _state.value.projectTerminalRunning) return
        _state.update { it.copy(projectImporting = true, projectImportMessage = "Reading project archive…") }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { extractImportedProject(uri) } }
            result.onSuccess { imported ->
                val project = imported.project
                val firstChat = ProjectChat(title = "New chat")
                preferences.saveProjectChats(project.id, listOf(firstChat))
                _state.update { current ->
                    current.copy(
                        projects = listOf(project) + current.projects,
                        projectImporting = false,
                        projectImportMessage = null,
                        toastMessage = "${project.name} imported successfully",
                    )
                }
                preferences.saveProjects(_state.value.projects)
                openProject(project)
                _state.update { it.copy(pendingAttachments = listOf(imported.sourceAttachment)) }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        projectImporting = false,
                        projectImportMessage = null,
                        toastMessage = "Import failed: ${error.message?.take(180) ?: "Invalid ZIP archive"}",
                    )
                }
            }
        }
    }

    private fun extractImportedProject(uri: Uri): ImportedZipProject {
        val app = getApplication<Application>()
        val resolver = app.contentResolver
        var archiveName = "Imported project.zip"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { index ->
                    archiveName = cursor.getString(index) ?: archiveName
                }
            }
        }
        val identity = generateQuickChatIdentity(_state.value.projects.mapTo(mutableSetOf()) { it.slug })
        val projectId = UUID.randomUUID().toString()
        val destination = File(app.filesDir, "workspaces/$projectId")
        destination.mkdirs()
        val destinationPath = destination.canonicalFile.toPath()
        val availableLimit = (destination.usableSpace * 8L / 10L).coerceAtMost(MAX_IMPORTED_PROJECT_BYTES)
        var extractedBytes = 0L
        var entries = 0
        try {
            val source = resolver.openInputStream(uri) ?: error("The selected ZIP could not be opened")
            source.buffered().use { input ->
                ZipInputStream(input).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        entries++
                        require(entries <= MAX_IMPORTED_ZIP_ENTRIES) { "The ZIP contains too many files" }
                        val entryName = entry.name.replace('\\', '/').trimStart('/')
                        require(entryName.isNotBlank() && '\u0000' !in entryName) { "The ZIP contains an invalid path" }
                        if (entryName.startsWith("__MACOSX/") || entryName.endsWith("/.DS_Store") || entryName == ".DS_Store") {
                            zip.closeEntry()
                            continue
                        }
                        val target = File(destination, entryName).canonicalFile
                        require(target.toPath().startsWith(destinationPath)) { "The ZIP contains an unsafe path" }
                        if (entry.isDirectory) {
                            target.mkdirs()
                        } else {
                            target.parentFile?.mkdirs()
                            target.outputStream().buffered().use { output ->
                                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                while (true) {
                                    val count = zip.read(buffer)
                                    if (count < 0) break
                                    extractedBytes += count
                                    require(extractedBytes <= availableLimit) { "The extracted project is too large for available storage" }
                                    output.write(buffer, 0, count)
                                }
                            }
                            if (entry.time > 0) target.setLastModified(entry.time)
                        }
                        zip.closeEntry()
                    }
                }
            }
            require(entries > 0 && destination.walkTopDown().any { it.isFile }) { "The ZIP does not contain project files" }
            val preliminary = Project(
                id = projectId,
                name = identity.displayName,
                description = "Imported project workspace",
                language = "General",
                slug = identity.slug,
                kind = ProjectKind.QUICK_PROJECT,
            )
            val nestedRoot = detectNestedProjectRoot(preliminary)
            val projectRoot = nestedRoot?.let { File(destination, it) } ?: destination
            val metadata = detectImportedProjectMetadata(projectRoot)
            val safeArchiveName = sanitizeAttachmentName(archiveName).let { name ->
                if (name.endsWith(".zip", ignoreCase = true)) name else "$name.zip"
            }
            val archiveFolder = File(projectRoot, ".pocketdev/imports").apply { mkdirs() }
            val archivedSource = File(archiveFolder, safeArchiveName)
            var sourceBytes = 0L
            resolver.openInputStream(uri)?.buffered()?.use { input ->
                archivedSource.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        sourceBytes += count
                        require(extractedBytes + sourceBytes <= availableLimit) { "The imported project is too large for available storage" }
                        output.write(buffer, 0, count)
                    }
                }
            } ?: error("The selected ZIP could not be preserved")
            val project = preliminary.copy(
                description = metadata.first,
                language = metadata.second,
                rootPath = nestedRoot.orEmpty(),
            )
            return ImportedZipProject(
                project = project,
                sourceAttachment = ChatAttachment(
                    displayName = archiveName.take(120),
                    relativePath = archivedSource.relativeTo(projectRoot).invariantSeparatorsPath,
                    mimeType = "application/zip",
                    sizeBytes = sourceBytes,
                ),
            )
        } catch (error: Throwable) {
            destination.deleteRecursively()
            throw error
        }
    }

    fun importFolderProject(uri: Uri) {
        if (_state.value.projectImporting || _state.value.isRunning || _state.value.projectTerminalRunning) return
        _state.update { it.copy(projectImporting = true, projectImportMessage = "Importing folder from device…") }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { copyFolderToWorkspace(uri) } }
            result.onSuccess { project ->
                val firstChat = ProjectChat(title = "New chat")
                preferences.saveProjectChats(project.id, listOf(firstChat))
                _state.update { current ->
                    current.copy(
                        projects = listOf(project) + current.projects,
                        projectImporting = false,
                        projectImportMessage = null,
                        toastMessage = "${project.name} imported from device storage",
                    )
                }
                preferences.saveProjects(_state.value.projects)
                openProject(project)
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        projectImporting = false,
                        projectImportMessage = null,
                        toastMessage = "Folder import failed: ${error.message?.take(180) ?: "Unknown error"}",
                    )
                }
            }
        }
    }

    private fun copyTreeToDirectory(treeUri: Uri, destinationDir: File): Int {
        val app = getApplication<Application>()
        runCatching {
            app.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        val documentFile = DocumentFile.fromTreeUri(app, treeUri)
            ?: error("Cannot access the selected device folder")
        var copiedCount = 0
        val maxFiles = 3000

        fun copyTree(doc: DocumentFile, targetDir: File) {
            targetDir.mkdirs()
            val files = doc.listFiles()
            for (f in files) {
                val name = f.name ?: continue
                if (name in setOf(".git", ".gradle", "build", "node_modules", ".idea", ".DS_Store", "__pycache__", ".next")) {
                    continue
                }
                val destFile = File(targetDir, name)
                if (f.isDirectory) {
                    copyTree(f, destFile)
                } else if (f.isFile) {
                    if (copiedCount++ > maxFiles) break
                    app.contentResolver.openInputStream(f.uri)?.use { inStream ->
                        destFile.outputStream().use { outStream ->
                            inStream.copyTo(outStream)
                        }
                    }
                }
            }
        }

        copyTree(documentFile, destinationDir)
        return copiedCount
    }

    private fun copyFolderToWorkspace(treeUri: Uri): Project {
        val app = getApplication<Application>()
        val documentFile = DocumentFile.fromTreeUri(app, treeUri)
            ?: error("Cannot access the selected device folder")
        val rawName = documentFile.name
        val folderName = if (rawName.isNullOrBlank()) "Device Project" else rawName.trim()
        val identity = generateQuickChatIdentity(_state.value.projects.mapTo(mutableSetOf()) { it.slug })
        val projectId = UUID.randomUUID().toString()
        val destination = File(app.filesDir, "workspaces/$projectId").apply { mkdirs() }

        copyTreeToDirectory(treeUri, destination)

        val preliminary = Project(
            id = projectId,
            name = folderName,
            description = "Imported from device storage",
            language = "General",
            slug = identity.slug,
            kind = ProjectKind.PROJECT,
        )
        val nestedRoot = detectNestedProjectRoot(preliminary)
        val projectRoot = nestedRoot?.let { File(destination, it) } ?: destination
        val metadata = detectImportedProjectMetadata(projectRoot)

        return preliminary.copy(
            description = metadata.first.ifBlank { "Local device repository" },
            language = metadata.second.ifBlank { "General" },
            rootPath = nestedRoot.orEmpty(),
        )
    }

    fun bindFolderToActiveProject(treeUri: Uri) {
        val current = _state.value
        val project = current.activeProject ?: return
        if (current.projectImporting || current.isRunning || current.projectTerminalRunning) {
            _state.update { it.copy(toastMessage = "Wait for active tasks to finish before binding a folder") }
            return
        }
        _state.update { it.copy(projectImporting = true, projectImportMessage = "Binding device folder to ${project.name}…") }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val app = getApplication<Application>()
                    val destination = File(app.filesDir, "workspaces/${project.id}").apply { mkdirs() }
                    val copiedCount = copyTreeToDirectory(treeUri, destination)
                    val nestedRoot = detectNestedProjectRoot(project)
                    val projectRoot = nestedRoot?.let { File(destination, it) } ?: destination
                    val metadata = detectImportedProjectMetadata(projectRoot)
                    val updated = project.copy(
                        description = if (project.description == "Starter web project") metadata.first.ifBlank { project.description } else project.description,
                        language = if (project.language == "TypeScript" && metadata.second != "TypeScript") metadata.second else project.language,
                        rootPath = nestedRoot.orEmpty(),
                        updatedAtMillis = System.currentTimeMillis(),
                    )
                    updated to copiedCount
                }
            }
            result.onSuccess { (updated, count) ->
                configureBridgeRoots(updated.id, updated.rootPath)
                val projects = _state.value.projects.map { if (it.id == updated.id) updated else it }
                preferences.saveProjects(projects)
                val guestRoot = guestRootFor(updated)
                _state.update { state ->
                    state.copy(
                        projects = projects,
                        activeProject = updated,
                        projectImporting = false,
                        projectImportMessage = null,
                        projectTerminalCwd = guestRoot,
                        toastMessage = "Bound folder to ${updated.name} ($count files copied)",
                    )
                }
                refreshProjectFiles()
            }.onFailure { error ->
                _state.update { state ->
                    state.copy(
                        projectImporting = false,
                        projectImportMessage = null,
                        toastMessage = "Failed to bind folder: ${error.message?.take(180) ?: "Unknown error"}",
                    )
                }
            }
        }
    }

    fun setProjectRootDirectory(relativePath: String) {
        val current = _state.value
        val project = current.activeProject ?: return
        if (current.isRunning || current.projectTerminalRunning) return
        val normalized = relativePath.trim().removePrefix("/").removeSuffix("/")
        val base = File(getApplication<Application>().filesDir, "workspaces/${project.id}")
        val target = if (normalized.isBlank()) base else File(base, normalized)
        if (!target.isDirectory || !target.canonicalFile.toPath().startsWith(base.canonicalFile.toPath())) {
            _state.update { it.copy(toastMessage = "Invalid directory path") }
            return
        }
        val updated = project.copy(rootPath = normalized, updatedAtMillis = System.currentTimeMillis())
        configureBridgeRoots(updated.id, updated.rootPath)
        val projects = current.projects.map { if (it.id == updated.id) updated else it }
        val guestRoot = guestRootFor(updated)
        preferences.saveProjects(projects)
        terminalCoordinator.saveProjectTerminal(updated.id, guestRoot, current.projectTerminalLines)
        _state.update {
            it.copy(
                projects = projects,
                activeProject = updated,
                suggestedProjectRoot = null,
                projectTerminalCwd = guestRoot,
                changes = emptyList(),
                toastMessage = if (normalized.isBlank()) "Workspace root is now the project root" else "$normalized is now the project working directory",
            )
        }
        refreshProjectFiles()
    }

    // ---- Milestone 1: repository clone moved to GitHubAuthCoordinator. ----
    private fun detectImportedProjectMetadata(root: File): Pair<String, String> {
        val names = root.walkTopDown().maxDepth(3).filter(File::isFile).map { it.name.lowercase() }.toSet()
        return when {
            names.any { it == "settings.gradle.kts" || it == "build.gradle.kts" } -> "Imported Gradle project" to "Kotlin"
            names.any { it == "settings.gradle" || it == "build.gradle" } -> "Imported Gradle project" to "Java"
            "package.json" in names && names.any { it == "tsconfig.json" || it.endsWith(".ts") || it.endsWith(".tsx") } -> "Imported web project" to "TypeScript"
            "package.json" in names -> "Imported web project" to "JavaScript"
            names.any { it == "pyproject.toml" || it == "requirements.txt" || it.endsWith(".py") } -> "Imported Python project" to "Python"
            names.any { it == "cargo.toml" || it.endsWith(".rs") } -> "Imported Rust project" to "Rust"
            names.any { it == "go.mod" || it.endsWith(".go") } -> "Imported Go project" to "Go"
            else -> "Imported ZIP project" to "General"
        }
    }

    fun clonePublicGitRepository(url: String) =
        gitHubAuthCoordinator.clonePublicGitRepository(url)

    fun cloneGitHubRepository(repository: GitHubRepository) =
        gitHubAuthCoordinator.cloneGitHubRepository(repository)

    /** Remembers the New-project dialog's branch + auto-checkpoints for the next GitHub clone. */
    fun startGitHubImportWithOptions(defaultBranch: String, autoCheckpoints: Boolean) {
        _state.update {
            it.copy(
                pendingCloneBranch = defaultBranch.ifBlank { "main" },
                pendingCloneAutoCheckpoints = autoCheckpoints,
            )
        }
    }

    /** Direct GitHub import (§6.6): clone [branch] with the push-link toggle applied. */
    fun cloneGitHubRepository(repository: GitHubRepository, branch: String, linkFuturePushes: Boolean) =
        gitHubAuthCoordinator.cloneGitHubRepository(repository, branch, linkFuturePushes)

    /** Branches of a repo for the import branch picker (§6.6); empty when GitHub cannot be reached. */
    suspend fun gitHubRepoBranches(repoFullName: String): List<String> =
        withContext(Dispatchers.IO) { gitHubAuthCoordinator.repoBranches(repoFullName) }

    /** Real import size + file count for the import preview (§6.6); null when GitHub cannot be reached. */
    suspend fun gitHubRepoImportPreview(repoFullName: String, branch: String): RepoImportPreview? =
        withContext(Dispatchers.IO) { gitHubAuthCoordinator.repoImportPreview(repoFullName, branch) }

    fun cancelGitClone() = gitHubAuthCoordinator.cancelGitClone()
    // ---- Milestone 1: GitHub auth moved to GitHubAuthCoordinator. ----
    fun startGitHubLogin() =
        gitHubAuthCoordinator.startGitHubLogin()

    fun generateNewGitHubCode() =
        gitHubAuthCoordinator.generateNewGitHubCode()

    fun refreshGitHubRepositories() =
        gitHubAuthCoordinator.refreshGitHubRepositories()

    fun disconnectGitHub() =
        gitHubAuthCoordinator.disconnectGitHub()

    suspend fun refreshGitHubConnection() =
        gitHubAuthCoordinator.refreshGitHubConnection()
    fun renameProject(projectId: String, newName: String) =
        projectsCoordinator.renameProject(projectId, newName)

    fun deleteProject(projectId: String) {
        val project = _state.value.projects.firstOrNull { it.id == projectId } ?: return
        val runningHere = if (_state.value.activeProject?.id == projectId) {
            _state.value.isRunning
        } else {
            projectSessionStates.value[projectId]?.isRunning == true
        }
        if (_state.value.activeProject?.id == projectId || runningHere || _state.value.projectTerminalRunning) return
        projectBridgePool.release(projectId)
        projectSessionStates.update { it - projectId }
        _state.update { current -> current.copy(projects = current.projects.filterNot { it.id == projectId }) }
        preferences.saveProjects(_state.value.projects)
        viewModelScope.launch(Dispatchers.IO) {
            val filesDir = getApplication<Application>().filesDir
            // Delete every per-project store, not just the workspace:
            // checkpoints (snapshots + latest baseline), the search index,
            // project memory, and any external backup mirror. Otherwise a
            // deleted project's contents (including .env files) stay
            // recoverable and restorable. Symlink-safe: a nested symlink
            // is removed as a link, never traversed.
            deleteTreeWithoutFollowingSymlinks(File(filesDir, "workspaces/${project.id}"))
            deleteTreeWithoutFollowingSymlinks(File(filesDir, "checkpoints/${project.id}"))
            File(filesDir, "indexes/${project.id}.json").delete()
            File(filesDir, "project_memory/${project.id}.json").delete()
            val externalBackups = getApplication<Application>().getExternalFilesDir("backups")
                ?: File(filesDir, "backups")
            deleteTreeWithoutFollowingSymlinks(File(externalBackups, "workspaces_mirror/${project.id}"))
            deleteTreeWithoutFollowingSymlinks(File(filesDir, "backups/workspaces_mirror/${project.id}"))
            terminalCoordinator.deleteTerminalHistory(project.id)
            preferences.deleteProjectChats(project.id)
        }
    }

    private fun detectNestedProjectRoot(project: Project): String? {
        val base = File(getApplication<Application>().filesDir, "workspaces/${project.id}")
        if (!base.isDirectory) return null
        val visible = base.listFiles().orEmpty().filterNot { file ->
            file.name == ".claude" || file.name == ".claude.json"
        }
        val onlyDirectory = visible.singleOrNull()?.takeIf(File::isDirectory) ?: return null
        val containsProjectFiles = onlyDirectory.walkTopDown()
            .maxDepth(2)
            .any { it.isFile && it.name !in setOf(".DS_Store", ".claude.json") }
        return onlyDirectory.name.takeIf { containsProjectFiles && !it.contains("..") }
    }

    fun useSuggestedProjectRoot() {
        val current = _state.value
        val project = current.activeProject ?: return
        val root = current.suggestedProjectRoot ?: return
        if (current.isRunning || current.projectTerminalRunning) return
        val updated = project.copy(rootPath = root)
        configureBridgeRoots(updated.id, updated.rootPath)
        projectBridgePool.configureRoot(updated.id, updated.rootPath)
        val projects = current.projects.map { if (it.id == updated.id) updated else it }
        val guestRoot = guestRootFor(updated)
        preferences.saveProjects(projects)
        terminalCoordinator.saveProjectTerminal(updated.id, guestRoot, current.projectTerminalLines)
        _state.update {
            it.copy(
                projects = projects,
                activeProject = updated,
                suggestedProjectRoot = null,
                projectTerminalCwd = guestRoot,
                changes = emptyList(),
                toastMessage = "$root is now the project root",
            )
        }
        refreshProjectFiles()
    }

    fun exportActiveProject(uri: Uri) {
        val current = _state.value
        val project = current.activeProject ?: return
        if (current.isRunning || current.projectTerminalRunning) {
            _state.update { it.copy(toastMessage = "Stop the running task before exporting") }
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val root = projectWorkspaceRoot(project)
                    val rootPath = root.canonicalFile.toPath()
                    // Count secret files up front so the success message can
                    // say they were left out, instead of silently dropping
                    // files the user may have expected in the zip.
                    val excludedSecretCount = root.walkTopDown()
                        .filter { it.isFile && !Files.isSymbolicLink(it.toPath()) }
                        .count { isExportSecretFile(it.relativeTo(root).invariantSeparatorsPath) }
                    val output = getApplication<Application>().contentResolver.openOutputStream(uri)
                        ?: error("The selected location could not be opened")
                    output.buffered().use { stream ->
                        ZipOutputStream(stream).use { zip ->
                            zip.putNextEntry(ZipEntry("${project.slug}/"))
                            zip.closeEntry()
                            root.walkTopDown()
                                .onEnter { directory ->
                                    if (directory == root) {
                                        true
                                    } else {
                                        val relative = directory.relativeTo(root).invariantSeparatorsPath
                                        !isExportExcludedPath(relative) &&
                                            !Files.isSymbolicLink(directory.toPath()) &&
                                            runCatching { directory.canonicalFile.toPath().startsWith(rootPath) }.getOrDefault(false)
                                    }
                                }
                                .drop(1)
                                .filter { file ->
                                    !Files.isSymbolicLink(file.toPath()) &&
                                        runCatching { file.canonicalFile.toPath().startsWith(rootPath) }.getOrDefault(false) &&
                                        !isExportExcludedPath(file.relativeTo(root).invariantSeparatorsPath)
                                }
                                .forEach { file ->
                                    val relative = file.relativeTo(root).invariantSeparatorsPath
                                    val entryName = "${project.slug}/$relative" + if (file.isDirectory) "/" else ""
                                    zip.putNextEntry(ZipEntry(entryName).apply { time = file.lastModified() })
                                    if (file.isFile) file.inputStream().buffered().use { it.copyTo(zip) }
                                    zip.closeEntry()
                                }
                        }
                    }
                    excludedSecretCount
                }
            }
            _state.update {
                it.copy(
                    toastMessage = result.fold(
                        onSuccess = { excludedSecretCount ->
                            "${project.slug}.zip exported" + if (excludedSecretCount > 0) {
                                " ($excludedSecretCount secret files left out)"
                            } else {
                                ""
                            }
                        },
                        onFailure = { error -> "Export failed: ${error.message ?: "Unknown error"}" },
                    ),
                )
            }
        }
    }

    fun setExecutionMode(mode: ExecutionMode) {
        preferences.executionMode = mode.name
        _state.update { it.copy(executionMode = mode) }
    }

    fun toggleScratchpadExpanded() {
        _state.update { it.copy(scratchpadExpanded = !it.scratchpadExpanded) }
    }

    fun addRoadmapComment(roadmapId: String, text: String, stepId: String? = null) {
        if (text.isBlank()) return
        val comment = RoadmapComment(
            id = UUID.randomUUID().toString(),
            author = "User",
            text = text.trim(),
            timestampMillis = System.currentTimeMillis(),
            stepId = stepId,
        )
        _state.update { current ->
            val updatedMessages = current.messages.map { msg ->
                if (msg.roadmap?.id == roadmapId) {
                    msg.copy(roadmap = msg.roadmap.copy(comments = msg.roadmap.comments + comment))
                } else {
                    msg
                }
            }
            val updatedActive = if (current.activeRoadmap?.id == roadmapId) {
                current.activeRoadmap.copy(comments = current.activeRoadmap.comments + comment)
            } else {
                current.activeRoadmap
            }
            current.copy(
                messages = updatedMessages,
                activeRoadmap = updatedActive,
            )
        }
        persistMessages()
    }

    fun approveAndBuildRoadmap(roadmap: ActiveRoadmap, additionalInstructions: String? = null) {
        val approved = roadmap.copy(isApproved = true)
        _state.update { current ->
            val updatedMessages = current.messages.map { msg ->
                if (msg.roadmap?.id == roadmap.id) {
                    msg.copy(roadmap = approved)
                } else {
                    msg
                }
            }
            current.copy(
                messages = updatedMessages,
                activeRoadmap = approved,
            )
        }
        persistMessages()

        val prompt = buildString {
            appendLine("<execution_mode name=\"UNIFIED_BUILD\">")
            appendLine("The user has APPROVED the roadmap and requested to begin building.")
            appendLine("Roadmap Title: ${roadmap.title}")
            if (roadmap.summary.isNotBlank()) {
                appendLine("Summary: ${roadmap.summary}")
            }
            appendLine("Approved Steps to execute:")
            roadmap.steps.forEachIndexed { idx, step ->
                appendLine("${idx + 1}. [ ] ${step.title}")
                if (step.description.isNotBlank()) {
                    appendLine("   Details: ${step.description}")
                }
                if (step.filesAffected.isNotEmpty()) {
                    appendLine("   Files: ${step.filesAffected.joinToString(", ")}")
                }
            }
            val allComments = roadmap.comments + (additionalInstructions?.takeIf(String::isNotBlank)?.let {
                listOf(RoadmapComment(text = it))
            } ?: emptyList())
            if (allComments.isNotEmpty()) {
                appendLine()
                appendLine("User Guidance & Instructions to strictly follow:")
                allComments.forEach { c ->
                    appendLine("- [${c.author}]: ${c.text}")
                }
            }
            appendLine("Start building now end-to-end. Implement code changes, build, verify, and complete all steps.")
            appendLine("Once finished, report verification details and conclude directly. Do NOT output a new roadmap or ask the user to Approve & Build again.")
            appendLine("</execution_mode>")
        }

        sendPrompt(prompt)
    }

    fun ensureMessageRoadmap(messageId: String) {
        val current = _state.value
        val message = current.messages.firstOrNull { it.id == messageId } ?: return
        if (message.fromUser || message.roadmap != null || message.workItems.isNotEmpty()) return
        // Late-button fix (2026-10-24): the roadmap buttons used to appear only at
        // SessionCompleted, minutes after the roadmap text itself was fully visible,
        // because parsing was refused for the whole streaming lifetime of the message.
        // See RoadmapParser.isRoadmapTextComplete for the completeness signal.
        val isStreaming = message.id == current.streamingMessageId
        val roadmapComplete = RoadmapParser.isRoadmapTextComplete(message.text)
        if ((isStreaming && !roadmapComplete) || message.text.isBlank() || message.text.length > 30000) return
        if (current.lastTaskOutcome != null) return
        val messageIndex = current.messages.indexOfFirst { it.id == messageId }
        if (messageIndex < 0 || RoadmapParser.segmentHasTerminalRoadmap(current.messages, messageIndex)) return
        val attemptKey = message.id + ":" + message.text.hashCode()
        if (roadmapParseAttempts.size > 4000) roadmapParseAttempts.clear()
        if (!roadmapParseAttempts.add(attemptKey)) return
        val parsed = agentChatController.roadmapForMessage(message.text, current.executionMode) ?: return
        _state.update { state ->
            val target = state.messages.firstOrNull { it.id == messageId } ?: return@update state
            if (target.roadmap != null || target.text != message.text) return@update state
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == messageId) msg.copy(roadmap = parsed) else msg
                },
            )
        }
        persistMessages()
    }

    fun dismissTaskOutcome() {
        // Acknowledge EVERY identity key of the completion event currently on
        // display (stored outcome, finish timestamp, latched live snapshot)
        // and persist them. The banner is derived from state on every
        // recomposition, and the orchestrator snapshot stays latched at its
        // terminal state after a task finishes — clearing only the outcome
        // (the v3.4.9 behaviour) let the same event resurface through the
        // live snapshot forever. With all keys acknowledged and persisted,
        // the event can never render again for this finished task.
        val current = _state.value
        val eventKeys = completionEventKeys(
            current.orchestratorSnapshot,
            current.lastTaskOutcome,
            current.taskFinishedAtMillis,
        )
        if (eventKeys.isNotEmpty()) {
            val acknowledged = (current.acknowledgedBannerEventKeys + eventKeys).toSet()
            preferences.acknowledgedBannerEventKeys = acknowledged
            _state.update { it.copy(lastTaskOutcome = null, acknowledgedBannerEventKeys = acknowledged) }
        } else {
            _state.update { it.copy(lastTaskOutcome = null) }
        }
        val projectId = _state.value.activeProject?.id ?: return
        projectSessionStates.update { states ->
            val slice = states[projectId] ?: return@update states
            if (slice.lastTaskOutcome == null) states else states + (projectId to slice.copy(lastTaskOutcome = null))
        }
    }

    fun rollbackToBaseline(): Boolean {
        val proj = state.value.activeProject ?: return false
        val workspaceDir = File(getApplication<Application>().filesDir, "projects/${proj.id}")
        val success = agentOrchestrator.rollbackToBaseline(workspaceDir)
        if (success) {
            _state.update { it.copy(toastMessage = "Rolled back workspace to pre-task baseline") }
            refreshProjectFiles()
        } else {
            _state.update { it.copy(toastMessage = "Rollback failed: No baseline checkpoint available") }
        }
        return success
    }

    private fun deriveScratchpadItems(
        roadmap: ActiveRoadmap?,
        liveProcess: List<ActivityItem>,
        isRunning: Boolean,
    ): List<ScratchpadItem> = agentChatController.deriveScratchpadItems(roadmap, liveProcess, isRunning)

    /** Opens the project and starts a fresh chat inside it ("New chat" menu item). */
    fun openProjectNewChat(project: Project) {
        openProject(project)
        createChat()
    }


    fun createChat() {
        val current = _state.value
        val project = current.activeProject ?: return
        val chat = ProjectChat()
        val chats = listOf(chat) + current.projectChats
        preferences.saveProjectChats(project.id, chats)

        // No running guard: the outgoing chat is stashed (its task keeps
        // running in the background) and the new chat opens immediately.
        persistMessages()
        stashActiveChat()
        preferences.setLastActiveChatId(project.id, chat.id)
        _state.update {
            it.copy(
                projectChats = chats,
                activeChatId = chat.id,
                messages = listOf(ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change.")),
                activeRoadmap = null,
                scratchpadItems = emptyList(),
                liveProcess = emptyList(),
                liveThinking = false,
                taskStartedAtMillis = null,
                taskFinishedAtMillis = null,
                pendingApproval = null,
                pendingAttachments = emptyList(),
                queuedPrompts = emptyList(),
            )
        }
    }

    fun switchChat(chatId: String) {
        val current = _state.value
        val project = current.activeProject ?: return
        if (current.activeChatId == chatId) return
        val chat = current.projectChats.firstOrNull { it.id == chatId } ?: return
        persistMessages()
        stashActiveChat()
        preferences.setLastActiveChatId(project.id, chat.id)
        // A stashed chat keeps its live running state; restoring it shows
        // the background task's progress instead of a stale disk transcript.
        chatLiveStash[chatId]?.let { stash ->
            _state.update {
                applyChatSliceToState(it, stash, chatId).copy(pendingAttachments = emptyList())
            }
            // P1 backstop: if this chat's task finished while the user was
            // away (or the app died mid-drain), a waiting prompt starts now.
            drainNextQueuedPrompt(project.id, chatId)
            return
        }
        val saved = dropActiveSessionInterruptedRow(preferences.loadMessages(project.id, chat.id))
        val msgs = saved.ifEmpty { listOf(ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change.")) }
        val loadedRoadmap = msgs.mapNotNull { it.roadmap }.lastOrNull()
        val loadedScratchpad = deriveScratchpadItems(loadedRoadmap, emptyList(), false)
        _state.update {
            it.copy(
                activeChatId = chat.id,
                messages = msgs,
                activeRoadmap = loadedRoadmap,
                scratchpadItems = loadedScratchpad,
                liveProcess = emptyList(),
                liveThinking = false,
                taskStartedAtMillis = null,
                taskFinishedAtMillis = null,
                pendingApproval = null,
                pendingAttachments = emptyList(),
                queuedPrompts = preferences.loadQueuedPrompts(project.id, chat.id),
            )
        }
        drainNextQueuedPrompt(project.id, chat.id)
    }

    fun renameChat(chatId: String, newTitle: String) {
        val project = _state.value.activeProject ?: return
        val trimmed = newTitle.trim()
        if (trimmed.isBlank()) return
        preferences.renameProjectChat(project.id, chatId, trimmed)
        _state.update { current ->
            val updatedChats = current.projectChats.map {
                if (it.id == chatId) it.copy(title = trimmed) else it
            }
            current.copy(projectChats = updatedChats)
        }
    }

    /** Papa order 2 Jan 2027: long press a Recent title to rename it.
     * Updates the session record and the project chat title, both persisted. */
    fun renameRecentChat(session: com.codeair.mhe.session.PersistedAgentSession, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isBlank()) return
        agentSessionController.renameSession(session.sessionId, trimmed)
        if (session.chatId.isNotBlank()) {
            preferences.renameProjectChat(session.projectId, session.chatId, trimmed)
        }
        _state.update { current ->
            current.copy(
                sessionHistory = current.sessionHistory.map {
                    if (it.sessionId == session.sessionId) it.copy(displayTitle = trimmed) else it
                },
                projectChats = if (current.activeProject?.id == session.projectId) {
                    current.projectChats.map { if (it.id == session.chatId) it.copy(title = trimmed) else it }
                } else current.projectChats,
                readOnlyProjectChats = if (current.readOnlyProject?.id == session.projectId) {
                    current.readOnlyProjectChats.map { if (it.id == session.chatId) it.copy(title = trimmed) else it }
                } else current.readOnlyProjectChats,
            )
        }
    }

    /** Chat management: pin or unpin a chat from Recents long press.
     * Flags persist on the session records and the project chat. */
    fun setRecentChatPinned(session: com.codeair.mhe.session.PersistedAgentSession, pinned: Boolean) {
        agentSessionController.setChatFlags(session, pinned = pinned)
        if (session.chatId.isNotBlank()) {
            preferences.setProjectChatFlags(session.projectId, session.chatId, pinned = pinned)
        }
        _state.update { current ->
            fun matches(s: com.codeair.mhe.session.PersistedAgentSession): Boolean =
                if (session.chatId.isBlank()) s.sessionId == session.sessionId
                else s.projectId == session.projectId && s.chatId == session.chatId
            current.copy(
                sessionHistory = current.sessionHistory.map {
                    if (matches(it)) it.copy(pinned = pinned) else it
                },
                projectChats = current.projectChats.map {
                    if (current.activeProject?.id == session.projectId && it.id == session.chatId) {
                        it.copy(pinned = pinned)
                    } else it
                },
                readOnlyProjectChats = current.readOnlyProjectChats.map {
                    if (current.readOnlyProject?.id == session.projectId && it.id == session.chatId) {
                        it.copy(pinned = pinned)
                    } else it
                },
            )
        }
        showToast(if (pinned) "Chat pinned" else "Chat unpinned")
    }

    /** Chat management: archive or unarchive a chat from Recents long
     * press. Archived chats leave Recents and the chat switcher, stay
     * fully stored, and search still finds them. The open chat is
     * never yanked away; archiving it only hides it from the lists. */
    fun setRecentChatArchived(session: com.codeair.mhe.session.PersistedAgentSession, archived: Boolean) {
        agentSessionController.setChatFlags(session, archived = archived)
        if (session.chatId.isNotBlank()) {
            preferences.setProjectChatFlags(session.projectId, session.chatId, archived = archived)
        }
        _state.update { current ->
            fun matches(s: com.codeair.mhe.session.PersistedAgentSession): Boolean =
                if (session.chatId.isBlank()) s.sessionId == session.sessionId
                else s.projectId == session.projectId && s.chatId == session.chatId
            current.copy(
                sessionHistory = current.sessionHistory.map {
                    if (matches(it)) it.copy(archived = archived) else it
                },
                projectChats = current.projectChats.map {
                    if (current.activeProject?.id == session.projectId && it.id == session.chatId) {
                        it.copy(archived = archived)
                    } else it
                },
                readOnlyProjectChats = current.readOnlyProjectChats.map {
                    if (current.readOnlyProject?.id == session.projectId && it.id == session.chatId) {
                        it.copy(archived = archived)
                    } else it
                },
            )
        }
        showToast(if (archived) "Chat archived" else "Chat unarchived")
    }

    /**
     * Full transcript search over Recents, archived chats included.
     * Loads each distinct chat transcript once, off the main thread.
     * The open chat is searched from live state so a word typed a
     * moment ago is found before the next disk write.
     */
    suspend fun searchRecentChats(
        query: String,
    ): List<com.codeair.mhe.session.RecentChatHit> = withContext(Dispatchers.IO) {
        val sessions = _state.value.sessionHistory
        if (query.isBlank()) {
            return@withContext com.codeair.mhe.session.visibleRecents(sessions)
        }
        val transcripts = mutableMapOf<String, List<ChatMessage>>()
        sessions.forEach { session ->
            if (session.chatId.isBlank()) return@forEach
            val key = com.codeair.mhe.session.transcriptKey(session.projectId, session.chatId)
            if (key in transcripts) return@forEach
            val current = _state.value
            transcripts[key] = if (
                current.activeProject?.id == session.projectId &&
                current.activeChatId == session.chatId
            ) {
                current.messages
            } else {
                preferences.loadMessages(session.projectId, session.chatId)
            }
        }
        com.codeair.mhe.session.searchRecents(sessions, query, transcripts)
    }

    /** Real transcript for share/export. The open chat exports from
     * live state; any other chat from its stored messages. A session
     * without a chat exports its prompt and summary, nothing invented. */
    fun exportTextForRecent(session: com.codeair.mhe.session.PersistedAgentSession): String {
        val current = _state.value
        val messages = when {
            session.chatId.isBlank() -> listOfNotNull(
                session.initialPrompt.takeIf { it.isNotBlank() }
                    ?.let { ChatMessage(fromUser = true, text = it) },
                session.summary?.takeIf { it.isNotBlank() }
                    ?.let { ChatMessage(fromUser = false, text = it) },
            )
            current.activeProject?.id == session.projectId &&
                current.activeChatId == session.chatId -> current.messages
            else -> preferences.loadMessages(session.projectId, session.chatId)
        }
        return com.codeair.mhe.session.exportChatText(
            title = session.recentTitle,
            projectTitle = session.projectTitle,
            messages = messages,
        )
    }

    /** Shares the chat as a markdown file through the system chooser.
     * Staged under the existing FileProvider shared/open root, so no
     * storage permission is asked. */
    fun shareRecentChat(session: com.codeair.mhe.session.PersistedAgentSession) {
        runCatching {
            val app = getApplication<Application>()
            val dir = SharedExport.openDir(app.filesDir)
            val file = File(
                dir,
                com.codeair.mhe.session.exportChatFileName(session.recentTitle),
            )
            file.writeText(exportTextForRecent(session))
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/markdown"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, session.recentTitle)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, "Share chat").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(chooser)
        }.onFailure { error ->
            showToast(error.message ?: "Could not share this chat")
        }
    }

    /** Papa order 2 Jan 2027: long press a Recent title to delete the
     * conversation. Deletes session record, chat transcript and chat entry.
     * A running chat is never deleted. If the open chat is deleted, the
     * next chat opens, or a fresh chat when it was the only one. */
    fun deleteRecentChat(session: com.codeair.mhe.session.PersistedAgentSession) {
        val current = _state.value
        val isActiveProject = current.activeProject?.id == session.projectId
        val isActiveChat = isActiveProject && current.activeChatId == session.chatId
        val targetRunning = when {
            session.chatId.isBlank() -> false
            isActiveChat -> current.isRunning
            else -> chatLiveStash[session.chatId]?.isRunning == true
        }
        if (targetRunning) {
            showToast("Chat is running, stop it first")
            return
        }
        agentSessionController.deleteSession(session.sessionId)
        if (session.chatId.isNotBlank()) {
            chatLiveStash.remove(session.chatId)
            preferences.deleteProjectChat(session.projectId, session.chatId)
        }
        val remaining = if (session.chatId.isNotBlank()) {
            preferences.loadProjectChats(session.projectId)
        } else emptyList()
        _state.update { state ->
            state.copy(sessionHistory = state.sessionHistory.filterNot { it.sessionId == session.sessionId })
        }
        if (!isActiveProject) return
        if (!isActiveChat) {
            _state.update { it.copy(projectChats = remaining) }
            return
        }
        val nextChat = remaining.firstOrNull() ?: ProjectChat(title = "New chat").also { fresh ->
            preferences.saveProjectChats(session.projectId, listOf(fresh))
        }
        val chatsNow = preferences.loadProjectChats(session.projectId)
        preferences.setLastActiveChatId(session.projectId, nextChat.id)
        chatLiveStash[nextChat.id]?.let { stash ->
            _state.update {
                applyChatSliceToState(it, stash, nextChat.id).copy(
                    projectChats = chatsNow,
                    pendingAttachments = emptyList(),
                )
            }
            return
        }
        val saved = dropActiveSessionInterruptedRow(preferences.loadMessages(session.projectId, nextChat.id))
        val msgs = saved.ifEmpty { listOf(ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change.")) }
        val loadedRoadmap = msgs.mapNotNull { it.roadmap }.lastOrNull()
        _state.update {
            it.copy(
                projectChats = chatsNow,
                activeChatId = nextChat.id,
                messages = msgs,
                activeRoadmap = loadedRoadmap,
                scratchpadItems = deriveScratchpadItems(loadedRoadmap, emptyList(), false),
                liveProcess = emptyList(),
                liveThinking = false,
                taskStartedAtMillis = null,
                taskFinishedAtMillis = null,
                pendingApproval = null,
                pendingAttachments = emptyList(),
                queuedPrompts = preferences.loadQueuedPrompts(session.projectId, nextChat.id),
            )
        }
    }

    fun deleteChat(chatId: String) {
        val project = _state.value.activeProject ?: return
        if (_state.value.projectChats.size <= 1) return
        // Only the TARGET chat being running blocks deletion; other chats'
        // tasks keep running untouched.
        val targetRunning = if (_state.value.activeChatId == chatId) _state.value.isRunning
            else chatLiveStash[chatId]?.isRunning == true
        if (targetRunning) return
        chatLiveStash.remove(chatId)
        preferences.deleteProjectChat(project.id, chatId)
        val remainingChats = preferences.loadProjectChats(project.id)
        if (_state.value.activeChatId == chatId) {
            val nextChat = remainingChats.firstOrNull() ?: return
            preferences.setLastActiveChatId(project.id, nextChat.id)
            chatLiveStash[nextChat.id]?.let { stash ->
                _state.update {
                    applyChatSliceToState(it, stash, nextChat.id).copy(
                        projectChats = remainingChats,
                        pendingAttachments = emptyList(),
                    )
                }
                return
            }
            val saved = dropActiveSessionInterruptedRow(preferences.loadMessages(project.id, nextChat.id))
            val msgs = saved.ifEmpty { listOf(ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change.")) }
            val loadedRoadmap = msgs.mapNotNull { it.roadmap }.lastOrNull()
            val loadedScratchpad = deriveScratchpadItems(loadedRoadmap, emptyList(), false)
            _state.update {
                it.copy(
                    projectChats = remainingChats,
                    activeChatId = nextChat.id,
                    messages = msgs,
                    activeRoadmap = loadedRoadmap,
                    scratchpadItems = loadedScratchpad,
                    queuedPrompts = preferences.loadQueuedPrompts(project.id, nextChat.id),
                )
            }
        } else {
            _state.update { it.copy(projectChats = remainingChats) }
        }
    }

    fun refreshProjectFiles() {
        val project = _state.value.activeProject ?: return
        _state.update { it.copy(filesLoading = true, filesError = null) }
        viewModelScope.launch {
            // Medium: a load failure used to kill this coroutine with no
            // catch — filesLoading stayed true forever (endless spinner)
            // and the failure looked exactly like an empty project.
            runCatching {
                withContext(Dispatchers.IO) {
                    Triple(
                        readWorkspace(project),
                        if (project.rootPath.isBlank()) detectNestedProjectRoot(project) else null,
                        findAndroidGradleProjectRoot(projectWorkspaceRoot(project)) != null,
                    )
                }
            }.onSuccess { (entries, suggestedRoot, androidProjectDetected) ->
                if (_state.value.activeProject?.id == project.id) {
                    _state.update {
                        it.copy(
                            workspaceFiles = entries,
                            filesLoading = false,
                            filesError = null,
                            suggestedProjectRoot = suggestedRoot,
                            androidProjectDetected = androidProjectDetected,
                        )
                    }
                }
            }.onFailure { error ->
                if (_state.value.activeProject?.id == project.id) {
                    _state.update {
                        it.copy(
                            filesLoading = false,
                            filesError = error.message?.take(200) ?: "Could not load project files",
                        )
                    }
                }
            }
        }
    }

    // ---- Milestone 1: editor state machine moved to EditorCoordinator. ----
    fun openFile(entry: WorkspaceEntry) =
        editorCoordinator.openFile(entry)

    // Phase 3 — deep links: [line] is the 1-based #L line from a chat or
    // stack-trace link; null opens at the top, as before.
    fun openFileByPath(path: String, line: Int? = null) =
        editorCoordinator.openFileByPath(path, line)

    fun selectEditorTab(path: String) =
        editorCoordinator.selectEditorTab(path)

    fun closeEditorTab(path: String) =
        editorCoordinator.closeEditorTab(path)

    fun closeOtherEditorTabs(keepPath: String) =
        editorCoordinator.closeOtherEditorTabs(keepPath)

    fun closeAllEditorTabs() =
        editorCoordinator.closeAllEditorTabs()

    // Milestone 2 — dirty-buffer tracking and rename workflow delegates.
    fun onEditorContentChanged(path: String, content: String) =
        editorCoordinator.onBufferContentChanged(path, content)

    fun onEditorViewStateChanged(path: String, viewState: com.codeair.mhe.editor.EditorViewState) =
        editorCoordinator.onBufferViewStateChanged(path, viewState)

    fun onEditorSplitStateChanged(splitState: com.codeair.mhe.editor.EditorSplitState) =
        editorCoordinator.onSplitStateChanged(splitState)

    suspend fun undoLastRename(): Boolean = editorCoordinator.undoLastRename()

    fun closeFile() =
        editorCoordinator.closeFile()

    /**
     * QA H1: returns true only when the file was actually created, so callers
     * (Command Palette new-file dialog) can report success honestly.
     */
    fun createFile(relativePath: String, initialContent: String = ""): Boolean {
        val project = _state.value.activeProject ?: return false
        val root = projectWorkspaceRoot(project)
        val result = fileOperationsController.createFile(root, relativePath, initialContent)
        if (result.isSuccess) {
            refreshProjectFiles()
            openFileByPath(relativePath)
        } else {
            AppCrashLogger.log("Failed to create file: ${result.exceptionOrNull()?.message}")
        }
        return result.isSuccess
    }

    /**
     * QA H1: returns true only when the directory was actually created.
     */
    fun createFolder(relativePath: String): Boolean {
        val project = _state.value.activeProject ?: return false
        val root = projectWorkspaceRoot(project)
        val result = fileOperationsController.createDirectory(root, relativePath)
        if (result.isSuccess) {
            refreshProjectFiles()
        } else {
            AppCrashLogger.log("Failed to create directory: ${result.exceptionOrNull()?.message}")
        }
        return result.isSuccess
    }

    /**
     * QA H1 (Check Runtime Health): a point-in-time snapshot of the real
     * storage / rootfs / memory state, shown in the editor's health dialog.
     * Nothing here is estimated or invented — every field comes from a live
     * check at call time.
     */
    fun getRuntimeHealthSnapshot(): RuntimeHealthSnapshot {
        val storage = runtimeHealthController.checkStorageHealth()
        val storageStatus = when (storage) {
            is com.codeair.mhe.runtime.StorageHealthResult.Healthy -> "Healthy"
            is com.codeair.mhe.runtime.StorageHealthResult.Warning -> "Warning"
            is com.codeair.mhe.runtime.StorageHealthResult.Critical -> "Critical"
        }
        val storageMessage = when (storage) {
            is com.codeair.mhe.runtime.StorageHealthResult.Healthy -> null
            is com.codeair.mhe.runtime.StorageHealthResult.Warning -> storage.message
            is com.codeair.mhe.runtime.StorageHealthResult.Critical -> storage.message
        }
        val storageUsableBytes = when (storage) {
            is com.codeair.mhe.runtime.StorageHealthResult.Healthy -> storage.usableBytes
            is com.codeair.mhe.runtime.StorageHealthResult.Warning -> storage.usableBytes
            is com.codeair.mhe.runtime.StorageHealthResult.Critical -> storage.usableBytes
        }
        val storageTotalBytes = when (storage) {
            is com.codeair.mhe.runtime.StorageHealthResult.Healthy -> storage.totalBytes
            is com.codeair.mhe.runtime.StorageHealthResult.Warning -> storage.totalBytes
            is com.codeair.mhe.runtime.StorageHealthResult.Critical -> storage.totalBytes
        }
        val rootfs = com.codeair.mhe.runtime.RootfsIntegrityVerifier.verify(
            java.io.File(getApplication<Application>().filesDir, "runtime/ubuntu")
        )
        val rootfsStatus = if (rootfs.isValid) {
            "Intact"
        } else {
            "Issues found"
        }
        val runtime = Runtime.getRuntime()
        return RuntimeHealthSnapshot(
            storageStatus = storageStatus,
            storageMessage = storageMessage,
            storageUsableBytes = storageUsableBytes,
            storageTotalBytes = storageTotalBytes,
            rootfsStatus = rootfsStatus,
            rootfsMissingPaths = rootfs.missingPaths,
            rootfsCorruptedPaths = rootfs.corruptedPaths,
            memoryUsedBytes = runtime.totalMemory() - runtime.freeMemory(),
            memoryMaxBytes = runtime.maxMemory(),
        )
    }

    fun renameEntry(oldRelativePath: String, newRelativePath: String) {
        val project = _state.value.activeProject ?: return
        val root = projectWorkspaceRoot(project)
        val result = fileOperationsController.renameEntry(root, oldRelativePath, newRelativePath)
        if (result.isSuccess) {
            val currentTabs = _state.value.openEditorTabs
            if (oldRelativePath in currentTabs) {
                val updatedTabs = currentTabs.map { if (it == oldRelativePath) newRelativePath else it }
                preferences.setOpenEditorTabs(project.id, updatedTabs)
                _state.update {
                    it.copy(
                        openEditorTabs = updatedTabs,
                        openedFilePath = if (it.openedFilePath == oldRelativePath) newRelativePath else it.openedFilePath,
                    )
                }
            }
            refreshProjectFiles()
        } else {
            AppCrashLogger.log("Failed to rename: ${result.exceptionOrNull()?.message}")
        }
    }

    fun deleteEntry(relativePath: String) {
        // No toggle gate here: the file context menu shows the DeleteEntryDialog
        // confirmation first when the toggle is off, and deletes immediately
        // when it is on — the dialog itself is the prompt the toggle requires.
        val project = _state.value.activeProject ?: return
        val root = projectWorkspaceRoot(project)
        val result = fileOperationsController.deleteEntry(root, relativePath)
        if (result.isSuccess) {
            if (relativePath in _state.value.openEditorTabs) {
                closeEditorTab(relativePath)
            }
            refreshProjectFiles()
        } else {
            AppCrashLogger.log("Failed to delete: ${result.exceptionOrNull()?.message}")
        }
    }

    fun duplicateEntry(relativePath: String) {
        val project = _state.value.activeProject ?: return
        val root = projectWorkspaceRoot(project)
        val result = fileOperationsController.duplicateEntry(root, relativePath)
        if (result.isSuccess) {
            val duplicate = result.getOrNull()
            refreshProjectFiles()
            if (duplicate != null) {
                val rel = duplicate.relativeTo(root).invariantSeparatorsPath
                openFileByPath(rel)
            }
        } else {
            AppCrashLogger.log("Failed to duplicate: ${result.exceptionOrNull()?.message}")
        }
    }

    fun moveEntry(sourceRelativePath: String, targetRelativePath: String) {
        val project = _state.value.activeProject ?: return
        val root = projectWorkspaceRoot(project)
        val result = fileOperationsController.moveEntry(root, sourceRelativePath, targetRelativePath)
        if (result.isSuccess) {
            val moved = result.getOrNull()
            val newRel = moved?.relativeTo(root)?.invariantSeparatorsPath ?: targetRelativePath
            if (sourceRelativePath in _state.value.openEditorTabs && moved != null) {
                val updatedTabs = _state.value.openEditorTabs.map { if (it == sourceRelativePath) newRel else it }
                val newOpenedPath = if (_state.value.openedFilePath == sourceRelativePath) newRel else _state.value.openedFilePath
                preferences.setOpenEditorTabs(project.id, updatedTabs)
                _state.update { it.copy(openEditorTabs = updatedTabs, openedFilePath = newOpenedPath) }
            }
            refreshProjectFiles()
            // §6.11: update the imports that point at the moved entry, then
            // commit the move together with those updates in one commit.
            // The scan + commit run off the main thread; the move itself is
            // already done, so failures here only change the toast.
            viewModelScope.launch(Dispatchers.IO) {
                val updated = MoveImportUpdater.updateImports(root, sourceRelativePath, newRel)
                val message = if (_state.value.gitStatusInfo.isGitRepo) {
                    val commitMessage = "Move $sourceRelativePath to $newRel"
                    gitCoordinator.commitPaths(listOf(newRel) + updated, commitMessage)
                } else {
                    "Moved" + if (updated.isNotEmpty()) " — ${updated.size} import(s) updated (not a git repo, nothing committed)" else ""
                }
                val withImports = if (_state.value.gitStatusInfo.isGitRepo && updated.isNotEmpty() && message == "Moved and committed") {
                    "Moved and committed (${updated.size} import(s) updated)"
                } else message
                _state.update { it.copy(toastMessage = withImports) }
            }
        } else {
            AppCrashLogger.log("Failed to move: ${result.exceptionOrNull()?.message}")
            _state.update { it.copy(toastMessage = "Move failed: ${result.exceptionOrNull()?.message}") }
        }
    }

    // ---- Milestone 1: workspace Git commands moved to GitCoordinator. ----
    fun runWorkspaceGitCommand(args: List<String>, onResult: (Boolean, String) -> Unit = { _, _ -> }) =
        gitCoordinator.runWorkspaceGitCommand(args, onResult)

    fun gitStatus(onResult: (String) -> Unit) =
        gitCoordinator.gitStatus(onResult)

    fun gitDiff(onResult: (String) -> Unit) =
        gitCoordinator.gitDiff(onResult)

    fun gitBranchList(onResult: (List<String>) -> Unit) =
        gitCoordinator.gitBranchList(onResult)

    fun gitCheckout(branch: String, createNew: Boolean = false, onResult: (Boolean, String) -> Unit = { _, _ -> }) =
        gitCoordinator.gitCheckout(branch, createNew, onResult)

    fun gitCommit(message: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) =
        gitCoordinator.gitCommit(message, onResult)

    fun gitPush(remote: String = "origin", branch: String = "", confirmed: Boolean = false, onResult: (Boolean, String) -> Unit = { _, _ -> }) =
        gitCoordinator.gitPush(remote, branch, confirmed, onResult)

    fun gitRemoteOriginUrl(onResult: (String?) -> Unit = {}) =
        gitCoordinator.gitRemoteOriginUrl(onResult)

    fun gitPull(remote: String = "origin", branch: String = "", onResult: (Boolean, String) -> Unit = { _, _ -> }) =
        gitCoordinator.gitPull(remote, branch, onResult)
    fun scaffoldProjectTemplate(template: com.codeair.mhe.workspace.ProjectTemplate) {
        val project = _state.value.activeProject ?: return
        val root = projectWorkspaceRoot(project)
        val result = fileOperationsController.scaffoldTemplate(root, template)
        if (result.isSuccess) {
            _state.update { it.copy(toastMessage = "Scaffolded ${template.displayName} starter template") }
            refreshProjectFiles()
        }
    }

    // ---- Milestone 1: port-detection state moved to VisualCoordinator. ----


    private fun loadFileContent(project: Project, path: String) {
        viewModelScope.launch {
            // Same normalization as the editor coordinator: a restored tab
            // may carry a #L fragment or a stale folder prefix, and a
            // missing file must never load its error text as content.
            val cleanPath = editorCoordinator.resolveEditorPath(project, path)
            if (cleanPath == null) {
                _state.update {
                    it.copy(
                        openedFilePath = if (it.openedFilePath == path) null else it.openedFilePath,
                        openedFileContent = if (it.openedFilePath == path) null else it.openedFileContent,
                        fileContentLoading = if (it.openedFilePath == path) false else it.fileContentLoading,
                        toastMessage = "File not found: ${path.substringBefore('#').substringAfterLast('/')}",
                    )
                }
                return@launch
            }
            val result = withContext(Dispatchers.IO) {
                val file = File(projectWorkspaceRoot(project), cleanPath)
                runCatching {
                    if (file.length() > 1_000_000L) {
                        file.inputStream().use { stream ->
                            val buf = ByteArray(1_000_000)
                            val read = stream.read(buf)
                            String(buf, 0, read)
                        } + "\n\n[File truncated — too large to display fully]"
                    } else {
                        file.readText()
                    }
                }
            }
            result.onSuccess { text ->
                if (_state.value.openedFilePath == path || _state.value.openedFilePath == cleanPath) {
                    _state.update {
                        it.copy(
                            openedFilePath = cleanPath,
                            openEditorTabs = if (path in it.openEditorTabs && cleanPath != path) {
                                if (cleanPath in it.openEditorTabs) it.openEditorTabs.filter { tab -> tab != path }
                                else it.openEditorTabs.map { tab -> if (tab == path) cleanPath else tab }
                            } else it.openEditorTabs,
                            openedFileContent = text,
                            fileContentLoading = false,
                        )
                    }
                }
            }.onFailure {
                _state.update {
                    val isActive = it.openedFilePath == path || it.openedFilePath == cleanPath
                    it.copy(
                        openedFilePath = if (isActive) null else it.openedFilePath,
                        openedFileContent = if (isActive) null else it.openedFileContent,
                        fileContentLoading = if (isActive) false else it.fileContentLoading,
                        toastMessage = "Could not open ${cleanPath.substringAfterLast('/')}",
                    )
                }
            }
        }
    }

    /**
     * Persists an edited workspace file as an explicit, reviewable change.
     * A checkpoint is created before the first manual edit so the existing
     * Changes tab can Undo/Keep the edit using the same durable mechanism as
     * agent-generated changes.
     */
    suspend fun saveFile(path: String, content: String): Boolean =
        editorCoordinator.saveFile(path, content)

    private fun readWorkspace(project: Project): List<WorkspaceEntry> {
        val root = projectWorkspaceRoot(project)
        if (!root.isDirectory) return emptyList()
        val rootPath = root.canonicalFile.toPath()
        return root.walkTopDown()
            .maxDepth(12)
            .onEnter { directory ->
                val relative = if (directory == root) "" else directory.relativeTo(root).invariantSeparatorsPath
                directory == root || (!isClaudeRuntimeMetadata(relative) &&
                    !Files.isSymbolicLink(directory.toPath()) &&
                    runCatching { directory.canonicalFile.toPath().startsWith(rootPath) }.getOrDefault(false)
                    )
            }
            .drop(1)
            .filter { file ->
                val relative = file.relativeTo(root).invariantSeparatorsPath
                !isClaudeRuntimeMetadata(relative) &&
                    !Files.isSymbolicLink(file.toPath()) &&
                    runCatching { file.canonicalFile.toPath().startsWith(rootPath) }.getOrDefault(false)
            }
            .take(MAX_VISIBLE_WORKSPACE_ENTRIES)
            .map { file ->
                val relative = file.relativeTo(root).invariantSeparatorsPath
                WorkspaceEntry(
                    path = relative,
                    name = file.name,
                    isDirectory = file.isDirectory,
                    depth = relative.count { it == '/' },
                    sizeBytes = if (file.isFile) file.length() else 0,
                )
            }
            .sortedWith(compareBy<WorkspaceEntry> { it.path.lowercase() }.thenByDescending { it.isDirectory })
            .toList()
    }

    // Milestone 1: shared with EditorCoordinator — see coordinators package.

    /**
     * Secret-bearing file names that must never be zipped verbatim into a
     * shared project export: environment files and private-key / credential
     * stores at any depth. Excluded by default, not merely warned about.
     */
    private fun isExportSecretFile(relativePath: String): Boolean {
        val fileName = relativePath.substringAfterLast('/')
        return fileName == ".env" || fileName.startsWith(".env.") ||
            fileName.endsWith(".pem") || fileName.endsWith(".key") ||
            fileName.endsWith(".p12") || fileName.endsWith(".pfx") ||
            fileName.endsWith(".keystore") || fileName.endsWith(".jks") ||
            fileName == "credentials.json" || fileName == "client_secret.json"
    }

    private fun isExportExcludedPath(relativePath: String): Boolean {
        val excludedNames = setOf(
            ".git", ".claude", ".gradle", ".idea", ".next", ".cache",
            "node_modules", ".venv", "venv", "__pycache__", "build",
        )
        return relativePath.split('/').any { it in excludedNames } ||
            isClaudeRuntimeMetadata(relativePath) || isExportSecretFile(relativePath)
    }

    // P2b: the photo file the camera app is currently writing to, if any.
    private var pendingCameraPhoto: File? = null
    // P2c: a share that arrived before any chat was open; applied when a project opens.
    private var pendingShare: SharedContent? = null

    fun addChatAttachments(uris: List<Uri>) {
        val current = _state.value
        val project = current.activeProject ?: return
        val chatId = current.activeChatId ?: return
        // P1/P2a: no isRunning guard here anymore. Files staged while a task
        // runs bind to the NEXT queued prompt (sendPrompt consumes the staged
        // files into the queue) instead of being silently refused.
        if (uris.isEmpty()) return
        val remaining = (AgentChatController.MAX_ATTACHMENTS_PER_MESSAGE - current.pendingAttachments.size).coerceAtLeast(0)
        if (remaining == 0) {
            _state.update { it.copy(toastMessage = "You can attach up to ${AgentChatController.MAX_ATTACHMENTS_PER_MESSAGE} files per message") }
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val added = mutableListOf<ChatAttachment>()
                val errors = mutableListOf<String>()
                uris.take(remaining).forEach { uri ->
                    runCatching { copyChatAttachment(project, chatId, uri) }
                        .onSuccess(added::add)
                        .onFailure { errors += (it.message ?: "Could not attach file") }
                }
                added to errors
            }
            val (added, errors) = result
            _state.update { state ->
                state.copy(
                    pendingAttachments = state.pendingAttachments + added,
                    toastMessage = errors.firstOrNull() ?: if (uris.size > remaining) "Only $remaining more file${if (remaining == 1) "" else "s"} could be added" else null,
                )
            }
            if (added.isNotEmpty()) refreshProjectFiles()
        }
    }

    /**
     * P2b: the FileProvider Uri the camera app writes the next photo to.
     * The photo is captured into a throwaway file under shared/camera/ (a
     * dedicated FileProvider root; the workspace root must stay unexposed)
     * and copied into attachments/<chatId>/ on confirm. Returns null (with
     * a toast) when no chat is open or the attachment cap is already
     * reached. No CAMERA permission is needed: the system camera app does
     * the capture.
     */
    fun prepareCameraPhoto(): Uri? {
        if (_state.value.activeProject == null || _state.value.activeChatId == null) {
            _state.update { it.copy(toastMessage = "Open a project chat first") }
            return null
        }
        if (_state.value.pendingAttachments.size >= AgentChatController.MAX_ATTACHMENTS_PER_MESSAGE) {
            _state.update { it.copy(toastMessage = "You can attach up to ${AgentChatController.MAX_ATTACHMENTS_PER_MESSAGE} files per message") }
            return null
        }
        return runCatching {
            val app = getApplication<Application>()
            val folder = File(app.filesDir, "shared/camera").apply { mkdirs() }.canonicalFile
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            var file = File(folder, "photo-$stamp.jpg")
            var suffix = 2
            while (file.exists()) file = File(folder, "photo-$stamp-${suffix++}.jpg")
            pendingCameraPhoto = file
            FileProvider.getUriForFile(app, "${app.packageName}.files", file)
        }.onFailure { error ->
            pendingCameraPhoto = null
            _state.update { it.copy(toastMessage = error.message ?: "Could not start the camera") }
        }.getOrNull()
    }

    /**
     * P2b: stages a captured photo as a workspace attachment (downscaled
     * like any other large photo), or deletes the throwaway file when the
     * capture was cancelled.
     */
    fun confirmCameraPhoto(uri: Uri, success: Boolean) {
        val file = pendingCameraPhoto
        pendingCameraPhoto = null
        if (!success || file == null) {
            file?.delete()
            return
        }
        // A stale callback from an older capture must not register this file.
        val app = getApplication<Application>()
        val expectedUri = runCatching {
            FileProvider.getUriForFile(app, "${app.packageName}.files", file)
        }.getOrNull()
        if (expectedUri != uri) {
            file.delete()
            return
        }
        val project = _state.value.activeProject ?: run {
            file.delete()
            return
        }
        val chatId = _state.value.activeChatId ?: run {
            file.delete()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                stageCameraPhoto(project, chatId, file)
            }.onSuccess { attachment ->
                _state.update { state ->
                    if (state.pendingAttachments.size >= AgentChatController.MAX_ATTACHMENTS_PER_MESSAGE) {
                        state.copy(toastMessage = "You can attach up to ${AgentChatController.MAX_ATTACHMENTS_PER_MESSAGE} files per message")
                    } else {
                        state.copy(pendingAttachments = state.pendingAttachments + attachment)
                    }
                }
                refreshProjectFiles()
            }.onFailure { error ->
                file.delete()
                _state.update { it.copy(toastMessage = error.message ?: "Could not attach photo") }
            }
        }
    }

    /**
     * P2b: copies a captured photo from the shared/camera throwaway file
     * into this chat's workspace attachments folder and deletes the
     * throwaway. The copy is size-capped and the photo is downscaled like
     * any other large JPEG.
     */
    private fun stageCameraPhoto(project: Project, chatId: String, source: File): ChatAttachment {
        val app = getApplication<Application>()
        val cameraDir = File(app.filesDir, "shared/camera").canonicalFile
        val canonical = source.canonicalFile
        require(canonical.isFile && canonical.toPath().startsWith(cameraDir.toPath())) { "Photo is unavailable" }
        require(canonical.length() in 1..MAX_ATTACHMENT_BYTES) { "Photo is larger than 25 MB" }
        val root = projectWorkspaceRoot(project).canonicalFile
        val folder = File(root, "attachments/$chatId").apply { mkdirs() }.canonicalFile
        require(folder.toPath().startsWith(root.toPath())) { "Unsafe attachment folder" }
        val stem = canonical.nameWithoutExtension
        var destination = File(folder, canonical.name)
        var suffix = 2
        while (destination.exists()) destination = File(folder, "$stem-${suffix++}.jpg")
        var copied = 0L
        try {
            canonical.inputStream().buffered().use { input ->
                destination.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        copied += count
                        require(copied <= MAX_ATTACHMENT_BYTES) { "Photo is larger than 25 MB" }
                        output.write(buffer, 0, count)
                    }
                }
            }
        } catch (error: Throwable) {
            destination.delete()
            throw error
        }
        source.delete()
        val finalSize = downscaleImageIfNeeded(destination, "image/jpeg") ?: destination.length()
        return ChatAttachment(
            displayName = destination.name,
            relativePath = destination.relativeTo(root).invariantSeparatorsPath,
            mimeType = "image/jpeg",
            sizeBytes = finalSize,
        )
    }

    /**
     * P2c: a share received from another app. Stages its files into this
     * chat and prefills the composer with its text. When no chat is open
     * yet, the share waits and applies when the first project opens.
     */
    fun handleSharedIntent(intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) return
        // Process a share intent once: a recreated activity re-delivers the
        // same Intent object, and staging twice would duplicate the files.
        intent.action = null
        val uris = when (action) {
            Intent.ACTION_SEND ->
                listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE ->
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?: emptyList()
            else -> return
        }
        val parsed = ShareIntentParser.parse(
            action,
            intent.getStringExtra(Intent.EXTRA_TEXT),
            uris.map { it.toString() },
        ) ?: run {
            _state.update { it.copy(toastMessage = "Nothing to share") }
            return
        }
        if (_state.value.activeProject == null || _state.value.activeChatId == null) {
            pendingShare = parsed
            return
        }
        applySharedContent(parsed)
    }

    /** P2c: the composer has picked up the shared text. */
    fun consumeSharedTextPrefill() {
        _state.update { it.copy(sharedTextPrefill = null) }
    }

    private fun applySharedContent(content: SharedContent) {
        if (content.text.isNotBlank()) {
            _state.update { it.copy(sharedTextPrefill = content.text) }
        }
        if (content.uriStrings.isNotEmpty()) {
            addChatAttachments(content.uriStrings.map { Uri.parse(it) })
        }
    }

    /** Applies a share that arrived before any chat was open. Called when a project opens. */
    private fun applyPendingShare() {
        val pending = pendingShare ?: return
        pendingShare = null
        applySharedContent(pending)
    }

    fun removePendingAttachment(attachmentId: String) {
        val current = _state.value
        val project = current.activeProject ?: return
        val attachment = current.pendingAttachments.firstOrNull { it.id == attachmentId } ?: return
        _state.update { it.copy(pendingAttachments = it.pendingAttachments.filterNot { item -> item.id == attachmentId }) }
        viewModelScope.launch(Dispatchers.IO) {
            val root = projectWorkspaceRoot(project)
            val file = File(root, attachment.relativePath).canonicalFile
            if (file.toPath().startsWith(root.canonicalFile.toPath())) file.delete()
        }
    }

    fun openChatAttachment(attachment: ChatAttachment) {
        val project = _state.value.activeProject ?: return
        runCatching {
            val root = projectWorkspaceRoot(project).canonicalFile
            val file = File(root, attachment.relativePath).canonicalFile
            require(file.isFile && file.toPath().startsWith(root.toPath())) { "Attachment is unavailable" }
            val app = getApplication<Application>()
            val staged = SharedExport.stageFileForOpen(app.filesDir, file, attachment.displayName)
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", staged)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, attachment.mimeType.ifBlank { "application/octet-stream" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(intent)
        }.onFailure { error ->
            _state.update { it.copy(toastMessage = error.message ?: "No app can open this attachment") }
        }
    }

    /**
     * Real extracted text for the attachment bottom sheet preview.
     * Text like files are read from the project workspace, capped.
     * Anything else says so plainly, never invented content.
     */
    suspend fun readChatAttachmentPreview(attachment: ChatAttachment): String =
        withContext(Dispatchers.IO) {
            val project = _state.value.activeProject
                ?: return@withContext "Preview is unavailable."
            runCatching {
                val root = projectWorkspaceRoot(project).canonicalFile
                val file = File(root, attachment.relativePath).canonicalFile
                require(file.isFile && file.toPath().startsWith(root.toPath())) {
                    "Attachment is unavailable"
                }
                if (!isPreviewableText(attachment)) {
                    return@runCatching "No text preview for this file type. " +
                        "Tap Open file to view it."
                }
                val cap = 64 * 1024
                val bytes = file.inputStream().buffered().use { input ->
                    val buffer = ByteArray(cap)
                    var read = 0
                    while (read < cap) {
                        val count = input.read(buffer, read, cap - read)
                        if (count < 0) break
                        read += count
                    }
                    buffer.copyOf(read)
                }
                val text = String(bytes, Charsets.UTF_8)
                if (file.length() > cap) text + "\n\nPreview truncated."
                else text.ifBlank { "This file is empty." }
            }.getOrElse { it.message ?: "Preview could not be read." }
        }

    fun saveChatAttachmentToStorage(attachment: ChatAttachment, destination: Uri) {
        val project = _state.value.activeProject
        if (project == null) {
            _state.update { it.copy(toastMessage = "No active project") }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val root = projectWorkspaceRoot(project).canonicalFile
                val file = File(root, attachment.relativePath).canonicalFile
                require(file.isFile && file.toPath().startsWith(root.toPath())) { "Attachment is unavailable" }
                val resolver = getApplication<Application>().contentResolver
                resolver.openOutputStream(destination)?.buffered()?.use { output ->
                    file.inputStream().buffered().use { input -> input.copyTo(output) }
                } ?: error("Could not write to the chosen location")
            }.onSuccess {
                _state.update { it.copy(toastMessage = "\"${attachment.displayName}\" saved") }
            }.onFailure { error ->
                _state.update { it.copy(toastMessage = error.message ?: "Could not save attachment") }
            }
        }
    }

    private fun copyChatAttachment(project: Project, chatId: String, uri: Uri): ChatAttachment {
        val resolver = getApplication<Application>().contentResolver
        var displayName = "attachment"
        var declaredSize = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { displayName = cursor.getString(it) ?: displayName }
                cursor.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 }?.let { declaredSize = cursor.getLong(it) }
            }
        }
        val mimeType = resolver.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
        require(agentChatController.isSupportedAttachment(mimeType, displayName)) {
            "Only images, PDF documents, text or log files, and zip, rar, or 7z archives are supported"
        }
        require(declaredSize <= MAX_ATTACHMENT_BYTES || declaredSize < 0) { "$displayName is larger than 25 MB" }
        val safeName = sanitizeAttachmentName(displayName)
        val root = projectWorkspaceRoot(project).canonicalFile
        val folder = File(root, "attachments/$chatId").apply { mkdirs() }.canonicalFile
        require(folder.toPath().startsWith(root.toPath())) { "Unsafe attachment folder" }
        val stem = safeName.substringBeforeLast('.', safeName)
        val safeExtension = safeName.substringAfterLast('.', "").let { if (it.isBlank()) "" else ".$it" }
        var destination = File(folder, safeName)
        var suffix = 2
        while (destination.exists()) destination = File(folder, "$stem-${suffix++}$safeExtension")
        var copied = 0L
        try {
            resolver.openInputStream(uri)?.buffered()?.use { input ->
                destination.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        copied += count
                        require(copied <= MAX_ATTACHMENT_BYTES) { "$displayName is larger than 25 MB" }
                        output.write(buffer, 0, count)
                    }
                }
            } ?: error("Could not read $displayName")
        } catch (error: Throwable) {
            destination.delete()
            throw error
        }
        // P2e: downscale large photos before sending (AntiGravity caps at
        // 2000 px/side). Best effort: a downscale failure keeps the original.
        if (mimeType.startsWith("image/")) {
            runCatching { downscaleImageIfNeeded(destination, mimeType) }
                .onSuccess { newSize -> if (newSize != null) copied = newSize }
        }
        return ChatAttachment(
            displayName = displayName.take(120),
            relativePath = destination.relativeTo(root).invariantSeparatorsPath,
            mimeType = mimeType,
            sizeBytes = copied,
        )
    }

    /**
     * Downscales a JPEG/PNG image in place when its longest side exceeds the
     * cap. Returns the new file size, or null when nothing changed or the
     * downscale failed (the original file is left untouched then).
     */
    private fun downscaleImageIfNeeded(file: File, mimeType: String): Long? {
        val lowerMime = mimeType.lowercase()
        val isJpeg = lowerMime == "image/jpeg" || lowerMime == "image/jpg"
        val isPng = lowerMime == "image/png"
        if (!isJpeg && !isPng) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0) return null
        val (targetWidth, targetHeight) = agentChatController.downscaledDimensions(width, height)
        if (targetWidth == width && targetHeight == height) return null
        val ratio = maxOf(width / targetWidth, height / targetHeight)
        val sampleSize = Integer.highestOneBit(ratio).coerceAtLeast(1)
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOptions) ?: return null
        val scaled = Bitmap.createScaledBitmap(decoded, targetWidth, targetHeight, true)
        val format = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val temp = File(file.parentFile, "${file.name}.downscale.tmp")
        try {
            var ok = false
            runCatching {
                temp.outputStream().buffered().use { out -> ok = scaled.compress(format, 85, out) }
            }
            if (ok && temp.exists() && temp.length() > 0) {
                temp.copyTo(file, overwrite = true)
                return file.length()
            }
            return null
        } finally {
            temp.delete()
            if (scaled !== decoded) decoded.recycle()
            scaled.recycle()
        }
    }

    private fun sanitizeAttachmentName(name: String): String =
        agentChatController.sanitizeAttachmentName(name)

    /**
     * Issue 10: `/skill` in the chat composer. List, help and a missing or
     * disabled skill answer in chat and start no agent task, even while a
     * task runs or the agent is signed out. A valid invocation falls
     * through to the normal guards and queue; [beginSession] loads the
     * real SKILL.md into the agent context when the task actually starts,
     * so a queued invocation loads it too. Terminal input never reaches
     * this function, so `/skill` in the terminal stays a terminal command.
     */
    fun sendPrompt(prompt: String, roleId: String? = null, teamRoleId: String? = null) {
        val slash = if (roleId == null && teamRoleId == null) {
            parseSkillSlashCommand(prompt)
        } else {
            null
        }
        when (slash) {
            SkillSlashCommand.ListSkills -> {
                appendSkillSlashReply(prompt.trim(), skillSlashListText(skillManager.installed()))
                return
            }
            SkillSlashCommand.Help -> {
                appendSkillSlashReply(prompt.trim(), skillSlashHelpText())
                return
            }
            is SkillSlashCommand.Invoke -> {
                when (val load = skillManager.loadInvokedSkill(slash.name)) {
                    is SkillManager.InvokedSkillLoad.Loaded -> Unit // normal flow below
                    is SkillManager.InvokedSkillLoad.NotInstalled -> {
                        appendSkillSlashReply(prompt.trim(), skillNotFoundText(load.name))
                        return
                    }
                    is SkillManager.InvokedSkillLoad.Disabled -> {
                        appendSkillSlashReply(prompt.trim(), skillDisabledText(load.skill.name))
                        return
                    }
                    is SkillManager.InvokedSkillLoad.Unreadable -> {
                        appendSkillSlashReply(
                            prompt.trim(),
                            "Skill \"${load.skill.name}\" could not be loaded because ${load.reason}, " +
                                "so no task was started. Reinstall the skill, then try again.",
                        )
                        return
                    }
                }
            }
            null -> Unit
        }
        if (permissionPolicyEngine.isEmergencyKillSwitchEngaged()) {
            _state.update { it.copy(toastMessage = "Emergency kill switch is ACTIVE — agent sessions are blocked until it is turned off.") }
            return
        }
        val project = state.value.activeProject ?: return
        if (_state.value.agentKind == AgentKind.ANTIGRAVITY &&
            _state.value.antigravityAuth.status != AntigravityAuthStatus.SIGNED_IN) {
            _state.update { it.copy(toastMessage = "Sign in to Antigravity from Settings before starting a task.") }
            return
        }
        if (_state.value.agentKind == AgentKind.DEEPSEEK_HARNESS && _state.value.provider.kind == ProviderKind.CLAUDE) {
            _state.update { it.copy(toastMessage = "Claude subscription login is not supported by DeepSeek Harness — pick a key-based provider in Settings.") }
            return
        }
        // Explore first path: no saved key yet. Say so plainly instead of
        // starting a task that can only fail. Terminal, files and preview
        // keep working without a key.
        val hasSavedKey = runCatching {
            !vault.get(_state.value.provider.kind.name).isNullOrBlank()
        }.getOrDefault(_state.value.provider.hasSecret)
        if (needsApiKey(_state.value.agentKind, _state.value.provider.kind, hasSavedKey)) {
            _state.update { it.copy(toastMessage = "Add your AI key in Settings to run AI tasks. Terminal, files and preview work now.") }
            return
        }
        val attachments = state.value.pendingAttachments
        // Same-chat guard only: _state reflects the ACTIVE chat (stash/restore),
        // so this blocks a second agent in the SAME running chat, never another
        // chat or project. No start throttle: user sessions start unthrottled.
        if (prompt.isBlank() && attachments.isEmpty()) return
        if (state.value.isRunning) {
            // P1: the composer stays live while a task runs — Send queues the
            // prompt under the running task instead of dropping it.
            enqueuePromptForActiveChat(prompt, attachments, roleId = roleId, teamRoleId = teamRoleId)
            return
        }
        val baseText = prompt.trim().ifBlank { "Please review the attached files." }
        // A /skill invocation keeps its raw text so beginSession (and the
        // queue drain) can parse it and load the SKILL.md; beginSession
        // adds the web-search instruction to the extracted task instead.
        val requestText = if (preferences.webSearchEnabled && slash !is SkillSlashCommand.Invoke) {
            "Use web search for current facts before answering, and cite the sources you used.\n\n$baseText"
        } else {
            baseText
        }
        beginSession(project, requestText, attachments, roleId = roleId, teamRoleId = teamRoleId)
    }

    /** Appends a `/skill` exchange to the active chat. Starts no task. */
    private fun appendSkillSlashReply(userText: String, replyText: String) {
        if (_state.value.activeProject == null) {
            _state.update { it.copy(toastMessage = "Open a project first, then use /skill in its chat.") }
            return
        }
        _state.update { current ->
            current.copy(
                messages = current.messages +
                    ChatMessage(fromUser = true, text = userText) +
                    ChatMessage(fromUser = false, text = replyText),
                // Keep autocomplete in step with the registry just read.
                skills = skillManager.installed(),
            )
        }
        persistMessages()
    }


    /** The generated plan as one prompt for the existing agent run flow. Null when nothing generated. */

    /**
     * P1: queue a follow-up in the ACTIVE chat while its task runs. The
     * staged attachments travel with the queued prompt; the composer clears
     * so the next prompt starts clean. Persisted immediately so the queue
     * survives process death.
     */
    private fun enqueuePromptForActiveChat(
        text: String,
        attachments: List<ChatAttachment>,
        roleId: String? = null,
        teamRoleId: String? = null,
    ) {
        val project = _state.value.activeProject ?: return
        val chatId = _state.value.activeChatId ?: return
        val queued = QueuedPrompt(
            text = text.trim().ifBlank { "Please review the attached files." },
            attachments = attachments,
            mode = _state.value.executionMode,
            roleId = roleId,
            teamRoleId = teamRoleId,
        )
        _state.update {
            it.copy(
                queuedPrompts = enqueuePrompt(it.queuedPrompts, queued),
                pendingAttachments = emptyList(),
            )
        }
        persistQueuedPrompts(project.id, chatId, _state.value.queuedPrompts)
    }

    /** P1: drop a queued prompt (long-press a chip). The running task is untouched. */
    fun cancelQueuedPrompt(promptId: String) {
        val project = _state.value.activeProject ?: return
        val chatId = _state.value.activeChatId ?: return
        _state.update { it.copy(queuedPrompts = removeQueuedPrompt(it.queuedPrompts, promptId)) }
        persistQueuedPrompts(project.id, chatId, _state.value.queuedPrompts)
    }

    /** P1: move a queued prompt to a new position in the queue (drag a chip). */
    fun reorderQueuedPrompt(promptId: String, toIndex: Int) {
        val project = _state.value.activeProject ?: return
        val chatId = _state.value.activeChatId ?: return
        _state.update { it.copy(queuedPrompts = moveQueuedPrompt(it.queuedPrompts, promptId, toIndex)) }
        persistQueuedPrompts(project.id, chatId, _state.value.queuedPrompts)
    }

    /**
     * P1 "Send now": stop the current task and start this queued prompt
     * immediately. The prompt leaves the queue FIRST so a later finish event
     * can never re-drain it; stopTask puts the old session on the ignore
     * list, so its trailing failure event cannot touch the new session.
     */
    fun sendQueuedPromptNow(promptId: String) {
        val project = _state.value.activeProject ?: return
        val chatId = _state.value.activeChatId ?: return
        val queued = _state.value.queuedPrompts.firstOrNull { it.id == promptId } ?: return
        _state.update { it.copy(queuedPrompts = removeQueuedPrompt(it.queuedPrompts, promptId)) }
        persistQueuedPrompts(project.id, chatId, _state.value.queuedPrompts)
        if (_state.value.isRunning) stopTask()
        beginSession(project, queued.text, queued.attachments, chatId = chatId, executionMode = queued.mode, roleId = queued.roleId, teamRoleId = queued.teamRoleId)
    }

    private val queuedPromptsPersistMutex = Mutex()

    /** Serialised disk write for the queue: rapid queue edits must not race. */
    private fun persistQueuedPrompts(projectId: String, chatId: String, prompts: List<QueuedPrompt>) {
        viewModelScope.launch {
            queuedPromptsPersistMutex.withLock {
                withContext(Dispatchers.IO) {
                    runCatching { preferences.saveQueuedPrompts(projectId, chatId, prompts) }
                }
            }
        }
    }

    /**
     * Start a task. [chatId] defaults to the active chat; the P1 drain and
     * "Send now" pass the queued prompt's own chat, so a background chat's
     * queued prompt starts in THAT chat (its own session, messages and
     * roadmap), never in whatever chat the user happens to be looking at.
     * [executionMode] is the mode captured when the prompt was queued.
     */
    private fun beginSession(
        project: Project,
        requestText: String,
        attachments: List<ChatAttachment>,
        admissionChecked: Boolean = false,
        chatId: String? = null,
        executionMode: ExecutionMode? = null,
        roleId: String? = null,
        teamRoleId: String? = null,
    ) {
        // No same-project running guard and no max-agents queue: a task in one
        // chat must never block starting an agent in another chat/project.
        val targetChatId = chatId ?: _state.value.activeChatId ?: return
        // Issue 10: resolve a /skill invocation at task start, so a queued
        // prompt loads the real SKILL.md when it drains, not when typed.
        // The chat keeps showing the raw command; the agent gets the task
        // plus the loaded skill context. List/help or a skill that went
        // missing while queued answer in chat and start no session.
        var effectiveTask = requestText
        var invokedSkillContext = ""
        var loadedSkillName: String? = null
        val slash = if (roleId == null && teamRoleId == null) {
            parseSkillSlashCommand(requestText)
        } else {
            null
        }
        when (slash) {
            SkillSlashCommand.ListSkills, SkillSlashCommand.Help -> {
                val reply = if (slash == SkillSlashCommand.Help) {
                    skillSlashHelpText()
                } else {
                    skillSlashListText(skillManager.installed())
                }
                updateSessionScoped(project.id, targetChatId) { current ->
                    current.copy(
                        messages = current.messages +
                            ChatMessage(fromUser = true, text = requestText) +
                            ChatMessage(fromUser = false, text = reply),
                    )
                }
                if (targetChatId == _state.value.activeChatId) persistMessages()
                else persistProjectMessages(project.id, targetChatId)
                return
            }
            is SkillSlashCommand.Invoke -> {
                when (val load = skillManager.loadInvokedSkill(slash.name)) {
                    is SkillManager.InvokedSkillLoad.Loaded -> {
                        invokedSkillContext = load.context
                        loadedSkillName = load.skill.name
                        val task = slash.task.ifBlank { skillDefaultTask(load.skill.name) }
                        effectiveTask = if (preferences.webSearchEnabled) {
                            "Use web search for current facts before answering, and cite the sources you used.\n\n$task"
                        } else {
                            task
                        }
                    }
                    is SkillManager.InvokedSkillLoad.NotInstalled,
                    is SkillManager.InvokedSkillLoad.Disabled,
                    is SkillManager.InvokedSkillLoad.Unreadable,
                    -> {
                        val reply = when (load) {
                            is SkillManager.InvokedSkillLoad.NotInstalled -> skillNotFoundText(load.name)
                            is SkillManager.InvokedSkillLoad.Disabled -> skillDisabledText(load.skill.name)
                            is SkillManager.InvokedSkillLoad.Unreadable ->
                                "Skill \"${load.skill.name}\" could not be loaded because ${load.reason}, " +
                                    "so no task was started. Reinstall the skill, then try again."
                            is SkillManager.InvokedSkillLoad.Loaded -> "" // unreachable
                        }
                        updateSessionScoped(project.id, targetChatId) { current ->
                            current.copy(
                                messages = current.messages +
                                    ChatMessage(fromUser = true, text = requestText) +
                                    ChatMessage(fromUser = false, text = reply),
                            )
                        }
                        if (targetChatId == _state.value.activeChatId) persistMessages()
                        else persistProjectMessages(project.id, targetChatId)
                        return
                    }
                }
            }
            null -> Unit
        }
        val sessionId = UUID.randomUUID().toString()
        sessionChats[sessionId] = targetChatId
        // Team step starting: the previous live step finished (the queue
        // only drains on a clean finish), so mark it done and go live.
        // A finished team never revives: a manually re-sent step prompt
        // after a stop still runs, but only as a plain role run.
        if (teamRoleId != null) {
            _state.update { current ->
                val team = current.teamRun?.takeIf { it.active }
                current.copy(teamRun = team?.let { teamStepStarted(it, teamRoleId, sessionId, System.currentTimeMillis()) } ?: current.teamRun)
            }
        }
        val mentionedPaths = resolveMentionedWorkspacePaths(effectiveTask, project)
        updateActiveChatTitle(requestText, targetChatId)
        val mode = executionMode ?: _state.value.executionMode
        sessionModes[sessionId] = mode
        safetyGateway.registerSessionMode(sessionId, mode)
        val modeInstruction = agentChatController.buildModeInstruction(mode, effectiveTask)
        // Scoped state: the active chat mutates _state directly, a background
        // chat mutates its stash copy (updateSessionScoped routes both).
        updateSessionScoped(project.id, targetChatId) { startSessionState(it, requestText, attachments, loadedSkillName) }
        val workspaceDir = File(getApplication<Application>().filesDir, "projects/${project.id}")
        agentOrchestrator.startTask(
            projectId = project.id,
            workspaceDir = workspaceDir,
            userGoal = effectiveTask,
            plan = emptyList(),
            autoCheckpoints = project.autoCheckpoints,
        )
        agentOrchestrator.saveState(getApplication<Application>().filesDir, project.id)
        val scopedAfterStart = sessionScopeFor(project.id, targetChatId)
        agentSessionController.startSession(
            sessionId = sessionId,
            projectId = project.id,
            projectTitle = project.name,
            chatId = targetChatId,
            prompt = requestText,
            roadmap = scopedAfterStart.activeRoadmap,
            roleId = roleId,
        )
        touchProject(project.id)
        if (targetChatId == _state.value.activeChatId) persistMessages()
        else persistProjectMessages(project.id, targetChatId)
        val history = agentChatController.compactSystemMessageDumps(scopedAfterStart.messages)
        val runtimePrompt = agentChatController.buildEnrichedPrompt(
            requestText = effectiveTask,
            modeInstruction = modeInstruction,
            mentionedPaths = mentionedPaths,
            attachments = attachments,
            guestRoot = guestRootFor(project),
            skillContext = listOf(
                skillManager.buildPromptContext(state.value.agentKind),
                invokedSkillContext,
            ).filter(String::isNotBlank).joinToString("\n\n"),
        )
        failedApiKeyIds.clear()
        val bridge = sessionBridge(project.id)
        sessionRuntimeRequests[sessionId] = RuntimeRetryRequest(
            runtime = bridge,
            project = project,
            prompt = runtimePrompt,
            history = history,
            provider = state.value.provider,
        )
        sessionProjects[sessionId] = project.id
        runCatching {
            androidx.core.content.ContextCompat.startForegroundService(
                getApplication<Application>(),
                Intent(getApplication<Application>(), RuntimeExecutionService::class.java).apply {
                    action = RuntimeExecutionService.ACTION_START
                    putExtra(RuntimeExecutionService.EXTRA_SESSION_ID, sessionId)
                    putExtra(RuntimeExecutionService.EXTRA_PROJECT_NAME, project.name)
                    putExtra(RuntimeExecutionService.EXTRA_AGENT_NAME, _state.value.agentKind.title)
                    putExtra(RuntimeExecutionService.EXTRA_DETAIL, "${_state.value.agentKind.title} is starting work in ${project.name}")
                },
            )
        }
        MobileHarnessApplication.appScope.launch {
            val request = sessionRuntimeRequests[sessionId] ?: return@launch
            val workspace = withContext(Dispatchers.IO) {
                val root = projectWorkspaceRoot(request.project)
                skillManager.syncToWorkspace(root)
                root
            }
            val enrichedPrompt = withContext(Dispatchers.IO) {
                val context = contextEngine.buildPromptContext(
                    projectId = request.project.id,
                    workspace = workspace,
                    request = effectiveTask,
                    mentionedPaths = mentionedPaths,
                    maxReferences = 12,
                )
                if (context.isBlank()) request.prompt else request.prompt + "\n\n" + context
            }
            val enriched = request.copy(prompt = enrichedPrompt)
            sessionRuntimeRequests[sessionId] = enriched
            sessionRecoveryStates[sessionId] = SessionRecoveryState()
            runCatching {
                enriched.runtime.startSession(
                    enriched.project.id,
                    enriched.project.slug,
                    enriched.project.kind,
                    enriched.prompt,
                    enriched.history,
                    enriched.provider,
                    sessionId,
                    sessionChats[sessionId],
                )
            }.onFailure { error ->
                val failureReason = RuntimeFailureClassifier.friendlyNetworkErrorMessage(error.message.orEmpty())
                onRuntimeEvent(project.id, RuntimeEvent.SessionFailed(sessionId, failureReason))
            }
        }
    }

    /**
     * The state a chat enters when a task starts: user message appended,
     * running flags set, outcome/approval cleared. Pure over the passed
     * state so it applies identically to the active chat (_state) and to a
     * background chat's scoped copy (updateSessionScoped).
     */
    private fun startSessionState(
        current: AppUiState,
        requestText: String,
        attachments: List<ChatAttachment>,
        loadedSkillName: String? = null,
    ): AppUiState {
        val startedAt = System.currentTimeMillis()
        val thinkItem = ActivityItem("Think", requestPlanningSummary(requestText, current.agentKind), false)
        val initialScratchpad = deriveScratchpadItems(current.activeRoadmap, listOf(thinkItem), true)
        return current.copy(
            messages = current.messages +
                ChatMessage(fromUser = true, text = requestText, attachments = attachments) +
                listOfNotNull(loadedSkillName?.let { ChatMessage(fromUser = false, text = skillLoadedText(it)) }),
            pendingAttachments = emptyList(),
            isRunning = true,
            streamingMessageId = null,
            activity = listOf(ActivityItem("Understanding your request", "Preparing a safe plan", false)) + current.activity,
            liveProcess = listOf(thinkItem),
            scratchpadItems = initialScratchpad,
            liveThinking = true,
            activeThinkingBlockId = null,
            taskStartedAtMillis = startedAt,
            taskFinishedAtMillis = null,
            workSegmentStartedAtMillis = startedAt,
            currentTaskRequest = requestText,
            lastTaskOutcome = null,
            pendingApproval = null,
        )
    }

    private fun resolveMentionedWorkspacePaths(prompt: String, project: Project): List<String> =
        agentChatController.resolveMentionedWorkspacePaths(prompt, projectWorkspaceRoot(project))
    fun answerApproval(approved: Boolean) {
        answerApprovalWithLevel(com.codeair.mhe.security.PermissionLevel.ONCE, approved)
    }

    fun answerApprovalWithLevel(level: com.codeair.mhe.security.PermissionLevel, approved: Boolean) {
        val request = state.value.pendingApproval ?: return
        val project = _state.value.activeProject
        // Grant target must match what the gateway matches grants against:
        // the file path, the exact command, or the browser target.
        val target = request.affectedPaths.firstOrNull()
            ?: request.commandPreview?.takeIf { it.isNotBlank() }
            ?: request.toolName
        val category = when {
            request.toolName.contains("delete", true) || request.toolName.contains("remove", true) ->
                com.codeair.mhe.security.PermissionCategory.FILE_DELETE
            // Launch-gate cards carry the agent label ("Antigravity CLI",
            // "DeepSeek Harness", "Codex", "Gemini API") as the tool name;
            // they authorize a shell launch, so a Chat grant for them must
            // be SHELL_EXEC, or the gate's next authorize call would never
            // match it.
            request.toolName.contains("antigravity", true) ||
                request.toolName.contains("deepseek", true) ||
                request.toolName.equals("Codex", true) ||
                request.toolName.contains("gemini api", true) ->
                com.codeair.mhe.security.PermissionCategory.SHELL_EXEC
            else -> when (com.codeair.mhe.security.toolCategoryForToolName(request.toolName)) {
                com.codeair.mhe.security.ToolCategory.READ ->
                    com.codeair.mhe.security.PermissionCategory.FILE_READ
                com.codeair.mhe.security.ToolCategory.EDIT ->
                    com.codeair.mhe.security.PermissionCategory.FILE_WRITE
                com.codeair.mhe.security.ToolCategory.COMMAND ->
                    com.codeair.mhe.security.PermissionCategory.SHELL_EXEC
                com.codeair.mhe.security.ToolCategory.BROWSER ->
                    com.codeair.mhe.security.PermissionCategory.BROWSER
            }
        }
        // The chat that owns this approval: the run's session maps to its
        // chat, falling back to the active chat. Null when unknown, in
        // which case a Chat grant safely records nothing.
        val chatKey = com.codeair.mhe.security.chatGrantKey(
            project?.slug ?: project?.id,
            sessionChats[request.sessionId] ?: _state.value.activeChatId,
        )
        if (approved) {
            permissionPolicyEngine.grantPermission(
                category = category,
                level = level,
                targetPattern = target,
                projectId = project?.slug ?: project?.id,
                sessionId = request.sessionId,
                chatId = chatKey
            )
        }
        _state.update { it.copy(pendingApproval = null) }
        MobileHarnessApplication.appScope.launch {
            project?.let { sessionBridge(it.id).respondToApprovalWithLevel(request, approved, level) }
        }
    }

    fun stopTask() {
        val project = _state.value.activeProject ?: return
        val scoped = sessionScopeFor(project.id)
        if (!scoped.isRunning && !scoped.runtimeRecoveryCanResume) return
        val sessionId = scoped.activeSessionId
        sessionId?.let { sid ->
            sessionRecoveryStates.remove(sid)?.job?.cancel()
            ignoredSessionIds += sid
            if (ignoredSessionIds.size > 100) ignoredSessionIds.remove(ignoredSessionIds.first())
            sessionRuntimeRequests.remove(sid)
            sessionChats.remove(sid)
            sessionProjects.remove(sid)
            agentSessionController.cancelSession(sid)
        }
        updateSessionScoped(project.id) {
            it.copy(
                isRunning = false,
                streamingMessageId = null,
                activeSessionId = null,
                pendingApproval = null,
                runtimeRecoveryStatus = null,
                runtimeRecoveryAttempt = 0,
                runtimeRecoveryCanResume = false,
            )
        }
        // A stopped run stops its team too: queued team steps are dropped
        // so they can never start later, and the team is honestly finished.
        if (_state.value.teamRun?.active == true) {
            cancelTeamPrompts()
            _state.update { current ->
                val team = current.teamRun
                current.copy(teamRun = if (team != null && team.active) teamStopped(team, System.currentTimeMillis()) else team)
            }
        }
        val bridge = projectBridgePool.get(project.id, _state.value.agentKind)
        MobileHarnessApplication.appScope.launch {
            if (sessionId != null) bridge?.stopSession(sessionId)
            runCatching {
                val intent = Intent(getApplication<Application>(), RuntimeExecutionService::class.java).apply {
                    action = RuntimeExecutionService.ACTION_CANCELLED
                    putExtra(RuntimeExecutionService.EXTRA_SESSION_ID, sessionId)
                }
                getApplication<Application>().startService(intent)
            }
        }
    }

    fun undoLastChanges() {
        val project = _state.value.activeProject ?: return
        viewModelScope.launch {
            val restored = sessionBridge(project.id).undoLastChanges(project.id)
            _state.update { current ->
                current.copy(
                    changes = if (restored) emptyList() else current.changes,
                    activity = listOf(
                        ActivityItem(
                            if (restored) "Changes undone" else "Undo unavailable",
                            if (restored) "Restored files to their state before the task" else "No restorable checkpoint was found",
                        ),
                    ) + current.activity,
                )
            }
            if (restored) refreshProjectFiles()
        }
    }

    fun keepLastChanges() {
        val project = _state.value.activeProject ?: return
        viewModelScope.launch {
            sessionBridge(project.id).acceptLastChanges(project.id)
            _state.update {
                it.copy(
                    changes = emptyList(),
                    activity = listOf(ActivityItem("Changes kept", "Accepted the task's file changes")) + it.activity,
                )
            }
        }
    }

    fun undoFileChange(path: String) {
        val project = _state.value.activeProject ?: return
        viewModelScope.launch {
            if (sessionBridge(project.id).undoFileChange(project.id, path)) {
                _state.update { current -> current.copy(changes = current.changes.filterNot { it.path == path }) }
                refreshProjectFiles()
            }
        }
    }

    fun keepFileChange(path: String) {
        val project = _state.value.activeProject ?: return
        viewModelScope.launch {
            if (sessionBridge(project.id).acceptFileChange(project.id, path)) {
                _state.update { current -> current.copy(changes = current.changes.filterNot { it.path == path }) }
            }
        }
    }

    private fun isNoisyRuntimeItem(item: ActivityItem): Boolean =
        agentChatController.isNoisyRuntimeItem(item)

    private fun toolPlanSummary(toolName: String, detail: String): String =
        agentChatController.toolPlanSummary(toolName, detail)

    private fun requestPlanningSummary(
        request: String,
        agentKind: AgentKind,
        toolName: String? = null,
        detail: String = "",
    ): String = agentChatController.requestPlanningSummary(request, agentKind.title, toolName, detail)

    private fun finishWorkSegment(current: AppUiState, finishedAt: Long = System.currentTimeMillis()): AppUiState {
        val (updatedMessages, _) = agentChatController.finishWorkSegment(
            messages = current.messages,
            liveProcess = current.liveProcess,
            liveThinking = current.liveThinking,
            workSegmentStartedAtMillis = current.workSegmentStartedAtMillis,
            taskStartedAtMillis = current.taskStartedAtMillis,
            finishedAt = finishedAt,
        )
        val finishedInterruptedId = "interrupted-${current.activeSessionId ?: current.activeChatId}"
        return current.copy(
            messages = updatedMessages.filterNot { it.id == finishedInterruptedId },
            liveProcess = emptyList(),
            liveThinking = false,
            activeThinkingBlockId = null,
            workSegmentStartedAtMillis = null,
        )
    }

    private fun dropActiveSessionInterruptedRow(messages: List<ChatMessage>): List<ChatMessage> {
        val sessionId = _state.value.activeSessionId ?: return messages
        if (!_state.value.isRunning) return messages
        return messages.filterNot { it.id == "interrupted-$sessionId" }
    }

    /** Adds the complete request duration to the response produced after the latest user message. */
    private fun attachTaskDuration(current: AppUiState, finishedAt: Long): AppUiState =
        current.copy(messages = agentChatController.attachTaskDuration(current.messages, current.taskStartedAtMillis, finishedAt))

    private fun appendWorkItem(current: AppUiState, item: ActivityItem): AppUiState {
        if (isNoisyRuntimeItem(item)) return current
        return current.copy(
            liveProcess = current.liveProcess.map { if (!it.isComplete) it.copy(isComplete = true) else it } + item,
            liveThinking = false,
            workSegmentStartedAtMillis = current.workSegmentStartedAtMillis ?: System.currentTimeMillis(),
        )
    }

    private fun applySliceToState(base: AppUiState, slice: ProjectSessionState): AppUiState = base.copy(
        messages = slice.messages,
        projectChats = slice.projectChats,
        activeChatId = slice.activeChatId,
        pendingApproval = slice.pendingApproval,
        changes = slice.changes,
        activity = slice.activity,
        liveProcess = slice.liveProcess,
        liveThinking = slice.liveThinking,
        activeThinkingBlockId = slice.activeThinkingBlockId,
        taskStartedAtMillis = slice.taskStartedAtMillis,
        taskFinishedAtMillis = slice.taskFinishedAtMillis,
        workSegmentStartedAtMillis = slice.workSegmentStartedAtMillis,
        currentTaskRequest = slice.currentTaskRequest,
        previewReady = slice.previewReady,
        previewUrl = slice.previewUrl,
        providerUsage = slice.providerUsage,
        isRunning = slice.isRunning,
        streamingMessageId = slice.streamingMessageId,
        activeSessionId = slice.activeSessionId,
        interruptedSession = slice.interruptedSession,
        runtimeRecoveryStatus = slice.runtimeRecoveryStatus,
        runtimeRecoveryAttempt = slice.runtimeRecoveryAttempt,
        runtimeRecoveryCanResume = slice.runtimeRecoveryCanResume,
        queuedPrompts = slice.queuedPrompts,
        activeRoadmap = slice.activeRoadmap,
        scratchpadItems = slice.scratchpadItems,
        lastTaskOutcome = slice.lastTaskOutcome,
    )

    private fun sliceFromState(
        projectId: String,
        state: AppUiState,
        previous: ProjectSessionState? = projectSessionStates.value[projectId],
    ): ProjectSessionState = ProjectSessionState(
        projectId = projectId,
        messages = state.messages,
        projectChats = state.projectChats,
        activeChatId = state.activeChatId,
        pendingApproval = state.pendingApproval,
        changes = state.changes,
        activity = state.activity,
        liveProcess = state.liveProcess,
        liveThinking = state.liveThinking,
        activeThinkingBlockId = state.activeThinkingBlockId,
        taskStartedAtMillis = state.taskStartedAtMillis,
        taskFinishedAtMillis = state.taskFinishedAtMillis,
        workSegmentStartedAtMillis = state.workSegmentStartedAtMillis,
        currentTaskRequest = state.currentTaskRequest,
        previewReady = state.previewReady,
        previewUrl = state.previewUrl,
        providerUsage = state.providerUsage,
        isRunning = state.isRunning,
        streamingMessageId = state.streamingMessageId,
        activeSessionId = state.activeSessionId,
        interruptedSession = state.interruptedSession,
        runtimeRecoveryStatus = state.runtimeRecoveryStatus,
        runtimeRecoveryAttempt = state.runtimeRecoveryAttempt,
        runtimeRecoveryCanResume = state.runtimeRecoveryCanResume,
        queuedPrompts = state.queuedPrompts,
        activeRoadmap = state.activeRoadmap,
        scratchpadItems = state.scratchpadItems,
        pendingOrchestratorTransition = previous?.pendingOrchestratorTransition,
        lastTaskOutcome = state.lastTaskOutcome,
    )

    /** Owning chat for a runtime session, from the start-time record or the
     * persisted controller record. Null when unknown (legacy sessions). */
    private fun sessionChatIdFor(sessionId: String): String? =
        sessionChats[sessionId] ?: agentSessionController.sessionChatId(sessionId)

    private fun sessionScopeFor(projectId: String, chatId: String? = null): AppUiState {
        val current = _state.value
        if (projectId == current.activeProject?.id && (chatId == null || chatId == current.activeChatId)) return current
        if (chatId != null) {
            // Per-chat stash (seeded from disk on first touch) so background
            // chats keep their own transcripts, progress, and outcomes.
            val stash = chatLiveStash[chatId]
            if (stash != null) return applyChatSliceToState(current, stash, chatId)
            val diskMessages = preferences.loadMessages(projectId, chatId)
            return current.copy(
                activeChatId = chatId,
                messages = diskMessages,
                queuedPrompts = preferences.loadQueuedPrompts(projectId, chatId),
            )
        }
        val slice = projectSessionStates.value[projectId] ?: ProjectSessionState(projectId = projectId)
        return applySliceToState(current, slice)
    }

    private fun updateSessionScoped(projectId: String, chatId: String? = null, transform: (AppUiState) -> AppUiState) {
        if (projectId == _state.value.activeProject?.id && (chatId == null || chatId == _state.value.activeChatId)) {
            _state.update(transform)
            return
        }
        if (chatId != null) {
            val seed = chatLiveStash[chatId] ?: run {
                val diskMessages = preferences.loadMessages(projectId, chatId)
                ProjectSessionState(
                    projectId = projectId,
                    activeChatId = chatId,
                    messages = diskMessages,
                    queuedPrompts = preferences.loadQueuedPrompts(projectId, chatId),
                )
            }
            val updated = transform(applyChatSliceToState(_state.value, seed, chatId))
            chatLiveStash[chatId] = chatSliceFromState(projectId, chatId, updated)
            return
        }
        val slice = projectSessionStates.value[projectId] ?: ProjectSessionState(projectId = projectId)
        val updated = transform(applySliceToState(_state.value, slice))
        projectSessionStates.update { it + (projectId to sliceFromState(projectId, updated, slice)) }
    }

    /**
     * Stash the visible chat's live state before leaving it (chat switch or
     * project switch). Also refreshes the project slice so slice-based reads
     * stay consistent. Stashes are evicted when they grow past 32 entries
     * (non-running chats first) so long sessions do not leak memory.
     */
    private fun stashActiveChat() {
        val current = _state.value
        val chatId = current.activeChatId ?: return
        val projectId = current.activeProject?.id ?: return
        chatLiveStash[chatId] = chatSliceFromState(projectId, chatId, current)
        if (chatLiveStash.size > 32) {
            chatLiveStash.entries
                .filter { !it.value.isRunning }
                .sortedBy { it.value.taskStartedAtMillis ?: 0L }
                .take(chatLiveStash.size - 32)
                .forEach { chatLiveStash.remove(it.key) }
        }
        persistSessionSlice(projectId)
    }

    private fun persistSessionSlice(projectId: String) {
        val slice = sliceFromState(projectId, _state.value)
        projectSessionStates.update { it + (projectId to slice) }
    }

    private fun onRuntimeEvent(event: RuntimeEvent) {
        val projectId = sessionProjects[event.sessionId]
            ?: agentSessionController.sessionProjectId(event.sessionId)
            ?: _state.value.activeProject?.id
            ?: return
        onRuntimeEvent(projectId, event)
    }

    private fun onRuntimeEvent(projectId: String, event: RuntimeEvent) {
        if (event.sessionId in ignoredSessionIds) return
        if (event is RuntimeEvent.SessionStarted) {
            // Keep the chat recorded at start time (beginSession/resume);
            // only fall back to the controller/slice when no record exists.
            if (sessionChats[event.sessionId] == null) {
                sessionChats[event.sessionId] =
                    agentSessionController.sessionChatId(event.sessionId)
                        ?: sessionScopeFor(projectId).activeChatId.orEmpty()
            }
            sessionProjects[event.sessionId] = projectId
        }
        if (event is RuntimeEvent.AssistantDelta) {
            val buffer = pendingAssistantDeltas.getOrPut(event.sessionId) { StringBuilder() }
            synchronized(buffer) { buffer.append(event.text) }
            if (assistantDeltaFlushJobs[event.sessionId] == null) {
                assistantDeltaFlushJobs[event.sessionId] = viewModelScope.launch {
                    delay(100)
                    flushPendingAssistantDelta(projectId, event.sessionId)
                }
            }
            return
        }

        if (event is RuntimeEvent.FilesChanged && event.paths.isNotEmpty()) {
            onAgentFilesChanged(projectId, event)
        }
        flushPendingAssistantDelta(projectId, event.sessionId)
        if (event is RuntimeEvent.SessionCompleted || event is RuntimeEvent.SessionFailed) {
            sessionModes.remove(event.sessionId)
            safetyGateway.clearSessionMode(event.sessionId)
            planRollbackDone.remove(event.sessionId)
            viewModelScope.launch(Dispatchers.Default) {
                processRuntimeEvent(projectId, event)
            }
            return
        }
        processRuntimeEvent(projectId, event)
    }

    /**
     * Agent safety side effects for one change batch:
     * - Plan mode: edits are fully off. Gated bridges never get here, but a
     *   full-access guest agent without a read-only CLI flag could still
     *   write inside its sandbox, so any Plan change batch is rolled back
     *   through the existing checkpoint undo and cleared from Changes.
     * - Build/Unified: save a per-step checkpoint (diff + rollback in the
     *   Checkpoints list), honouring the auto-checkpoints setting.
     */
    private fun onAgentFilesChanged(projectId: String, event: RuntimeEvent.FilesChanged) {
        val project = _state.value.projects.firstOrNull { it.id == projectId } ?: return
        if (sessionModes[event.sessionId] == ExecutionMode.PLAN) {
            if (!planRollbackDone.add(event.sessionId)) return
            MobileHarnessApplication.appScope.launch {
                val restored = runCatching {
                    sessionBridge(projectId).undoLastChanges(projectId)
                }.getOrDefault(false)
                updateSessionScoped(projectId, sessionChats[event.sessionId]) { current ->
                    current.copy(
                        changes = emptyList(),
                        activity = listOf(
                            ActivityItem(
                                "Plan edits blocked",
                                if (restored) {
                                    "Plan mode is read-only, so ${event.paths.size} changed file(s) were rolled back."
                                } else {
                                    "Plan mode is read-only, but rollback found no checkpoint. Check Changes before building."
                                },
                            ),
                        ) + current.activity,
                    )
                }
                if (restored) refreshProjectFiles()
            }
            return
        }
        if (!preferences.autoCheckpointsEnabled || !project.autoCheckpoints) return
        MobileHarnessApplication.appScope.launch(Dispatchers.IO) {
            runCatching {
                checkpointManager.createStepCheckpoint(
                    projectId = projectId,
                    workspaceDir = projectWorkspaceRoot(project),
                    label = "${event.paths.size} file(s) changed",
                    changedPaths = event.paths,
                )
            }
            if (projectId == _state.value.activeProject?.id) {
                _state.update { it.copy(gitCheckpoints = projectsCoordinator.listWorkspaceCheckpoints()) }
            }
        }
    }

    private fun flushPendingAssistantDelta(projectId: String, sessionId: String) {
        assistantDeltaFlushJobs.remove(sessionId)?.cancel()
        val buffer = pendingAssistantDeltas[sessionId] ?: return
        val text = synchronized(buffer) {
            if (buffer.isEmpty()) return
            val t = buffer.toString()
            buffer.clear()
            t
        }
        processRuntimeEvent(projectId, RuntimeEvent.AssistantDelta(sessionId, text))
    }

    private fun persistProjectMessages(projectId: String, chatId: String? = null) {
        // Chat-routed persist: write the EVENT's chat (stash-backed), never
        // the visible chat — persistMessages() already covers the visible one.
        val view: AppUiState
        val resolvedChatId: String
        if (chatId != null) {
            view = sessionScopeFor(projectId, chatId)
            resolvedChatId = chatId
        } else {
            val slice = projectSessionStates.value[projectId] ?: return
            resolvedChatId = slice.activeChatId ?: return
            view = applySliceToState(_state.value, slice)
        }
        val liveItems = view.liveProcess.filterNot(::isNoisyRuntimeItem)
        val messages = if (liveItems.isEmpty() && !view.liveThinking) {
            view.messages
        } else {
            val startedAt = view.workSegmentStartedAtMillis ?: view.taskStartedAtMillis ?: System.currentTimeMillis()
            val interruptedId = "interrupted-${view.activeSessionId ?: resolvedChatId}"
            if (view.messages.any { it.id == interruptedId }) {
                view.messages
            } else {
                view.messages + ChatMessage(
                    id = interruptedId,
                    fromUser = false,
                    text = "",
                    workItems = liveItems.map { it.copy(isComplete = true) } + ActivityItem(
                        "Task interrupted",
                        "The agent process stopped before reporting completion. Continue this chat to resume its official session.",
                    ),
                    workedMillis = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L),
                )
            }
        }
        transcriptWrites.trySend(TranscriptWrite(projectId, resolvedChatId, messages))
    }

    private fun trimMessages(messages: List<ChatMessage>): List<ChatMessage> =
        if (messages.size > maxInMemoryMessages) messages.takeLast(maxInMemoryMessages) else messages

    /**
     * Roadmap completion on task finish (roadmap-status fix).
     *
     * The badge in RoadmapCard shows "Completed" only when every step is
     * COMPLETED. Previously the SessionCompleted/SessionFailed paths marked
     * steps COMPLETED only when the roadmap was already approved
     * (rm.isApproved), so a roadmap that a finished session actually
     * executed stayed "Awaiting Approval" forever whenever the displayed
     * roadmap was a fresh parse of the execution report (its steps are
     * unchecked, isApproved=false) rather than the approved plan itself.
     * The card renders message.roadmap, so the stale badge sat on the final
     * message even though the work was done.
     *
     * A roadmap counts as executed when the finishing segment either ran
     * under an approved plan (the user approved the build) or changed
     * workspace files (a "Files changed" entry in this segment's live
     * process — FilesChanged events only fire when files really change, and
     * liveProcess is per-segment, cleared by finishWorkSegment). A
     * proposal-only segment changes no files and carries no approval, so
     * genuinely unapproved/unbuilt roadmaps keep showing "Awaiting
     * Approval". SKIPPED steps are never forced to COMPLETED, and
     * isApproved is never touched: completion is derived from step
     * statuses alone, so no approval gate is bypassed. Returns the same
     * instance when nothing changes.
     */
    private fun completeExecutedRoadmap(
        roadmap: ActiveRoadmap?,
        wasApproved: Boolean,
        liveProcess: List<ActivityItem>,
    ): ActiveRoadmap? {
        if (roadmap == null || roadmap.steps.isEmpty()) return roadmap
        if (!sessionDidWork(wasApproved, liveProcess)) return roadmap
        if (roadmap.steps.all { it.status == StepStatus.COMPLETED || it.status == StepStatus.SKIPPED }) return roadmap
        return roadmap.copy(
            steps = roadmap.steps.map { step ->
                if (step.status != StepStatus.SKIPPED) step.copy(status = StepStatus.COMPLETED) else step
            },
        )
    }

    private fun processRuntimeEvent(projectId: String, event: RuntimeEvent) {
        onAgentTerminalEvent(projectId, event)
        val eventChatId = sessionChatIdFor(event.sessionId)
        val scoped = sessionScopeFor(projectId, eventChatId)
        val isActiveProject = projectId == _state.value.activeProject?.id
        val lastUserIdx = scoped.messages.indexOfLast { it.fromUser }
        val hasResponseAlready = scoped.messages.indices.any {
            it > lastUserIdx && !scoped.messages[it].fromUser && scoped.messages[it].text.isNotBlank()
        }
        if (event is RuntimeEvent.SessionFailed && retryAntigravityWithNextAccount(projectId, event, eventChatId)) return
        if (event is RuntimeEvent.SessionFailed && scoped.agentKind == AgentKind.ANTIGRAVITY &&
            (event.reason.contains("sign-in", true) || event.reason.contains("authentication", true) || event.reason.contains("401", true))) {
            antigravityAuthController.invalidateSession(event.reason)
        }
        if (event is RuntimeEvent.SessionFailed && !hasResponseAlready && retryWithNextApiKey(projectId, event, eventChatId)) return
        if (event is RuntimeEvent.SessionFailed && !hasResponseAlready && recoverTransientRuntimeFailure(projectId, event, eventChatId)) return
        var backgroundTransition: OrchestratorTransition? = null
        updateSessionScoped(projectId, eventChatId) { current ->
            if (!current.isRunning) {
                current
            } else if (current.activeSessionId != null && current.activeSessionId != event.sessionId) {
                current
            } else when (event) {
                is RuntimeEvent.SessionStarted -> {
                    sessionRecoveryStates[event.sessionId]?.job?.cancel()
                    sessionRecoveryStates[event.sessionId] = SessionRecoveryState()
                    current.copy(
                        activeSessionId = event.sessionId,
                        runtimeRecoveryStatus = null,
                        runtimeRecoveryCanResume = false,
                        activity = current.activity.mapIndexed { index, item -> if (index == 0) item.copy(isComplete = true) else item },
                    )
                }
                is RuntimeEvent.AssistantDelta -> {
                    val timeline = if (current.liveThinking || current.liveProcess.any { !isNoisyRuntimeItem(it) }) {
                        finishWorkSegment(current)
                    } else {
                        current
                    }
                    val updatedMessages = agentChatController.appendAssistantDelta(timeline.messages, event.text)
                    val streamId = updatedMessages.lastOrNull()?.takeIf { !it.fromUser }?.id
                    timeline.copy(messages = trimMessages(updatedMessages), streamingMessageId = streamId)
                }
                is RuntimeEvent.ReasoningProgress -> {
                    val existingIndex = current.liveProcess.indexOfLast { it.title == "Think" }
                    // The request-level Think summary is seeded once in sendPrompt.
                    // After that segment has been committed to the timeline, later
                    // agent turns must not repeat the same request summary.
                    if (existingIndex < 0) return@updateSessionScoped current
                    val reasoning = ActivityItem(
                        title = "Think",
                        detail = current.liveProcess.getOrNull(existingIndex)?.detail
                            ?: requestPlanningSummary(current.currentTaskRequest.orEmpty(), current.agentKind),
                        isComplete = false,
                    )
                    val process = if (existingIndex >= 0) {
                        current.liveProcess.toMutableList().also { it[existingIndex] = reasoning }
                    } else {
                        current.liveProcess + reasoning
                    }
                    current.copy(
                        liveProcess = process,
                        liveThinking = true,
                        workSegmentStartedAtMillis = current.workSegmentStartedAtMillis ?: System.currentTimeMillis(),
                    )
                }
                is RuntimeEvent.ReasoningSummary -> {
                    val summary = event.summary.trim()
                    val process = current.liveProcess.toMutableList()
                    val existingIndex = process.indexOfLast { !it.isComplete && it.title == "Think" }
                    if (event.startsNewBlock) {
                        process.indices.forEach { index ->
                            if (!process[index].isComplete) process[index] = process[index].copy(isComplete = true)
                        }
                        val initial = summary.ifBlank { "Thinking…" }
                        val replaceFallback = current.activeThinkingBlockId == null &&
                            process.size == 1 && process.first().title == "Think"
                        if (replaceFallback) {
                            process[0] = ActivityItem("Think", initial, event.isFinal)
                        } else {
                            process += ActivityItem("Think", initial, event.isFinal)
                        }
                    } else if (current.activeThinkingBlockId == event.blockId && existingIndex >= 0 && summary.isNotBlank()) {
                        process[existingIndex] = process[existingIndex].copy(
                            detail = summary,
                            isComplete = event.isFinal,
                        )
                    } else {
                        return@updateSessionScoped current
                    }
                    current.copy(
                        liveProcess = process,
                        liveThinking = !event.isFinal,
                        activeThinkingBlockId = if (event.isFinal) null else event.blockId,
                        workSegmentStartedAtMillis = current.workSegmentStartedAtMillis ?: System.currentTimeMillis(),
                    )
                }
                is RuntimeEvent.ToolStarted -> {
                    val process = current.liveProcess.map { item ->
                        if (!item.isComplete) item.copy(isComplete = true) else item
                    }
                    val toolItem = ActivityItem("Running ${event.toolName}", event.detail, false, isCommand = event.toolName == "Bash")
                    val updatedProcess = process + toolItem
                    val scratchpad = deriveScratchpadItems(current.activeRoadmap, updatedProcess, true)
                    val planned = current.copy(
                        liveProcess = process,
                        scratchpadItems = scratchpad,
                        liveThinking = false,
                        activeThinkingBlockId = null,
                        activity = listOf(
                            ActivityItem("Running ${event.toolName}", event.detail, false, isCommand = event.toolName == "Bash"),
                        ) + current.activity.map { if (!it.isComplete) it.copy(isComplete = true) else it },
                    )
                    appendWorkItem(
                        planned,
                        toolItem,
                    )
                }
                is RuntimeEvent.RuntimeLog -> appendWorkItem(
                    current.copy(activity = listOf(ActivityItem(event.title, event.detail)) + current.activity),
                    ActivityItem(event.title, event.detail),
                )
                is RuntimeEvent.ToolRequested -> appendWorkItem(current.copy(
                    pendingApproval = event.request,
                    activity = listOf(ActivityItem("Waiting for approval", event.request.explanation, false)) + current.activity,
                ), ActivityItem("Waiting for approval", event.request.explanation, false))
                is RuntimeEvent.ToolApproved -> appendWorkItem(current.copy(
                    pendingApproval = null,
                    activity = listOf(ActivityItem("Applying approved changes", "Editing project files", false)) + current.activity,
                ), ActivityItem("Action approved", "${current.agentKind.title} is continuing the task", false))
                is RuntimeEvent.ToolRejected -> appendWorkItem(current.copy(
                    pendingApproval = null,
                ), ActivityItem("Action rejected", "${current.agentKind.title} will continue without this action"))
                is RuntimeEvent.ToolOutput -> current
                is RuntimeEvent.ToolCompleted -> {
                    val runningIndex = current.liveProcess.indexOfLast {
                        !it.isComplete && it.title == "Running ${event.toolName}"
                    }
                    val process = if (runningIndex >= 0) {
                        current.liveProcess.toMutableList().also { items ->
                            val runningItem = items[runningIndex]
                            items[runningIndex] = ActivityItem(
                                "${event.toolName} completed",
                                runningItem.detail.ifBlank { event.summary },
                                isCommand = event.toolName == "Bash",
                            )
                        }
                    } else {
                        current.liveProcess + ActivityItem(
                            "${event.toolName} completed",
                            event.summary,
                            isCommand = event.toolName == "Bash",
                        )
                    }
                    val scratchpad = deriveScratchpadItems(current.activeRoadmap, process, true)
                    current.copy(
                        activity = listOf(ActivityItem(event.summary, event.toolName)) + current.activity,
                        liveProcess = process,
                        scratchpadItems = scratchpad,
                        liveThinking = false,
                        workSegmentStartedAtMillis = current.workSegmentStartedAtMillis ?: System.currentTimeMillis(),
                    )
                }
                is RuntimeEvent.FilesChanged -> current.copy(
                    changes = event.changes,
                    liveThinking = false,
                    liveProcess = if (event.paths.isEmpty()) current.liveProcess else current.liveProcess +
                        ActivityItem(
                            "Files changed",
                            event.paths.take(4).joinToString(", ") + if (event.paths.size > 4) " +${event.paths.size - 4} more" else "",
                        ),
                    workSegmentStartedAtMillis = current.workSegmentStartedAtMillis ?: System.currentTimeMillis(),
                )
                is RuntimeEvent.UsageReported -> current.copy(
                    providerUsage = current.providerUsage?.plus(event.usage) ?: event.usage,
                )
                is RuntimeEvent.PreviewStarted -> current.copy(
                    previewReady = true,
                    previewUrl = event.url,
                    activity = listOf(ActivityItem("Preview ready", event.url)) + current.activity,
                    liveProcess = current.liveProcess + ActivityItem("Preview ready", event.url),
                    liveThinking = false,
                    workSegmentStartedAtMillis = current.workSegmentStartedAtMillis ?: System.currentTimeMillis(),
                )
                is RuntimeEvent.SessionCompleted -> {
                    val finishedAt = System.currentTimeMillis()
                    val totalDurationText = current.taskStartedAtMillis?.let { start ->
                        formatDurationText(((finishedAt - start) / 1000L).coerceAtLeast(1L))
                    } ?: "a few seconds"
                    sessionRecoveryStates.remove(event.sessionId)
                    // A plain question changes no files and runs no approved
                    // plan: it is answered, not completed. Only a segment
                    // that did implementation work gets the COMPLETED
                    // transition, the completion line, and the outcome banner.
                    val didWork = sessionDidWork(
                        wasApproved = current.activeRoadmap?.isApproved == true,
                        liveProcess = current.liveProcess,
                    )
                    val segmentFinishedState = finishWorkSegment(current, finishedAt)
                    val stateWithResponse = if (didWork) {
                        ensureCompletionMessage(segmentFinishedState, totalDurationText)
                    } else {
                        segmentFinishedState
                    }
                    val completedActiveRoadmap = current.activeRoadmap?.let { rm ->
                        if (rm.isApproved) {
                            rm.copy(steps = rm.steps.map { if (it.status != StepStatus.SKIPPED) it.copy(status = StepStatus.COMPLETED) else it })
                        } else {
                            rm
                        }
                    }
                    val compactedMessages = agentChatController.compactSystemMessageDumps(stateWithResponse.messages)
                    val segmentStartIndex = compactedMessages.indexOfLast { it.fromUser }
                    val allowFreshRoadmapParse = current.activeRoadmap?.isApproved != true
                    val messagesWithRoadmap = compactedMessages.mapIndexed { index, msg ->
                        val isRecent = index >= compactedMessages.size - 20
                        if (msg.roadmap?.id == current.activeRoadmap?.id && completedActiveRoadmap != null) {
                            msg.copy(roadmap = completedActiveRoadmap)
                        } else if (allowFreshRoadmapParse && index > segmentStartIndex && isRecent && !msg.fromUser && msg.roadmap == null && msg.text.isNotBlank() &&
                            msg.text.length <= 30000) {
                            val parsed = agentChatController.roadmapForMessage(msg.text, stateWithResponse.executionMode)
                            if (parsed != null) msg.copy(roadmap = parsed) else msg
                        } else {
                            msg
                        }
                    }
                    val newlyParsedRoadmap = messagesWithRoadmap.mapNotNull { it.roadmap }.lastOrNull()
                    val latestRoadmap = if (!current.executionMode.isDirect && newlyParsedRoadmap != null && newlyParsedRoadmap.id != current.activeRoadmap?.id) {
                        newlyParsedRoadmap
                    } else {
                        completedActiveRoadmap ?: newlyParsedRoadmap ?: current.activeRoadmap
                    }
                    // Roadmap-status fix: the displayed roadmap may be a fresh
                    // parse of this segment's execution report (unchecked
                    // steps, unapproved) rather than the approved plan. When
                    // this segment executed the work, mark it COMPLETED so
                    // the card stops saying "Awaiting Approval". The card
                    // renders message.roadmap, so rewrite the carrying
                    // messages too, not just activeRoadmap.
                    val executedRoadmap = completeExecutedRoadmap(
                        latestRoadmap,
                        wasApproved = current.activeRoadmap?.isApproved == true,
                        liveProcess = current.liveProcess,
                    )
                    val completedMessages = if (executedRoadmap != null && executedRoadmap !== latestRoadmap && latestRoadmap != null) {
                        messagesWithRoadmap.map { msg ->
                            if (msg.roadmap?.id == latestRoadmap.id) msg.copy(roadmap = executedRoadmap) else msg
                        }
                    } else {
                        messagesWithRoadmap
                    }
                    val scratchpad = deriveScratchpadItems(executedRoadmap, emptyList(), false)
                    agentSessionController.completeSession(
                        event.sessionId,
                        if (didWork) "Task completed successfully" else "Answered",
                    )
                    if (didWork) {
                        if (isActiveProject) {
                            agentOrchestrator.transition(com.codeair.mhe.session.EngineeringState.COMPLETED, "Task completed successfully")
                        } else {
                            backgroundTransition = OrchestratorTransition(
                                com.codeair.mhe.session.EngineeringState.COMPLETED,
                                "Task completed successfully",
                            )
                        }
                    } else if (isActiveProject) {
                        agentOrchestrator.transition(com.codeair.mhe.session.EngineeringState.IDLE, "Answered")
                    } else {
                        backgroundTransition = OrchestratorTransition(
                            com.codeair.mhe.session.EngineeringState.IDLE,
                            "Answered",
                        )
                    }
                    attachTaskDuration(stateWithResponse.copy(messages = trimMessages(completedMessages)), finishedAt).copy(
                        isRunning = false,
                        streamingMessageId = null,
                        activeSessionId = null,
                        pendingApproval = null,
                        activeRoadmap = executedRoadmap,
                        scratchpadItems = scratchpad,
                        activity = listOf(
                            if (didWork) {
                                ActivityItem("Task completed", "${current.agentKind.title} finished successfully in $totalDurationText")
                            } else {
                                ActivityItem("Answered", "${current.agentKind.title} answered in $totalDurationText")
                            },
                        ) +
                            current.activity.map { if (!it.isComplete) it.copy(isComplete = true) else it },
                        taskFinishedAtMillis = finishedAt,
                        currentTaskRequest = null,
                        runtimeRecoveryStatus = null,
                        runtimeRecoveryAttempt = 0,
                        runtimeRecoveryCanResume = false,
                        lastTaskOutcome = if (didWork) {
                            TaskOutcome(
                                state = com.codeair.mhe.session.EngineeringState.COMPLETED,
                                title = "Task completed successfully",
                                finishedAtMillis = finishedAt,
                            )
                        } else {
                            null
                        },
                    )
                }
                is RuntimeEvent.SessionFailed -> {
                    agentSessionController.failSession(event.sessionId, event.reason)
                    if (isActiveProject) {
                        agentOrchestrator.transition(com.codeair.mhe.session.EngineeringState.FAILED, "Task failed", event.reason)
                    } else {
                        backgroundTransition = OrchestratorTransition(
                            com.codeair.mhe.session.EngineeringState.FAILED,
                            "Task failed",
                            event.reason,
                        )
                    }
                    val lastUserIndex = current.messages.indexOfLast { it.fromUser }
                    val hasResponseForLastUser = current.messages.indices.any {
                        it > lastUserIndex && !current.messages[it].fromUser && current.messages[it].text.isNotBlank()
                    }
                    if (hasResponseForLastUser && !event.reason.contains("Stopped by user", ignoreCase = true)) {
                        // The assistant already completed and delivered its response for the current user turn.
                        // Trailing exit code or socket teardown must not fail a completed task or append "Task stopped".
                        val finishedAt = System.currentTimeMillis()
                        val totalDurationText = current.taskStartedAtMillis?.let { start ->
                            formatDurationText(((finishedAt - start) / 1000L).coerceAtLeast(1L))
                        } ?: "a few seconds"
                        sessionRecoveryStates.remove(event.sessionId)
                        val segmentFinishedState = finishWorkSegment(current, finishedAt)
                        val completedActiveRoadmap = current.activeRoadmap?.let { rm ->
                            if (rm.isApproved) {
                                rm.copy(steps = rm.steps.map { if (it.status != StepStatus.SKIPPED) it.copy(status = StepStatus.COMPLETED) else it })
                            } else {
                                rm
                            }
                        }
                        val compactedMessages = agentChatController.compactSystemMessageDumps(segmentFinishedState.messages)
                        val segmentStartIndex = compactedMessages.indexOfLast { it.fromUser }
                        val allowFreshRoadmapParse = current.activeRoadmap?.isApproved != true
                        val messagesWithRoadmap = compactedMessages.mapIndexed { index, msg ->
                            val isRecent = index >= compactedMessages.size - 20
                            if (msg.roadmap?.id == current.activeRoadmap?.id && completedActiveRoadmap != null) {
                                msg.copy(roadmap = completedActiveRoadmap)
                            } else if (allowFreshRoadmapParse && index > segmentStartIndex && isRecent && !msg.fromUser && msg.roadmap == null && msg.text.isNotBlank() &&
                                msg.text.length <= 30000) {
                                val parsed = agentChatController.roadmapForMessage(msg.text, segmentFinishedState.executionMode)
                                if (parsed != null) msg.copy(roadmap = parsed) else msg
                            } else {
                                msg
                            }
                        }
                        val failedNewlyParsedRoadmap = messagesWithRoadmap.mapNotNull { it.roadmap }.lastOrNull()
                        val latestRoadmap = if (!current.executionMode.isDirect && failedNewlyParsedRoadmap != null && failedNewlyParsedRoadmap.id != current.activeRoadmap?.id) {
                            failedNewlyParsedRoadmap
                        } else {
                            completedActiveRoadmap ?: failedNewlyParsedRoadmap ?: current.activeRoadmap
                        }
                        // Roadmap-status fix, mirrored from SessionCompleted:
                        // a trailing failure after the response was already
                        // delivered is still a finished task, so its
                        // executed roadmap must not stay "Awaiting Approval".
                        val executedRoadmap = completeExecutedRoadmap(
                            latestRoadmap,
                            wasApproved = current.activeRoadmap?.isApproved == true,
                            liveProcess = current.liveProcess,
                        )
                        val completedMessages = if (executedRoadmap != null && executedRoadmap !== latestRoadmap && latestRoadmap != null) {
                            messagesWithRoadmap.map { msg ->
                                if (msg.roadmap?.id == latestRoadmap.id) msg.copy(roadmap = executedRoadmap) else msg
                            }
                        } else {
                            messagesWithRoadmap
                        }
                        val scratchpad = deriveScratchpadItems(executedRoadmap, emptyList(), false)
                        // Same question-vs-task gate as SessionCompleted: a
                        // trailing failure after an already-delivered answer
                        // must not turn a plain answer into "Task completed".
                        val failedDidWork = sessionDidWork(
                            wasApproved = current.activeRoadmap?.isApproved == true,
                            liveProcess = current.liveProcess,
                        )
                        attachTaskDuration(segmentFinishedState.copy(messages = trimMessages(completedMessages)), finishedAt).copy(
                            isRunning = false,
                            streamingMessageId = null,
                            activeSessionId = null,
                            pendingApproval = null,
                            activeRoadmap = executedRoadmap,
                            scratchpadItems = scratchpad,
                            activity = listOf(
                                if (failedDidWork) {
                                    ActivityItem("Task completed", "${current.agentKind.title} finished successfully in $totalDurationText")
                                } else {
                                    ActivityItem("Answered", "${current.agentKind.title} answered in $totalDurationText")
                                },
                            ) +
                                current.activity.map { if (!it.isComplete) it.copy(isComplete = true) else it },
                            taskFinishedAtMillis = finishedAt,
                            currentTaskRequest = null,
                            runtimeRecoveryStatus = null,
                            runtimeRecoveryAttempt = 0,
                            runtimeRecoveryCanResume = false,
                            lastTaskOutcome = if (failedDidWork) {
                                TaskOutcome(
                                    state = com.codeair.mhe.session.EngineeringState.COMPLETED,
                                    title = "Task completed successfully",
                                    finishedAtMillis = finishedAt,
                                )
                            } else {
                                null
                            },
                        )
                    } else {
                        val finishedAt = System.currentTimeMillis()
                        sessionRecoveryStates.remove(event.sessionId)
                        val scratchpad = deriveScratchpadItems(current.activeRoadmap, emptyList(), false)
                        val failedBase = attachTaskDuration(
                            finishWorkSegment(
                                appendWorkItem(current, ActivityItem("Task stopped", event.reason)),
                                finishedAt,
                            ),
                            finishedAt,
                        )
                        failedBase.copy(
                            messages = agentChatController.compactSystemMessageDumps(failedBase.messages),
                            isRunning = false,
                            streamingMessageId = null,
                            activeSessionId = null,
                            pendingApproval = null,
                            scratchpadItems = scratchpad,
                            toastMessage = sanitizeSessionFailedToast(event.reason),
                            activity = listOf(ActivityItem("Task stopped", event.reason)) + current.activity,
                            taskFinishedAtMillis = finishedAt,
                            currentTaskRequest = null,
                            runtimeRecoveryStatus = null,
                            runtimeRecoveryAttempt = 0,
                            runtimeRecoveryCanResume = false,
                            lastTaskOutcome = TaskOutcome(
                                state = com.codeair.mhe.session.EngineeringState.FAILED,
                                title = "Task failed",
                                finishedAtMillis = finishedAt,
                            ),
                        )
                    }
                }
            }
        }
        backgroundTransition?.let { transition ->
            projectSessionStates.update { current ->
                current + (projectId to (current[projectId] ?: ProjectSessionState(projectId)).copy(pendingOrchestratorTransition = transition))
            }
        }
        val scopedAfter = sessionScopeFor(projectId, eventChatId)
        if (event is RuntimeEvent.SessionCompleted || (event is RuntimeEvent.SessionFailed && !scopedAfter.runtimeRecoveryCanResume)) {
            sessionRuntimeRequests.remove(event.sessionId)
            failedApiKeyIds.clear()
            sessionChats.remove(event.sessionId)
            sessionProjects.remove(event.sessionId)
            pendingAssistantDeltas.remove(event.sessionId)
            assistantDeltaFlushJobs.remove(event.sessionId)?.cancel()
            lastAssistantDeltaPersistAtMillis.remove(event.sessionId)
            sessionRecoveryStates.remove(event.sessionId)?.job?.cancel()
            if (isActiveProject) {
                agentOrchestrator.saveState(getApplication<Application>().filesDir)
            }
            runCatching {
                val intent = Intent(getApplication<Application>(), RuntimeExecutionService::class.java).apply {
                    action = RuntimeExecutionService.ACTION_CANCELLED
                    putExtra(RuntimeExecutionService.EXTRA_SESSION_ID, event.sessionId)
                }
                getApplication<Application>().startService(intent)
            }
        }
        if (event is RuntimeEvent.FilesChanged || event is RuntimeEvent.SessionCompleted ||
            (event is RuntimeEvent.SessionFailed && hasResponseAlready)) {
            touchProject(projectId)
            if (isActiveProject) refreshProjectFiles()
        }
        val lastPersistAt = lastAssistantDeltaPersistAtMillis[event.sessionId] ?: 0L
        if (event !is RuntimeEvent.AssistantDelta ||
            System.currentTimeMillis() - lastPersistAt >= 1_500L
        ) {
            if (isActiveProject && (eventChatId == null || eventChatId == _state.value.activeChatId)) persistMessages(includeLiveProcess = true) else persistProjectMessages(projectId, eventChatId)
            if (event is RuntimeEvent.AssistantDelta) {
                lastAssistantDeltaPersistAtMillis[event.sessionId] = System.currentTimeMillis()
            }
        }
        // P1: a terminal event may leave a queued prompt waiting in this chat.
        // The drain gate reads the settled state, so a queued prompt never
        // starts a new turn while the old one is still running, waiting on an
        // approval, or recoverable — the early-fire bug AntiGravity fixed in
        // 2.30.0 (Nov 9, 2026). A failed or user-stopped task keeps its queue.
        if (event is RuntimeEvent.SessionCompleted || event is RuntimeEvent.SessionFailed) {
            drainNextQueuedPrompt(projectId, eventChatId)
            settleTeamRun(event)
        }
    }

    /**
     * Team bookkeeping for a settled turn. The next step, if any, was
     * already started by the queue drain above (which marks the finished
     * step Done); this only settles a step that has no successor — the
     * last step on success, or the failed step, whose remaining steps
     * are skipped. No-ops for non-team sessions.
     */
    private fun settleTeamRun(event: RuntimeEvent) {
        val team = _state.value.teamRun ?: return
        if (!team.active) return
        when (event) {
            is RuntimeEvent.SessionCompleted -> _state.update { current ->
                val t = current.teamRun ?: return@update current
                current.copy(teamRun = teamStepSettled(t, event.sessionId, true, "Finished", System.currentTimeMillis()))
            }
            is RuntimeEvent.SessionFailed -> _state.update { current ->
                val t = current.teamRun ?: return@update current
                current.copy(teamRun = teamStepSettled(t, event.sessionId, false, event.reason, System.currentTimeMillis()))
            }
            else -> Unit
        }
    }

    /**
     * P1: start the next queued prompt in [chatId] when the previous turn
     * finished cleanly. The prompt leaves the queue before beginSession, so
     * a re-entrant finish event can never start it twice.
     */
    private fun drainNextQueuedPrompt(projectId: String, chatId: String?) {
        val scoped = sessionScopeFor(projectId, chatId)
        val (next, _) = dequeuePrompt(scoped.queuedPrompts)
        if (next == null) return
        if (!shouldDrainPromptQueue(
                isRunning = scoped.isRunning,
                // A finished turn drains the queue: a COMPLETED outcome, or
                // a question turn, which sets taskFinishedAtMillis but no
                // outcome (Fix 2). A failed/stopped turn still sets an
                // outcome, so it never drains here.
                hasCompletedOutcome = scoped.lastTaskOutcome?.state == com.codeair.mhe.session.EngineeringState.COMPLETED ||
                    (scoped.lastTaskOutcome == null && scoped.taskFinishedAtMillis != null),
                hasPendingApproval = scoped.pendingApproval != null,
                canResume = scoped.runtimeRecoveryCanResume,
                queue = scoped.queuedPrompts,
            )) return
        val targetChatId = scoped.activeChatId ?: chatId ?: return
        val project = _state.value.projects.firstOrNull { it.id == projectId } ?: return
        updateSessionScoped(projectId, targetChatId) { it.copy(queuedPrompts = removeQueuedPrompt(it.queuedPrompts, next.id)) }
        persistQueuedPrompts(projectId, targetChatId, sessionScopeFor(projectId, targetChatId).queuedPrompts)
        beginSession(project, next.text, next.attachments, chatId = targetChatId, executionMode = next.mode, roleId = next.roleId, teamRoleId = next.teamRoleId)
    }

    private fun ensureCompletionMessage(state: AppUiState, totalDurationText: String): AppUiState =
        state.copy(messages = agentChatController.ensureCompletionMessage(state.messages, totalDurationText))

    private fun recoverTransientRuntimeFailure(projectId: String, event: RuntimeEvent.SessionFailed, chatId: String? = null): Boolean {
        val scoped = sessionScopeFor(projectId, chatId)
        val isActiveProject = projectId == _state.value.activeProject?.id
        val request = sessionRuntimeRequests[event.sessionId] ?: return false
        if (!scoped.isRunning || (scoped.activeSessionId != null && scoped.activeSessionId != event.sessionId)) return false
        if (!RuntimeFailureClassifier.isTransientNetworkFailure(event.reason)) return false

        val recovery = sessionRecoveryStates.getOrPut(event.sessionId) { SessionRecoveryState() }
        val now = System.currentTimeMillis()
        val recoveryStartedAt = recovery.startedAtMillis ?: now.also { recovery.startedAtMillis = it }
        val elapsedMillis = (now - recoveryStartedAt).coerceAtLeast(0L)
        val maxDurationMillis = runtimeRetryPolicy.maxTotalRetryDurationMillis

        if (elapsedMillis >= maxDurationMillis || recovery.attempt >= runtimeRetryPolicy.maxAutomaticRetries) {
            val friendlyError = "Network connection could not be restored after 3 minutes of retries. Your task and changes are preserved. Please check your internet connection and tap Resume."
            recovery.job?.cancel()
            sessionRecoveryStates.remove(event.sessionId)
            val finishedAt = System.currentTimeMillis()
            updateSessionScoped(projectId, chatId) { state ->
                attachTaskDuration(
                    finishWorkSegment(
                        appendWorkItem(state, ActivityItem("Task stopped", friendlyError)),
                        finishedAt,
                    ),
                    finishedAt,
                ).copy(
                    isRunning = false,
                    streamingMessageId = null,
                    activeSessionId = null,
                    runtimeRecoveryStatus = "Connection lost (3m timeout)",
                    runtimeRecoveryCanResume = true,
                    activity = listOf(ActivityItem("Task stopped", friendlyError)) + state.activity,
                    taskFinishedAtMillis = finishedAt,
                    currentTaskRequest = null,
                )
            }
            if (isActiveProject && (chatId == null || chatId == _state.value.activeChatId)) persistMessages(includeLiveProcess = true) else persistProjectMessages(projectId, chatId)
            NotificationCoordinator.postResult(
                getApplication<Application>(),
                "Task paused · Network error",
                friendlyError,
                true,
            )
            runCatching {
                val intent = Intent(getApplication<Application>(), RuntimeExecutionService::class.java).apply {
                    action = RuntimeExecutionService.ACTION_CANCELLED
                    putExtra(RuntimeExecutionService.EXTRA_SESSION_ID, event.sessionId)
                }
                getApplication<Application>().startService(intent)
            }
            return true
        }

        recovery.job?.cancel()
        recovery.attempt += 1
        val attempt = recovery.attempt
        val retryDelay = runtimeRetryPolicy.delayMillis(attempt, kotlin.random.Random.nextDouble())
            .coerceAtMost((maxDurationMillis - elapsedMillis).coerceAtLeast(1_000L))
        val remainingSeconds = (((maxDurationMillis - elapsedMillis) / 1000L).coerceAtLeast(1L))
        val statusText = "Reconnecting… (${remainingSeconds}s remaining)"

        updateSessionScoped(projectId, chatId) { it.copy(
            activeSessionId = null,
            runtimeRecoveryStatus = statusText,
            runtimeRecoveryAttempt = attempt,
            runtimeRecoveryCanResume = false,
            liveProcess = it.liveProcess,
        ) }
        if (isActiveProject && (chatId == null || chatId == _state.value.activeChatId)) persistMessages(includeLiveProcess = true) else persistProjectMessages(projectId, chatId)

        runCatching {
            val progressIntent = Intent(getApplication<Application>(), RuntimeExecutionService::class.java).apply {
                action = RuntimeExecutionService.ACTION_PROGRESS
                putExtra(RuntimeExecutionService.EXTRA_SESSION_ID, event.sessionId)
                putExtra(RuntimeExecutionService.EXTRA_PROJECT_NAME, request.project.slug)
                putExtra(RuntimeExecutionService.EXTRA_AGENT_NAME, scoped.agentKind.title)
                putExtra(RuntimeExecutionService.EXTRA_DETAIL, "${scoped.agentKind.title} reconnecting network… (${remainingSeconds}s remaining)")
            }
            getApplication<Application>().startService(progressIntent)
        }

        recovery.job = MobileHarnessApplication.appScope.launch {
            delay(retryDelay)
            val live = sessionScopeFor(projectId, chatId)
            if (!live.isRunning || sessionRuntimeRequests[event.sessionId] !== request) return@launch
            val updatedElapsed = System.currentTimeMillis() - recoveryStartedAt
            val currentRemaining = (((maxDurationMillis - updatedElapsed) / 1000L).coerceAtLeast(1L))
            updateSessionScoped(projectId, chatId) { it.copy(
                runtimeRecoveryStatus = "Reconnecting… (${currentRemaining}s remaining)",
                liveProcess = it.liveProcess,
            ) }
            runCatching {
                request.runtime.startSession(request.project.id, request.project.slug, request.project.kind, request.prompt, request.history, request.provider, chatId = chatId)
            }.onFailure { error ->
                val failureReason = RuntimeFailureClassifier.friendlyNetworkErrorMessage(error.message.orEmpty())
                onRuntimeEvent(projectId, RuntimeEvent.SessionFailed(event.sessionId, failureReason))
            }
        }
        return true
    }

    fun resumeInterruptedTask() {
        val project = _state.value.activeProject
        val activeChatId = _state.value.activeChatId
        // Prefer the ACTIVE chat's own session request: the old project-wide
        // firstOrNull could resume another chat's prompt in this chat.
        val prompt = project?.let { p ->
            sessionRuntimeRequests.entries.firstOrNull { (sid, req) ->
                req.project.id == p.id && (activeChatId == null || sessionChats[sid] == activeChatId)
            }?.value?.prompt
                ?: sessionRuntimeRequests.values.firstOrNull { it.project.id == p.id }?.prompt
        }
            ?: _state.value.currentTaskRequest
            ?: _state.value.messages.lastOrNull { it.fromUser }?.text
            ?: return
        resumeTaskExecution(prompt = prompt, roadmap = _state.value.activeRoadmap)
    }

    private fun resumeTaskExecution(prompt: String, roadmap: ActiveRoadmap? = null) {
        val current = _state.value
        val project = current.activeProject ?: return
        if (current.isRunning) return

        sessionRecoveryStates.entries
            .filter { sessionProjects[it.key] == project.id }
            .forEach { it.value.job?.cancel() }
        sessionRecoveryStates.entries.removeIf { sessionProjects[it.key] == project.id }

        val lastUserMsg = current.messages.lastOrNull { it.fromUser }
        val resumePrompt = prompt.ifBlank {
            current.currentTaskRequest ?: lastUserMsg?.text.orEmpty()
        }
        if (resumePrompt.isBlank()) return

        // Strip trailing stopped/error messages so chat resumes cleanly
        val cleanedMessages = agentChatController.compactSystemMessageDumps(
            current.messages.filterNot { msg ->
                !msg.fromUser && msg.text.contains("Task stopped", ignoreCase = true)
            },
        )

        val targetRoadmap = roadmap ?: current.activeRoadmap
        val isRoadmapBuild = targetRoadmap != null && targetRoadmap.isApproved &&
            targetRoadmap.steps.any { it.status == StepStatus.PENDING || it.status == StepStatus.IN_PROGRESS }

        val effectivePrompt = if (isRoadmapBuild && !resumePrompt.contains("<execution_mode")) {
            buildString {
                appendLine("<execution_mode name=\"UNIFIED_BUILD\">")
                appendLine("Resuming previously interrupted roadmap execution.")
                appendLine("Roadmap Title: ${targetRoadmap.title}")
                if (targetRoadmap.summary.isNotBlank()) {
                    appendLine("Summary: ${targetRoadmap.summary}")
                }
                appendLine("Steps to execute:")
                targetRoadmap.steps.forEachIndexed { idx, step ->
                    val statusMark = if (step.status == StepStatus.COMPLETED) "[x]" else "[ ]"
                    appendLine("${idx + 1}. $statusMark ${step.title}")
                    if (step.description.isNotBlank()) {
                        appendLine("   Details: ${step.description}")
                    }
                    if (step.filesAffected.isNotEmpty()) {
                        appendLine("   Files: ${step.filesAffected.joinToString(", ")}")
                    }
                }
                appendLine("Continue building now end-to-end. Implement remaining code changes, build, verify, and complete all steps.")
                appendLine("Once finished, report verification details and conclude directly. Do NOT output a new roadmap or ask the user to Approve & Build again.")
                appendLine("</execution_mode>")
            }
        } else {
            resumePrompt
        }

        val startedAt = System.currentTimeMillis()
        val thinkItem = ActivityItem("Think", "Resuming task: " + requestPlanningSummary(effectivePrompt, current.agentKind), false)
        val initialScratchpad = deriveScratchpadItems(targetRoadmap, listOf(thinkItem), true)

        _state.update { state ->
            state.copy(
                messages = cleanedMessages,
                isRunning = true,
                streamingMessageId = null,
                liveThinking = true,
                activeSessionId = null,
                runtimeRecoveryStatus = null,
                runtimeRecoveryAttempt = 0,
                runtimeRecoveryCanResume = false,
                interruptedSession = null,
                liveProcess = listOf(thinkItem),
                scratchpadItems = initialScratchpad,
                activeThinkingBlockId = null,
                taskStartedAtMillis = startedAt,
                taskFinishedAtMillis = null,
                workSegmentStartedAtMillis = startedAt,
                currentTaskRequest = effectivePrompt,
                lastTaskOutcome = null,
                activity = listOf(ActivityItem("Resuming task", "Reconnecting and continuing work…", false)) + state.activity,
            )
        }

        val activeProj = state.value.activeProject
        if (activeProj != null) {
            val workspaceDir = File(getApplication<Application>().filesDir, "projects/${activeProj.id}")
            agentOrchestrator.startTask(
                projectId = activeProj.id,
                workspaceDir = workspaceDir,
                userGoal = effectivePrompt,
                plan = targetRoadmap?.steps?.map { it.title } ?: emptyList(),
                autoCheckpoints = activeProj.autoCheckpoints,
            )
        }
        val resumeSessionId = UUID.randomUUID().toString()
        agentSessionController.startSession(
            sessionId = resumeSessionId,
            projectId = project.id,
            projectTitle = project.name,
            chatId = _state.value.activeChatId.orEmpty(),
            prompt = effectivePrompt,
            roadmap = targetRoadmap,
        )
        touchProject(project.id)
        persistMessages(includeLiveProcess = true)

        val mode = _state.value.executionMode
        sessionModes[resumeSessionId] = mode
        safetyGateway.registerSessionMode(resumeSessionId, mode)
        val modeInstruction = when {
            mode == ExecutionMode.PLAN -> """
<execution_mode name="PLAN">
You are running in PLAN mode.
Your objective: Inspect the project workspace and formulate a comprehensive, actionable execution plan without making any changes to files or code yet.
Start with a short explanation before the roadmap: at most 3 short bullets naming the main issues or risks, plus 1-2 lines on what to do first.
</execution_mode>
""".trimIndent()
            mode == ExecutionMode.BUILD -> """
<execution_mode name="BUILD">
You are running in BUILD mode.
Your objective: Directly understand the user request, plan internally, and immediately begin implementing all required changes end-to-end.
- Read relevant files, edit code, execute build/test commands, verify changes, and report progress.
- Once finished, summarize what was accomplished with full verification details.
</execution_mode>
""".trimIndent()
            mode == ExecutionMode.UNIFIED -> """
<execution_mode name="UNIFIED">
You are running in UNIFIED mode (Plan and Build).
Your objective: Work directly on the request end-to-end. Do NOT output a roadmap first and do NOT ask the user to review or approve anything before building. Once finished, report a short summary of what was done.
</execution_mode>
""".trimIndent()
            else -> ""
        }

        val attachments = lastUserMsg?.attachments.orEmpty()
        val mentionedPaths = resolveMentionedWorkspacePaths(effectivePrompt, project)

        val runtimePrompt = buildString {
            appendLine(effectivePrompt)
            if (modeInstruction.isNotBlank() && !effectivePrompt.contains("<execution_mode")) {
                appendLine()
                appendLine(modeInstruction)
            }
            if (mentionedPaths.isNotEmpty() && !effectivePrompt.contains("<mentioned_files>")) {
                appendLine()
                appendLine("<mentioned_files>")
                appendLine("The user explicitly referenced these workspace files with @mentions. Inspect the referenced files before deciding what to change; they are context pointers, not permission to modify other files.")
                mentionedPaths.forEach { relativePath ->
                    appendLine("- " + guestRootFor(project) + "/" + relativePath)
                }
                appendLine("</mentioned_files>")
            }
            if (attachments.isNotEmpty() && !effectivePrompt.contains("<attached_files>")) {
                appendLine()
                appendLine("<attached_files>")
                attachments.forEach { attachment ->
                    appendLine("- ${attachment.displayName}: ${guestRootFor(project)}/${attachment.relativePath} (${attachment.mimeType})")
                }
                appendLine("These files were explicitly attached by the user. Inspect them only as needed for the request.")
                appendLine("</attached_files>")
            }
            val skillContext = skillManager.buildPromptContext(_state.value.agentKind)
            if (skillContext.isNotBlank() && !effectivePrompt.contains(skillContext.take(30))) {
                appendLine()
                appendLine(skillContext)
            }
            // Issue 10: a resumed /skill task reloads its SKILL.md too.
            val resumedSlash = parseSkillSlashCommand(effectivePrompt)
            if (resumedSlash is SkillSlashCommand.Invoke) {
                val load = skillManager.loadInvokedSkill(resumedSlash.name)
                if (load is SkillManager.InvokedSkillLoad.Loaded &&
                    !effectivePrompt.contains("<invoked_skill")
                ) {
                    appendLine()
                    appendLine(load.context)
                }
            }
        }

        runCatching {
            androidx.core.content.ContextCompat.startForegroundService(
                getApplication<Application>(),
                Intent(getApplication<Application>(), RuntimeExecutionService::class.java).apply {
                    action = RuntimeExecutionService.ACTION_START
                    putExtra(RuntimeExecutionService.EXTRA_SESSION_ID, resumeSessionId)
                    putExtra(RuntimeExecutionService.EXTRA_PROJECT_NAME, project.name)
                    putExtra(RuntimeExecutionService.EXTRA_AGENT_NAME, _state.value.agentKind.title)
                    putExtra(RuntimeExecutionService.EXTRA_DETAIL, "${_state.value.agentKind.title} is resuming task in ${project.name}")
                },
            )
        }

        MobileHarnessApplication.appScope.launch {
            val workspace = withContext(Dispatchers.IO) {
                val root = projectWorkspaceRoot(project)
                skillManager.syncToWorkspace(root)
                root
            }
            val enrichedPrompt = withContext(Dispatchers.IO) {
                val context = contextEngine.buildPromptContext(
                    projectId = project.id,
                    workspace = workspace,
                    request = effectivePrompt,
                    mentionedPaths = mentionedPaths,
                    maxReferences = 12,
                )
                if (context.isBlank()) runtimePrompt else runtimePrompt + "\n\n" + context
            }
            val runtime = sessionBridge(project.id)
            val request = RuntimeRetryRequest(
                runtime = runtime,
                project = project,
                prompt = enrichedPrompt,
                history = cleanedMessages,
                provider = _state.value.provider,
            )
            sessionRuntimeRequests[resumeSessionId] = request
            sessionProjects[resumeSessionId] = project.id
            sessionChats[resumeSessionId] = _state.value.activeChatId.orEmpty()
            runCatching {
                runtime.startSession(
                    project.id,
                    project.slug,
                    project.kind,
                    enrichedPrompt,
                    cleanedMessages,
                    _state.value.provider,
                    resumeSessionId,
                    sessionChats[resumeSessionId],
                )
            }.onFailure { error ->
                val failureReason = RuntimeFailureClassifier.friendlyNetworkErrorMessage(error.message.orEmpty())
                onRuntimeEvent(project.id, RuntimeEvent.SessionFailed(resumeSessionId, failureReason))
            }
        }
    }
    private fun restartSessionWithNewId(projectId: String, oldSessionId: String, request: RuntimeRetryRequest, chatId: String? = null): String {
        val newSessionId = UUID.randomUUID().toString()
        ignoredSessionIds += oldSessionId
        if (ignoredSessionIds.size > 100) ignoredSessionIds.remove(ignoredSessionIds.first())
        agentSessionController.failSession(oldSessionId, "Superseded by retry")
        val scoped = sessionScopeFor(projectId, chatId)
        val resolvedChatId = chatId ?: scoped.activeChatId.orEmpty()
        agentSessionController.startSession(
            sessionId = newSessionId,
            projectId = projectId,
            projectTitle = request.project.name,
            chatId = resolvedChatId,
            prompt = scoped.currentTaskRequest ?: request.prompt,
            roadmap = scoped.activeRoadmap,
        )
        sessionRuntimeRequests[newSessionId] = request
        sessionProjects[newSessionId] = projectId
        sessionChats[newSessionId] = resolvedChatId
        sessionModes[oldSessionId]?.let { mode ->
            sessionModes[newSessionId] = mode
            safetyGateway.registerSessionMode(newSessionId, mode)
        }
        sessionModes.remove(oldSessionId)
        safetyGateway.clearSessionMode(oldSessionId)
        sessionRuntimeRequests.remove(oldSessionId)
        sessionProjects.remove(oldSessionId)
        sessionChats.remove(oldSessionId)
        return newSessionId
    }

    private fun retryWithNextApiKey(projectId: String, event: RuntimeEvent.SessionFailed, chatId: String? = null): Boolean {
        val scoped = sessionScopeFor(projectId, chatId)
        if (scoped.agentKind == AgentKind.ANTIGRAVITY) return false
        if (!scoped.isRunning || scoped.activeSessionId != event.sessionId) return false
        if (!isApiKeyFailure(event.reason)) return false
        val request = sessionRuntimeRequests[event.sessionId] ?: return false
        // Vault reads must never kill task recovery: a failed lookup
        // simply means no key rotation happens for this failure.
        val credentials = runCatching { vault.credentials(request.provider.kind.name) }.getOrNull() ?: return false
        val active = credentials.firstOrNull { it.isActive } ?: return false
        failedApiKeyIds += active.id
        val next = credentials.firstOrNull { it.id !in failedApiKeyIds } ?: return false
        if (!runCatching { vault.activate(request.provider.kind.name, next.id) }.getOrDefault(false)) return false
        updateSessionScoped(projectId, chatId) {
            it.copy(
                activeSessionId = null,
                runtimeRecoveryStatus = null,
                runtimeRecoveryAttempt = 0,
                runtimeRecoveryCanResume = false,
                activeApiKeyName = next.name,
                toastMessage = "${active.name} failed. Switched to ${next.name}.",
                liveProcess = it.liveProcess + ActivityItem("API key switched", "Using ${next.name}", true),
            )
        }
        val newSessionId = restartSessionWithNewId(projectId, event.sessionId, request, chatId)
        viewModelScope.launch {
            kotlinx.coroutines.delay(300)
            request.runtime.startSession(
                request.project.id,
                request.project.slug,
                request.project.kind,
                request.prompt,
                request.history,
                request.provider,
                newSessionId,
                sessionChats[newSessionId],
            )
        }
        return true
    }

    private fun isApiKeyFailure(reason: String): Boolean {
        val value = reason.lowercase()
        return "api key" in value || "authentication" in value || "user not found" in value ||
            "http 401" in value || "http 403" in value || "http 429" in value ||
            "expired" in value || "quota" in value || "rate limit" in value
    }

    private fun sanitizeSessionFailedToast(reason: String): String? {
        val value = reason.lowercase()
        return when {
            "unauthenticated" in value || "401" in value || "invalid authentication credentials" in value ||
                "oauth 2 access token" in value || "token expired" in value ->
                "Google session expired (401). Reconnect your account in Settings → Google accounts."
            "user not found" in value ->
                "Account not found. Please sign in again."
            "api key" in value ->
                "API key authentication error. Check credentials in Settings."
            "out of credits" in value || "quota" in value || "429" in value ->
                "Usage quota limit reached. Auto-switching or check plan limits."
            "authentication" in value || "sign-in" in value ->
                "Authentication failed. Reconnect your account in Settings."
            else -> null
        }
    }

    private fun isAntigravityAuthFailure(reason: String): Boolean {
        val value = reason.lowercase()
        return "unauthenticated" in value ||
            "401" in value ||
            "invalid authentication credentials" in value ||
            "oauth 2 access token" in value ||
            "login cookie" in value ||
            "authentication required" in value ||
            "authentication failed" in value ||
            "auth expired" in value ||
            "sign-in" in value ||
            "not signed in" in value ||
            "token expired" in value
    }

    private fun isAntigravityQuotaFailure(reason: String): Boolean {
        val value = reason.lowercase()
        return "quota" in value ||
            "rate limit" in value ||
            "ratelimit" in value ||
            "resource_exhausted" in value ||
            "resource exhausted" in value ||
            "429" in value ||
            "out of credits" in value ||
            "credits" in value ||
            "limit exceeded" in value ||
            "exhausted" in value ||
            "too many requests" in value ||
            "60 minute" in value ||
            "minute limit" in value ||
            "hourly limit" in value ||
            "hour limit" in value ||
            "daily limit" in value ||
            "day limit" in value ||
            "weekly limit" in value ||
            "week limit" in value ||
            "usage limit" in value ||
            "plan limit" in value ||
            "account limit" in value ||
            "capacity" in value ||
            "overloaded" in value ||
            "quota_exceeded" in value ||
            "rate_limit_exceeded" in value ||
            "reached your limit" in value ||
            "hit your limit" in value ||
            "exceeded your limit" in value ||
            "exceeded your current quota" in value ||
            "insufficient quota" in value ||
            "free tier limit" in value ||
            "tokens per minute" in value ||
            "requests per minute" in value ||
            "requests per day" in value ||
            "requests per week" in value ||
            "billing" in value ||
            "credit balance" in value ||
            "quota limit" in value
    }

    private fun isAntigravityFailoverEligible(reason: String): Boolean {
        return isAntigravityQuotaFailure(reason) || isAntigravityAuthFailure(reason)
    }

    private fun retryAntigravityWithNextAccount(projectId: String, event: RuntimeEvent.SessionFailed, chatId: String? = null): Boolean {
        val scoped = sessionScopeFor(projectId, chatId)
        if (scoped.agentKind != AgentKind.ANTIGRAVITY) return false
        if (!scoped.isRunning || scoped.activeSessionId != event.sessionId) return false
        if (!antigravityAuthController.isAutoRoundRobin()) return false
        if (!isAntigravityFailoverEligible(event.reason)) return false
        val request = sessionRuntimeRequests[event.sessionId] ?: return false

        val currentEmail = antigravityAuthController.state.value.accountEmail.orEmpty()
        val isAuthError = isAntigravityAuthFailure(event.reason)
        if (isAuthError) {
            antigravityAuthController.markCurrentAccountAuthExpired()
        } else {
            antigravityAuthController.markCurrentAccountQuotaExhausted()
        }
        val nextEmail = antigravityAuthController.switchToNextAccount() ?: return false

        val cleanedMessages = scoped.messages.let { msgs ->
            val lastUserIdx = msgs.indexOfLast { it.fromUser }
            if (lastUserIdx >= 0 && msgs.size > lastUserIdx + 1 && !msgs.last().fromUser) {
                msgs.dropLast(1)
            } else msgs
        }

        val reasonLabel = if (isAuthError) "session expired" else "usage limit reached"
        val failoverLabel = if (isAuthError) "auth expired failover" else "quota limit failover"
        updateSessionScoped(projectId, chatId) {
            it.copy(
                activeSessionId = null,
                runtimeRecoveryStatus = null,
                runtimeRecoveryAttempt = 0,
                runtimeRecoveryCanResume = false,
                messages = cleanedMessages,
                toastMessage = if (currentEmail.isNotBlank()) "Account $currentEmail $reasonLabel. Smartly switched to $nextEmail." else "Smartly switched to account $nextEmail.",
                liveProcess = it.liveProcess + ActivityItem("Google account switched", "Auto round-robin to $nextEmail ($failoverLabel)", true),
            )
        }
        val newSessionId = restartSessionWithNewId(projectId, event.sessionId, request, chatId)
        viewModelScope.launch {
            kotlinx.coroutines.delay(300)
            request.runtime.startSession(
                request.project.id,
                request.project.slug,
                request.project.kind,
                request.prompt,
                request.history,
                request.provider,
                newSessionId,
                sessionChats[newSessionId],
            )
        }
        return true
    }

    // ---- Milestone 1: skills domain moved to SkillsCoordinator. ----
    fun refreshSkills() =
        skillsCoordinator.refreshSkills()

    fun checkSkillUpdates() =
        skillsCoordinator.checkSkillUpdates()

    fun updateSkill(name: String) =
        skillsCoordinator.updateSkill(name)

    fun searchSkills(query: String) =
        skillsCoordinator.searchSkills(query)

    fun importSkillFromGitHub(url: String) =
        skillsCoordinator.importSkillFromGitHub(url)

    fun scanGitHubSkill(url: String) =
        skillsCoordinator.scanGitHubSkill(url)

    fun installScannedSkill(useRelease: Boolean) =
        skillsCoordinator.installScannedSkill(useRelease)

    fun dismissSkillScan() =
        skillsCoordinator.dismissSkillScan()

    fun importSkillFromUri(uri: Uri) =
        skillsCoordinator.importSkillFromUri(uri)

    fun importSkillFromFolder(uri: Uri) =
        skillsCoordinator.importSkillFromFolder(uri)

    fun removeSkill(name: String) =
        skillsCoordinator.removeSkill(name)

    // Phase 4: export an installed skill as a portable zip; the screen
    // shares skillsExportUri once and clears it via clearSkillExport.
    fun exportSkill(name: String) =
        skillsCoordinator.exportSkill(name)

    fun clearSkillExport() {
        _state.update { it.copy(skillsExportUri = null) }
    }

    fun toggleSkill(name: String, enabled: Boolean) =
        skillsCoordinator.toggleSkill(name, enabled)

    fun installBuiltinSkill(template: com.codeair.mhe.runtime.BuiltinSkillTemplate, folder: String) =
        skillsCoordinator.installBuiltinSkill(template, folder)

    fun setSkillFolder(name: String, folder: String) =
        skillsCoordinator.setSkillFolder(name, folder)

    /** §7.9: real capabilities of a skill, read from its SKILL.md. */
    fun skillCapabilities(name: String): List<String> = skillManager.skillCapabilities(name)

    // Milestone 1: restored — these were accidentally dropped by the
    // Security/Skills extraction (commit b4cd244); bodies verbatim
    // from the pre-extraction file.
    private fun touchProject(projectId: String) {
        val now = System.currentTimeMillis()
        _state.update { current ->
            val updatedProjects = current.projects.map { p ->
                if (p.id == projectId) p.copy(updatedAtMillis = now) else p
            }
            val active = if (current.activeProject?.id == projectId) current.activeProject?.copy(updatedAtMillis = now) else current.activeProject
            current.copy(projects = updatedProjects, activeProject = active)
        }
        preferences.saveProjects(_state.value.projects)
    }

    private fun persistMessages(includeLiveProcess: Boolean = true) {
        val current = _state.value
        val project = current.activeProject ?: return
        val chatId = current.activeChatId ?: return
        val liveItems = if (includeLiveProcess) current.liveProcess.filterNot(::isNoisyRuntimeItem) else emptyList()
        val messages = if (liveItems.isEmpty() && !current.liveThinking) {
            current.messages
        } else {
            val startedAt = current.workSegmentStartedAtMillis ?: current.taskStartedAtMillis ?: System.currentTimeMillis()
            // Crash fix (2026-10-13): never persist a second "interrupted-<session>"
            // row. persistMessages runs from many places; if the transcript already
            // holds one for this session, appending another gives the chat list two
            // items with the same key, and LazyColumn throws on duplicate keys.
            val interruptedId = "interrupted-${current.activeSessionId ?: chatId}"
            if (current.messages.any { it.id == interruptedId }) {
                current.messages
            } else {
            current.messages + ChatMessage(
                id = interruptedId,
                fromUser = false,
                text = "",
                workItems = liveItems.map { it.copy(isComplete = true) } + ActivityItem(
                    "Task interrupted",
                    "The agent process stopped before reporting completion. Continue this chat to resume its official session.",
                ),
                workedMillis = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L),
            )
            }
        }
        transcriptWrites.trySend(TranscriptWrite(project.id, chatId, messages))
    }

    private fun openExternalUrl(url: String) {
        runCatching {
            getApplication<Application>().startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure {
            _state.update { state -> state.copy(toastMessage = "Could not open the browser. Copy the URL instead.") }
        }
    }

    /**
     * Titles the chat a session just started in. [chatId] defaults to the
     * active chat; the P1 drain passes the queued prompt's own chat so a
     * background chat gets its title, not the chat on screen.
     */
    private fun updateActiveChatTitle(prompt: String, chatId: String? = null) {
        val project = _state.value.activeProject ?: return
        val targetChatId = chatId ?: _state.value.activeChatId ?: return
        val now = System.currentTimeMillis()
        val title = prompt.replace(Regex("\\s+"), " ").trim().let {
            if (it.length <= 42) it else it.take(39).trimEnd() + "…"
        }
        _state.update { current ->
            val chats = current.projectChats.map { chat ->
                if (chat.id == targetChatId) {
                    chat.copy(
                        title = if (chat.title == "New chat") title else chat.title,
                        updatedAtMillis = now,
                    )
                } else chat
            }.sortedByDescending { it.updatedAtMillis }
            current.copy(projectChats = chats)
        }
        preferences.saveProjectChats(project.id, _state.value.projectChats)
    }

    fun toggleAutoUpdateToolsAndSkills(enabled: Boolean) =
        skillsCoordinator.toggleAutoUpdateToolsAndSkills(enabled)

    fun autoUpdateToolsAndSkills(force: Boolean = false) =
        skillsCoordinator.autoUpdateToolsAndSkills(force)
    fun dismissInterruptedSession() {
        val sessionId = _state.value.interruptedSession?.sessionId ?: return
        agentSessionController.dismissInterruptedSession(sessionId)
        projectSessionStates.update { states ->
            val pid = _state.value.interruptedSession?.projectId
            if (pid != null) {
                states + (pid to (states[pid]?.copy(interruptedSession = null) ?: ProjectSessionState(pid)))
            } else states
        }
        _state.update { it.copy(interruptedSession = null) }
    }

    fun resumeInterruptedSession() {
        val session = _state.value.interruptedSession ?: return
        val project = _state.value.projects.firstOrNull { it.id == session.projectId } ?: return
        openProject(project)
        if (session.chatId.isNotBlank()) {
            switchChat(session.chatId)
        }
        projectSessionStates.update { states ->
            states + (session.projectId to (states[session.projectId]?.copy(interruptedSession = null) ?: ProjectSessionState(session.projectId)))
        }
        _state.update { it.copy(interruptedSession = null) }
        sessionManager.clearActiveSession(session.sessionId)

        val prompt = session.initialPrompt.ifBlank {
            _state.value.messages.lastOrNull { it.fromUser }?.text.orEmpty()
        }
        if (prompt.isNotBlank()) {
            resumeTaskExecution(prompt = prompt, roadmap = session.activeRoadmap)
        }
    }

    fun createWorkspaceCheckpoint(label: String): com.codeair.mhe.workspace.WorkspaceCheckpoint? =
        projectsCoordinator.createWorkspaceCheckpoint(label)

    fun rollbackWorkspaceCheckpoint(checkpointId: String): Boolean =
        projectsCoordinator.rollbackWorkspaceCheckpoint(checkpointId)

    fun deleteWorkspaceCheckpoint(checkpointId: String): Boolean =
        projectsCoordinator.deleteWorkspaceCheckpoint(checkpointId)

    fun listWorkspaceCheckpoints(): List<com.codeair.mhe.workspace.WorkspaceCheckpoint> =
        projectsCoordinator.listWorkspaceCheckpoints()

    /** Undo the last agent step from the Checkpoints list. */
    fun undoLastStep() {
        val restored = projectsCoordinator.undoLastStepCheckpoint()
        if (restored != null) refreshGitStudio()
    }

    fun diffWorkspaceCheckpoint(checkpointId: String): List<ChangeItem> =
        projectsCoordinator.diffWorkspaceCheckpoint(checkpointId)

    fun backupAllWorkspaces(): Int =
        projectsCoordinator.backupAllWorkspaces()

    fun restoreAllWorkspaces(): Int =
        projectsCoordinator.restoreAllWorkspaces()

    fun reloadProjects() =
        projectsCoordinator.reloadProjects()

    fun runAutonomousVerification() {
        val project = _state.value.activeProject ?: return
        val workspace = projectWorkspaceRoot(project)
        val tool = com.codeair.mhe.agent.AutonomousLoopEngine.detectBuildTool(workspace)
        if (tool == null) {
            _state.update { it.copy(toastMessage = "No recognized build tool (Gradle/npm/Cargo/Go/Python) found in project") }
            return
        }
        _state.update { it.copy(toastMessage = "Running autonomous verification with ${tool.name}...") }
        terminalCoordinator.requestProjectTerminalCommand(tool.verificationCommand)
    }

    // ---- Milestone 1: visual-inspection state moved to VisualCoordinator. ----
    // ---- Milestone 1: visual-inspection domain moved to VisualCoordinator. ----
    fun recordVisualConsoleLog(entry: com.codeair.mhe.visual.ConsoleLogEntry) =
        visualCoordinator.recordVisualConsoleLog(entry)

    fun recordVisualNetworkLog(entry: com.codeair.mhe.visual.NetworkLogEntry) =
        visualCoordinator.recordVisualNetworkLog(entry)

    fun setInspectedDomElement(element: com.codeair.mhe.visual.DomElementInfo?) =
        visualCoordinator.setInspectedDomElement(element)

    fun clearVisualLogs() =
        visualCoordinator.clearVisualLogs()

    fun setViewportPreset(preset: com.codeair.mhe.visual.ViewportPreset) =
        visualCoordinator.setViewportPreset(preset)

    fun scanActiveLocalhostPorts(onComplete: (List<Int>) -> Unit = {}) =
        visualCoordinator.scanActiveLocalhostPorts(onComplete)

    fun scanLocalhostPortsWithHeuristics(
        customPorts: List<Int> = emptyList(),
        onComplete: (List<com.codeair.mhe.visual.LocalhostPortInfo>) -> Unit = {},
    ) = visualCoordinator.scanLocalhostPortsWithHeuristics(customPorts, onComplete)

    fun saveVisualSnapshot(
        bitmap: android.graphics.Bitmap,
        title: String,
        url: String,
        onSaved: (com.codeair.mhe.visual.VisualSnapshot) -> Unit = {},
    ) = visualCoordinator.saveVisualSnapshot(bitmap, title, url, onSaved)

    fun setBaselineComparisonSnapshot(snapshot: com.codeair.mhe.visual.VisualSnapshot) =
        visualCoordinator.setBaselineComparisonSnapshot(snapshot)

    fun setAfterComparisonSnapshot(snapshot: com.codeair.mhe.visual.VisualSnapshot) =
        visualCoordinator.setAfterComparisonSnapshot(snapshot)

    fun dispatchAiVisualBugReport(
        url: String,
        userNotes: String = "",
        snapshot: com.codeair.mhe.visual.VisualSnapshot? = null,
        onDispatched: () -> Unit = {},
    ) = visualCoordinator.dispatchAiVisualBugReport(url, userNotes, snapshot, onDispatched)

    fun attachVisualInspectionToAgent(url: String, note: String = "") =
        visualCoordinator.attachVisualInspectionToAgent(url, note)
    // ---- Milestone 1: Git Studio moved to GitCoordinator. ----
    fun refreshGitStudio(targetDirectory: File? = null) {
        gitCoordinator.refreshGitStudio(targetDirectory)
        // §6.12: the Studio checkpoints list is the real workspace
        // checkpoint list, refreshed with the Studio.
        _state.update { it.copy(gitCheckpoints = projectsCoordinator.listWorkspaceCheckpoints()) }
    }

    /** Restores a Studio checkpoint (§6.12), then refreshes the Studio so the restore is visible. */
    fun restoreGitCheckpoint(checkpointId: String) {
        val restored = projectsCoordinator.rollbackWorkspaceCheckpoint(checkpointId)
        _state.update {
            it.copy(toastMessage = if (restored) "Restored checkpoint" else "Could not restore checkpoint")
        }
        if (restored) {
            refreshProjectFiles()
            refreshGitStudio()
        }
    }

    fun clearGitStudioState() =
        gitCoordinator.clearGitStudioState()

    fun gitStageFile(path: String, targetDirectory: File? = null) =
        gitCoordinator.gitStageFile(path, targetDirectory)

    fun gitStageAll(targetDirectory: File? = null) =
        gitCoordinator.gitStageAll(targetDirectory)

    fun gitUnstageFile(path: String, targetDirectory: File? = null) =
        gitCoordinator.gitUnstageFile(path, targetDirectory)

    fun gitUnstageAll(targetDirectory: File? = null) =
        gitCoordinator.gitUnstageAll(targetDirectory)

    fun gitDiscardFile(path: String, targetDirectory: File? = null) =
        gitCoordinator.gitDiscardFile(path, targetDirectory)

    fun gitDiscardAll(targetDirectory: File? = null) =
        gitCoordinator.gitDiscardAll(targetDirectory)

    fun gitCommitDetailed(message: String, amend: Boolean = false, signOff: Boolean = false, targetDirectory: File? = null) =
        gitCoordinator.gitCommitDetailed(message, amend, signOff, targetDirectory)

    fun gitCreateBranch(name: String, targetDirectory: File? = null) =
        gitCoordinator.gitCreateBranch(name, targetDirectory)

    /**
     * §6.15: switching branches saves a checkpoint on the current branch
     * first, so the pre-switch state is always restorable from the
     * Checkpoints list. The checkpoint is created only for the active
     * project's own switch (no targetDirectory override).
     */
    fun gitCheckoutBranch(name: String, targetDirectory: File? = null) {
        if (targetDirectory == null) {
            projectsCoordinator.createWorkspaceCheckpoint("Before switching to $name")
        }
        gitCoordinator.gitCheckoutBranch(name, targetDirectory)
    }

    fun gitDeleteBranch(name: String, targetDirectory: File? = null) =
        gitCoordinator.gitDeleteBranch(name, targetDirectory)

    fun gitMergeBranch(branch: String, targetDirectory: File? = null) =
        gitCoordinator.gitMergeBranch(branch, targetDirectory)

    fun gitRebaseBranch(upstream: String, targetDirectory: File? = null) =
        gitCoordinator.gitRebaseBranch(upstream, targetDirectory)

    fun gitResetBranch(hash: String, mode: com.codeair.mhe.git.model.GitResetMode, targetDirectory: File? = null) =
        gitCoordinator.gitResetBranch(hash, mode, targetDirectory)
    // ---- Milestone 1: GitHub issues/PRs moved to GitCoordinator. ----
    fun createGitHubIssue(title: String, body: String = "") =
        gitCoordinator.createGitHubIssue(title, body)

    fun mergeGitHubPullRequest(prNumber: Int, method: com.codeair.mhe.network.PullRequestMergeMethod = com.codeair.mhe.network.PullRequestMergeMethod.SQUASH) =
        gitCoordinator.mergeGitHubPullRequest(prNumber, method)

    /** Public accessor for the `gh auth token` resolution; "" when GitHub is not signed in (public repos still load). */
    fun gitHubToken(): String = resolveGitHubToken()

    private fun resolveGitHubToken(): String {
        return try {
            val (exit, output) = gitHubAuthCoordinator.runGitHubCli(listOf("auth", "token"))
            output.trim().takeIf { exit == 0 && it.isNotBlank() }.orEmpty()
        } catch (e: Exception) {
            AppCrashLogger.log("MainViewModel.resolveGitHubToken: ${e.message}")
            ""
        }
    }

    /**
     * Sends a prompt through the real agent pipeline and suspends until that
     * request genuinely ends (completed, failed, or timed out). This replaces the
     * old fire-and-forget callback: the returned [OperationResult] completes only
     * when the agent request ends, and it is FAILED unless the run verifiably
     * completed.
     */
    private suspend fun runAgentPromptAwaitingResult(prompt: String): OperationResult {
        val startedAt = System.currentTimeMillis()
        if (_state.value.activeProject == null) {
            return OperationResult.failure(
                error = "No active project for the autonomous agent run.",
                startedAt = startedAt,
            )
        }
        if (_state.value.isRunning) {
            return OperationResult.failure(
                error = "Another agent task is already running; refusing to overlap autonomous runs.",
                startedAt = startedAt,
            )
        }
        sendPrompt(prompt)
        // sendPrompt() silently no-ops when its guards fail; verify the task started.
        delay(1500)
        val launched = _state.value.isRunning || _state.value.currentTaskRequest != null
        if (!launched) {
            return OperationResult.failure(
                error = "Agent task did not start (agent sign-in or provider key missing?).",
                startedAt = startedAt,
            )
        }
        val timeoutMs = 30L * 60L * 1000L
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val snapshot = _state.value
            val finishedAt = snapshot.taskFinishedAtMillis
            if (!snapshot.isRunning && finishedAt != null && finishedAt >= startedAt) break
            val approval = snapshot.pendingApproval
            if (approval != null) {
                return OperationResult.failure(
                    error = "Autonomous run paused for user approval (tool: ${approval.toolName}). " +
                        "Autonomous mode cannot approve on its own.",
                    startedAt = startedAt,
                )
            }
            delay(2000)
        }
        val end = _state.value
        val finishedAt = end.taskFinishedAtMillis
        if (end.isRunning || finishedAt == null || finishedAt < startedAt) {
            return OperationResult.failure(
                error = "Agent task timed out after ${timeoutMs / 60000} minutes without completing.",
                startedAt = startedAt,
            )
        }
        val headline = end.activity.firstOrNull()
        return if (headline != null && headline.title.equals("Task completed", ignoreCase = true)) {
            OperationResult.success(
                verificationEvidence = "Agent task finished (${headline.detail.ifBlank { "completed" }})",
                startedAt = startedAt,
            )
        } else {
            OperationResult.failure(
                error = "Agent task ended without success: ${headline?.title ?: "unknown"} " +
                    (headline?.detail?.take(300) ?: ""),
                startedAt = startedAt,
            )
        }
    }

    /**
     * Runs a REAL Gradle build + unit tests against the workspace using the
     * installed Linux runtime. Returns the genuine exit code and captured logs —
     * never a canned success.
     */
    private suspend fun runRealGradleBuildAndTest(
        workingDir: File,
        guestWorkspacePath: String,
    ): OperationResult = withContext(Dispatchers.IO) {
        val startedAt = System.currentTimeMillis()
        if (!installer.isInstalled()) {
            return@withContext OperationResult.notConfigured(
                "Linux runtime is not installed; cannot run Gradle build/test."
            )
        }
        if (!installer.isStackInstalled(DevStack.ANDROID)) {
            return@withContext OperationResult.notConfigured(
                "Android build tools are not installed (Settings -> Development stacks); cannot run Gradle build/test."
            )
        }
        val gradleRoot = findAndroidGradleProjectRoot(workingDir)
            ?: return@withContext OperationResult.failure(
                error = "No Android Gradle project found under ${workingDir.path}; cannot validate build/test.",
                startedAt = startedAt,
            )
        // Crashlytics fix: the isInstalled() pre-check above leaves a
        // check-then-use gap, and installedRuntime() threw outside the try
        // below. Return a graceful not-configured result instead of crashing.
        val installed = installer.installedRuntimeOrNull()
            ?: return@withContext OperationResult.notConfigured(
                "Linux runtime is not installed; cannot run Gradle build/test. " +
                    "Missing: ${installer.missingCoreChecks().firstOrNull() ?: "setup incomplete"}"
            )
        val outputFile = File(
            getApplication<Application>().cacheDir,
            "workflow-build-${System.nanoTime()}.log"
        )
        try {
            val command = "gradle --init-script /root/.gradle/init.d/pocketdev-android.gradle " +
                "-Pandroid.aapt2FromMavenOverride=/root/android-sdk/build-tools/35.0.0/aapt2 " +
                "--no-daemon assembleDebug testDebugUnitTest --console=plain"
            val process = installer.process(
                installed.proot,
                installed.rootfs,
                gradleRoot,
                emptyMap(),
                listOf("/usr/bin/bash", "-lc", command),
                guestWorkspacePath = guestWorkspacePath,
                outputFile = outputFile,
            )
            val exitCode = process.waitFor()
            val rawOutput = (process as? com.codeair.mhe.runtime.NativeSpawnProcess)
                ?.outputFile?.readTailText(MAX_PROCESS_OUTPUT_BYTES).orEmpty()
            val tail = truncateHeadAndTail(rawOutput, maxHeadLines = 10, maxTailLines = 40, maxTotalLines = 60)
            // Phase 3 — structured test results: parse the JUnit XML Gradle
            // wrote instead of reporting only a raw log tail. Null means no
            // reports were produced (the build failed before tests ran, or
            // the task never ran tests); never report zero tests as a result.
            val testResults = TestResultParser.parseResultsDir(
                File(gradleRoot, "build/test-results/testDebugUnitTest")
            )
            // Phase 3 — failure diagnosis: classify the real output so the
            // repair prompt (and the failure itself) names the error type,
            // the likely cause and the affected files, not just a log tail.
            val diagnosis = if (exitCode != 0) SelfHealingLoop().diagnose(rawOutput) else null
            val logs = buildList {
                add("Command: $command")
                add("Working dir: ${gradleRoot.path}")
                add("Exit code: $exitCode")
                testResults?.let {
                    add(it.summaryLine())
                    addAll(it.failureLines())
                }
                add(tail)
            }
            return@withContext if (exitCode == 0) {
                OperationResult.success(
                    exitCode = exitCode,
                    logs = logs,
                    verificationEvidence = "gradle assembleDebug testDebugUnitTest exit=0 in ${gradleRoot.path}" +
                        (testResults?.let { "; ${it.summaryLine()}" } ?: ""),
                    startedAt = startedAt,
                )
            } else {
                val diagnosisLine = diagnosis?.let {
                    val files = it.affectedFiles.distinct().take(5)
                    "Diagnosis (${it.type}, ${(it.confidence * 100).toInt()}% confidence): " +
                        "${it.rootCause}. Suggested fix: ${it.suggestedFix}." +
                        if (files.isNotEmpty()) " Affected files: ${files.joinToString(", ")}." else ""
                }
                OperationResult.failure(
                    error = "Gradle build/test failed (exit code $exitCode). " +
                        (diagnosisLine?.let { "$it " } ?: "") +
                        tail.trim().takeLast(2000).ifBlank { "See logs." },
                    exitCode = exitCode,
                    logs = logs,
                    startedAt = startedAt,
                )
            }
        } catch (e: Exception) {
            return@withContext OperationResult.failure(
                error = "Gradle invocation crashed: ${e.message}",
                startedAt = startedAt,
            )
        } finally {
            runCatching { outputFile.delete() }
        }
    }

    fun startAutonomousIssueWorkflow(issue: com.codeair.mhe.network.GitHubIssue) {
        val project = _state.value.activeProject ?: return
        val dir = projectWorkspaceRoot(project)
        val repo = _state.value.gitConnectedRepo ?: project.name
        val guestPath = guestRootFor(project)

        viewModelScope.launch {
            // Explicit, validated token retrieval: blank token fails the workflow fast (engine-side).
            val token = withContext(Dispatchers.IO) { resolveGitHubToken() }
            val result = gitWorkflowEngine.runAutonomousWorkflow(
                issue = issue,
                token = token,
                repoFullName = repo,
                workingDir = dir,
                agentExecutor = { prompt -> runAgentPromptAwaitingResult(prompt) },
                buildAndTestValidator = { gradleDir -> runRealGradleBuildAndTest(gradleDir, guestPath) },
            )
            if (!result.isSuccess) {
                _state.update {
                    it.copy(toastMessage = "Autonomous workflow failed: ${result.error ?: result.status}")
                }
            }
            refreshGitStudio(dir)
        }
    }

    // ---- Milestone 1: delegated to domain coordinators (public API unchanged). ----
    override fun onCleared() {
        super.onCleared()
        AppCrashLogger.log("MainViewModel.onCleared: cleaning up running processes and sessions")
        terminalCoordinator.onCleared()
        editorCoordinator.onCleared()
        gitHubAuthCoordinator.onCleared()
        if (_state.value.isRunning) {
            _state.value.activeSessionId?.let { sessionManager.recordSessionFailed(it, "App process terminated unexpectedly") }
        }
        projectSessionStates.value.forEach { (_, slice) ->
            if (slice.isRunning) {
                slice.activeSessionId?.let { sessionManager.recordSessionFailed(it, "App process terminated unexpectedly") }
            }
        }
    }

    companion object {
        private const val MAX_VISIBLE_WORKSPACE_ENTRIES = 2_000
        private const val MAX_PROCESS_OUTPUT_BYTES = 512 * 1024
        private const val MAX_ATTACHMENT_BYTES = 25L * 1024L * 1024L
        private const val MAX_EDITABLE_FILE_CHARS = 1_000_000
        private const val MAX_IMPORTED_PROJECT_BYTES = 8L * 1024L * 1024L * 1024L
        private const val MAX_IMPORTED_ZIP_ENTRIES = 100_000
        private const val LEGACY_GITHUB_TOKEN_KEY = "GITHUB_APP"
        private const val GITHUB_DEVICE_URL = "https://github.com/login/device"
        private val GITHUB_DEVICE_CODE = Regex("\\b[A-Z0-9]{4}-[A-Z0-9]{4}\\b")
        private const val TEST_PROVIDER_DEFAULTS_VERSION = 1
        private const val TEST_OPENROUTER_BASE_URL = "https://openrouter.ai/api"
        private const val TEST_OPENROUTER_MODEL = "stealth/ox-alpha"
    }
}
