package com.codeair.mhe.ui

import android.Manifest
import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.Context
import android.speech.RecognizerIntent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.net.Uri
import android.provider.Settings
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import com.codeair.mhe.BuildConfig
import com.codeair.mhe.R
import com.codeair.mhe.agent.AgentChatController
import com.codeair.mhe.browser.AgentBrowserAttachState
import com.codeair.mhe.ui.navigation.OverlayScreen
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Speed
import com.codeair.mhe.ui.components.YouTubeBrandRed
import com.codeair.mhe.ui.components.YouTubeVideoForm
import com.codeair.mhe.ui.components.YouTubeVideoDialog
import com.codeair.mhe.util.YouTubeVideoInfo
import com.codeair.mhe.util.YouTubeUrlValidator
import com.codeair.mhe.voice.VoiceCommand
import com.codeair.mhe.voice.VoiceCommandParser
import com.codeair.mhe.voice.VoiceRunState
import com.codeair.mhe.voice.VoiceScreen
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key as InputKey
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.codeair.mhe.auth.model.AppUser
import com.codeair.mhe.auth.model.AuthState
import com.codeair.mhe.auth.ui.AuthScreen
import com.codeair.mhe.auth.ui.AuthViewModel
import com.codeair.mhe.auth.ui.EmailVerificationBanner
import com.codeair.mhe.auth.ui.EmailVerificationDialog
import com.codeair.mhe.model.ActivityItem
import com.codeair.mhe.model.AgentKind
import com.codeair.mhe.model.ChangeItem
import com.codeair.mhe.model.ChatMessage
import com.codeair.mhe.model.ChatAttachment
import com.codeair.mhe.data.AppPreferences
import com.codeair.mhe.model.ExecutionMode
import com.codeair.mhe.model.editorFontSizeSp
import com.codeair.mhe.model.ActiveRoadmap
import com.codeair.mhe.model.RoadmapStep
import com.codeair.mhe.model.RoadmapComment
import com.codeair.mhe.model.ScratchpadItem
import com.codeair.mhe.model.StepStatus
import com.codeair.mhe.model.TaskStatus
import com.codeair.mhe.model.DevStack
import com.codeair.mhe.model.DEEPSEEK_HARNESS_PROVIDERS
import com.codeair.mhe.model.DSH_PROTOCOL_PROVIDERS
import com.codeair.mhe.model.DiffLine
import com.codeair.mhe.model.DiffLineType
import com.codeair.mhe.model.Project
import com.codeair.mhe.model.ProjectKind
import com.codeair.mhe.model.ProjectChat
import com.codeair.mhe.model.QueuedPrompt
import com.codeair.mhe.model.ProviderKind
import com.codeair.mhe.model.ProviderProfile
import com.codeair.mhe.model.inferredDshApiForUrl
import com.codeair.mhe.model.providersForAgent
import com.codeair.mhe.model.ToolRequest
import com.codeair.mhe.model.WorkspaceEntry
import com.codeair.mhe.model.projectSlug
import com.codeair.mhe.runtime.RuntimeExecutionService
import com.codeair.mhe.runtime.RuntimeInstaller
import com.codeair.mhe.runtime.SkillInfo
import com.codeair.mhe.runtime.NotificationCoordinator
import com.codeair.mhe.runtime.RuntimeSetupService
import com.codeair.mhe.runtime.supportsArm64Runtime
import com.codeair.mhe.runtime.AntigravityAuthStatus
import com.codeair.mhe.runtime.BackgroundProtectionHelper
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.codeair.mhe.network.ConnectionValidation
import com.codeair.mhe.network.DiscoveredModel
import com.codeair.mhe.network.ModelDiscoveryResult
import com.codeair.mhe.git.ui.GitHubStudioScreen
import com.codeair.mhe.network.GitHubRepository
import com.codeair.mhe.workspace.GlobalSearchEngine
import com.codeair.mhe.workspace.SearchResult
import com.codeair.mhe.workspace.WorkspaceCheckpoint
import com.codeair.mhe.ui.theme.PocketBlue
import com.codeair.mhe.ui.theme.PocketGreen
import com.codeair.mhe.ui.theme.PocketOrange
import com.codeair.mhe.ui.theme.AstryxRadiusContainer
import java.io.ByteArrayInputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.codeair.mhe.mcp.McpSessionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


import com.codeair.mhe.ui.theme.AppThemeMode
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.documentfile.provider.DocumentFile

// Conzyx branding is rendered in the shared setup headers.
private enum class RootScreen(val label: String, val icon: ImageVector) {
    // Home is a drawer-only destination (it opens the active project's
    // chat, the home screen); it is not a bottom-bar tab.
    HOME("Home", Icons.Default.Home),
    PROJECTS("Projects", Icons.Default.Folder),
    AGENT("Agent", Icons.Default.SmartToy),
    SKILLS("Skills", Icons.Default.Extension),
    // §8.1: standalone MCP destination — drawer-only, never a bottom tab.
    MCP("MCP servers", Icons.Default.Terminal),
    TRICKS("Tricks", Icons.Default.Bolt),
    SETTINGS("Settings", Icons.Default.Settings),
}
private enum class WorkspaceTab(val label: String, val icon: ImageVector) {
    CHAT("Chat", Icons.Default.AutoAwesome),
    // Phase 5: mobile command center — running task, interrupted session,
    // queued prompts, recent session history in one place.
    COMMAND("Command", Icons.Default.Dashboard),
    FILES("Files", Icons.Default.Folder),
    STUDIO("Studio", Icons.Default.CallMerge),
    TERMINAL("Terminal", Icons.Default.Terminal),
    CHANGES("Changes", Icons.Default.Code),
    PREVIEW("Browser", Icons.Default.Language),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PocketDevApp(
    viewModel: MainViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val detectedPorts by viewModel.detectedLocalhostPorts.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val projectsListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    var guestDismissedAuth by rememberSaveable { mutableStateOf(false) }
    var showAuthModal by rememberSaveable { mutableStateOf(false) }
    // Milestone 1: overlay navigation separated into PocketDevNavigator.
    val navigator = remember { com.codeair.mhe.ui.navigation.PocketDevNavigator() }
    // Root tab, hoisted here (not inside RootScreenHost) so an overlay
    // can navigate to a tab — e.g. provider setup
    // on the Agent tab when no AI provider is configured.
    var rootScreen by rememberSaveable { mutableStateOf(RootScreen.HOME) }
    // Voice screen + Home "+ New project" live here (not in
    // RootScreenHost) so the workspace can open them too: Voice
    // overlays the workspace, and "+ New project" leaves it.
    var showVoice by rememberSaveable { mutableStateOf(false) }
    var projectCreateRequested by rememberSaveable { mutableStateOf(false) }
    // Meta Automation is standalone, never project bound: its dialog and
    // view model live at root so it opens with no project open.
    val metaAutomationViewModel: MetaAutomationViewModel = viewModel()
    var showMetaAutomation by rememberSaveable { mutableStateOf(false) }
    // Login-page request for the Meta Automation flow: when a workspace is
    // open the Preview tab navigates to it once (consumed, then cleared).
    var metaAutomationUrlRequest by remember { mutableStateOf<String?>(null) }
    // One-shot request from drawer / Settings: open the dialog with no
    // project bound (bind takes a null slug/name when none is active).
    LaunchedEffect(state.requestMetaDialog) {
        if (state.requestMetaDialog) {
            metaAutomationViewModel.bind(state.activeProject?.slug, state.activeProject?.name)
            showMetaAutomation = true
            viewModel.consumeMetaDialogRequest()
        }
    }
    // Gap fix (home/drawer): a drawer request to open a workspace tab
    // (e.g. GitHub Studio) survives the switch from the root screens to
    // the workspace; WorkspaceScreen consumes it once.
    var requestedWorkspaceTab by rememberSaveable { mutableStateOf<WorkspaceTab?>(null) }
    // Drawer (Freebuff layout): one drawer for every screen, hoisted here
    // (not in RootScreenHost) so the workspace and overlays open the same
    // menu as the root screens. The quick terminal, Blueprint and More hub
    // states live here for the same reason.
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    var showQuickTerminal by rememberSaveable { mutableStateOf(false) }
    var showBlueprint by rememberSaveable { mutableStateOf(false) }
    var showMoreHub by rememberSaveable { mutableStateOf(false) }
    var moreScreen by rememberSaveable { mutableStateOf<MoreDestination?>(null) }
    var showGlobalSearch by rememberSaveable { mutableStateOf(false) }
    // Root-cause fix: the More hub / Blueprint / Voice overlays render
    // above the root screens, so every navigation must drop them first —
    // otherwise a stale overlay (e.g. the Security screen) keeps showing
    // no matter which menu option is tapped.
    val clearOverlays: () -> Unit = {
        showVoice = false
        showQuickTerminal = false
        showBlueprint = false
        showMoreHub = false
        moreScreen = null
        showGlobalSearch = false
    }
    val selectRootScreen: (RootScreen) -> Unit = {
        viewModel.hideWorkspace()
        clearOverlays()
        rootScreen = it
    }
    // Gap fix (drawer 2.13): real per-day time in the app. Foreground time
    // accumulates into DailyUsageStore; the drawer badge reads this value.
    val dailyUsageStore = remember { DailyUsageStore(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> dailyUsageStore.onForeground()
                Lifecycle.Event.ON_PAUSE -> dailyUsageStore.onBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        dailyUsageStore.onForeground()
        onDispose {
            dailyUsageStore.onBackground()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    var dailyMillis by remember { mutableStateOf(dailyUsageStore.todayMillisIncludingSession()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            dailyMillis = dailyUsageStore.todayMillisIncludingSession()
        }
    }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            viewModel.consumeToast()
        }
    }

    val showAuthScreen = showAuthModal || (!guestDismissedAuth && authState is AuthState.Unauthenticated && state.startupStage != StartupStage.CHECKING)

    if (showAuthScreen) {
        AuthScreen(
            viewModel = authViewModel,
            onContinueAsGuest = {
                guestDismissedAuth = true
                showAuthModal = false
            },
        )
        return
    }

    if (navigator.showDiagnosticsScreen) {
        BackHandler(onBack = { navigator.closeOverlay() })
        com.codeair.mhe.diagnostics.ui.DiagnosticsLogScreen(
            onBack = { navigator.closeOverlay() },
        )
        return
    }


    if (showGlobalSearch) {
        val projectsDir = java.io.File(context.filesDir, "projects")
        GlobalSearchDialog(
            workspaceDir = projectsDir,
            onDismiss = { showGlobalSearch = false },
            onNavigateToMatch = { path, _ ->
                showGlobalSearch = false
                val relative = runCatching { java.io.File(path).relativeTo(projectsDir).path }.getOrNull()
                val projectId = relative?.substringBefore(java.io.File.separator)?.takeIf { it.isNotBlank() }
                state.projects.firstOrNull { it.id == projectId }?.let { viewModel.openProject(it) }
            },
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ConzyxDrawer(
                currentScreen = rootScreen,
                onNavigate = selectRootScreen,
                onOpenTerminal = { clearOverlays(); showQuickTerminal = true },
                onOpenBlueprint = { clearOverlays(); showBlueprint = true },
                onOpenVoice = { clearOverlays(); showVoice = true },
                onOpenMore = { clearOverlays(); showMoreHub = true },
                // Gap fix (drawer 2.10): GitHub opens GitHub Studio in
                // the active project's workspace; without a project it
                // cannot open, so it says so instead of faking it.
                onOpenGitHub = {
                    val project = state.activeProject
                    if (project != null) {
                        clearOverlays()
                        requestedWorkspaceTab = WorkspaceTab.STUDIO
                        viewModel.openProject(project)
                    } else {
                        viewModel.showToast("Open a project first to use GitHub Studio")
                        selectRootScreen(RootScreen.PROJECTS)
                    }
                },
                onOpenMetaBridge = {
                    clearOverlays()
                    viewModel.requestMetaDialog()
                },
                onOpenRecent = { session ->
                    val project = state.projects.firstOrNull { it.id == session.projectId }
                    if (project != null) {
                        clearOverlays()
                        viewModel.openProject(project)
                        if (session.chatId.isNotBlank()) viewModel.switchChat(session.chatId)
                    }
                },
                dailyHoursText = formatDailyHours(dailyMillis),
                liveMcpCount = state.mcpServers.count {
                    viewModel.mcpToolRegistry.serverState(it.id) == McpSessionState.RUNNING
                },
                recents = state.sessionHistory,
                executionMode = state.executionMode,
                onSelectExecutionMode = viewModel::setExecutionMode,
                onCompose = { clearOverlays(); viewModel.createQuickProject() },
                onSearch = { clearOverlays(); showGlobalSearch = true },
                activeProject = state.activeProject,
                onRequestWorkspaceTab = { clearOverlays(); requestedWorkspaceTab = it },
                onClose = { drawerScope.launch { drawerState.close() } },
                drawerOpen = drawerState.targetValue == DrawerValue.Open,
            )
        },
    ) {
    if (showVoice) {
        // Voice: the six built-in commands + ShowStatus, over the real
        // run state. Actions run through the real ViewModel paths.
        Scaffold(
            topBar = {
                ConzyxHeader(
                    onMenuClick = { drawerScope.launch { drawerState.open() } },
                    menuItems = listOf(
                        HeaderMenuItem("Back") { showVoice = false },
                    ),
                )
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                val snapshot = state.orchestratorSnapshot
                val stepTotal = snapshot?.planSteps?.size?.takeIf { it > 0 }
                val stepIndex = snapshot?.let { snap ->
                    stepTotal?.let { (snap.currentStepIndex + 1).coerceAtMost(it) }
                }
                VoiceScreen(
                    runState = VoiceRunState(
                        agentTitle = state.agentKind.title,
                        isRunning = state.isRunning,
                        stepIndex = stepIndex,
                        stepTotal = stepTotal,
                        stepName = snapshot?.planSteps?.getOrNull(snapshot.currentStepIndex),
                        taskStartedAtMillis = state.taskStartedAtMillis,
                        // Only an error count exists for the current run as
                        // a failure summary; 1 when one is recorded, else 0.
                        errorCount = if (snapshot?.failureSummary != null) 1 else 0,
                        runName = snapshot?.currentTaskGoal ?: state.activeProject?.name.orEmpty(),
                        lastAgentReply = state.messages.lastOrNull { !it.fromUser }?.text,
                    ),
                    onRunTests = {
                        val dir = viewModel.activeProjectWorkspaceRoot()
                        if (dir == null) {
                            "No project open."
                        } else {
                            val command = detectPaletteBuildCommand(dir, true)
                            if (command == null) {
                                "No test command detected for this project."
                            } else {
                                viewModel.requestProjectTerminalCommand(command)
                                "Running $command in the project terminal."
                            }
                        }
                    },
                    onStopRun = {
                        val wasRunning = state.isRunning || state.projectTerminalRunning
                        viewModel.stopTask()
                        viewModel.stopProjectTerminalCommand()
                        if (wasRunning) "Run stopped." else "No run is active."
                    },
                    onSaveCheckpoint = {
                        viewModel.createWorkspaceCheckpoint("Voice checkpoint")?.let { "Checkpoint saved: ${it.label}" }
                            ?: "No project open — nothing to checkpoint."
                    },
                    onOpenGitHub = {
                        val project = state.activeProject
                        if (project == null) {
                            false
                        } else {
                            // Deep-link straight to the Studio tab: the
                            // workspace opens on requestedWorkspaceTab.
                            requestedWorkspaceTab = WorkspaceTab.STUDIO
                            viewModel.openProject(project)
                            showVoice = false
                            true
                        }
                    },
                )
            }
        }
    } else when {
        state.startupStage == StartupStage.CHECKING -> StartupLoadingScreen(
            state = state,
            themeMode = state.themeMode,
            onToggleTheme = viewModel::toggleTheme,
        )
        !state.backgroundSetupComplete && state.startupStage == StartupStage.SETUP_REQUIRED ->
            BackgroundTaskSetupScreen(
                themeMode = state.themeMode,
                onToggleTheme = viewModel::toggleTheme,
                onContinue = viewModel::finishBackgroundSetup,
            )
        state.startupStage == StartupStage.SETUP_REQUIRED -> RuntimeSetupPromptScreen(
            selectedStacks = state.selectedDevStacks,
            selectedAgent = state.agentKind,
            missingCoreChecks = state.startupMissingChecks,
            themeMode = state.themeMode,
            onToggleTheme = viewModel::toggleTheme,
            onToggleStack = viewModel::toggleDevStack,
            onSelectAgent = viewModel::selectAgent,
            onDownload = viewModel::startRuntimeSetup,
        )
        state.startupStage == StartupStage.INSTALLING && state.showDetailedSetupProgress ->
            RuntimeInstallationScreen(
                state = state,
                themeMode = state.themeMode,
                onToggleTheme = viewModel::toggleTheme,
                onCancelSetup = viewModel::cancelRuntimeSetup,
            )
        state.startupStage == StartupStage.INSTALLING || state.startupStage == StartupStage.INITIALIZING ->
            StartupLoadingScreen(
                state = state,
                themeMode = state.themeMode,
                onToggleTheme = viewModel::toggleTheme,
            )
        state.startupStage == StartupStage.ERROR -> StartupErrorScreen(
            message = state.startupError,
            isOffline = state.startupErrorIsOffline,
            logs = state.startupLogs,
            themeMode = state.themeMode,
            onToggleTheme = viewModel::toggleTheme,
            onRetry = viewModel::retryStartup,
            onBackToSetup = viewModel::backToSetup,
        )
        state.startupStage == StartupStage.MODEL_SETUP && state.agentKind == AgentKind.ANTIGRAVITY ->
            AntigravityOnboardingScreen(
                state = state,
                onStartLogin = viewModel::startAntigravityLogin,
                onSubmitCode = viewModel::submitAntigravityCode,
                onContinue = viewModel::finishAntigravityOnboarding,
                onSelectAgent = viewModel::chooseOnboardingAgent,
                onToggleTheme = viewModel::toggleTheme,
            )
        state.startupStage == StartupStage.MODEL_SETUP -> ProviderSetupScreen(
            initial = state.provider,
            onboarding = true,
            agentKind = state.agentKind,
            initialStep = 1,
            onSave = viewModel::finishOnboarding,
            onDiscover = viewModel::discoverModels,
            onValidate = viewModel::validateProvider,
            onSelectAgent = viewModel::chooseOnboardingAgent,
            onToggleTheme = viewModel::toggleTheme,
            themeMode = state.themeMode,
        )
        state.startupStage == StartupStage.READY && !state.backgroundSetupComplete ->
            BackgroundTaskSetupScreen(
                themeMode = state.themeMode,
                onToggleTheme = viewModel::toggleTheme,
                onContinue = viewModel::finishBackgroundSetup,
            )
        state.showAppTour && state.startupStage == StartupStage.READY ->
            ProductOnboardingScreen(
                onComplete = viewModel::finishAppTour,
                onSignIn = { showAuthModal = true },
                onConnectGitHub = viewModel::startGitHubLogin,
                githubConnected = state.githubAuthStatus == GitHubAuthStatus.CONNECTED,
                githubLogin = state.githubLogin,
                onCreateFirstProject = {
                    viewModel.finishAppTour()
                    viewModel.createQuickProject()
                },
            )
        state.readOnlyProject != null -> ReadOnlyProjectScreen(
            state = state,
            onBack = viewModel::closeReadOnlyProject,
            onSwitchChat = viewModel::switchReadOnlyChat,
            onContinueHere = viewModel::activateReadOnlyProject,
            onOpenDrawer = { drawerScope.launch { drawerState.open() } },
        )
        state.activeProject != null && state.workspaceVisible -> AnimatedVisibility(
            visible = true,
            enter = fadeIn(animationSpec = tween(220)) + slideInHorizontally(animationSpec = tween(220)) { it / 4 },
            label = "workspace",
        ) {
            WorkspaceScreen(
            state = state,
            onBack = viewModel::closeProject,
            onSend = viewModel::sendPrompt,
            onStop = viewModel::stopTask,
            onApproval = viewModel::answerApproval,
            onRefreshFiles = viewModel::refreshProjectFiles,
            onOpenFile = viewModel::openFile,
            onCloseFile = viewModel::closeFile,
            onSaveFile = viewModel::saveFile,
            onUndoChanges = viewModel::undoLastChanges,
            onKeepChanges = viewModel::keepLastChanges,
            onUndoFileChange = viewModel::undoFileChange,
            onKeepFileChange = viewModel::keepFileChange,
            onResumeTask = viewModel::resumeInterruptedTask,
            onCreateChat = viewModel::createChat,
            onSwitchChat = viewModel::switchChat,
            onRenameChat = viewModel::renameChat,
            onDeleteChat = viewModel::deleteChat,
            onTerminalRun = viewModel::requestProjectTerminalCommand,
            onTerminalInput = viewModel::sendProjectTerminalInput,
            onTerminalInterrupt = viewModel::interruptProjectTerminalCommand,
            onTerminalPrepare = viewModel::prepareProjectTerminalCommand,
            onTerminalDraftConsumed = viewModel::consumeProjectTerminalDraft,
            onTerminalOpened = viewModel::openProjectTerminal,
            onTerminalStop = viewModel::stopProjectTerminalCommand,
            onTerminalClear = viewModel::clearProjectTerminal,
            onTerminalConfirm = viewModel::confirmProjectTerminalCommand,
            onTerminalCancel = viewModel::cancelProjectTerminalCommand,
            onUseSuggestedProjectRoot = viewModel::useSuggestedProjectRoot,
            onExportProject = viewModel::exportActiveProject,
            onAddAttachments = viewModel::addChatAttachments,
            onPrepareCameraPhoto = viewModel::prepareCameraPhoto,
            onCameraPhotoTaken = viewModel::confirmCameraPhoto,
            sharedTextPrefill = state.sharedTextPrefill,
            onSharedTextPrefillConsumed = viewModel::consumeSharedTextPrefill,
            onRemoveAttachment = viewModel::removePendingAttachment,
            onOpenAttachment = viewModel::openChatAttachment,
            onSaveAttachmentToUri = viewModel::saveChatAttachmentToStorage,
            onBuildAndRunAndroid = viewModel::buildAndRunAndroidApp,
            onSelectExecutionMode = viewModel::setExecutionMode,
            onOpenModel = { selectRootScreen(RootScreen.SETTINGS) },
            onToggleScratchpad = viewModel::toggleScratchpadExpanded,
            onAddRoadmapComment = viewModel::addRoadmapComment,
            onApproveAndBuildRoadmap = viewModel::approveAndBuildRoadmap,
            onEnsureMessageRoadmap = viewModel::ensureMessageRoadmap,
            onDismissTaskOutcome = viewModel::dismissTaskOutcome,
            onBindFolder = viewModel::bindFolderToActiveProject,
            onSetProjectRootDirectory = viewModel::setProjectRootDirectory,
            onSelectTab = viewModel::selectEditorTab,
            onCloseTab = viewModel::closeEditorTab,
            onCloseOtherTabs = viewModel::closeOtherEditorTabs,
            onCloseAllTabs = viewModel::closeAllEditorTabs,
            onSelectTerminalSession = viewModel::selectTerminalSession,
            onNewTerminalSession = viewModel::createTerminalSession,
            onCloseTerminalSession = viewModel::closeTerminalSession,
            onResumeInterruptedSession = viewModel::resumeInterruptedSession,
            onDismissInterruptedSession = viewModel::dismissInterruptedSession,
            metaAutomationUrlRequest = metaAutomationUrlRequest,
            onOpenUrlRequestConsumed = { metaAutomationUrlRequest = null },
            onConsumeStudioTabRequest = viewModel::consumeStudioTabRequest,
            onConsumeVoiceCommandsRequest = viewModel::consumeVoiceCommandsRequest,
            onRunAutonomousVerification = viewModel::runAutonomousVerification,
            onCreateFile = viewModel::createFile,
            onCreateFolder = viewModel::createFolder,
            onRenameFile = viewModel::renameEntry,
            onDeleteFile = viewModel::deleteEntry,
            onDuplicateFile = viewModel::duplicateEntry,
            onOpenFileByPath = viewModel::openFileByPath,
            workspaceDir = state.activeProject?.let { viewModel.projectWorkspaceController.projectWorkspaceRoot(it) },
            onRollbackToBaseline = viewModel::rollbackToBaseline,
            onEngageEmergencyKillSwitch = viewModel::engageEmergencyKillSwitch,
            onResetEmergencyKillSwitch = viewModel::resetEmergencyKillSwitch,
            onApprovalWithLevel = viewModel::answerApprovalWithLevel,
            onMoveEntry = viewModel::moveEntry,
            onGitStatus = viewModel::gitStatus,
            onGitCommit = viewModel::gitCommit,
            onGitCheckout = viewModel::gitCheckout,
            onGitDiff = viewModel::gitDiff,
            onGitBranchList = viewModel::gitBranchList,
            onGitPush = { confirmed, cb -> viewModel.gitPush(confirmed = confirmed, onResult = cb) },
            onGitPull = { cb -> viewModel.gitPull(onResult = cb) },
            detectedPorts = detectedPorts,
            onScanPorts = viewModel::scanActiveLocalhostPorts,
            onAttachVisualInspection = viewModel::attachVisualInspectionToAgent,
            onOpenSkills = { selectRootScreen(RootScreen.SKILLS) },
            onOpenVoice = { clearOverlays(); showVoice = true },
            onOpenDrawer = { drawerScope.launch { drawerState.open() } },
            onNewProject = {
                viewModel.closeProject()
                projectCreateRequested = true
                selectRootScreen(RootScreen.PROJECTS)
            },
            viewModel = viewModel,
            initialWorkspaceTab = requestedWorkspaceTab,
            onWorkspaceTabConsumed = { requestedWorkspaceTab = null },
            )
        }
        else -> RootScreenHost(
            state = state,
            viewModel = viewModel,
            screen = rootScreen,
            onSelectScreen = selectRootScreen,
            dailyHoursText = formatDailyHours(dailyMillis),
            liveMcpCount = state.mcpServers.count {
                viewModel.mcpToolRegistry.serverState(it.id) == McpSessionState.RUNNING
            },
            onRequestWorkspaceTab = { requestedWorkspaceTab = it },
            onOpenVoice = { clearOverlays(); showVoice = true },
            projectCreateRequested = projectCreateRequested,
            onProjectCreateRequestedChange = { projectCreateRequested = it },
            projectsListState = projectsListState,
            authViewModel = authViewModel,
            onNavigateToAuth = { showAuthModal = true },
            onOpenDiagnostics = { navigator.openDiagnostics() },
            showQuickTerminal = showQuickTerminal,
            onQuickTerminalChange = { showQuickTerminal = it },
            showBlueprint = showBlueprint,
            onBlueprintChange = { showBlueprint = it },
            showMoreHub = showMoreHub,
            onMoreHubChange = { showMoreHub = it },
            moreScreen = moreScreen,
            onMoreScreenChange = { moreScreen = it },
            onOpenDrawer = { drawerScope.launch { drawerState.open() } },
        )
    }
    if (showMetaAutomation) {
        MetaAutomationDialog(
            viewModel = metaAutomationViewModel,
            onOpenLoginPage = { url ->
                // Dismiss first so the dialog never covers the browser
                // the login page opens in. With a workspace open the
                // Preview tab navigates to it; with no project open
                // there is no Preview tab, so the system browser opens it.
                showMetaAutomation = false
                if (state.activeProject != null && state.workspaceVisible) {
                    metaAutomationUrlRequest = url
                    requestedWorkspaceTab = WorkspaceTab.PREVIEW
                } else {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            },
            onDismiss = { showMetaAutomation = false },
        )
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AntigravityOnboardingScreen(
    state: AppUiState,
    onStartLogin: () -> Unit,
    onSubmitCode: (String) -> Unit,
    onContinue: () -> Unit,
    onSelectAgent: (AgentKind) -> Unit,
    onToggleTheme: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var code by rememberSaveable { mutableStateOf("") }
    var showAgentPicker by rememberSaveable { mutableStateOf(false) }
    if (showAgentPicker) {
        AgentSwitchSheet(
            selected = AgentKind.ANTIGRAVITY,
            onSelect = { agent ->
                showAgentPicker = false
                onSelectAgent(agent)
            },
            onDismiss = { showAgentPicker = false },
        )
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Set up Antigravity") },
                actions = { IconButton(onClick = onToggleTheme) { Icon(Icons.Default.DarkMode, "Toggle theme") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Connect your Google account", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Conzyx runs Google's official agy CLI inside its private Linux environment. Google handles authentication and agy owns the saved session.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (state.antigravityAuth.status) {
                AntigravityAuthStatus.SIGNED_OUT, AntigravityAuthStatus.ERROR -> {
                    state.antigravityAuth.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = onStartLogin, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text("Sign in with Google")
                    }
                }
                AntigravityAuthStatus.STARTING -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text("Starting the official Antigravity login…")
                }
                AntigravityAuthStatus.COMPLETING -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text("Completing Google sign-in…")
                }
                AntigravityAuthStatus.AWAITING_CODE -> {
                    Text("Google sign-in opened in your browser. Copy the one-time code shown after approval.")
                    state.antigravityAuth.authorizationUrl?.let { url ->
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(url)) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.ContentCopy, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Copy sign-in URL")
                        }
                    }
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Authorization code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onSubmitCode(code); code = "" },
                        enabled = code.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Complete sign-in") }
                }
                AntigravityAuthStatus.SIGNED_IN -> {
                    Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), shape = RoundedCornerShape(14.dp)) {
                        Text(
                            state.antigravityAuth.accountEmail?.let { "Connected as $it" } ?: "Google account connected",
                            Modifier.fillMaxWidth().padding(16.dp),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text("Continue")
                    }
                }
            }
            TextButton(
                onClick = { showAgentPicker = true },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("Use another coding agent", fontSize = 12.sp)
            }
            Surface(color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(14.dp)) {
                Text(
                    "Automatic tool approval is enabled for Antigravity. It can edit project files and run commands without confirmation. Changes remain reviewable in Conzyx.",
                    Modifier.fillMaxWidth().padding(14.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackgroundTaskSetupScreen(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    onToggleTheme: () -> Unit = {},
    onContinue: () -> Unit,
) {
    val context = LocalContext.current
    val powerManager = context.getSystemService(PowerManager::class.java)
    fun notificationsAllowed(): Boolean {
        val runtimeGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        return runtimeGranted && androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    // Truthful naming: this reads ONLY the Doze whitelist. It is not the
    // "App battery usage -> Unrestricted" choice, which no public API can
    // read, so it must never gate or label the Background row on its own.
    fun batteryWhitelisted(): Boolean = powerManager.isIgnoringBatteryOptimizations(context.packageName)

    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var notificationGranted by remember { mutableStateOf(notificationsAllowed()) }
    var batteryWhitelisted by remember { mutableStateOf(batteryWhitelisted()) }
    var batterySettingsOpened by rememberSaveable { mutableStateOf(false) }
    // User attestation, set only by tapping "I set App battery usage to
    // Unrestricted" AFTER returning from the real system screen. The app
    // cannot verify that choice itself, so it must never be inferred from
    // the whitelist or from merely dismissing a dialog.
    var batteryUnrestrictedConfirmed by rememberSaveable { mutableStateOf(false) }
    val batteryGranted = batteryUnrestrictedConfirmed
    var notificationDenied by rememberSaveable { mutableStateOf(false) }
    var taskProtectionConfirmed by rememberSaveable { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationGranted = notificationsAllowed()
        notificationDenied = !granted
        if (notificationGranted) currentStep = 1
    }
    val notificationSettingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        notificationGranted = notificationsAllowed()
        if (notificationGranted) currentStep = 1
    }
    val batteryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Re-check on return, but NEVER auto-advance: returning from Settings
        // proves nothing about the Unrestricted radio, which only the user
        // can confirm (see batteryUnrestrictedConfirmed).
        batteryWhitelisted = batteryWhitelisted()
        batterySettingsOpened = true
    }

    LaunchedEffect(Unit) {
        notificationGranted = notificationsAllowed()
        batteryWhitelisted = batteryWhitelisted()
    }

    val currentIcon = when (currentStep) {
        0 -> Icons.Default.Notifications
        1 -> Icons.Default.BatterySaver
        else -> Icons.Default.Shield
    }
    val currentTitle = when (currentStep) {
        0 -> "Task notifications"
        1 -> "Background reliability"
        else -> "Task protection"
    }
    val currentDescription = when (currentStep) {
        0 -> "See live progress and receive an alert when Claude finishes or needs your attention."
        1 -> if (BackgroundProtectionHelper.isOemDeviceWithAggressiveKiller()) {
            "Allow Conzyx to continue tasks without pausing when switching to recents. On ${BackgroundProtectionHelper.getOemName()} devices, also enable Autostart. This opens system Settings: there, open App battery usage and select Unrestricted, then confirm here."
        } else {
            "Allow Conzyx to continue a task when you lock the phone or switch to another app. This opens system Settings: there, open App battery usage and select Unrestricted, then confirm here."
        }
        else -> if (BackgroundProtectionHelper.isOemDeviceWithAggressiveKiller()) {
            "Keep the CPU & network active while tasks run. Make sure battery optimization is set to Unrestricted."
        } else {
            "Keep the CPU awake only while a visible coding task is running, then release it automatically."
        }
    }
    val currentPrivacyNote = when (currentStep) {
        0 -> "Only task progress, completion, and error notifications are sent."
        1 -> "You remain in control and can stop every task from its notification."
        else -> "The screen stays off. Protection is capped at 90 minutes and stops with the task."
    }
    val currentGranted = when (currentStep) {
        0 -> notificationGranted
        1 -> batteryGranted
        else -> taskProtectionConfirmed
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(compact = true)
                        Spacer(Modifier.width(9.dp))
                        Text("Conzyx", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            if (themeMode == AppThemeMode.DARK) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle theme",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(8.dp))
            Text("Prepare for reliable setup", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Setup time depends on the toolchains you choose next. You may leave Conzyx in the background while it works.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(18.dp))
            StepDots(currentStep)
            Spacer(Modifier.height(18.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column {
                    PermissionSummaryRow(Icons.Default.Notifications, "Notifications", notificationGranted, currentStep == 0)
                    HorizontalDivider(modifier = Modifier.padding(start = 58.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    PermissionSummaryRow(Icons.Default.BatterySaver, "Background", batteryGranted, currentStep == 1)
                    HorizontalDivider(modifier = Modifier.padding(start = 58.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    PermissionSummaryRow(Icons.Default.Shield, "Task protection", taskProtectionConfirmed, currentStep == 2)
                }
            }

            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(40.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(currentIcon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("STEP ${currentStep + 1} OF 3", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            Text(currentTitle, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (currentGranted) Icon(Icons.Default.Check, "Granted", tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(currentDescription, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Shield, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(currentPrivacyNote, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 15.sp)
                    }
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = {
                            when (currentStep) {
                                0 -> when {
                                    notificationGranted -> currentStep = 1
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationDenied -> {
                                        // Targets below API 33 can have notification prompts tied to
                                        // channel creation. Create channels only after this explicit tap.
                                        NotificationCoordinator.ensureChannels(context)
                                        RuntimeSetupService.ensureNotificationChannel(context)
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    else -> notificationSettingsLauncher.launch(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(
                                            Settings.EXTRA_APP_PACKAGE,
                                            context.packageName,
                                        ),
                                    )
                                }
                                1 -> if (batteryGranted) {
                                    currentStep = 2
                                } else {
                                    // Open the REAL system screen path (app info -> App battery
                                    // usage -> Unrestricted). The old code launched the
                                    // REQUEST_IGNORE dialog here; tapping Allow on that dialog
                                    // grants only the Doze whitelist and never touches the
                                    // Unrestricted radio, which is why users came back with
                                    // optimization still on. Fallback is the system battery
                                    // optimization list, not a dialog.
                                    runCatching {
                                        batteryLauncher.launch(
                                            BackgroundProtectionHelper.getAppBatteryUsageIntent(context),
                                        )
                                    }.onFailure {
                                        batteryLauncher.launch(
                                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                                        )
                                    }
                                }
                                else -> {
                                    taskProtectionConfirmed = true
                                    onContinue()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text(
                            when (currentStep) {
                                0 -> if (notificationGranted) "Next" else if (notificationDenied) "Open notification settings" else "Allow notifications"
                                1 -> if (batteryGranted) "Next" else "Open battery settings"
                                else -> "Enable and finish"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(18.dp))
                    }
                    if (currentStep == 1) {
                        // Surface both states honestly: the whitelist is readable
                        // and shown for what it is; the Unrestricted radio is not
                        // readable, so it is only ever user-confirmed, never
                        // inferred from this line or from returning to the app.
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (batteryWhitelisted) {
                                "System Doze exemption: granted. This alone does not set App battery usage to Unrestricted."
                            } else {
                                "System Doze exemption: not granted. The Unrestricted choice on the system screen is what matters here."
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                        )
                    }
                    if (currentStep == 1 && batterySettingsOpened && !batteryGranted) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                batteryUnrestrictedConfirmed = true
                                currentStep = 2
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(13.dp),
                        ) {
                            Text(
                                "I set App battery usage to Unrestricted",
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (BackgroundProtectionHelper.isOemDeviceWithAggressiveKiller() && (currentStep == 1 || currentStep == 2)) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { BackgroundProtectionHelper.openOemBackgroundSettings(context) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(13.dp),
                        ) {
                            Icon(Icons.Default.Settings, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Open ${BackgroundProtectionHelper.getOemName()} Autostart Settings",
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (currentStep < 2 && !currentGranted) {
                        TextButton(
                            onClick = { currentStep += 1 },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (currentStep == 0) "Continue without notifications" else "Continue without battery exemption")
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "You can change these settings later. Android may still stop exceptionally heavy work when the device is low on memory.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.5.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun PermissionSummaryRow(
    icon: ImageVector,
    title: String,
    complete: Boolean,
    active: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            null,
            tint = if (active) MaterialTheme.colorScheme.primary else if (complete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
        )
        when {
            complete -> Icon(Icons.Default.Check, "Complete", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            active -> Text("Required", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            else -> Text("Next", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
    }
}

private data class DevStackVisuals(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accentColor: Color,
    val tag: String,
)

private fun getDevStackVisuals(stack: DevStack): DevStackVisuals = when (stack) {
    DevStack.WEB -> DevStackVisuals(
        icon = Icons.Default.Language,
        accentColor = Color(0xFF38BDF8),
        tag = "HTML · CSS · JS · TS",
    )
    DevStack.PYTHON -> DevStackVisuals(
        icon = Icons.Default.Terminal,
        accentColor = Color(0xFFFBBF24),
        tag = "python3 + pip + venv",
    )
    DevStack.ANDROID -> DevStackVisuals(
        icon = Icons.Default.Android,
        accentColor = Color(0xFF4ADE80),
        tag = "OpenJDK build tools",
    )
    DevStack.CPP -> DevStackVisuals(
        icon = Icons.Default.Memory,
        accentColor = Color(0xFFA78BFA),
        tag = "gcc + g++ + cmake",
    )
    DevStack.PHP -> DevStackVisuals(
        icon = Icons.Default.Dns,
        accentColor = Color(0xFF818CF8),
        tag = "php-cli + Composer",
    )
    DevStack.BROWSER -> DevStackVisuals(
        icon = Icons.Default.Language,
        accentColor = Color(0xFF60A5FA),
        tag = "Chromix + Puppeteer",
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RuntimeSetupPromptScreen(
    selectedStacks: Set<DevStack>,
    selectedAgent: AgentKind = AgentKind.CLAUDE_CODE,
    missingCoreChecks: List<String> = emptyList(),
    themeMode: AppThemeMode = AppThemeMode.DARK,
    onToggleTheme: () -> Unit = {},
    onToggleStack: (DevStack) -> Unit,
    onSelectAgent: (AgentKind) -> Unit = {},
    onDownload: () -> Unit,
) {
    val context = LocalContext.current
    val activityManager = context.getSystemService(ActivityManager::class.java)
    val memoryInfo = remember { ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo) }
    val totalRamGb = memoryInfo.totalMem.toDouble() / 1_073_741_824.0
    val totalRamLabel = String.format(java.util.Locale.US, "%.1f", totalRamGb)
    val arm64 = supportsArm64Runtime(Build.SUPPORTED_ABIS, System.getProperty("os.arch"))
    // Android reports usable physical memory after hardware/GPU reservations.
    // RAM is therefore informational; it must not reject nominal 4 GB phones.
    val compatible = arm64

    var currentStep by remember { mutableIntStateOf(0) }
    val setupScrollState = rememberScrollState()

    LaunchedEffect(currentStep) {
        setupScrollState.scrollTo(0)
    }

    if (currentStep > 0) {
        BackHandler { currentStep = 0 }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(compact = true)
                        Spacer(Modifier.width(9.dp))
                        Text("Conzyx", fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    if (currentStep > 0) {
                        IconButton(onClick = { currentStep = 0 }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            if (themeMode == AppThemeMode.DARK) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle theme",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 22.dp)
                .verticalScroll(setupScrollState),
        ) {
            Spacer(Modifier.height(8.dp))

            if (currentStep == 0) {
                // Device Compatibility & Verification
                Text(
                    text = "DEVICE CHECK",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Ready to build on this phone",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Your phone meets the requirements. Choose your coding tools next and Conzyx will handle the setup.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                )

                // Loop diagnosis: when a previous setup "succeeded" yet the
                // app lands back here, name the failing core check(s)
                // instead of showing the same generic prompt again.
                if (missingCoreChecks.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Setup check found:",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    missingCoreChecks.forEach { check ->
                        Text(
                            text = "• $check",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                // Hardware & Compatibility Specs Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Speed,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "System compatibility",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        if (compatible) "Your device is ready" else "This device is unsupported",
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (compatible) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                                border = BorderStroke(0.5.dp, if (compatible) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                            ) {
                                Text(
                                    text = if (compatible) "Ready" else "Unsupported",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (compatible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), thickness = 1.dp)

                        SpecRow(
                            icon = Icons.Default.Memory,
                            label = "Memory (RAM)",
                            value = "$totalRamLabel GB usable",
                            statusOk = true,
                        )

                        SpecRow(
                            icon = Icons.Default.Code,
                            label = "Processor",
                            value = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a",
                            statusOk = arm64,
                        )

                        SpecRow(
                            icon = Icons.Default.Storage,
                            label = "Required download",
                            value = "149–774 MB",
                            statusOk = true,
                        )
                        Text(
                            "Based on the tools you select",
                            modifier = Modifier.padding(start = 26.dp),
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))

                Button(
                    onClick = { currentStep = 1 },
                    enabled = compatible,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = if (compatible) "Continue to tool setup" else "Device not supported",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "You can change tools later",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    "TOOLCHAIN SETUP",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Choose your tools",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Start lightweight. You can install more toolchains later from Settings.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )

                Spacer(Modifier.height(18.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Terminal, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (BuildConfig.OFFLINE_RUNTIME_BUNDLES) "Core runtime · 68.8 MB" else "Core runtime · 68.8 MB download",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                            )
                            Text("Ubuntu  ·  Node.js  ·  npm  ·  Git", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        }
                        Icon(Icons.Default.Check, "Included", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text("CODING AGENT", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp)
                Spacer(Modifier.height(8.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column {
                        AgentKind.entries.forEachIndexed { index, agent ->
                            AgentChoiceRow(
                                agent = agent,
                                selected = selectedAgent == agent,
                                onClick = { onSelectAgent(agent) },
                            )
                            if (index != AgentKind.entries.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 62.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                )
                            }
                        }
                    }
                }
                Text(
                    "Only the selected optional agent is downloaded. You can install or switch agents later from Settings.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 8.dp, start = 2.dp, end = 2.dp),
                )

                Spacer(Modifier.height(18.dp))
                Text("OPTIONAL TOOLCHAINS", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp)
                Spacer(Modifier.height(8.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column {
                        // Browser Automation is not offered here: it is
                        // managed separately from the installer stacks.
                        // Existing installs are untouched and keep working
                        // through update/remove.
                        val installerStacks = DevStack.entries.filter { it != DevStack.BROWSER }
                        installerStacks.forEachIndexed { index, stack ->
                            DevStackChoiceRow(
                                stack = stack,
                                selected = stack == DevStack.WEB || stack in selectedStacks,
                                locked = stack == DevStack.WEB,
                                lockedReason = when {
                                    stack == DevStack.WEB -> "Web is included with the Core runtime — no separate download needed."
                                    else -> null
                                },
                                onClick = { onToggleStack(stack) },
                            )
                            if (index != installerStacks.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(start = 62.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Storage, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        toolchainDownloadSummary(selectedStacks, selectedAgent),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onDownload,
                    enabled = compatible,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (compatible) "Install Conzyx" else "Device not supported",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        if (compatible) {
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

private const val CORE_RUNTIME_DOWNLOAD_MB = 69
private const val CLAUDE_RUNTIME_DOWNLOAD_MB = 72
private const val DSH_RUNTIME_DOWNLOAD_MB = 27
private const val AGY_RUNTIME_DOWNLOAD_MB = 40
// Codex installs via npm: wrapper + @openai/codex-linux-arm64 platform
// package (389 MB unpacked at 0.162.1 per the npm registry). ~150 MB is
// the compressed download estimate for that platform tarball.
private const val CODEX_RUNTIME_DOWNLOAD_MB = 150
private const val PYTHON_RUNTIME_DOWNLOAD_MB = 55
private const val ANDROID_RUNTIME_DOWNLOAD_MB = 570
private const val CPP_RUNTIME_DOWNLOAD_MB = 86
private const val PHP_RUNTIME_DOWNLOAD_MB = 26

private fun setupTimeEstimate(selected: Set<DevStack>): String {
    var minimumMinutes = 3
    var maximumMinutes = 5
    if (DevStack.PYTHON in selected) {
        minimumMinutes += 1
        maximumMinutes += 2
    }
    if (DevStack.ANDROID in selected) {
        minimumMinutes += 7
        maximumMinutes += 10
    }
    if (DevStack.CPP in selected) {
        minimumMinutes += 3
        maximumMinutes += 5
    }
    if (DevStack.PHP in selected) {
        minimumMinutes += 2
        maximumMinutes += 4
    }
    return "$minimumMinutes–$maximumMinutes minutes"
}

private fun stackDownloadLabel(stack: DevStack): String = when {
    stack == DevStack.WEB -> " · included"
    BuildConfig.OFFLINE_RUNTIME_BUNDLES && stack in setOf(DevStack.PYTHON, DevStack.ANDROID, DevStack.CPP, DevStack.PHP) -> " · included"
    !BuildConfig.OFFLINE_RUNTIME_BUNDLES && stack == DevStack.PYTHON -> " · 55 MB"
    !BuildConfig.OFFLINE_RUNTIME_BUNDLES && stack == DevStack.ANDROID -> " · 570 MB"
    else -> ""
}

private fun toolchainDownloadSummary(selected: Set<DevStack>, agent: AgentKind): String {
    if (BuildConfig.OFFLINE_RUNTIME_BUNDLES) {
        return "All selected bundles are included in this offline app"
    }
    val total = CORE_RUNTIME_DOWNLOAD_MB +
        when (agent) {
            AgentKind.CLAUDE_CODE -> CLAUDE_RUNTIME_DOWNLOAD_MB
            AgentKind.DEEPSEEK_HARNESS -> DSH_RUNTIME_DOWNLOAD_MB
            AgentKind.ANTIGRAVITY -> AGY_RUNTIME_DOWNLOAD_MB
            AgentKind.CODEX -> CODEX_RUNTIME_DOWNLOAD_MB
            // Custom is bring-your-own-API: zero download.
            AgentKind.CUSTOM -> 0
        } +
        (if (DevStack.PYTHON in selected) PYTHON_RUNTIME_DOWNLOAD_MB else 0) +
        (if (DevStack.ANDROID in selected) ANDROID_RUNTIME_DOWNLOAD_MB else 0) +
        (if (DevStack.CPP in selected) CPP_RUNTIME_DOWNLOAD_MB else 0) +
        (if (DevStack.PHP in selected) PHP_RUNTIME_DOWNLOAD_MB else 0)
    return buildString {
        append("Download: ")
        append(total)
        append(" MB")
        if (total >= 500) append(" · Wi-Fi recommended")
    }
}

@Composable
private fun DevStackChoiceRow(
    stack: DevStack,
    selected: Boolean,
    locked: Boolean,
    lockedReason: String? = null,
    onClick: () -> Unit,
) {
    val visuals = getDevStackVisuals(stack)
    val conciseDescription = when (stack) {
        DevStack.WEB -> "Included with the Core runtime"
        DevStack.PYTHON -> "Scripts, automation and backends"
        DevStack.ANDROID -> "Java and Kotlin build tools"
        DevStack.CPP -> "Native apps and command-line tools"
        DevStack.PHP -> "PHP sites and Laravel projects"
        DevStack.BROWSER -> "Chromix & Puppeteer automation"
    }

    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent)
            // Medium: locked rows used to swallow taps with no reason.
            // They now explain why they are locked, and look dimmed.
            .clickable {
                if (locked) {
                    lockedReason?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                } else {
                    onClick()
                }
            }
            .alpha(if (locked) 0.6f else 1f)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(visuals.icon, null, tint = visuals.accentColor, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stack.label + stackDownloadLabel(stack),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(1.dp))
            Text(conciseDescription, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(21.dp)
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(6.dp))
                .border(
                    1.5.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(6.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(Icons.Default.Check, "Selected", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun AgentChoiceRow(
    agent: AgentKind,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val accent = when (agent) {
        AgentKind.CLAUDE_CODE -> Color(0xFFD97757)
        AgentKind.DEEPSEEK_HARNESS -> Color(0xFF4D6BFE)
        AgentKind.ANTIGRAVITY -> Color(0xFF4285F4)
        AgentKind.CODEX -> Color(0xFF7C3AED)
        AgentKind.CUSTOM -> Color(0xFF9C6BFF)
    }
    val mark = when (agent) {
        AgentKind.CLAUDE_CODE -> "CC"
        AgentKind.DEEPSEEK_HARNESS -> "DS"
        AgentKind.ANTIGRAVITY -> "AG"
        AgentKind.CODEX -> "CX"
        AgentKind.CUSTOM -> "CU"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(accent.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(mark, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    agent.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
                if (agent == AgentKind.DEEPSEEK_HARNESS) {
                    Spacer(Modifier.width(7.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            "Recommended",
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            Spacer(Modifier.height(1.dp))
            Text(agent.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(1.dp))
            Text(agent.downloadNote, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(21.dp)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(9.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgentSwitchSheet(
    selected: AgentKind,
    onSelect: (AgentKind) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                "Choose coding agent",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Switch if the current service is unavailable. Your existing login and credentials stay saved.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column {
                    AgentKind.entries.forEachIndexed { index, agent ->
                        AgentChoiceRow(
                            agent = agent,
                            selected = agent == selected,
                            onClick = { onSelect(agent) },
                        )
                        if (index != AgentKind.entries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 62.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SpecRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    statusOk: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (statusOk) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun RuntimeInstallationScreen(
    state: AppUiState,
    themeMode: AppThemeMode = AppThemeMode.DARK,
    onToggleTheme: () -> Unit = {},
    onCancelSetup: () -> Unit = {},
) {
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(compact = true)
                        Spacer(Modifier.width(9.dp))
                        Text("Set up Conzyx", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            if (themeMode == AppThemeMode.DARK) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle theme",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.Top,
        ) {
            StepDots(0)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "STEP 1 OF 3",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = PocketOrange,
                    letterSpacing = 1.1.sp,
                )
                Spacer(Modifier.weight(1f))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(50),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Shield, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Local setup", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Build your workspace",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().heightIn(min = 42.dp), contentAlignment = Alignment.CenterStart) {
                // Medium: the box used to be a fixed 42dp with maxLines=2,
                // so a long startup status was cut off with no way to read
                // it. It now grows to fit the message.
                Text(
                    state.startupMessage,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }
            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Installation progress", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        Text("${(state.startupProgress * 100).toInt()}%", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { state.startupProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth().height(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Estimated ${setupTimeEstimate(state.selectedDevStacks)}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp,
                        )
                        Spacer(Modifier.weight(1f))
                        state.startupBytes?.let { (downloaded, total) ->
                            Text(
                                "${formatMegabytes(downloaded)} / ${formatMegabytes(total)}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            SetupLogPanel(
                logs = state.startupLogs.ifEmpty { listOf("$ ${state.startupMessage}") },
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "You can leave Conzyx in the background and follow setup from the notification.",
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onCancelSetup,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Stop setup", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun StartupLoadingScreen(
    state: AppUiState,
    themeMode: AppThemeMode = AppThemeMode.DARK,
    onToggleTheme: () -> Unit = {},
) {
    val view = LocalView.current
    // Runtime download + install can take 10+ minutes; keep the screen on while this
    // screen is visible. Released automatically when setup finishes or leaves.
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    val messages = remember {
        listOf(
            "Setting up your workspace",
            "Preparing your coding tools",
            "Almost ready",
        )
    }
    var messageIndex by remember(state.startupStage) { mutableIntStateOf(0) }
    LaunchedEffect(messages) {
        while (true) {
            delay(3_000)
            messageIndex = (messageIndex + 1) % messages.size
        }
    }
    val logoTransition = rememberInfiniteTransition(label = "startup logo")
    val logoPulse by logoTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_400),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "startup logo pulse",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BrandMark(
                Modifier.graphicsLayer {
                    scaleX = logoPulse
                    scaleY = logoPulse
                    alpha = 0.82f + ((logoPulse - 0.96f) / 0.08f) * 0.18f
                },
            )
            Spacer(Modifier.height(22.dp))
            AnimatedContent(
                targetState = messages[messageIndex],
                label = "startup message",
            ) { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(14.dp))
            AnimatedThinkingDots(dotColor = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun WorkspaceLaunchExperience(state: AppUiState) {
    val pulseTransition = rememberInfiniteTransition(label = "workspace launch")
    val glow by pulseTransition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.48f,
        animationSpec = infiniteRepeatable(
            animation = keyframes { durationMillis = 1_400 },
            repeatMode = RepeatMode.Reverse,
        ),
        label = "workspace glow",
    )
    val agentVersion = state.installedAgentVersions[state.agentKind]
    val agentReady = state.startupMessage.contains("ready", ignoreCase = true) || state.startupProgress >= 0.75f

    Text(
        "PRIVATE MOBILE WORKSPACE",
        color = MaterialTheme.colorScheme.primary,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.35.sp,
    )
    Spacer(Modifier.height(10.dp))
    Text(
        "Getting everything ready",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(7.dp))
    Text(
        "Restoring your projects and reconnecting your local coding agent.",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    )
    Spacer(Modifier.height(22.dp))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        tonalElevation = 3.dp,
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(58.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = glow), RoundedCornerShape(18.dp))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(27.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        state.agentKind.title,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        agentVersion?.let { "Verified CLI · v$it" } ?: "Connecting local agent",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.5.sp,
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                ) {
                    Text(
                        if (agentReady) "READY" else "STARTING",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            LaunchStatusRow(Icons.Default.Shield, "Private Linux environment", "Verified", complete = true)
            Spacer(Modifier.height(13.dp))
            LaunchStatusRow(Icons.Default.Terminal, state.agentKind.title, if (agentReady) "Ready" else "Connecting", complete = agentReady)
            Spacer(Modifier.height(13.dp))
            LaunchStatusRow(Icons.Default.Folder, "Project workspace", "Restoring", complete = false)
        }
    }

    Spacer(Modifier.height(16.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(17.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(11.dp))
        Text(
            state.startupMessage,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    Spacer(Modifier.height(12.dp))
    Text(
        "Runs locally on this device · Your project files stay private",
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        fontSize = 10.5.sp,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun LaunchStatusRow(icon: ImageVector, label: String, status: String, complete: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(28.dp)
                .background(
                    if (complete) MaterialTheme.colorScheme.primary.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(9.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (complete) Icons.Default.Check else icon,
                contentDescription = null,
                tint = if (complete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(label, modifier = Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Text(
            status,
            color = if (complete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun SetupLogPanel(logs: List<String>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var followLatest by rememberSaveable { mutableStateOf(true) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(logs.size, logs.lastOrNull()) {
        if (expanded && followLatest) {
            delay(20)
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }
    LaunchedEffect(scrollState.isScrollInProgress) {
        if (!scrollState.isScrollInProgress && expanded) {
            followLatest = scrollState.maxValue - scrollState.value < 32
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Terminal,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (expanded) "Live setup terminal" else logs.lastOrNull().orEmpty(),
                    modifier = Modifier.weight(1f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse setup details" else "Expand setup details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (expanded) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 170.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    logs.forEach { line ->
                        Text(
                            text = line,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = "▌",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (!followLatest) {
                    TextButton(
                        onClick = {
                            followLatest = true
                            scope.launch { scrollState.animateScrollTo(scrollState.maxValue) }
                        },
                        modifier = Modifier.align(Alignment.End),
                    ) { Text("Jump to latest") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartupErrorScreen(
    message: String?,
    isOffline: Boolean,
    logs: List<String>,
    themeMode: AppThemeMode = AppThemeMode.DARK,
    onToggleTheme: () -> Unit = {},
    onRetry: () -> Unit,
    onBackToSetup: () -> Unit = {},
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBackToSetup) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to setup",
                        )
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(compact = true)
                        Spacer(Modifier.width(9.dp))
                        Text("Conzyx", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            if (themeMode == AppThemeMode.DARK) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle theme",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            // Medium: on short screens the retry buttons used to be pushed
            // off-screen with no way to reach them.
            Modifier.fillMaxSize().padding(padding).padding(28.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Default.Warning, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(20.dp))
            Text(
                if (isOffline) "You're offline" else "Conzyx couldn't finish starting",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                message ?: "Please try again.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (logs.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(logs.joinToString("\n")))
                        Toast.makeText(context, "Setup log copied", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copy setup logs")
                }
            }
            Spacer(Modifier.height(24.dp))
            if (isOffline) {
                Button(
                    onClick = {
                        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                        } else {
                            Settings.ACTION_WIRELESS_SETTINGS
                        }
                        context.startActivity(Intent(action))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open internet settings")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                    Text("Try again")
                }
            } else {
                Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text("Try again") }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onBackToSetup, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text("Change tools & setup options")
            }
        }
    }
}

private fun formatMegabytes(bytes: Long): String = "%.1f MB".format(bytes / 1_048_576.0)

@OptIn(ExperimentalMaterial3Api::class)
// Artifact Drawer: avatar + name + close, "Conzyx" title, Home / Agents /
// MCP (real live count) / GitHub destinations, My Tricks with the real
// count badge, Daily hours from real per-day usage, real trick streak with
// week strip and subtitle, Trick of the day, and Recents from sessionHistory.
/** One item inside a screen's three-dot menu. */
data class HeaderMenuItem(val label: String, val enabled: Boolean = true, val onClick: () -> Unit)

/**
 * The clean header on every screen (Freebuff layout): hamburger left,
 * empty middle, one three-dot right. Every other header action lives
 * inside the three-dot menu. [isWorking] keeps the existing
 * working-state spinner next to the three-dot while the agent runs.
 * [workspaceMenuItems], when supplied (chat top bar with a project
 * open), adds a Workspace icon button left of the three-dot menu that
 * opens a popup with those workspace destinations.
 */
@Composable
fun ConzyxHeader(
    onMenuClick: () -> Unit,
    menuItems: List<HeaderMenuItem>,
    isWorking: Boolean = false,
    workspaceMenuItems: List<HeaderMenuItem>? = null,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var workspaceMenuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth().statusBarsPadding().height(48.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMenuClick, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.Menu, contentDescription = "Open menu")
        }
        Spacer(Modifier.weight(1f))
        if (isWorking) {
            CircularProgressIndicator(
                Modifier.padding(end = 4.dp).size(18.dp),
                strokeWidth = 2.dp,
            )
        }
        if (workspaceMenuItems != null) {
            Box {
                IconButton(onClick = { workspaceMenuExpanded = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Dashboard, contentDescription = "Workspace")
                }
                AnimatedDropdownMenu(
                    expanded = workspaceMenuExpanded,
                    onDismissRequest = { workspaceMenuExpanded = false },
                ) {
                    workspaceMenuItems.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.label, maxLines = 1, softWrap = false) },
                            onClick = {
                                workspaceMenuExpanded = false
                                item.onClick()
                            },
                            enabled = item.enabled,
                        )
                    }
                }
            }
        }
        Box {
            IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.MoreVert, contentDescription = "More options")
            }
            AnimatedDropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                menuItems.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item.label, maxLines = 1, softWrap = false) },
                        onClick = {
                            menuExpanded = false
                            item.onClick()
                        },
                        enabled = item.enabled,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConzyxDrawer(
    currentScreen: RootScreen,
    onNavigate: (RootScreen) -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenBlueprint: () -> Unit = {},
    onOpenVoice: () -> Unit = {},
    onOpenMore: () -> Unit = {},
    onOpenGitHub: () -> Unit = {},
    onOpenMetaBridge: () -> Unit = {},
    onOpenRecent: (com.codeair.mhe.session.PersistedAgentSession) -> Unit = {},
    dailyHoursText: String = "0 min",
    liveMcpCount: Int = 0,
    recents: List<com.codeair.mhe.session.PersistedAgentSession> = emptyList(),
    executionMode: ExecutionMode = ExecutionMode.UNIFIED,
    onSelectExecutionMode: (ExecutionMode) -> Unit = {},
    onCompose: () -> Unit = {},
    onSearch: () -> Unit = {},
    activeProject: com.codeair.mhe.model.Project? = null,
    onRequestWorkspaceTab: (WorkspaceTab) -> Unit = {},
    onClose: () -> Unit,
    // True while the drawer is open: the drawer content slides + fades in
    // with it (Freebuff video 22-26s), instead of popping in instantly.
    drawerOpen: Boolean = false,
) {
    val context = LocalContext.current
    val store = remember { TricksStore(context) }
    val tricks = remember { store.loadTricks() }
    val runDays = remember { store.loadRunDays() }
    val streak = currentStreak(runDays)
    val week = weekDays()
    val trickOfDay = tricks.firstOrNull { it.enabled } ?: tricks.firstOrNull()
    ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInHorizontally(animationSpec = tween(300), initialOffsetX = { -it / 4 }) + fadeIn(animationSpec = tween(300)),
            exit = slideOutHorizontally(animationSpec = tween(125), targetOffsetX = { -it / 4 }) + fadeOut(animationSpec = tween(125)),
            modifier = Modifier.weight(1f),
        ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("S", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("sunmughan", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, softWrap = false)
                    Text(
                        "${tricks.size} tricks built",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close menu", modifier = Modifier.size(20.dp))
                }
            }
            Text(
                "Conzyx",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 4.dp),
            )
            DrawerNavItem("Home", Icons.Default.Home, currentScreen == RootScreen.HOME, badge = "Home") { onNavigate(RootScreen.HOME); onClose() }
            DrawerNavItem("Projects", Icons.Default.Folder, currentScreen == RootScreen.PROJECTS) { onNavigate(RootScreen.PROJECTS); onClose() }
            DrawerNavItem("Agents", Icons.Default.SmartToy, currentScreen == RootScreen.AGENT, chevron = true) { onNavigate(RootScreen.AGENT); onClose() }
            DrawerNavItem("Skills", Icons.Default.Extension, currentScreen == RootScreen.SKILLS, chevron = true) { onNavigate(RootScreen.SKILLS); onClose() }
            DrawerNavItem("MCP", Icons.Default.Hub, currentScreen == RootScreen.MCP, badge = "$liveMcpCount live") { onNavigate(RootScreen.MCP); onClose() }
            DrawerNavItem("Terminal", Icons.Default.Terminal, false, chevron = true) { onOpenTerminal(); onClose() }
            DrawerNavItem("GitHub", Icons.Default.Code, false, chevron = true) { onOpenGitHub(); onClose() }
            DrawerNavItem("Settings", Icons.Default.Settings, currentScreen == RootScreen.SETTINGS, chevron = true) { onNavigate(RootScreen.SETTINGS); onClose() }
            DrawerNavItem("Meta bridge", Icons.Default.SmartToy, false, chevron = true) { onOpenMetaBridge(); onClose() }
            DrawerNavItem("Blueprint", Icons.Default.Description, false) { onOpenBlueprint(); onClose() }
            DrawerNavItem("Voice", Icons.Default.Mic, false) { onOpenVoice(); onClose() }
            DrawerNavItem("More", Icons.Default.MoreHoriz, false) { onOpenMore(); onClose() }
            DrawerNavItem("My Tricks", Icons.Default.Bolt, currentScreen == RootScreen.TRICKS, badge = tricks.size.toString(), subtitle = "${tricks.size} tricks built") { onNavigate(RootScreen.TRICKS); onClose() }
            if (recents.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Recents",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 12.dp, bottom = 4.dp),
                )
                recents.take(2).forEach { session ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenRecent(session); onClose() }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                session.initialPrompt.ifBlank { session.projectTitle },
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${session.projectTitle}, ${relativeTimeAgo(session.updatedAt)}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            DrawerNavItem("New chat", Icons.Default.Add, false) { onCompose(); onClose() }
            if (activeProject != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Workspace",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 12.dp, bottom = 4.dp),
                )
                DrawerNavItem(WorkspaceTab.CHAT.label, WorkspaceTab.CHAT.icon, false) { onRequestWorkspaceTab(WorkspaceTab.CHAT); onClose() }
                DrawerNavItem(WorkspaceTab.FILES.label, WorkspaceTab.FILES.icon, false) { onRequestWorkspaceTab(WorkspaceTab.FILES); onClose() }
                DrawerNavItem(WorkspaceTab.STUDIO.label, WorkspaceTab.STUDIO.icon, false) { onRequestWorkspaceTab(WorkspaceTab.STUDIO); onClose() }
                DrawerNavItem(WorkspaceTab.PREVIEW.label, WorkspaceTab.PREVIEW.icon, false) { onRequestWorkspaceTab(WorkspaceTab.PREVIEW); onClose() }
                DrawerNavItem(WorkspaceTab.COMMAND.label, WorkspaceTab.COMMAND.icon, false) { onRequestWorkspaceTab(WorkspaceTab.COMMAND); onClose() }
                DrawerNavItem(WorkspaceTab.CHANGES.label, WorkspaceTab.CHANGES.icon, false) { onRequestWorkspaceTab(WorkspaceTab.CHANGES); onClose() }
                DrawerNavItem(WorkspaceTab.TERMINAL.label, WorkspaceTab.TERMINAL.icon, false) { onRequestWorkspaceTab(WorkspaceTab.TERMINAL); onClose() }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(Modifier.height(8.dp))
            // Daily hours is its own highlighted section: one
            // container with its own background + orange border, so
            // it stands apart from the Recents list above it.
            Surface(
                shape = RoundedCornerShape(AstryxRadiusContainer),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Daily hours", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Surface(shape = RoundedCornerShape(10.dp), color = PocketOrange) {
                            Text("IN", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF241107), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), maxLines = 1, softWrap = false)
                        }
                        Spacer(Modifier.width(6.dp))
                        Surface(shape = RoundedCornerShape(10.dp), color = PocketOrange) {
                            Text(dailyHoursText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF241107), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), maxLines = 1, softWrap = false)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("🔥 $streak day trick streak", fontSize = 14.sp, color = PocketOrange, modifier = Modifier.weight(1f))
                    }
                    Text(
                        "Build a trick daily to grow it",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        week.forEachIndexed { index, day ->
                            val done = day in runDays
                            Surface(
                                shape = CircleShape,
                                color = if (done) PocketOrange else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        weekDayLetters[index],
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (done) Color(0xFF241107) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    // Trick of the day always renders: the first enabled trick,
                    // else the first trick, else the spec's default name.
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Trick of the day", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(trickOfDay?.name ?: "Repo watcher trick", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { onNavigate(RootScreen.TRICKS); onClose() },
                            ) {
                                Text("Try it", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
        }
        // Bottom bar: Code/Chat toggle, compose, search, settings.
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Row {
                    val isCodeMode = executionMode != ExecutionMode.PLAN
                    Text(
                        "Code",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isCodeMode) Color(0xFF241107) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { onSelectExecutionMode(ExecutionMode.CODE) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .background(if (isCodeMode) PocketOrange else Color.Transparent, RoundedCornerShape(20.dp)),
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        "Chat",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (!isCodeMode) Color(0xFF241107) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { onSelectExecutionMode(ExecutionMode.PLAN) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .background(if (!isCodeMode) PocketOrange else Color.Transparent, RoundedCornerShape(20.dp)),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { onCompose(); onClose() }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "New chat", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { onSearch(); onClose() }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { onNavigate(RootScreen.SETTINGS); onClose() }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", modifier = Modifier.size(20.dp))
            }
        }
        }
    }
}

@Composable
private fun DrawerNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    chevron: Boolean = false,
    badge: String? = null,
    trailing: String? = null,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, softWrap = false)
            if (subtitle != null) {
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
            }
        }
        if (trailing != null) {
            Text(trailing, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
        }
        if (badge != null) {
            Spacer(Modifier.width(6.dp))
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(badge, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), maxLines = 1, softWrap = false)
            }
        }
        if (chevron) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RootScreenHost(
    state: AppUiState,
    viewModel: MainViewModel,
    screen: RootScreen,
    onSelectScreen: (RootScreen) -> Unit,
    projectsListState: LazyListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() },
    authViewModel: AuthViewModel? = null,
    onNavigateToAuth: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    dailyHoursText: String = "0 min",
    liveMcpCount: Int = 0,
    onRequestWorkspaceTab: (WorkspaceTab) -> Unit = {},
    onOpenVoice: () -> Unit = {},
    projectCreateRequested: Boolean = false,
    onProjectCreateRequestedChange: (Boolean) -> Unit = {},
    // Hoisted to the app root with the drawer, so the workspace and
    // overlays open the same menu as the root screens.
    showQuickTerminal: Boolean = false,
    onQuickTerminalChange: (Boolean) -> Unit = {},
    showBlueprint: Boolean = false,
    onBlueprintChange: (Boolean) -> Unit = {},
    showMoreHub: Boolean = false,
    onMoreHubChange: (Boolean) -> Unit = {},
    moreScreen: MoreDestination? = null,
    onMoreScreenChange: (MoreDestination?) -> Unit = {},
    onOpenDrawer: () -> Unit = {},
) {
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }
    var showTermsOfUse by rememberSaveable { mutableStateOf(false) }
    // Same stale-overlay rule as the hoisted overlays: leaving for
    // another root screen drops the privacy/terms screen owned here, so it
    // can never keep covering the new screen.
    LaunchedEffect(screen) {
        showPrivacyPolicy = false
        showTermsOfUse = false
    }
    val context = LocalContext.current
    // Gap fix (drawer 2.8): set when the drawer MCP item is tapped; the
    // Skills screen opens its MCP tab once, then the flag is cleared.
    var openMcpTab by rememberSaveable { mutableStateOf(false) }
    // Skills tab requested from Settings → Integrations (MCP row = tab 1).
    var skillsTabRequest by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(screen) { if (screen != RootScreen.SKILLS) skillsTabRequest = 0 }
    val terminalLines by viewModel.terminalLines.collectAsStateWithLifecycle()
    val isTerminalRunning by viewModel.isTerminalRunning.collectAsStateWithLifecycle()
    val terminalLiveOutput by viewModel.terminalLiveOutput.collectAsStateWithLifecycle()
    val terminalCurrentCommand by viewModel.terminalCurrentCommand.collectAsStateWithLifecycle()

    if (showPrivacyPolicy) {
        PrivacyPolicyScreen(
            onBack = { showPrivacyPolicy = false; showTermsOfUse = false },
            showTerms = showTermsOfUse,
            onOpenDrawer = onOpenDrawer,
        )
    } else if (showBlueprint) {
        // Blueprint: provider setup + generated output, both from real state.
        // Refresh git status (real branch) and MCP servers (GitHub MCP
        // availability) when the screen opens, like GitHub Studio does.
        LaunchedEffect(Unit) {
            viewModel.refreshGitStudio()
            viewModel.refreshMcpServers()
        }
        Scaffold(
            topBar = {
                ConzyxHeader(
                    onMenuClick = onOpenDrawer,
                    menuItems = listOf(
                        HeaderMenuItem("Back") { onBlueprintChange(false) },
                    ),
                )
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                BlueprintScreen(
                    currentProfile = state.provider,
                    projectName = state.activeProject?.name.orEmpty(),
                    branch = state.gitStatusInfo.currentBranch,
                    githubMcpAvailable = isGitHubMcpAvailable(state.mcpServers),
                    generation = state.blueprintGeneration,
                    onGenerate = { goal, provider -> viewModel.generateBlueprint(goal, provider) },
                    onRunPlan = {
                        viewModel.blueprintPlanPrompt()?.let { prompt ->
                            viewModel.sendPrompt(prompt)
                            onBlueprintChange(false)
                            onSelectScreen(RootScreen.AGENT)
                        }
                    },
                    canRunPlan = state.activeProject != null,
                )
            }
        }
    } else if (showMoreHub || moreScreen != null) {
        // More hub: search, quick open, offline CI bundle, smart
        // notifications, security check — all over real stored data.
        val nowMillis = System.currentTimeMillis()
        val latestSession = state.sessionHistory.maxByOrNull { it.updatedAt }
        val interrupted = state.interruptedSession
        val approval = state.pendingApproval
        val openRun: () -> Unit = {
            when {
                interrupted != null -> {
                    viewModel.resumeInterruptedSession()
                    onMoreHubChange(false)
                    onMoreScreenChange(null)
                }
                approval != null -> {
                    // The approval card lives in the workspace chat.
                    onMoreHubChange(false)
                    onMoreScreenChange(null)
                }
                latestSession != null -> {
                    state.projects.firstOrNull { it.id == latestSession.projectId }
                        ?.let { viewModel.openProject(it) }
                    onMoreHubChange(false)
                    onMoreScreenChange(null)
                }
            }
        }
        when (moreScreen) {
            null -> MoreHubScreen(
                paletteAvailable = state.activeProject != null,
                onOpen = { onMoreScreenChange(it) },
                onOpenPalette = {
                    state.activeProject?.let { viewModel.openProject(it) }
                    viewModel.requestPalette()
                    onMoreHubChange(false)
                },
                onBack = { onMoreHubChange(false) },
                onOpenDrawer = onOpenDrawer,
            )
            MoreDestination.SEARCH -> MoreSearchScreen(
                projects = state.projects,
                chats = state.projectChats,
                skills = state.skills,
                workspaceDir = state.activeProject?.let { viewModel.projectWorkspaceController.projectWorkspaceRoot(it) },
                activeProjectName = state.activeProject?.name,
                onOpenFile = { path, line ->
                    state.activeProject?.let { viewModel.openProject(it) }
                    viewModel.openFileByPath(path, line)
                    onMoreHubChange(false)
                    onMoreScreenChange(null)
                },
                onOpenChat = { chatId ->
                    state.activeProject?.let { viewModel.openProject(it) }
                    viewModel.switchChat(chatId)
                    onMoreHubChange(false)
                    onMoreScreenChange(null)
                },
                onOpenProject = { project ->
                    viewModel.openProject(project)
                    onMoreHubChange(false)
                    onMoreScreenChange(null)
                },
                onOpenSkills = {
                    onMoreHubChange(false)
                    onMoreScreenChange(null)
                    onSelectScreen(RootScreen.SKILLS)
                },
                onBack = { onMoreScreenChange(null) },
                onOpenDrawer = onOpenDrawer,
            )
            MoreDestination.OFFLINE_CI -> {
                val offlinePrefs = remember { AppPreferences(context) }
                val offlineCheckCommand = viewModel.activeProjectWorkspaceRoot()
                    ?.let { detectPaletteBuildCommand(it, true) }
                OfflineCiBundleScreen(
                    steps = offlineBundleSteps(
                        fileCount = state.activeProject?.let { state.workspaceFiles.size },
                        offlineBundlesBakedIn = BuildConfig.OFFLINE_RUNTIME_BUNDLES,
                        runtimeSetupComplete = state.backgroundSetupComplete,
                        lastCheckAtMillis = offlinePrefs.offlineCheckAtMillis,
                        lastCheckCommand = offlinePrefs.offlineCheckCommand,
                        checksRunning = offlinePrefs.offlineCheckRunning && state.projectTerminalRunning,
                        lastReportAtMillis = offlinePrefs.offlineReportAtMillis,
                    ),
                    onBack = { onMoreScreenChange(null) },
                    canRunChecks = offlineCheckCommand != null,
                    onRunChecks = { viewModel.showToast(viewModel.runOfflineChecks()) },
                    canSaveReport = offlinePrefs.offlineCheckAtMillis > 0L,
                    onSaveReport = { viewModel.showToast(viewModel.saveOfflineCheckReport()) },
                    onOpenDrawer = onOpenDrawer,
                )
            }
            MoreDestination.NOTIFICATIONS -> SmartNotificationsScreen(
                runTitle = latestSession?.let { "${it.projectTitle} · ${it.status.name.lowercase()}" },
                runDetail = latestSession?.summary ?: latestSession?.initialPrompt,
                runTimeLabel = latestSession?.let { relativeTimeLabel(nowMillis, it.updatedAt) },
                runUpdates = runStepUpdatesFromRoadmap(latestSession?.activeRoadmap?.steps.orEmpty()),
                needsYouTitle = when {
                    interrupted != null -> "Interrupted run"
                    approval != null -> "Approval waiting"
                    else -> null
                },
                needsYouDetail = when {
                    interrupted != null -> "Session in ${interrupted.projectTitle} was interrupted. One tap resumes the team run."
                    approval != null -> "${approval.toolName}: ${approval.explanation}"
                    else -> null
                },
                needsYouTimeLabel = when {
                    interrupted != null -> relativeTimeLabel(nowMillis, interrupted.updatedAt)
                    else -> null
                },
                onOpenRun = openRun,
                onBack = { onMoreScreenChange(null) },
                onOpenDrawer = onOpenDrawer,
            )
            MoreDestination.SECURITY -> SecurityGatewayScreen(
                rows = gatewayRows(state.securityAuditLogs, secretRedactionSelfCheck()),
                blockedCount = state.securityAuditLogs.count {
                    it.decision == com.codeair.mhe.security.AuditDecision.DENIED ||
                        it.decision == com.codeair.mhe.security.AuditDecision.BLOCKED_DANGEROUS
                },
                onBack = { onMoreScreenChange(null) },
                onOpenDrawer = onOpenDrawer,
            )
        }
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        val authState = authViewModel?.authState?.collectAsStateWithLifecycle()?.value ?: AuthState.Unauthenticated
        val authUiState = authViewModel?.uiState?.collectAsStateWithLifecycle()?.value
        if (authState is AuthState.EmailVerificationRequired) {
            EmailVerificationDialog(
                email = authState.user.email,
                isLoading = authUiState?.isLoading ?: false,
                onResend = { authViewModel?.resendEmailVerification() },
                onRefresh = { authViewModel?.refreshVerificationStatus() },
                onSignOut = { authViewModel?.signOut() },
            )
        }
        Column(Modifier.fillMaxSize().padding(padding)) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = screen,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220)) + slideInHorizontally(animationSpec = tween(220)) { it / 4 }) togetherWith
                        (fadeOut(animationSpec = tween(180)) + slideOutHorizontally(animationSpec = tween(220)) { -it / 4 })
                },
                label = "root screen",
            ) { targetScreen ->
            when (targetScreen) {
                // Home is a real screen now (HTML §1): the empty state with
                // "+ New project", chips and the composer. It is the launch
                // screen and the drawer Home destination, even with an
                // active project.
                RootScreen.HOME -> HomeScreen(
                    executionMode = state.executionMode,
                    projectName = state.activeProject?.name,
                    branch = state.gitBranches.firstOrNull { it.isCurrent }?.name,
                    agentKind = state.agentKind,
                    modelName = if (state.agentKind == AgentKind.ANTIGRAVITY) {
                        state.antigravityModel.ifBlank { state.agentKind.title }
                    } else {
                        state.provider.model
                    },
                    onOpenDrawer = onOpenDrawer,
                    onNewProject = {
                        onProjectCreateRequestedChange(true)
                        onSelectScreen(RootScreen.PROJECTS)
                    },
                    onStartPrompt = { prompt -> viewModel.startQuickProjectWithPrompt(prompt) },
                    onOpenVoice = onOpenVoice,
                    onNewChat = viewModel::createQuickProject,
                    onToggleTheme = viewModel::toggleTheme,
                    onOpenSettings = { onSelectScreen(RootScreen.SETTINGS) },
                )
                RootScreen.PROJECTS -> ProjectsScreen(
                    state = state,
                    listState = projectsListState,
                    onOpen = viewModel::openProject,
                    onCreate = viewModel::createProject,
                    onScaffoldTemplate = viewModel::scaffoldProjectTemplate,
                    onCreateQuickProject = viewModel::createQuickProject,
                    onImportZip = viewModel::importZipProject,
                    onImportFolder = viewModel::importFolderProject,
                    onCloneGit = viewModel::clonePublicGitRepository,
                    onCancelGitClone = viewModel::cancelGitClone,
                    onStartGitHubLogin = viewModel::startGitHubLogin,
                    onGenerateNewGitHubCode = viewModel::generateNewGitHubCode,
                    onRefreshGitHub = viewModel::refreshGitHubRepositories,
                    onDisconnectGitHub = viewModel::disconnectGitHub,
                    onCloneGitHub = viewModel::cloneGitHubRepository,
                    onRenameProject = viewModel::renameProject,
                    onDeleteProject = viewModel::deleteProject,
                    onNewChat = viewModel::openProjectNewChat,
                    onRequestWorkspaceTab = viewModel::requestWorkspaceTab,
                    onStartGitHubImport = viewModel::startGitHubImportWithOptions,
                    mcpLiveCount = state.mcpServers.count { server ->
                        viewModel.mcpToolRegistry.serverState(server.id) == com.codeair.mhe.mcp.McpSessionState.RUNNING
                    },
                    onLoadProjectGitHubStats = viewModel::loadProjectGitHubStats,
                    onProjectFileCounts = viewModel::projectFileCounts,
                    onListCheckpoints = viewModel::listCheckpointsForProject,
                    onSettings = { onSelectScreen(RootScreen.SETTINGS) },
                    onPing = viewModel::pingApi,
                    onToggleTheme = viewModel::toggleTheme,
                    onInstallUpdate = viewModel::installAppUpdate,
                    onCancelUpdateDownload = viewModel::cancelAppUpdateDownload,
                    onBackHome = { onSelectScreen(RootScreen.HOME) },
                    createRequested = projectCreateRequested,
                    onCreateRequestConsumed = { onProjectCreateRequestedChange(false) },
                    onOpenDrawer = onOpenDrawer,
                )
                RootScreen.AGENT -> AgentScreen(
                    state = state,
                    onSaveProvider = { profile, key ->
                        viewModel.updateProvider(profile, key)
                    },
                    onDiscoverModels = viewModel::discoverModels,
                    onValidateProvider = viewModel::validateProvider,
                    onPing = viewModel::pingApi,
                    getSavedApiKey = viewModel::getSavedApiKey,
                    getSavedApiKeys = viewModel::getSavedApiKeys,
                    onAddApiKey = viewModel::addApiKey,
                    onActivateApiKey = viewModel::activateApiKey,
                    onRemoveApiKey = viewModel::removeApiKey,
                    onSelectAgent = viewModel::selectAgent,
                    onRunAgent = viewModel::runAgent,
                    onRunAgentInBackground = viewModel::runAgentInBackground,
                    onStopRun = viewModel::stopTask,
                    onRunRole = viewModel::runRoleAgent,
                    onAddRole = viewModel::addCustomRoleAgent,
                    onRemoveRole = viewModel::removeCustomRoleAgent,
                    onStartTeam = viewModel::startTeamRun,
                    onStopTeam = viewModel::stopTeamRun,
                    onOpenTeamChat = viewModel::openTeamChat,
                    onOpenProjectSettings = { onSelectScreen(RootScreen.SETTINGS) },
                    onInstallAgent = viewModel::installAgent,
                    onCancelAgentInstall = viewModel::cancelAgentInstall,
                    onCheckAgentUpdates = viewModel::checkAgentUpdates,
                    onUpdateAgent = viewModel::updateAgent,
                    onCancelAgentUpdate = { viewModel.cancelAgentUpdate() },
                    onRefreshInstalledAgents = viewModel::refreshInstalledAgents,
                    onStartAntigravityLogin = viewModel::startAntigravityLogin,
                    onSubmitAntigravityCode = viewModel::submitAntigravityCode,
                    onLogoutAntigravity = viewModel::logoutAntigravity,
                    onRefreshAntigravityModels = viewModel::refreshAntigravityModels,
                    onSetAntigravityModel = viewModel::setAntigravityModel,
                    onSetAntigravityEffort = viewModel::setAntigravityEffort,
                    onStartAntigravityAddAccount = viewModel::startAntigravityAddAccount,
                    onSwitchAntigravityAccount = viewModel::switchAntigravityAccount,
                    onRemoveAntigravityAccount = viewModel::removeAntigravityAccount,
                    onToggleAntigravityAutoRoundRobin = viewModel::toggleAntigravityAutoRoundRobin,
                    onToggleGeminiApiMode = viewModel::setGeminiApiMode,
                    onSaveGeminiApiKey = viewModel::saveGeminiApiKey,
                    onClearGeminiApiKey = viewModel::clearGeminiApiKey,
                    onSetGeminiApiModel = viewModel::setGeminiApiModel,
                    onOpenDrawer = onOpenDrawer,
                    onNewChat = viewModel::createQuickProject,
                )
                // §8.1: SKILLS and MCP share this screen; key() resets the
                // tab state per destination so MCP always opens on its tab.
                RootScreen.SKILLS, RootScreen.MCP -> key(screen) {
                SkillsScreen(
                    initialTab = if (screen == RootScreen.MCP) 1 else skillsTabRequest,
                    installed = state.skills,
                    results = state.skillSearchResults,
                    busy = state.skillsBusy,
                    message = state.skillsMessage,
                    skillUpdates = state.skillUpdates,
                    onSearch = viewModel::searchSkills,
                    onImportGitHub = viewModel::importSkillFromGitHub,
                    onScanGitHub = viewModel::scanGitHubSkill,
                    scanReport = state.skillScanReport,
                    scanBusy = state.skillScanBusy,
                    onInstallScanned = viewModel::installScannedSkill,
                    onDismissScan = viewModel::dismissSkillScan,
                    onImportZip = viewModel::importSkillFromUri,
                    onImportFolder = viewModel::importSkillFromFolder,
                    onRemove = viewModel::removeSkill,
                    onToggleSkill = viewModel::toggleSkill,
                    onCheckUpdates = viewModel::checkSkillUpdates,
                    onUpdate = viewModel::updateSkill,
                    onExport = viewModel::exportSkill,
                    exportUri = state.skillsExportUri,
                    onExportShared = viewModel::clearSkillExport,
                    autoUpdateEnabled = state.autoUpdateToolsAndSkills,
                    onToggleAutoUpdate = viewModel::toggleAutoUpdateToolsAndSkills,
                    mcpServers = state.mcpServers,
                    mcpCatalog = state.mcpCatalog,
                    mcpTools = state.mcpTools,
                    mcpAuditLogs = state.mcpAuditLogs,
                    mcpBusy = state.mcpBusy,
                    mcpMessage = state.mcpMessage,
                    onInstallMcpTemplate = viewModel::installMcpTemplate,
                    onInstallMcpTemplateWithSecrets = viewModel::installMcpTemplateWithSecrets,
                    mcpServerStates = state.mcpServers.mapNotNull { server ->
                        viewModel.mcpToolRegistry.serverState(server.id)?.let { server.id to it }
                    }.toMap(),
                    onStartMcpServer = { server ->
                        viewModel.startMcpServer(server.id, state.activeProject?.id)
                    },
                    onStopMcpServer = viewModel::stopMcpServer,
                    onSaveMcpServerSecrets = viewModel::saveMcpServerSecrets,
                    isMcpToolEnabled = { serverId, toolName -> viewModel.isMcpToolEnabled(serverId, toolName) },
                    onSetMcpToolEnabled = viewModel::setMcpToolEnabled,
                    onAllowMcpServer = viewModel::allowMcpServer,
                    openMcpTab = openMcpTab,
                    onMcpTabOpened = { openMcpTab = false },
                    onInstallCustomMcp = { server, secrets -> viewModel.installMcpServer(server, secrets) },
                    onToggleMcpServer = viewModel::toggleMcpServer,
                    onRemoveMcpServer = viewModel::removeMcpServer,
                    onDiscoverMcpTools = viewModel::discoverMcpTools,
                    onClearMcpAuditLogs = viewModel::clearMcpAuditLogs,
                    onCheckMcpToolPermission = viewModel::mcpToolDecision,
                    onRunMcpTool = viewModel::runMcpTool,
                    mcpRunResult = state.mcpRunResult,
                    mcpRunTarget = state.mcpRunTarget,
                    mcpRunRunning = state.mcpRunRunning,
                    onClearMcpRunResult = viewModel::clearMcpRunResult,
                    skillFolders = state.skillFolders,
                    onInstallBuiltinSkill = viewModel::installBuiltinSkill,
                    onSetSkillFolder = viewModel::setSkillFolder,
                    onSkillCapabilities = viewModel::skillCapabilities,
                    activeAgentKindTitle = state.agentKind.title,
                    activeProjectName = state.activeProject?.name.orEmpty(),
                    mcpServerStartedAt = state.mcpServers.mapNotNull { server ->
                        viewModel.mcpToolRegistry.serverStartedAtMillis(server.id)?.let { server.id to it }
                    }.toMap(),
                    onRestartMcpServer = viewModel::restartMcpServer,
                    onTestRemoteMcp = viewModel::testRemoteMcp,
                    onMcpToolRequiresConfirm = viewModel::mcpToolRequiresConfirm,
                    activeProjectId = state.activeProject?.id,
                    onOpenDrawer = onOpenDrawer,
                    onNewChat = viewModel::createQuickProject,
                )
                }
                RootScreen.TRICKS -> TricksScreen(onOpenDrawer = onOpenDrawer)
                RootScreen.SETTINGS -> SettingsScreen(
                    state = state,
                    onOpenTricks = { onSelectScreen(RootScreen.TRICKS) },
                    onConnectGitHub = viewModel::startGitHubLogin,
                    onOpenGitHub = {
                        val project = state.activeProject
                        if (project == null) {
                            viewModel.showToast("Open a project first to use GitHub Studio")
                        } else {
                            viewModel.requestStudioTab()
                            viewModel.openProject(project)
                        }
                    },
                    onOpenMeta = {
                        viewModel.requestMetaDialog()
                    },
                    onOpenMcp = {
                        skillsTabRequest = 1
                        onSelectScreen(RootScreen.SKILLS)
                    },
                    onOpenVoice = onOpenVoice,
                    onInstallAppUpdate = viewModel::installAppUpdate,
                    mcpRunningCount = state.mcpServers.count { server ->
                        viewModel.mcpToolRegistry.serverState(server.id) == com.codeair.mhe.mcp.McpSessionState.RUNNING
                    },
                    mcpTotalCount = state.mcpServers.size,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetExecutionMode = viewModel::setExecutionMode,
                    onClearTerminal = viewModel::clearTerminal,
                    onInstallDevStack = viewModel::installDevStack,
                    onUpdateDevStack = viewModel::updateDevStack,
                    onRemoveDevStack = viewModel::removeDevStack,
                    onRefreshInstalledAgents = viewModel::refreshInstalledAgents,
                    onStartAntigravityLogin = viewModel::startAntigravityLogin,
                    onSubmitAntigravityCode = viewModel::submitAntigravityCode,
                    onLogoutAntigravity = viewModel::logoutAntigravity,
                    onRefreshAntigravityModels = viewModel::refreshAntigravityModels,
                    onSetAntigravityModel = viewModel::setAntigravityModel,
                    onSetAntigravityEffort = viewModel::setAntigravityEffort,
                    onStartAntigravityAddAccount = viewModel::startAntigravityAddAccount,
                    onSwitchAntigravityAccount = viewModel::switchAntigravityAccount,
                    onRemoveAntigravityAccount = viewModel::removeAntigravityAccount,
                    onToggleAntigravityAutoRoundRobin = viewModel::toggleAntigravityAutoRoundRobin,
                    initialUpdateManifestUrl = viewModel.updateManifestUrl().ifBlank { viewModel.debugUpdateManifestUrl() },
                    initialUpdateAuthToken = viewModel.updateAuthToken(),
                    onSetUpdateManifestUrl = viewModel::setUpdateManifestUrl,
                    onClearUpdateManifestUrl = viewModel::clearUpdateManifestUrl,
                    onSetUpdateAuthToken = viewModel::setUpdateAuthToken,
                    onCheckForUpdate = { viewModel.checkForAppUpdate(force = true) },
                    initialDebugUpdateManifestUrl = viewModel.debugUpdateManifestUrl(),
                    onSetDebugUpdateManifestUrl = viewModel::setDebugUpdateManifestUrl,
                    onClearDebugUpdateManifestUrl = viewModel::clearDebugUpdateManifestUrl,
                    onToggleAutoUpdateToolsAndSkills = viewModel::toggleAutoUpdateToolsAndSkills,
                    onUpdateAllToolsAndSkills = { viewModel.autoUpdateToolsAndSkills(force = true) },
                    onOpenPrivacyPolicy = { showTermsOfUse = false; showPrivacyPolicy = true },
                    onOpenTermsOfUse = { showTermsOfUse = true; showPrivacyPolicy = true },
                    onOpenDiagnostics = onOpenDiagnostics,
                    authViewModel = authViewModel,
                    onNavigateToAuth = onNavigateToAuth,
                    onBackupWorkspaces = { viewModel.backupAllWorkspaces() },
                    onRestoreWorkspaces = { viewModel.restoreAllWorkspaces() },
                    onTogglePermissionPolicy = viewModel::updatePermissionPolicy,
                    onClearSecurityAuditLogs = viewModel::clearSecurityAuditLogs,
                    onReplayAppTour = viewModel::replayAppTour,
                    onOpenDrawer = onOpenDrawer,
                    onNewChat = viewModel::createQuickProject,
                )
            }
            }
        }
    }
        }
    if (showQuickTerminal) {
        QuickTerminalSheet(
            onDismiss = { onQuickTerminalChange(false) },
        ) {
            TerminalScreen(
                lines = terminalLines,
                isRunning = isTerminalRunning,
                onOpenDrawer = onOpenDrawer,
                onRun = viewModel::runTerminalCommand,
                onInput = viewModel::sendTerminalInput,
                onInterrupt = viewModel::interruptTerminalCommand,
                onStop = viewModel::stopTerminalCommand,
                onClear = viewModel::clearTerminal,
                onToggleTheme = viewModel::toggleTheme,
                themeMode = state.themeMode,
                liveOutput = terminalLiveOutput,
                currentCommand = terminalCurrentCommand,
                showThemeAction = true,
                showQuickCommands = true,
                compactHeader = true,
                onShareLogToChat = viewModel.let { vm -> { log -> vm.shareTerminalLogToChat(log) } },
            )
        }
    }
    }
}

@Composable
private fun QuickTerminalSheet(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    var sheetFraction by rememberSaveable { mutableFloatStateOf(0.45f) }
    BackHandler(onBack = onDismiss)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val keyboardVisible = WindowInsets.ime.getBottom(density) > 0
        LaunchedEffect(keyboardVisible) {
            if (keyboardVisible) sheetFraction = 0.85f
        }
        val dragState = rememberDraggableState { dragAmount ->
            sheetFraction = (sheetFraction - dragAmount / maxHeightPx)
                .coerceIn(0.40f, 0.85f)
        }
        Box(Modifier.fillMaxSize()) {
            // Dimmed backdrop — tap to dismiss.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = onDismiss,
                    ),
            )
            // This container consumes the keyboard inset outside the sheet rather
            // than turning it into empty padding inside the terminal.
            Box(Modifier.fillMaxSize().imePadding()) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(sheetFraction)
                        .draggable(
                            state = dragState,
                            orientation = Orientation.Vertical,
                            startDragImmediately = false,
                        ),
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 8.dp,
                    shadowElevation = 28.dp,
                ) {
                    Column(Modifier.fillMaxSize()) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f), CircleShape),
                            )
                        }
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        )
                        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProviderSetupScreen(
    initial: ProviderProfile,
    onboarding: Boolean,
    agentKind: AgentKind = AgentKind.CLAUDE_CODE,
    initialStep: Int = if (onboarding) 0 else 1,
    onBack: (() -> Unit)? = null,
    onSave: (ProviderProfile, String) -> Unit,
    onDiscover: suspend (ProviderProfile, String) -> ModelDiscoveryResult,
    onValidate: suspend (ProviderProfile, String, List<DiscoveredModel>) -> ConnectionValidation,
    onSelectAgent: (AgentKind) -> Unit,
    onToggleTheme: (() -> Unit)? = null,
    themeMode: AppThemeMode = AppThemeMode.DARK,
) {
    val context = LocalContext.current
    // All step state is keyed on the agent: switching agents ("Use another
    // coding agent") re-renders this screen for the new agent WITHOUT
    // recreating it, so unkeyed state used to keep the previous agent's
    // provider, URL, model, and typed key — and Continue could advance
    // with a provider that the new agent does not offer at all.
    var step by rememberSaveable(agentKind) { mutableIntStateOf(initialStep) }
    var selected by rememberSaveable(agentKind) { mutableStateOf(initial.kind) }
    var baseUrl by rememberSaveable(agentKind) { mutableStateOf(initial.baseUrl.ifBlank { initial.kind.defaultBaseUrl }) }
    var model by rememberSaveable(agentKind) { mutableStateOf(initial.model.ifBlank { initial.kind.defaultModel }) }
    var dshApi by rememberSaveable(agentKind) { mutableStateOf(initial.dshApi.ifBlank { "anthropic-messages" }) }
    var apiKey by rememberSaveable(agentKind) { mutableStateOf("") }
    var showAgentPicker by rememberSaveable { mutableStateOf(false) }

    if (showAgentPicker) {
        AgentSwitchSheet(
            selected = agentKind,
            onSelect = { agent ->
                showAgentPicker = false
                onSelectAgent(agent)
            },
            onDismiss = { showAgentPicker = false },
        )
    }

    val handleBack: (() -> Unit)? = when {
        step > 1 -> { { step = 1 } }
        !onboarding && onBack != null -> onBack
        else -> null
    }

    if (handleBack != null) {
        BackHandler(onBack = handleBack)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (onboarding) "Set up Conzyx" else "AI Provider & Settings") },
                navigationIcon = {
                    if (handleBack != null) {
                        IconButton(onClick = handleBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                        }
                    }
                },
                actions = {
                    if (onToggleTheme != null) {
                        IconButton(onClick = onToggleTheme) {
                            Icon(
                                if (themeMode == AppThemeMode.DARK) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle theme",
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            // Medium: the provider form used to clip on short screens; the
            // keyboard also covered the API-key field.
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp).verticalScroll(rememberScrollState()).imePadding(),
        ) {
            if (onboarding) StepDots(step)
            Spacer(Modifier.height(16.dp))
            when (step) {
                0 -> DeviceCheckStep(context, onContinue = { step = 1 })
                1 -> ProviderChoiceStep(
                    selected = selected,
                    agentKind = agentKind,
                    onSelected = {
                        if (selected != it) {
                            selected = it
                            baseUrl = it.defaultBaseUrl
                            model = it.defaultModel
                            apiKey = ""
                        }
                    },
                    onContinue = { step = 2 },
                    onChangeAgent = { showAgentPicker = true },
                )
                else -> ProviderCredentialsStep(
                    provider = selected,
                    agentKind = agentKind,
                    baseUrl = baseUrl,
                    model = model,
                    dshApi = dshApi,
                    apiKey = apiKey,
                    onBaseUrl = {
                        baseUrl = it
                        // v3.5.11: infer the gateway protocol from the URL
                        // for Custom API on every agent, not just DeepSeek
                        // Harness. An OpenAI-compatible URL must not keep
                        // defaulting to anthropic-messages.
                        if (selected == ProviderKind.CUSTOM) {
                            dshApi = inferredDshApiForUrl(it)
                        }
                    },
                    onModel = { model = it },
                    onDshApi = { dshApi = it },
                    onApiKey = { apiKey = it },
                    hasStoredSecret = initial.kind == selected && initial.hasSecret,
                    onDiscover = {
                        val url = if (selected.fixedBaseUrl) selected.defaultBaseUrl else baseUrl.trim()
                        onDiscover(ProviderProfile(selected, url, model.trim(), dshApi = dshApi), apiKey)
                    },
                    onValidate = { models ->
                        val url = if (selected.fixedBaseUrl) selected.defaultBaseUrl else baseUrl.trim()
                        onValidate(ProviderProfile(selected, url, model.trim(), dshApi = dshApi), apiKey, models)
                    },
                    onSave = {
                        val url = if (selected.fixedBaseUrl) selected.defaultBaseUrl else baseUrl.trim()
                        onSave(ProviderProfile(selected, url, model.trim(), dshApi = dshApi), apiKey)
                    },
                    onChangeAgent = { showAgentPicker = true },
                )
            }
        }
    }
}

@Composable
private fun DshApiProtocolPicker(selected: String, onSelected: (String) -> Unit) {
    val options = listOf("anthropic-messages", "openai-completions", "openai-responses")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "Gateway protocol",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
        options.forEach { option ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onSelected(option) }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(19.dp)
                        .border(
                            width = if (selected == option) 2.dp else 1.dp,
                            color = if (selected == option) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected == option) Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                }
                Spacer(Modifier.width(10.dp))
                Text(option, fontSize = 13.sp)
            }
        }
        Text(
            "Pick the protocol your gateway speaks. OpenAI-compatible endpoints use openai-completions.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun StepDots(step: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { index ->
            Box(
                Modifier.height(5.dp).weight(1f)
                    .background(if (index <= step) PocketOrange else MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )
        }
    }
}

@Composable
private fun DeviceCheckStep(context: Context, onContinue: () -> Unit) {
    val activityManager = context.getSystemService(ActivityManager::class.java)
    val memoryInfo = remember { ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo) }
    val totalRamGb = memoryInfo.totalMem.toDouble() / 1_073_741_824.0
    val totalRamLabel = String.format(java.util.Locale.US, "%.1f", totalRamGb)
    val arm64 = supportsArm64Runtime(Build.SUPPORTED_ABIS, System.getProperty("os.arch"))
    val compatible = arm64
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        BrandMark()
        Text("Your phone is the workspace", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Conzyx checks compatibility before downloading the private Linux runtime.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        CheckRow(Icons.Default.Memory, "Memory", "$totalRamLabel GB usable · ${if (totalRamGb >= 7.5) "Full mode" else "Lite mode"}", true)
        CheckRow(Icons.Default.Code, "Processor", Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown", arm64)
        CheckRow(Icons.Default.Storage, "Android", "Android ${Build.VERSION.RELEASE}", true)
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp)) {
            Text(
                "Only open projects you trust. The local Linux environment is a compatibility layer, not a hardened security sandbox.",
                modifier = Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(onClick = onContinue, enabled = compatible, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(if (compatible) "Continue" else "This device is not supported")
        }
    }
}

@Composable
private fun CheckRow(icon: ImageVector, title: String, value: String, passed: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Icon(icon, null, Modifier.padding(11.dp).size(22.dp), tint = if (passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
        Icon(if (passed) Icons.Default.Check else Icons.Default.Warning, null, tint = if (passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun ProviderChoiceStep(
    selected: ProviderKind,
    agentKind: AgentKind,
    onSelected: (ProviderKind) -> Unit,
    onContinue: () -> Unit,
    onChangeAgent: () -> Unit,
) {
    val visibleProviders = remember(agentKind) { providersForAgent(agentKind) }
    Column(Modifier.fillMaxHeight()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "STEP 2 OF 3",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = PocketOrange,
                letterSpacing = 1.1.sp,
            )
            Spacer(Modifier.weight(1f))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(50),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Shield, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Secure setup", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Connect your AI", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Choose how Conzyx should access your coding model.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(12.dp))

        Surface(
            // Bounded by content, never by weight: this step lives inside
            // the screen's scrolling Column, where a weight(1f) list has
            // no bounded space to distribute and can collapse to nothing
            // (the empty provider box in the bug report). At most seven
            // providers exist, so the cap never clips a real list.
            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 420.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            if (visibleProviders.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "No providers available for this agent.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(visibleProviders) { index, provider ->
                        ProviderChoiceRow(
                            provider = provider,
                            selected = selected == provider,
                            onClick = { onSelected(provider) },
                        )
                        if (index != visibleProviders.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 68.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.padding(top = 12.dp, start = 2.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Key, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(7.dp))
            Text(
                "API keys are encrypted in Android secure storage.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )
        }
        Button(
            onClick = onContinue,
            // Continue used to fire unconditionally, even when the
            // selection did not belong to this agent's list (stale
            // selection after an agent switch, or an empty list): it
            // advanced to credentials for a provider the agent does not
            // offer. The user must pick a listed provider first.
            enabled = selected in visibleProviders,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text("Continue", fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(18.dp))
        }
        TextButton(
            onClick = onChangeAgent,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.dp),
        ) {
            Text("Use another coding agent", fontSize = 12.sp)
        }
    }
}

@Composable
private fun ProviderChoiceRow(
    provider: ProviderKind,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val accent = when (provider) {
        ProviderKind.CLAUDE -> Color(0xFFD97757)
        ProviderKind.ANTHROPIC -> Color(0xFFE7A26D)
        ProviderKind.LLM_ROUTER -> Color(0xFF5B8DEF)
        ProviderKind.DEEPSEEK -> Color(0xFF4D6BFE)
        ProviderKind.KIMI -> Color(0xFF8B7CF6)
        ProviderKind.OPENCODE_ZEN -> Color(0xFF22C55E)
        ProviderKind.NVIDIA_NIM -> Color(0xFF76B900)
        ProviderKind.OPENAI -> Color(0xFF10A37F)
        ProviderKind.CUSTOM -> PocketOrange
    }
    val mark = when (provider) {
        ProviderKind.CLAUDE -> "C"
        ProviderKind.ANTHROPIC -> "A"
        ProviderKind.LLM_ROUTER -> "OR"
        ProviderKind.DEEPSEEK -> "DS"
        ProviderKind.KIMI -> "K"
        ProviderKind.OPENCODE_ZEN -> "Z"
        ProviderKind.NVIDIA_NIM -> "NV"
        ProviderKind.OPENAI -> "AI"
        ProviderKind.CUSTOM -> "<>"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(accent.copy(alpha = 0.15f), RoundedCornerShape(9.dp))
                .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(mark, color = accent, fontSize = if (mark.length > 1) 9.sp else 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    provider.title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (provider.experimental) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(5.dp),
                    ) {
                        Text(
                            "Beta",
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Spacer(Modifier.height(1.dp))
            Text(
                provider.subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(19.dp)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProviderCredentialsStep(
    provider: ProviderKind,
    agentKind: AgentKind = AgentKind.CLAUDE_CODE,
    baseUrl: String,
    model: String,
    dshApi: String = "anthropic-messages",
    apiKey: String,
    onBaseUrl: (String) -> Unit,
    onModel: (String) -> Unit,
    onDshApi: (String) -> Unit = {},
    onApiKey: (String) -> Unit,
    hasStoredSecret: Boolean,
    onDiscover: suspend () -> ModelDiscoveryResult,
    onValidate: suspend (List<DiscoveredModel>) -> ConnectionValidation,
    onSave: () -> Unit,
    onChangeAgent: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var models by remember(baseUrl) { mutableStateOf(emptyList<DiscoveredModel>()) }
    var isDiscovering by remember { mutableStateOf(false) }
    var isValidating by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var statusDetails by remember { mutableStateOf<String?>(null) }
    var statusOk by remember { mutableStateOf(false) }
    var showModels by rememberSaveable { mutableStateOf(false) }
    // v3.5.11: Custom API verifies first, then picks from a dropdown.
    // customVerified resets whenever the provider changes; the URL, key,
    // and protocol fields reset it on edit below.
    var customVerified by remember(provider) { mutableStateOf(false) }
    var customDropdownExpanded by remember { mutableStateOf(false) }
    var modelSearch by rememberSaveable { mutableStateOf("") }
    val modelSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hasKey = apiKey.isNotBlank() || hasStoredSecret
    val filteredModels = remember(models, modelSearch) {
        val query = modelSearch.trim()
        if (query.isEmpty()) models else models.filter {
            it.id.contains(query, ignoreCase = true) || it.displayName.contains(query, ignoreCase = true)
        }
    }

    if (provider == ProviderKind.CLAUDE) {
        ClaudeSubscriptionCredentialsStep(
            token = apiKey,
            hasStoredToken = hasStoredSecret,
            onToken = onApiKey,
            onSave = onSave,
            onChangeAgent = onChangeAgent,
        )
        return
    }

    fun discoverModels(openWhenReady: Boolean = true, onDone: ((Boolean) -> Unit)? = null) {
        scope.launch {
            isDiscovering = true
            status = null
            statusDetails = null
            try {
                when (val result = onDiscover()) {
                    is ModelDiscoveryResult.Success -> {
                        models = result.models
                        statusOk = true
                        status = "Found ${result.models.size} available model${if (result.models.size == 1) "" else "s"}."
                        if (model.isBlank() && result.models.isNotEmpty()) onModel(result.models.first().id)
                        if (openWhenReady && result.models.isNotEmpty()) showModels = true
                        onDone?.invoke(true)
                    }
                    is ModelDiscoveryResult.Failure -> {
                        statusOk = false
                        status = result.message
                        statusDetails = result.providerMessage
                        onDone?.invoke(false)
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                // Model discovery must never force-stop setup: surface
                // the failure on this screen so the user can retry.
                statusOk = false
                status = "Could not load models: ${error.message?.take(120) ?: "unknown error"}. Please try again."
                statusDetails = null
                onDone?.invoke(false)
            } finally {
                isDiscovering = false
            }
        }
    }

    // v3.5.11: Verify first for Custom API. Discovery against the models
    // endpoint proves the base URL and the selected gateway protocol
    // before any model step; only a verified endpoint unlocks the model
    // dropdown and the Continue button below.
    fun verifyCustom() {
        discoverModels(openWhenReady = false) { ok ->
            customVerified = ok
            if (ok) {
                statusOk = true
                status = "Verified. Select a model from the dropdown below."
                statusDetails = null
                customDropdownExpanded = true
            }
        }
    }

    if (showModels) {
        ModalBottomSheet(
            onDismissRequest = { showModels = false },
            sheetState = modelSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.82f).padding(horizontal = 20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Available models", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "${filteredModels.size} of ${models.size} models",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                        )
                    }
                    IconButton(
                        onClick = { discoverModels(openWhenReady = false) },
                        enabled = !isDiscovering,
                    ) {
                        if (isDiscovering) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Refresh, "Refresh models")
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = modelSearch,
                    onValueChange = { modelSearch = it },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    placeholder = { Text("Search model name or ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                if (filteredModels.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No matching models", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(filteredModels, key = { it.id }) { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onModel(option.id)
                                        status = null
                                        modelSearch = ""
                                        showModels = false
                                    }
                                    .padding(vertical = 14.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(option.displayName, modifier = Modifier.weight(1f, fill = false), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (option.isFree) Text("  FREE", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (option.displayName != option.id) {
                                        Text(option.id, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Box(
                                    Modifier.size(20.dp).border(
                                        if (model == option.id) 2.dp else 1.dp,
                                        if (model == option.id) PocketOrange else MaterialTheme.colorScheme.outline,
                                        CircleShape,
                                    ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (model == option.id) Box(Modifier.size(9.dp).background(PocketOrange, CircleShape))
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        }
                    }
                }
            }
        }
    }

    // v3.5.5: this step lives inside ProviderSetupScreen's vertically
    // scrolling Column, so it must be a plain Column, NOT a LazyColumn:
    // a vertically scrollable component measured with infinite height
    // constraints throws IllegalStateException on first composition.
    // That throw killed the app the instant Continue left the provider
    // list, before this screen ever rendered (guest-mode video proof:
    // list at 9.3s, launcher at 9.6s, no credentials frame). The
    // parent Column already scrolls, so a plain Column is correct.
    Column(
        modifier = Modifier.fillMaxWidth().imePadding().padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("STEP 3 OF 3", color = PocketOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Key, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Text("Encrypted locally", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(provider.title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(
                when {
                    agentKind == AgentKind.DEEPSEEK_HARNESS -> "DeepSeek Harness will connect through this API endpoint."
                    provider.protocol.name.startsWith("OPENAI") -> "Conzyx will translate Claude Code requests for this provider."
                    else -> "Claude Code will connect through this API endpoint."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OutlinedTextField(
                        baseUrl,
                        { onBaseUrl(it); status = null; statusDetails = null; models = emptyList(); customVerified = false },
                        label = { Text("Base URL") },
                        supportingText = {
                            if (provider.fixedBaseUrl) Text("Fixed by ${provider.title}")
                        },
                        readOnly = provider.fixedBaseUrl,
                        enabled = !provider.fixedBaseUrl,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // v3.5.11: the gateway protocol picker renders for
                    // Custom API on every agent, not just DeepSeek Harness.
                    // A Claude Code Custom profile pointed at an
                    // OpenAI-compatible endpoint previously had no picker
                    // at all, so it always validated as anthropic-messages.
                    if ((provider == ProviderKind.CUSTOM || (agentKind == AgentKind.DEEPSEEK_HARNESS && provider in DSH_PROTOCOL_PROVIDERS)) && !provider.fixedProtocol) {
                        DshApiProtocolPicker(selected = dshApi, onSelected = { onDshApi(it); status = null; customVerified = false })
                    }
                    OutlinedTextField(
                        apiKey,
                        { onApiKey(it); status = null; statusDetails = null; customVerified = false },
                        label = { Text("API key") },
                        placeholder = { Text(if (hasStoredSecret) "Saved securely — leave blank to keep it" else "Enter your API key") },
                        supportingText = {
                            if (hasStoredSecret && apiKey.isBlank()) Text("A saved key is ready to use")
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        model,
                        { onModel(it); status = null; statusDetails = null },
                        label = { Text("Model name") },
                        supportingText = { Text("Select an available model or enter an exact model ID.") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            // v3.5.11: Verify comes first for Custom API. It checks the
            // base URL and the selected gateway protocol against the
            // provider's models endpoint before any model step.
            if (provider == ProviderKind.CUSTOM) {
                Button(
                    onClick = { verifyCustom() },
                    enabled = baseUrl.isNotBlank() && hasKey && !isDiscovering && !isValidating,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    if (isDiscovering) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (isDiscovering) "Verifying" else "Verify")
                }
            }
            OutlinedButton(
                onClick = {
                    if (models.isEmpty()) discoverModels() else showModels = true
                },
                enabled = baseUrl.isNotBlank() && hasKey && !isDiscovering && !isValidating,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                if (isDiscovering) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Icon(if (models.isEmpty()) Icons.Default.Search else Icons.Default.KeyboardArrowDown, null, Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (models.isEmpty()) "Find available models" else "Available models (${models.size})")
            }
            // v3.5.11: after a successful Verify, the Custom API models
            // appear as a dropdown on this screen. The selected model is
            // the one the Continue button validates and saves.
            if (provider == ProviderKind.CUSTOM && customVerified && models.isNotEmpty()) {
                Box(Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = model,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Select model") },
                        supportingText = { Text("Verified models for this custom API. Pick one from the list.") },
                        trailingIcon = { Icon(Icons.Default.KeyboardArrowDown, null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Box(
                        Modifier.matchParentSize().clickable { customDropdownExpanded = true },
                    )
                    AnimatedDropdownMenu(
                        expanded = customDropdownExpanded,
                        onDismissRequest = { customDropdownExpanded = false },
                    ) {
                        models.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.displayName) },
                                onClick = {
                                    onModel(option.id)
                                    customDropdownExpanded = false
                                    status = null
                                    statusDetails = null
                                },
                            )
                        }
                    }
                }
            }
        if (status != null) {
            Text(
                    status.orEmpty(),
                    color = if (statusOk) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                )
                statusDetails?.takeIf(String::isNotBlank)?.let { details ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        details,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                    )
                }
            }
            Button(
                    onClick = {
                        scope.launch {
                            isValidating = true
                            status = "Checking API key, model, and Claude Code settings…"
                            statusDetails = null
                            statusOk = true
                            try {
                                when (val result = onValidate(models)) {
                                    is ConnectionValidation.Success -> {
                                        status = result.message
                                        statusOk = true
                                        onSave()
                                    }
                                    is ConnectionValidation.Failure -> {
                                        status = result.message
                                        statusDetails = result.providerMessage
                                        statusOk = false
                                    }
                                }
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Exception) {
                                // Saving must never force-stop setup: surface
                                // the failure on this screen so the user can
                                // retry (issues #6, #7).
                                status = "Could not save this provider: ${error.message?.take(120) ?: "unknown error"}. Please try again."
                                statusDetails = null
                                statusOk = false
                            } finally {
                                isValidating = false
                            }
                        }
                    },
                    // v3.5.11: Custom API continues only after a
                    // successful Verify in this session, so the model
                    // being validated is one picked from the verified list.
                    enabled = baseUrl.isNotBlank() && model.isNotBlank() && hasKey && !isDiscovering && !isValidating && (provider != ProviderKind.CUSTOM || customVerified),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) {
                    if (isValidating) {
                        CircularProgressIndicator(Modifier.size(17.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(7.dp))
                    }
                    Text(if (isValidating) "Checking" else "Continue")
            }
            TextButton(
                onClick = onChangeAgent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Use another coding agent", fontSize = 12.sp)
            }
    }
}

@Composable
private fun ClaudeSubscriptionCredentialsStep(
    token: String,
    hasStoredToken: Boolean,
    onToken: (String) -> Unit,
    onSave: () -> Unit,
    onChangeAgent: () -> Unit,
) {
    var tokenVisible by rememberSaveable { mutableStateOf(false) }
    val hasToken = token.isNotBlank() || hasStoredToken

    // Same v3.5.5 fix as ProviderCredentialsStep: plain Column, not
    // LazyColumn, inside the parent's scrolling Column.
    Column(
        modifier = Modifier.fillMaxWidth().imePadding().padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("STEP 3 OF 3", color = PocketOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Key, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Text("Encrypted locally", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Claude subscription", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Connect a Claude Pro, Max, Team, or Enterprise subscription to Claude Code.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("1. On a computer where Claude Code is installed, run:", fontSize = 13.sp)
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            "claude setup-token",
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            fontFamily = FontFamily.Monospace,
                            color = PocketOrange,
                        )
                    }
                    Text("2. Sign in to Claude and paste the generated token here.", fontSize = 13.sp)
                    OutlinedTextField(
                        value = token,
                        onValueChange = onToken,
                        label = { Text("Claude setup token") },
                        placeholder = { Text(if (hasStoredToken) "Saved securely — leave blank to keep it" else "Paste token") },
                        supportingText = if (hasStoredToken && token.isBlank()) ({ Text("A saved subscription token is ready to use") }) else null,
                        singleLine = true,
                        visualTransformation = if (tokenVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { tokenVisible = !tokenVisible }) {
                                Icon(if (tokenVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, "Toggle token visibility")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Button(
                onClick = onSave,
                enabled = hasToken,
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                Text("Save and continue")
            }
            TextButton(onClick = onChangeAgent, modifier = Modifier.fillMaxWidth()) {
                Text("Use another coding agent", fontSize = 12.sp)
            }
    }
}

/** Primary CTA colours (HTML orange #FF7A00): the theme primary is orange,
 * so every primary CTA sets these explicitly instead of the default. */
@Composable
private fun pocketCtaColors() = ButtonDefaults.buttonColors(
    containerColor = PocketOrange,
    contentColor = Color(0xFF241107),
)

/** Dark filled button (HTML `.btn.dark`): charcoal in both themes. */
@Composable
private fun pocketDarkButtonColors() = ButtonDefaults.buttonColors(
    containerColor = Color(0xFF20242B),
    contentColor = Color.White,
)

/**
 * YouTube Brief sub-screen (Home): the YouTube video form as a full
 * screen with a back bar, instead of a dialog over Home. URL field,
 * validation, focus preset, question, Analyse — back returns to Home.
 */
@Composable
private fun YouTubeBriefScreen(
    initialUrl: String,
    onBack: () -> Unit,
    onAnalyze: (YouTubeVideoInfo, String?, String) -> Unit,
) {
    BackHandler(onBack = onBack)
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .imePadding(),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                "YouTube Brief",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        YouTubeVideoForm(
            initialUrl = initialUrl,
            onDismiss = onBack,
            onAnalyze = onAnalyze,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Projects sub-screens: entry list, then one purpose per screen.
 * IMPORT_GIT and IMPORT_GITHUB open from Import; everything else
 * returns to the entry list. Mirrors AgentSubScreen. */
internal enum class ProjectSubScreen { LIST, NEW, IMPORT, IMPORT_GIT, IMPORT_GITHUB, UPDATE }

/** Parent sub-screen for back navigation (null = entry list). */
internal fun projectSubScreenParent(sub: ProjectSubScreen): ProjectSubScreen? = when (sub) {
    ProjectSubScreen.LIST -> null
    ProjectSubScreen.IMPORT_GIT, ProjectSubScreen.IMPORT_GITHUB -> ProjectSubScreen.IMPORT
    else -> ProjectSubScreen.LIST
}

/** Home (HTML §1): the standalone home empty state — "What can I help
 * build?", "+ New project", suggestion chips, the mode explanation, and a
 * composer. Sending starts a quick project with the prompt in its composer;
 * "+ New project" opens the full create dialog on the Projects screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    executionMode: ExecutionMode,
    projectName: String?,
    branch: String?,
    agentKind: AgentKind,
    modelName: String,
    onOpenDrawer: () -> Unit,
    onNewProject: () -> Unit,
    onStartPrompt: (String) -> Unit,
    onOpenVoice: () -> Unit = {},
    onNewChat: () -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    var prompt by rememberSaveable { mutableStateOf("") }
    var toolsOpen by rememberSaveable { mutableStateOf(false) }
    var showYouTubeBrief by rememberSaveable { mutableStateOf(false) }
    if (showYouTubeBrief) {
        YouTubeBriefScreen(
            initialUrl = if (YouTubeUrlValidator.isValid(prompt)) prompt.trim() else "",
            onBack = { showYouTubeBrief = false },
            onAnalyze = { videoInfo, userQuery, focusMode ->
                val videoPrompt = YouTubeUrlValidator.buildGeminiVideoPrompt(
                    info = videoInfo,
                    userQuery = userQuery,
                    focusMode = focusMode,
                )
                showYouTubeBrief = false
                onStartPrompt(videoPrompt)
            },
        )
        return
    }
    Scaffold(
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                menuItems = listOf(
                    HeaderMenuItem("New chat") { onNewChat() },
                    HeaderMenuItem("Voice commands") { onOpenVoice() },
                    HeaderMenuItem("Toggle theme") { onToggleTheme() },
                    HeaderMenuItem("Settings") { onOpenSettings() },
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Spacer(Modifier.height(20.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(58.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("C", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Text(
                    "What can I help build?",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    "Start a project, run an agent, or open the terminal. Your repos and checkpoints stay in sync.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onNewProject,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    colors = pocketCtaColors(),
                ) {
                    Text(
                        "+ New project",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "Fix a failing workflow",
                        "Build a landing page",
                        "Review my repo",
                        "Run terminal task",
                    ).forEach { suggestion ->
                        SuggestionChip(
                            onClick = { prompt = suggestion },
                            label = { Text(suggestion, maxLines = 1, softWrap = false) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            // One full-width pill, like the project chat composer: +
            // attach left, text in the middle, mic and send inside right.
            // Nothing sits outside the pill.
            val homeCanSend = prompt.isNotBlank()
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (homeCanSend) PocketOrange.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        IconButton(onClick = { toolsOpen = !toolsOpen }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Default.Add, contentDescription = if (toolsOpen) "Hide tools" else "Show tools", modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AnimatedDropdownMenu(expanded = toolsOpen, onDismissRequest = { toolsOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("YouTube", maxLines = 1, softWrap = false) },
                                leadingIcon = { Icon(Icons.Default.SmartDisplay, null, tint = YouTubeBrandRed) },
                                onClick = { toolsOpen = false; showYouTubeBrief = true },
                            )
                        }
                    }
                    BasicTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp).heightIn(min = 24.dp),
                        maxLines = 1,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (prompt.isEmpty()) {
                                    Text(
                                        text = "Ask Conzyx...",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                innerTextField()
                            }
                        },
                    )
                    IconButton(onClick = onOpenVoice, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Mic, contentDescription = "Voice input", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(
                                enabled = homeCanSend,
                                onClick = {
                                    val text = prompt.trim()
                                    if (text.isNotBlank()) {
                                        prompt = ""
                                        onStartPrompt(text)
                                    }
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    color = if (homeCanSend) PocketOrange else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = "Send",
                                tint = if (homeCanSend) Color(0xFF241107) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectsScreen(
    state: AppUiState,
    listState: LazyListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() },
    onOpen: (Project) -> Unit,
    onCreate: (String, Uri?, String, Boolean, String) -> Unit,
    onScaffoldTemplate: (com.codeair.mhe.workspace.ProjectTemplate) -> Unit = {},
    onCreateQuickProject: () -> Unit,
    onImportZip: (Uri) -> Unit,
    onImportFolder: (Uri) -> Unit = {},
    onCloneGit: (String) -> Unit,
    onCancelGitClone: () -> Unit = {},
    onStartGitHubLogin: () -> Unit,
    onGenerateNewGitHubCode: () -> Unit,
    onRefreshGitHub: () -> Unit,
    onDisconnectGitHub: () -> Unit,
    onCloneGitHub: (GitHubRepository) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onNewChat: (Project) -> Unit = {},
    onRequestWorkspaceTab: (String) -> Unit = {},
    onStartGitHubImport: (String, Boolean) -> Unit = { _, _ -> },
    mcpLiveCount: Int = 0,
    onLoadProjectGitHubStats: (Project, (ProjectGitHubStats) -> Unit) -> Unit = { _, _ -> },
    onProjectFileCounts: (String) -> Pair<Int, Int> = { 0 to 0 },
    onListCheckpoints: (String) -> List<WorkspaceCheckpoint> = { emptyList() },
    onSettings: () -> Unit,
    onPing: () -> Unit,
    onToggleTheme: () -> Unit,
    onInstallUpdate: () -> Unit,
    onCancelUpdateDownload: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onBackHome: () -> Unit = {},
    createRequested: Boolean = false,
    onCreateRequestConsumed: () -> Unit = {},
) {
    var showGlobalSearch by rememberSaveable { mutableStateOf(false) }
    // Global search covers every project: the shared projects root, with
    // a match opening the project that owns the file.
    val projectsDir = java.io.File(LocalContext.current.filesDir, "projects")
    if (showGlobalSearch) {
        GlobalSearchDialog(
            workspaceDir = projectsDir,
            onDismiss = { showGlobalSearch = false },
            onNavigateToMatch = { path, _ ->
                showGlobalSearch = false
                val relative = runCatching { java.io.File(path).relativeTo(projectsDir).path }.getOrNull()
                val projectId = relative?.substringBefore(java.io.File.separator)?.takeIf { it.isNotBlank() }
                state.projects.firstOrNull { it.id == projectId }?.let { onOpen(it) }
            },
        )
    }
    // Home's "+ New project" (and the chat empty state's) opens this
    // dialog from outside the screen.
    // Projects sub-screens (same hub pattern as Agents/Settings): the entry
    // list shows projects only; New, Import, Git URL, GitHub and Update are
    // full screens with a back bar, not dialogs over the list.
    var projectSubScreen by rememberSaveable { mutableStateOf(ProjectSubScreen.LIST) }
    BackHandler(enabled = projectSubScreen != ProjectSubScreen.LIST) {
        projectSubScreenParent(projectSubScreen)?.let { projectSubScreen = it }
    }
    LaunchedEffect(createRequested) {
        if (createRequested) {
            projectSubScreen = ProjectSubScreen.NEW
            onCreateRequestConsumed()
        }
    }
    var gitUrl by rememberSaveable { mutableStateOf("") }
    var repositorySearch by rememberSaveable { mutableStateOf("") }
    var repositoryOwnerFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var startFrom by rememberSaveable { mutableStateOf("blank") }
    var defaultBranch by rememberSaveable { mutableStateOf("main") }
    var autoCheckpoints by rememberSaveable { mutableStateOf(true) }
    var selectedSkillTemplate by rememberSaveable { mutableStateOf("") }
    var selectedFolderUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var selectedFolderName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTemplate by rememberSaveable { mutableStateOf(com.codeair.mhe.workspace.ProjectTemplate.NONE) }
    val projects = state.projects
    var detailProjectId by rememberSaveable { mutableStateOf<String?>(null) }
    var showRecents by rememberSaveable { mutableStateOf(false) }
    val detailProject = detailProjectId?.let { id -> projects.firstOrNull { it.id == id } }
    val context = LocalContext.current
    val selectFolderForNewProjectLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            selectedFolderUri = uri
            val doc = DocumentFile.fromTreeUri(context, uri)
            selectedFolderName = doc?.name ?: "Selected folder"
            if (name.isBlank()) {
                name = doc?.name.orEmpty()
            }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        onInstallUpdate()
    }
    val importZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onImportZip(uri)
    }
    val importFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onImportFolder(uri)
    }
    LaunchedEffect(state.appUpdate?.versionCode) {
        if (state.appUpdate != null) projectSubScreen = ProjectSubScreen.UPDATE
    }
    if (detailProject != null) {
        ProjectDetailScreen(
            project = detailProject,
            state = state,
            mcpLiveCount = mcpLiveCount,
            onBack = { detailProjectId = null },
            onNewChat = { onNewChat(detailProject) },
            onOpenTab = { tab ->
                onOpen(detailProject)
                onRequestWorkspaceTab(tab)
            },
            onOpenDrawer = onOpenDrawer,
            onLoadGitHubStats = onLoadProjectGitHubStats,
            onProjectFileCounts = onProjectFileCounts,
            onListCheckpoints = onListCheckpoints,
        )
    } else if (showRecents) {
        RecentsScreen(
            sessions = state.sessionHistory,
            projects = projects,
            onBack = { showRecents = false },
            onOpenProject = { project -> onOpen(project) },
            onOpenDrawer = onOpenDrawer,
        )
    } else if (projectSubScreen != ProjectSubScreen.LIST) {
        when (projectSubScreen) {
            ProjectSubScreen.NEW -> {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProjectSubScreenBar(title = "New project", onBack = { projectSubScreen = ProjectSubScreen.LIST; startFrom = "blank"; defaultBranch = "main"; autoCheckpoints = true; selectedSkillTemplate = ""; selectedFolderUri = null; selectedFolderName = null; selectedTemplate = com.codeair.mhe.workspace.ProjectTemplate.NONE })
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Project name") },
                        placeholder = { Text(selectedFolderName ?: "My project") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Start from", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    StartFromOption(
                        selected = startFrom == "blank",
                        title = "Blank project",
                        subtitle = "Empty folder, agent sets it up",
                        onClick = { startFrom = "blank" },
                    )
                    StartFromOption(
                        selected = startFrom == "github",
                        title = "Import from GitHub",
                        subtitle = "Clone any repo you own",
                        onClick = { startFrom = "github" },
                    )
                    StartFromOption(
                        selected = startFrom == "skill",
                        title = "Use a skill template",
                        subtitle = "Start with tools preloaded",
                        onClick = { startFrom = "skill" },
                    )
                    if (startFrom == "skill") {
                        if (state.skills.isEmpty()) {
                            Text(
                                "No skills installed yet — install one from the Skills tab first.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            state.skills.filter { it.enabled }.forEach { skill ->
                                val isSel = selectedSkillTemplate == skill.name
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (isSel) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier.fillMaxWidth().clickable { selectedSkillTemplate = skill.name },
                                ) {
                                    Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                        Text(skill.name, fontSize = 12.5.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                        if (skill.description.isNotBlank()) {
                                            Text(skill.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = defaultBranch,
                        onValueChange = { defaultBranch = it },
                        label = { Text("Default branch") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Auto checkpoints", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            Text("Recommended for agent edits", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                        }
                        Switch(checked = autoCheckpoints, onCheckedChange = { autoCheckpoints = it })
                    }
                    if (startFrom == "blank") {
                    Text("Starter Template:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        com.codeair.mhe.workspace.ProjectTemplate.values().forEach { tmpl ->
                            val isSel = tmpl == selectedTemplate
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (isSel) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier.clickable { selectedTemplate = tmpl },
                            ) {
                                Text(
                                    tmpl.displayName,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    } // Starter Template chips apply to a blank project only.
                    if (selectedFolderUri != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.Folder, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Binding device folder:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(selectedFolderName ?: "Selected folder", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                }
                                IconButton(
                                    onClick = {
                                        selectedFolderUri = null
                                        selectedFolderName = null
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.Default.Close, "Remove folder", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { selectFolderForNewProjectLauncher.launch(null) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Select folder from device (Optional)", fontSize = 12.sp)
                        }
                    }
                    if (name.isNotBlank() || selectedFolderName != null) {
                        Text(
                            "Terminal folder: /workspace/${projectSlug(name.ifBlank { selectedFolderName.orEmpty() })}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        "The agent gets repo, terminal and GitHub access for this project only.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            val tmpl = selectedTemplate
                            val branch = defaultBranch.ifBlank { "main" }
                            if (startFrom == "github") {
                                // No project is created here: the branch + toggle are
                                // remembered for the clone the GitHub picker starts.
                                onStartGitHubImport(branch, autoCheckpoints)
                                projectSubScreen = ProjectSubScreen.IMPORT_GITHUB
                            } else {
                                onCreate(
                                    name,
                                    selectedFolderUri,
                                    branch,
                                    autoCheckpoints,
                                    if (startFrom == "skill") selectedSkillTemplate else "",
                                )
                                if (startFrom == "blank" && tmpl != com.codeair.mhe.workspace.ProjectTemplate.NONE) {
                                    onScaffoldTemplate(tmpl)
                                }
                                projectSubScreen = ProjectSubScreen.LIST
                            }
                            name = ""
                            startFrom = "blank"
                            defaultBranch = "main"
                            autoCheckpoints = true
                            selectedSkillTemplate = ""
                            selectedTemplate = com.codeair.mhe.workspace.ProjectTemplate.NONE
                            selectedFolderUri = null
                            selectedFolderName = null
                        },
                        enabled = when (startFrom) {
                            "github" -> true
                            "skill" -> (name.isNotBlank() || selectedFolderUri != null) && selectedSkillTemplate.isNotBlank()
                            else -> name.isNotBlank() || selectedFolderUri != null
                        },
                        colors = pocketCtaColors(),
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                    ) { Text(if (startFrom == "github") "Continue to GitHub" else "Create project", maxLines = 1, softWrap = false) }
                }
            }
            ProjectSubScreen.IMPORT -> {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProjectSubScreenBar(title = "Import project", onBack = { projectSubScreen = ProjectSubScreen.LIST })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ImportSourceButton(
                            icon = Icons.Default.Folder,
                            title = if (state.projectImporting) "Importing…" else "Folder",
                            enabled = !state.projectImporting && !state.gitCloneRunning,
                            modifier = Modifier.weight(1f),
                            onClick = { importFolderLauncher.launch(null); projectSubScreen = ProjectSubScreen.LIST },
                            loading = state.projectImporting,
                        )
                        ImportSourceButton(
                            icon = Icons.Default.Download,
                            title = if (state.projectImporting) "Importing…" else "ZIP",
                            enabled = !state.projectImporting && !state.gitCloneRunning,
                            modifier = Modifier.weight(1f),
                            onClick = { importZipLauncher.launch("*/*"); projectSubScreen = ProjectSubScreen.LIST },
                            loading = state.projectImporting,
                        )
                        ImportSourceButton(
                            icon = Icons.Default.Code,
                            title = if (state.gitCloneRunning) "Cloning…" else "Git URL",
                            enabled = !state.projectImporting && !state.gitCloneRunning,
                            modifier = Modifier.weight(1f),
                            onClick = { projectSubScreen = ProjectSubScreen.IMPORT_GIT },
                            loading = state.gitCloneRunning,
                        )
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = !state.gitCloneRunning) {
                            projectSubScreen = ProjectSubScreen.IMPORT_GITHUB
                            if (state.githubAuthStatus == GitHubAuthStatus.CONNECTED && state.githubRepositories.isEmpty()) onRefreshGitHub()
                        },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Code, null, tint = PocketOrange, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    state.githubLogin?.let { "GitHub · @$it" } ?: "Connect GitHub",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    if (state.githubLogin != null) "Browse public and private repositories" else "Sign in to access your repositories",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    (state.projectImportMessage ?: state.gitCloneMessage)?.let { message ->
                        Text(message, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            ProjectSubScreen.IMPORT_GIT -> {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProjectSubScreenBar(title = "Clone Git repository", onBack = { projectSubScreen = ProjectSubScreen.IMPORT })
                    Text("Paste a public HTTPS repository URL. Its complete Git history and current branch will be kept.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.5.sp)
                    OutlinedTextField(
                        value = gitUrl,
                        onValueChange = { gitUrl = it },
                        label = { Text("HTTPS Git URL") },
                        placeholder = { Text("https://github.com/owner/repository.git") },
                        singleLine = true,
                    )
                    state.gitCloneMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                if (state.gitCloneRunning) onCancelGitClone()
                                projectSubScreen = ProjectSubScreen.IMPORT
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text(if (state.gitCloneRunning) "Cancel clone" else "Cancel") }
                        Button(
                            enabled = gitUrl.isNotBlank() && !state.gitCloneRunning,
                            onClick = { onCloneGit(gitUrl); projectSubScreen = ProjectSubScreen.IMPORT; gitUrl = "" },
                            colors = pocketCtaColors(),
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) { Text(if (state.gitCloneRunning) "Cloning…" else "Clone project") }
                    }
                }
            }
            ProjectSubScreen.IMPORT_GITHUB -> {
                // Fix 1: auto-load repos the moment this screen opens, from
                // either entry point, and again once sign-in completes while
                // the screen is open. No manual refresh tap needed.
                LaunchedEffect(state.githubAuthStatus) {
                    if (state.githubAuthStatus == GitHubAuthStatus.CONNECTED && state.githubRepositories.isEmpty()) {
                        onRefreshGitHub()
                    }
                }
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProjectSubScreenBar(title = "GitHub", onBack = { projectSubScreen = ProjectSubScreen.IMPORT }) {
                        // Refresh lives on the right side of the header.
                        if (state.githubAuthStatus == GitHubAuthStatus.CONNECTED) {
                            IconButton(onClick = onRefreshGitHub, enabled = !state.githubRepositoriesLoading) {
                                Icon(Icons.Default.Refresh, "Refresh repositories")
                            }
                        }
                    }
                    val clipboard = LocalClipboardManager.current
                    val myLogin = state.githubLogin.orEmpty()
                    val repositoryOwners = state.githubRepositories
                        .map { it.ownerLogin }
                        .filter { it.isNotBlank() && !it.equals(myLogin, ignoreCase = true) }
                        .distinct()
                        .sorted()
                    val filteredRepositories = state.githubRepositories.filter { repository ->
                        val matchesSearch = repositorySearch.isBlank() || repository.fullName.contains(repositorySearch, ignoreCase = true)
                        val matchesOwner = when (repositoryOwnerFilter) {
                            null -> true
                            "personal" -> repository.ownerLogin.isBlank() || repository.ownerLogin.equals(myLogin, ignoreCase = true)
                            else -> repository.ownerLogin.equals(repositoryOwnerFilter, ignoreCase = true)
                        }
                        matchesSearch && matchesOwner
                    }
                    when (state.githubAuthStatus) {
                        GitHubAuthStatus.DISCONNECTED, GitHubAuthStatus.ERROR -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                state.githubMessage ?: "Sign in with GitHub's official CLI to browse public and private repositories.",
                                color = if (state.githubAuthStatus == GitHubAuthStatus.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp,
                            )
                            Button(onClick = onStartGitHubLogin, modifier = Modifier.fillMaxWidth()) { Text("Sign in with GitHub") }
                        }
                        GitHubAuthStatus.STARTING -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.5.dp)
                            Spacer(Modifier.height(12.dp))
                            Text(state.githubMessage ?: "Starting GitHub sign-in…")
                        }
                        GitHubAuthStatus.AWAITING_USER -> Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Enter this one-time code in the GitHub page opened in your browser.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable { state.githubUserCode?.let { clipboard.setText(AnnotatedString(it)) } },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    state.githubUserCode.orEmpty(),
                                    modifier = Modifier.padding(16.dp),
                                    textAlign = TextAlign.Center,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    letterSpacing = 2.sp,
                                )
                            }
                            Text("Tap the code to copy it. Conzyx will connect automatically after approval.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(
                                onClick = onGenerateNewGitHubCode,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Generate new code")
                            }
                        }
                        GitHubAuthStatus.CONNECTED -> Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = repositoryOwnerFilter == null,
                                    onClick = { repositoryOwnerFilter = null },
                                    label = { Text("All", fontSize = 12.sp) },
                                )
                                FilterChip(
                                    selected = repositoryOwnerFilter == "personal",
                                    onClick = { repositoryOwnerFilter = "personal" },
                                    label = { Text("Personal", fontSize = 12.sp) },
                                )
                                repositoryOwners.forEach { owner ->
                                    FilterChip(
                                        selected = repositoryOwnerFilter == owner,
                                        onClick = { repositoryOwnerFilter = owner },
                                        label = { Text(owner, fontSize = 12.sp, maxLines = 1) },
                                    )
                                }
                            }
                            // Compact count label, not a big status line.
                            Text(
                                text = if (state.githubRepositoriesLoading && state.githubRepositories.isEmpty()) "Loading repositories..." else "${state.githubRepositories.size} repos",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (state.githubRepositoriesLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(filteredRepositories, key = { it.fullName }) { repository ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth().clickable(enabled = !state.gitCloneRunning) {
                                            projectSubScreen = ProjectSubScreen.IMPORT
                                            onCloneGitHub(repository)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    ) {
                                        Row(Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(if (repository.private) Icons.Default.Key else Icons.Default.Code, null, modifier = Modifier.size(17.dp), tint = PocketOrange)
                                            Spacer(Modifier.width(9.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(repository.fullName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${if (repository.private) "Private" else "Public"} · ${repository.defaultBranch}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                            if (filteredRepositories.isEmpty() && state.githubRepositories.isNotEmpty()) {
                                Text(
                                    "No repositories match \"$repositorySearch\"",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            // Search sits at the bottom, above the action row.
                            OutlinedTextField(
                                value = repositorySearch,
                                onValueChange = { repositorySearch = it },
                                placeholder = { Text("Search repositories") },
                                leadingIcon = { Icon(Icons.Default.Search, null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (state.gitCloneRunning) {
                            TextButton(onClick = { onCancelGitClone(); projectSubScreen = ProjectSubScreen.IMPORT }) { Text("Cancel clone") }
                        } else {
                            if (state.githubAuthStatus == GitHubAuthStatus.CONNECTED) {
                                // Proper styled buttons, not plain text.
                                Button(onClick = { projectSubScreen = ProjectSubScreen.IMPORT }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Close") }
                                OutlinedButton(onClick = { onDisconnectGitHub(); projectSubScreen = ProjectSubScreen.IMPORT }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Disconnect") }
                            } else if (state.githubAuthStatus != GitHubAuthStatus.STARTING) {
                                TextButton(onClick = { projectSubScreen = ProjectSubScreen.IMPORT }) { Text("Cancel") }
                            }
                        }
                    }
                }
            }
            ProjectSubScreen.UPDATE -> {
                state.appUpdate?.let { update ->
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProjectSubScreenBar(title = "App update", onBack = { projectSubScreen = ProjectSubScreen.LIST })
                        val canInstall = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()
                        val downloading = state.appUpdateStatus == AppUpdateStatus.DOWNLOADING
                        val installing = state.appUpdateStatus == AppUpdateStatus.INSTALLING
                        val total = state.appUpdateTotalBytes
                        val downloaded = state.appUpdateDownloadedBytes
                        val progress = if (total > 0) (downloaded.toFloat() / total).coerceIn(0f, 1f) else 0f
                    Text("What is new", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    // The What's-new list is the REAL release notes from the
                    // manifest / GitHub release body, split into lines.
                    // Blank notes fall back to one honest line, never to
                    // invented changelog entries.
                    val whatsNew = update.notes.lineSequence()
                        .map { it.trim().trimStart('-', '•', '*').trim() }
                        .filter { it.isNotBlank() }
                        .toList()
                    if (whatsNew.isEmpty()) {
                        Text("Get the latest improvements and fixes for Conzyx.", fontSize = 13.sp)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            whatsNew.forEach { line ->
                                Text("• $line", fontSize = 13.sp)
                            }
                        }
                    }
                    if (update.sizeBytes > 0) Text("Download size: ${formatMegabytes(update.sizeBytes)}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Text(
                        "The update also arrives as a system notification if you close the app.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!canInstall) {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Allow ‘Install unknown apps’ for Conzyx. Without this permission, Android will not install the update.", fontSize = 13.sp)
                            }
                        }
                    }
                    if (downloading) {
                        if (total > 0) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                        else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            if (total > 0) "Downloading ${formatMegabytes(downloaded)} / ${formatMegabytes(total)} · ${(progress * 100).toInt()}%" else "Downloading ${formatMegabytes(downloaded)}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (installing) Text("Download verified. Opening Android installer…", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                    state.appUpdateError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (downloading) {
                            TextButton(onClick = onCancelUpdateDownload) {
                                Text("Cancel", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        TextButton(onClick = { projectSubScreen = ProjectSubScreen.LIST }) { Text("Later") }
                        Spacer(Modifier.weight(1f))
                        Button(
                            enabled = !downloading && !installing,
                            colors = pocketCtaColors(),
                            onClick = {
                                if (!canInstall && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    permissionLauncher.launch(
                                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")),
                                    )
                                } else {
                                    onInstallUpdate()
                                }
                            },
                            modifier = Modifier.height(52.dp),
                        ) {
                            Text(when { !canInstall -> "Grant permission"; downloading -> "Downloading…"; installing -> "Installing…"; else -> "Update now" })
                        }
                    }
                }
                }
            }
            ProjectSubScreen.LIST -> {}
        }
    } else {
    Scaffold(
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                menuItems = listOf(
                    HeaderMenuItem("Back to Home") { onBackHome() },
                    HeaderMenuItem("Search projects") { showGlobalSearch = true },
                    HeaderMenuItem("New chat") { onCreateQuickProject() },
                    HeaderMenuItem("Toggle theme") { onToggleTheme() },
                    HeaderMenuItem("Settings") { onSettings() },
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onCreateQuickProject,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        colors = pocketCtaColors(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Quick project",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    OutlinedButton(
                        onClick = { projectSubScreen = ProjectSubScreen.NEW },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "New project",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                val importSubtitle = when {
                    state.projectImporting -> "Importing…"
                    state.gitCloneRunning -> "Cloning…"
                    else -> "ZIP file, Git repository, or GitHub"
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { projectSubScreen = ProjectSubScreen.IMPORT },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Import project", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            Text(importSubtitle, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }
            }
            state.appUpdate?.let { update ->
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { projectSubScreen = ProjectSubScreen.UPDATE },
                        shape = RoundedCornerShape(18.dp),
                        color = PocketOrange.copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.45f)),
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = CircleShape, color = PocketOrange.copy(alpha = 0.18f), modifier = Modifier.size(46.dp)) {
                                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Download, null, tint = PocketOrange) }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Conzyx ${update.versionName}", fontWeight = FontWeight.Bold)
                                Text("A new update is ready", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("Update", color = PocketOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Your projects", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { showRecents = true }) {
                            Text("Recents", color = PocketOrange, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
            if (projects.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PocketOrange.copy(alpha = 0.15f),
                                modifier = Modifier.size(56.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = PocketOrange,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "No projects yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                "Create a named project or start instantly with a Quick Project.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp,
                            )
                        }
                    }
                }
            } else {
                items(projects, key = { it.id }) { project ->
                    ProjectCard(
                        project = project,
                        taskRunning = state.isRunning && state.activeProject?.id == project.id,
                        terminalRunning = state.projectTerminalRunning && state.activeProject?.id == project.id,
                        onOpen = { detailProjectId = project.id },
                        onRename = { onRenameProject(project.id, it) },
                        onDelete = { onDeleteProject(project.id) },
                        onNewChat = { onNewChat(project) },
                    )
                }
            }
            item {
                Button(
                    onClick = { projectSubScreen = ProjectSubScreen.NEW },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    colors = pocketCtaColors(),
                ) {
                    Text(
                        "+ New project",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
    } // else: project list
}

/** Back bar for a Projects sub-screen: back arrow + short title, with
 * optional action icons on the right (empty by default, so existing
 * callers are unchanged). */
@Composable
private fun ProjectSubScreenBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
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
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

@Composable
private fun ImportSourceButton(
    icon: ImageVector,
    title: String,
    enabled: Boolean,
    loading: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 10.dp),
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
        else Icon(icon, null, Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ApiStatusChip(state: AppUiState, onSettings: () -> Unit, onPing: () -> Unit) {
    val dotColor = when (state.apiPingStatus) {
        ApiPingStatus.OK -> MaterialTheme.colorScheme.primary
        ApiPingStatus.FAILED -> MaterialTheme.colorScheme.error
        ApiPingStatus.PINGING -> PocketOrange
        ApiPingStatus.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    }
    val providerLabel = when {
        state.agentKind == AgentKind.ANTIGRAVITY ->
            state.antigravityModel.ifBlank { state.agentKind.title }
        state.provider.model.isNotBlank() -> state.provider.model
        state.provider.baseUrl.isNotBlank() -> {
            runCatching { java.net.URI(state.provider.baseUrl).host ?: state.provider.kind.title }
                .getOrDefault(state.provider.kind.title)
        }
        else -> state.provider.kind.title
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable(onClick = onSettings).padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        ) {
            // Status dot
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(dotColor, CircleShape),
            )
            Spacer(Modifier.width(8.dp))
            // Model / provider name
            Text(
                text = providerLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(4.dp))
            // Ping button
            IconButton(
                onClick = onPing,
                modifier = Modifier.size(48.dp),
            ) {
                if (state.apiPingStatus == ApiPingStatus.PINGING) {
                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = PocketOrange)
                } else {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Ping API",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}



@Composable
private fun ProjectCard(
    project: Project,
    taskRunning: Boolean,
    terminalRunning: Boolean,
    onOpen: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onNewChat: () -> Unit = {},
) {
    var menuOpen by rememberSaveable(project.id) { mutableStateOf(false) }
    var showRename by rememberSaveable(project.id) { mutableStateOf(false) }
    var showDelete by rememberSaveable(project.id) { mutableStateOf(false) }
    var renameText by rememberSaveable(project.id) { mutableStateOf(project.name) }
    Card(Modifier.fillMaxWidth().clickable(onClick = onOpen), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Icon(Icons.Default.Folder, null, Modifier.padding(13.dp), tint = PocketOrange)
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        project.name,
                        modifier = Modifier.weight(1f, fill = false),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (taskRunning || terminalRunning) {
                        Spacer(Modifier.width(8.dp))
                        CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (taskRunning) "Task running" else "Terminal running",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Text("Edited ${project.formattedUpdatedAt}, ${project.defaultBranch}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            Box {
                IconButton(onClick = { menuOpen = true }) { Icon(Icons.Default.MoreVert, "Project options") }
                AnimatedDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("+ New chat in ${project.name}", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Chat, null) },
                        onClick = { menuOpen = false; onNewChat() },
                    )
                    DropdownMenuItem(
                        text = { Text("Rename project") },
                        leadingIcon = { Icon(Icons.Default.Edit, null) },
                        onClick = { menuOpen = false; renameText = project.name; showRename = true },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete project") },
                        leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menuOpen = false; showDelete = true },
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onNewChat)
                .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Filled.Chat, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(
                "+ New chat in ${project.name}",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        }
    }
    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename project") },
            text = { OutlinedTextField(renameText, { renameText = it }, label = { Text("Project name") }, singleLine = true) },
            confirmButton = { TextButton(onClick = { onRename(renameText); showRename = false }, enabled = renameText.isNotBlank()) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Cancel") } },
        )
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete this project?") },
            text = { Text("Its chats, files, attachments, changes, and terminal history will be permanently removed.") },
            confirmButton = { TextButton(onClick = { onDelete(); showDelete = false }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } },
        )
    }
}

/** Relative time ("12 min ago") for timestamps that are not a Project's own updatedAt. */
private fun formatRelativeTime(millis: Long): String {
    val diff = System.currentTimeMillis() - millis
    val minutes = diff / 60_000
    val hours = minutes / 60
    val days = hours / 24
    return when {
        diff < 0 || minutes < 1 -> "Just now"
        minutes < 60 -> "$minutes min ago"
        hours < 24 -> "$hours hr ago"
        days == 1L -> "Yesterday"
        days < 7 -> "$days days ago"
        else -> java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault()).format(java.util.Date(millis))
    }
}

private fun sessionStatusLabel(status: com.codeair.mhe.session.AgentSessionStatus): String = when (status) {
    com.codeair.mhe.session.AgentSessionStatus.COMPLETED -> "Done"
    com.codeair.mhe.session.AgentSessionStatus.RUNNING -> "Running"
    com.codeair.mhe.session.AgentSessionStatus.FAILED -> "Failed"
    com.codeair.mhe.session.AgentSessionStatus.INTERRUPTED -> "Stopped"
}

@Composable
private fun StartFromOption(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                border = BorderStroke(1.5.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(20.dp),
            ) {
                if (selected) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun DetailBadge(text: String) {
    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), maxLines = 1, softWrap = false)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectDetailScreen(
    project: Project,
    state: AppUiState,
    mcpLiveCount: Int,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onOpenTab: (String) -> Unit,
    onOpenDrawer: () -> Unit = {},
    onLoadGitHubStats: (Project, (ProjectGitHubStats) -> Unit) -> Unit,
    onProjectFileCounts: (String) -> Pair<Int, Int>,
    onListCheckpoints: (String) -> List<WorkspaceCheckpoint>,
) {
    BackHandler(onBack = onBack)
    var fileCounts by remember(project.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    var lastCheckpointMillis by remember(project.id) { mutableStateOf<Long?>(null) }
    var gitHubStats by remember(project.id) { mutableStateOf<ProjectGitHubStats?>(null) }
    LaunchedEffect(project.id) {
        withContext(Dispatchers.IO) {
            fileCounts = onProjectFileCounts(project.id)
            lastCheckpointMillis = onListCheckpoints(project.id).maxOfOrNull { it.timestamp }
        }
        onLoadGitHubStats(project) { stats -> gitHubStats = stats }
    }
    val branch = if (state.activeProject?.id == project.id && state.gitStatusInfo.isGitRepo) {
        state.gitStatusInfo.currentBranch
    } else {
        project.defaultBranch
    }
    val lastRun = state.sessionHistory.filter { it.projectId == project.id }.maxByOrNull { it.updatedAt }
    val (files, folders) = fileCounts ?: (0 to 0)

    Scaffold(
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                menuItems = listOf(
                    HeaderMenuItem("Back") { onBack() },
                    HeaderMenuItem("New chat") { onNewChat() },
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailBadge(branch)
                        DetailBadge(
                            when {
                                gitHubStats == null -> "Checking GitHub…"
                                gitHubStats?.repoFullName != null -> "GitHub linked"
                                else -> "Not linked to GitHub"
                            },
                        )
                        DetailBadge("$mcpLiveCount MCP live")
                    }
                    Text(project.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        project.description.ifBlank { "Mobile agent workspace with skills, MCP servers, terminal and GitHub built in." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    gitHubStats?.repoFullName?.let { repo ->
                        Text(repo, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Text("Default branch ${project.defaultBranch}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                    Text(
                        "Auto checkpoints ${if (project.autoCheckpoints) "on" else "off"}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (project.skillTemplate.isNotBlank()) {
                        Text("Started from skill ${project.skillTemplate}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            item {
                Text("Quick actions", fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onNewChat,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            colors = pocketDarkButtonColors(),
                        ) {
                            Text("New chat", maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = { onOpenTab("terminal") },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            colors = pocketDarkButtonColors(),
                        ) {
                            Text("Open terminal", maxLines = 1, softWrap = false)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onOpenTab("files") },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            colors = pocketDarkButtonColors(),
                        ) {
                            Text("View files", maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = { onOpenTab("changes") },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            colors = pocketDarkButtonColors(),
                        ) {
                            Text("Checkpoints", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
            item {
                Text("Project stats", fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ProjectStatRow(
                            label = "Last run",
                            value = lastRun?.let {
                                val outcome = when (it.status) {
                                    com.codeair.mhe.session.AgentSessionStatus.COMPLETED -> "passed"
                                    com.codeair.mhe.session.AgentSessionStatus.FAILED -> "failed"
                                    com.codeair.mhe.session.AgentSessionStatus.RUNNING -> "running"
                                    com.codeair.mhe.session.AgentSessionStatus.INTERRUPTED -> "stopped"
                                }
                                "${it.initialPrompt.take(48)} · $outcome"
                            } ?: "No runs yet",
                            badge = if (lastRun?.status == com.codeair.mhe.session.AgentSessionStatus.COMPLETED) "Done" else null,
                        )
                        ProjectStatRow(
                            label = "Files",
                            value = if (fileCounts == null) "Counting…" else "$files files, $folders folders",
                            onClick = { onOpenTab("files") },
                            chevron = true,
                        )
                        ProjectStatRow(
                            label = "Checkpoints",
                            value = lastCheckpointMillis?.let { "Last saved ${formatRelativeTime(it)}" } ?: "No checkpoints yet",
                            onClick = { onOpenTab("changes") },
                            chevron = true,
                        )
                        ProjectStatRow(
                            label = "Open pull requests",
                            value = when {
                                gitHubStats == null -> "Checking…"
                                gitHubStats?.repoFullName == null -> "Not linked to GitHub"
                                gitHubStats?.openPullRequests == null -> "Sign in to GitHub to load"
                                gitHubStats?.openPullRequests == 0 -> "None open"
                                else -> "${gitHubStats?.openPullRequests} waiting for review"
                            },
                            badge = gitHubStats?.openPullRequests?.takeIf { it > 0 }?.toString(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectStatRow(label: String, value: String, onClick: (() -> Unit)? = null, badge: String? = null, chevron: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
        Spacer(Modifier.width(12.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        if (badge != null) {
            Spacer(Modifier.width(6.dp))
            DetailBadge(badge)
        }
        if (chevron) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecentsScreen(
    sessions: List<com.codeair.mhe.session.PersistedAgentSession>,
    projects: List<Project>,
    onBack: () -> Unit,
    onOpenProject: (Project) -> Unit,
    onOpenDrawer: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    var showGlobalSearch by rememberSaveable { mutableStateOf(false) }
    if (showGlobalSearch) {
        val projectsDir = java.io.File(LocalContext.current.filesDir, "projects")
        GlobalSearchDialog(
            workspaceDir = projectsDir,
            onDismiss = { showGlobalSearch = false },
            onNavigateToMatch = { path, _ ->
                showGlobalSearch = false
                val relative = runCatching { java.io.File(path).relativeTo(projectsDir).path }.getOrNull()
                val projectId = relative?.substringBefore(java.io.File.separator)?.takeIf { it.isNotBlank() }
                projects.firstOrNull { it.id == projectId }?.let { onOpenProject(it) }
            },
        )
    }
    val todayDay = System.currentTimeMillis() / 86_400_000L
    val grouped = sessions.sortedByDescending { it.updatedAt }.groupBy { session ->
        when (session.updatedAt / 86_400_000L) {
            todayDay -> "Today"
            todayDay - 1 -> "Yesterday"
            else -> "Earlier"
        }
    }
    val order = listOf("Today", "Yesterday", "Earlier")
    Scaffold(
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                menuItems = listOf(
                    HeaderMenuItem("Back") { onBack() },
                    HeaderMenuItem("Search projects") { showGlobalSearch = true },
                ),
            )
        },
    ) { padding ->
        if (sessions.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No recent activity yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            order.forEach { group ->
                val items = grouped[group].orEmpty()
                if (items.isNotEmpty()) {
                    item {
                        Text(group, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    items(items, key = { it.sessionId }) { session ->
                        val project = projects.firstOrNull { it.id == session.projectId }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable {
                                project?.let { onOpenProject(it) }
                            },
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        session.initialPrompt.ifBlank { "Agent run" },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        session.projectTitle +
                                            (session.summary?.takeIf { it.isNotBlank() }?.let { ", $it" }.orEmpty()) +
                                            " · ${formatRelativeTime(session.updatedAt)}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (session.initialPrompt.contains("mcp", ignoreCase = true) ||
                                        session.summary?.contains("mcp", ignoreCase = true) == true
                                    ) {
                                        DetailBadge("MCP")
                                    }
                                    DetailBadge(sessionStatusLabel(session.status))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadOnlyProjectScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onSwitchChat: (String) -> Unit,
    onContinueHere: () -> Unit,
    onOpenDrawer: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val project = state.readOnlyProject ?: return
    val activeChat = state.readOnlyProjectChats.firstOrNull { it.id == state.readOnlyChatId }
    val listState = rememberLazyListState()
    var showChats by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.readOnlyChatId) {
        if (state.readOnlyMessages.isNotEmpty()) listState.scrollToItem(state.readOnlyMessages.lastIndex)
    }

    if (showChats) {
        ChatSwitcherDialog(
            chats = state.readOnlyProjectChats,
            activeChatId = state.readOnlyChatId,
            switchingEnabled = true,
            allowCreate = false,
            onDismiss = { showChats = false },
            onCreate = {},
            onSwitch = { chatId ->
                onSwitchChat(chatId)
                showChats = false
            },
        )
    }

    Scaffold(
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                menuItems = listOf(
                    HeaderMenuItem("Back") { onBack() },
                    HeaderMenuItem("Project chats") { showChats = true },
                ),
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            ChatTab(
                messages = state.readOnlyMessages,
                approval = null,
                liveProcess = emptyList(),
                isRunning = false,
                streamingMessageId = null,
                onSend = {},
                onStop = {},
                onApproval = {},
                listState = listState,
                taskStartedAtMillis = null,
                taskFinishedAtMillis = null,
                thinkingActive = false,
                agentKind = state.agentKind,
                workspaceFiles = emptyList(),
                pendingAttachments = emptyList(),
                onAttach = {},
                onRemoveAttachment = {},
                onOpenAttachment = {},
                onRunInTerminal = {},
                readOnly = true,
                readOnlyBlocked = false,
                onContinueHere = onContinueHere,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun WorkspaceScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onApproval: (Boolean) -> Unit,
    onRefreshFiles: () -> Unit,
    onOpenFile: (WorkspaceEntry) -> Unit,
    onCloseFile: () -> Unit,
    onSaveFile: suspend (String, String) -> Boolean,
    onUndoChanges: () -> Unit,
    onKeepChanges: () -> Unit,
    onUndoFileChange: (String) -> Unit,
    onKeepFileChange: (String) -> Unit,
    onResumeTask: () -> Unit,
    onCreateChat: () -> Unit,
    onSwitchChat: (String) -> Unit,
    onRenameChat: (String, String) -> Unit = { _, _ -> },
    onDeleteChat: (String) -> Unit = {},
    onTerminalRun: (String) -> Unit,
    onTerminalInput: (String) -> Unit,
    onTerminalInterrupt: () -> Unit,
    onTerminalPrepare: (String) -> Unit,
    onTerminalDraftConsumed: () -> Unit,
    onTerminalOpened: () -> Unit,
    onTerminalStop: () -> Unit,
    onTerminalClear: () -> Unit,
    onTerminalConfirm: () -> Unit,
    onTerminalCancel: () -> Unit,
    onUseSuggestedProjectRoot: () -> Unit,
    onExportProject: (Uri) -> Unit,
    onAddAttachments: (List<Uri>) -> Unit,
    // P2b: camera capture. prepare returns the FileProvider Uri the camera
    // app writes to; taken registers the photo (or deletes it on cancel).
    onPrepareCameraPhoto: () -> Uri? = { null },
    onCameraPhotoTaken: (Uri, Boolean) -> Unit = { _, _ -> },
    // P2c: text shared from another app, prefilled into the composer once.
    sharedTextPrefill: String? = null,
    onSharedTextPrefillConsumed: () -> Unit = {},
    onRemoveAttachment: (String) -> Unit,
    onOpenAttachment: (ChatAttachment) -> Unit,
    onSaveAttachmentToUri: (ChatAttachment, Uri) -> Unit = { _, _ -> },
    onBuildAndRunAndroid: () -> Unit,
    onSelectExecutionMode: (ExecutionMode) -> Unit = {},
    onOpenModel: () -> Unit = {},
    onToggleScratchpad: () -> Unit = {},
    onAddRoadmapComment: (roadmapId: String, text: String, stepId: String?) -> Unit = { _, _, _ -> },
    onApproveAndBuildRoadmap: (roadmap: ActiveRoadmap, additionalInstructions: String?) -> Unit = { _, _ -> },
    onEnsureMessageRoadmap: (String) -> Unit = {},
    onDismissTaskOutcome: () -> Unit = {},
    onBindFolder: (Uri) -> Unit = {},
    onSetProjectRootDirectory: (String) -> Unit = {},
    onSelectTab: (String) -> Unit = {},
    onCloseTab: (String) -> Unit = {},
    onCloseOtherTabs: (String) -> Unit = {},
    onCloseAllTabs: () -> Unit = {},
    onSelectTerminalSession: (String) -> Unit = {},
    onNewTerminalSession: () -> Unit = {},
    onCloseTerminalSession: (String) -> Unit = {},
    onResumeInterruptedSession: () -> Unit = {},
    // Meta Automation login page, hoisted to root: the Preview tab
    // navigates to it once (consumed, then cleared).
    metaAutomationUrlRequest: String? = null,
    onOpenUrlRequestConsumed: () -> Unit = {},
    onConsumeStudioTabRequest: () -> Unit = {},
    onConsumeVoiceCommandsRequest: () -> Unit = {},
    onDismissInterruptedSession: () -> Unit = {},
    onRunAutonomousVerification: () -> Unit = {},
    onCreateFile: (String) -> Unit = {},
    onCreateFolder: (String) -> Unit = {},
    onRenameFile: (String, String) -> Unit = { _, _ -> },
    onDeleteFile: (String) -> Unit = {},
    onDuplicateFile: (String) -> Unit = {},
    // Phase 3 — deep links: the second param carries the #L line from a
    // chat/stack-trace link (null = open at the top, as before).
    onOpenFileByPath: (String, Int?) -> Unit = { _, _ -> },
    onOpenSkills: () -> Unit = {},
    onOpenVoice: () -> Unit = {},
    onNewProject: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    workspaceDir: java.io.File? = null,
    onRollbackToBaseline: () -> Unit = {},
    onEngageEmergencyKillSwitch: () -> Unit = {},
    onResetEmergencyKillSwitch: () -> Unit = {},
    onApprovalWithLevel: (com.codeair.mhe.security.PermissionLevel, Boolean) -> Unit = { _, _ -> },
    onMoveEntry: (String, String) -> Unit = { _, _ -> },
    onGitStatus: ((String) -> Unit) -> Unit = {},
    onGitCommit: (String, (Boolean, String) -> Unit) -> Unit = { _, _ -> },
    onGitCheckout: (String, Boolean, (Boolean, String) -> Unit) -> Unit = { _, _, _ -> },
    onGitDiff: ((String) -> Unit) -> Unit = {},
    onGitBranchList: ((List<String>) -> Unit) -> Unit = {},
    onGitPush: (confirmed: Boolean, onResult: (Boolean, String) -> Unit) -> Unit = { _, _ -> },
    onGitPull: (((Boolean, String) -> Unit) -> Unit) = {},
    detectedPorts: List<Int> = emptyList(),
    onScanPorts: ((List<Int>) -> Unit) -> Unit = {},
    onAttachVisualInspection: (String, String) -> Unit = { _, _ -> },
    viewModel: MainViewModel? = null,
    // Gap fix (drawer 2.10): a drawer request to land on a workspace tab
    // (GitHub Studio). Consumed once; null means "open on Chat as usual".
    initialWorkspaceTab: WorkspaceTab? = null,
    onWorkspaceTabConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    val isAndroidProject = state.androidProjectDetected
    val bindFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { uri -> if (uri != null) onBindFolder(uri) },
    )
    val exportProjectLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
        onResult = { uri -> if (uri != null) onExportProject(uri) },
    )
    val attachmentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = onAddAttachments,
    )
    var saveTargetAttachment by remember { mutableStateOf<ChatAttachment?>(null) }
    val saveAttachmentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(),
        onResult = { uri ->
            val attachment = saveTargetAttachment
            saveTargetAttachment = null
            if (uri != null && attachment != null) onSaveAttachmentToUri(attachment, uri)
        },
    )
    val unknownAppsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()) {
                onBuildAndRunAndroid()
            } else {
                Toast.makeText(context, "Allow app installs to run Android projects", Toast.LENGTH_LONG).show()
            }
        },
    )
    val chatListState = rememberLazyListState()
    var userScrolledUp by rememberSaveable { mutableStateOf(false) }

    val chatItemCount = state.messages.size +
        (if (state.liveProcess.isNotEmpty() || state.liveThinking) 1 else 0) +
        (if (state.pendingApproval != null) 1 else 0)

    LaunchedEffect(state.activeChatId) {
        userScrolledUp = false
        if (chatItemCount > 0) chatListState.scrollToItem(chatItemCount - 1)
    }

    // When the user actively scrolls/touches the screen, detect if they scrolled up to read thinking/messages.
    LaunchedEffect(chatListState.isScrollInProgress) {
        if (chatListState.isScrollInProgress) {
            if (chatListState.canScrollForward) {
                userScrolledUp = true
            }
        } else {
            // If user scrolled back down to the very bottom, re-enable follow mode
            if (!chatListState.canScrollForward) {
                userScrolledUp = false
            }
        }
    }

    // Follow new tokens/updates only when user is at the bottom and has not scrolled up to read.
    LaunchedEffect(
        state.messages.size,
        state.messages.lastOrNull()?.text?.length,
        state.liveProcess.size,
        state.liveProcess.lastOrNull()?.detail,
        state.pendingApproval,
    ) {
        if (!state.isRunning || chatItemCount <= 0 || userScrolledUp || chatListState.isScrollInProgress) return@LaunchedEffect
        if (!chatListState.canScrollForward) {
            chatListState.scrollToItem(chatItemCount - 1)
        }
    }

    var selectedTab by rememberSaveable { mutableStateOf(WorkspaceTab.CHAT) }
    // Gap fix (drawer 2.10): land on the requested tab (GitHub Studio)
    // once, then clear the request so later opens land on Chat.
    LaunchedEffect(initialWorkspaceTab) {
        if (initialWorkspaceTab != null) {
            selectedTab = initialWorkspaceTab
            onWorkspaceTabConsumed()
        }
    }
    // Gap fix (home 1.14): a checkpoint counts as "saved before the edit"
    // only when the agent's pre-task baseline checkpoint was actually
    // written during this run (timestamp at/after the task start).
    val checkpointSavedBeforeEdit = remember(state.lastTaskOutcome?.finishedAtMillis, state.taskStartedAtMillis) {
        val startedAt = state.taskStartedAtMillis ?: return@remember false
        viewModel?.listWorkspaceCheckpoints().orEmpty().any { checkpoint ->
            checkpoint.label.startsWith("Pre-task baseline") && checkpoint.timestamp >= startedAt
        }
    }
    // Project-detail quick actions ask for a tab by name; apply once, then clear.
    LaunchedEffect(state.workspaceTabRequest) {
        when (state.workspaceTabRequest) {
            "terminal" -> selectedTab = WorkspaceTab.TERMINAL
            "files" -> selectedTab = WorkspaceTab.FILES
            "changes" -> selectedTab = WorkspaceTab.CHANGES
            "chat" -> selectedTab = WorkspaceTab.CHAT
        }
        if (state.workspaceTabRequest != null) viewModel?.consumeWorkspaceTabRequest()
    }
    // CDP live entry (Phase A): the agent's attached browser tab, if any.
    // Null when no attach file exists. The floating live-browser button and
    // the bottom Browser nav both land on the attached tab through this.
    val agentDrive by (viewModel?.agentBrowserDrive?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<AgentBrowserAttachState?>(null) })
    // Bumped every time the user asks to jump to the live browser tab; the
    // browser screen focuses the tab whose URL matches agentDrive.tabUrl.
    var focusAttachedTabTick by remember { mutableIntStateOf(0) }
    val openLiveBrowserTab: () -> Unit = {
        focusAttachedTabTick++
        selectedTab = WorkspaceTab.PREVIEW
    }
    // Medium: the recovery + interrupted-session banners truncate their
    // status text; tapping a banner expands it to the full message.
    var recoveryExpanded by remember { mutableStateOf(false) }
    var interruptedExpanded by remember { mutableStateOf(false) }
    // System back: from any tab other than Chat, back returns to Chat first;
    // only on Chat does back leave the project. Declared AFTER selectedTab
    // so the handler reads live tab state. Dialogs/sheets (chats, palette)
    // register their own handlers later in this composition, so back still
    // dismisses them before this handler runs.
    BackHandler(onBack = {
        if (selectedTab != WorkspaceTab.CHAT) selectedTab = WorkspaceTab.CHAT else onBack()
    })
    var lastHandledPreviewUrl by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(state.previewUrl, state.previewReady) {
        if (!state.previewReady || state.previewUrl.isNullOrBlank()) {
            if (state.previewUrl.isNullOrBlank()) lastHandledPreviewUrl = null
        } else if (state.previewUrl != lastHandledPreviewUrl) {
            lastHandledPreviewUrl = state.previewUrl
            selectedTab = WorkspaceTab.PREVIEW
        }
    }
    var showChats by rememberSaveable { mutableStateOf(false) }
    var showCommandPalette by rememberSaveable { mutableStateOf(false) }
    // More hub "Quick open" (or Ctrl+K) requests the palette: the ViewModel
    // bumps state.paletteRequest and the sheet opens here.
    LaunchedEffect(state.paletteRequest) {
        if (state.paletteRequest > 0) showCommandPalette = true
    }
    // One-shot navigation requests from Settings → Integrations.
    LaunchedEffect(state.requestStudioTab) {
        if (state.requestStudioTab) {
            selectedTab = WorkspaceTab.STUDIO
            onConsumeStudioTabRequest()
        }
    }
    // If a file is open, switch to the production code editor surface
    if (state.openedFilePath != null) {
        BackHandler(onBack = {
            onCloseFile()
            selectedTab = WorkspaceTab.FILES
        })
        CodeEditorScreen(
            filePath = state.openedFilePath,
            onOpenDrawer = onOpenDrawer,
            content = state.openedFileContent,
            loading = state.fileContentLoading,
            openTabs = state.openEditorTabs.ifEmpty { listOf(state.openedFilePath) },
            onSelectTab = onSelectTab,
            onCloseTab = onCloseTab,
            onCloseOtherTabs = onCloseOtherTabs,
            onCloseAllTabs = {
                onCloseAllTabs()
                selectedTab = WorkspaceTab.FILES
            },
            onClose = {
                onCloseFile()
                selectedTab = WorkspaceTab.FILES
            },
            onSave = { updatedContent ->
                onSaveFile(state.openedFilePath, updatedContent)
            },
            lastSavedCheckpointNumber = state.lastEditorCheckpointNumber,
            workspaceDir = workspaceDir,
            onNavigateToFileLine = { path, line ->
                onOpenFileByPath(path, line)
            },
            // Milestone 2 — persistent buffers: restore cursor, track edits.
            initialViewState = state.openedFilePath?.let { state.editorViewStates[it] },
            onContentChanged = { updatedText ->
                state.openedFilePath?.let { viewModel?.onEditorContentChanged(it, updatedText) }
            },
            onViewStateChanged = { viewState ->
                state.openedFilePath?.let { viewModel?.onEditorViewStateChanged(it, viewState) }
            },
            // Milestone 2 — rename undo.
            onUndoRename = { viewModel?.undoLastRename() ?: false },
            // QA H1: palette actions that leave the editor get real behavior.
            onPaletteNavigate = { tabId ->
                onCloseFile()
                selectedTab = when (tabId) {
                    "chat" -> WorkspaceTab.CHAT
                    "terminal" -> WorkspaceTab.TERMINAL
                    "changes" -> WorkspaceTab.CHANGES
                    "preview" -> WorkspaceTab.PREVIEW
                    else -> WorkspaceTab.FILES
                }
            },
            onCreateFile = { name -> viewModel?.createFile(name) ?: false },
            onCreateFolder = { name -> viewModel?.createFolder(name) ?: false },
            onRefreshFiles = { viewModel?.refreshProjectFiles() },
            onPrepareTerminalCommand = { command -> viewModel?.prepareProjectTerminalCommand(command) },
            // Palette Run Build / Run Tests: prefill the detected command in
            // the terminal input and run it through the real run path.
            onRunTerminalCommand = { command ->
                viewModel?.prepareProjectTerminalCommand(command)
                viewModel?.requestProjectTerminalCommand(command)
            },
            onShowToast = { message -> viewModel?.showToast(message) },
            onSaveSecondary = { path, text -> onSaveFile(path, text) },
            onCheckRuntimeHealth = { viewModel?.getRuntimeHealthSnapshot() ?: RuntimeHealthSnapshot() },
            // Settings → General editor font size, read live from preferences.
            editorFontSizeSp = editorFontSizeSp(AppPreferences(context).editorFontSize),
        )
        return
    }

    if (showChats) {
        ChatSwitcherDialog(
            chats = state.projectChats,
            activeChatId = state.activeChatId,
            switchingEnabled = !state.isRunning,
            onDismiss = { showChats = false },
            onCreate = {
                onCreateChat()
                // While a task is running, keep the switcher open so the newly
                // created conversation is visible without detaching live task output.
                if (!state.isRunning) {
                    showChats = false
                    selectedTab = WorkspaceTab.CHAT
                }
            },
            onSwitch = { chatId ->
                onSwitchChat(chatId)
                showChats = false
                selectedTab = WorkspaceTab.CHAT
            },
            onRename = onRenameChat,
            onDelete = onDeleteChat,
        )
    }
    if (showCommandPalette) {
        WorkspaceCommandPalette(
            onDismiss = { showCommandPalette = false },
            files = state.workspaceFiles,
            skills = state.skills,
            onOpenFile = { path -> onOpenFileByPath(path, null) },
            onOpenSkill = onOpenSkills,
            onSaveCheckpoint = {
                val checkpoint = viewModel?.createWorkspaceCheckpoint("Quick open checkpoint")
                viewModel?.showToast(if (checkpoint != null) "Checkpoint saved" else "Checkpoint failed to save")
            },
            onOpenCheckpoints = { selectedTab = WorkspaceTab.CHANGES },
            projectName = state.activeProject?.name,
            onOpenWorkflows = { selectedTab = WorkspaceTab.STUDIO },
            onSelect = { command ->
                showCommandPalette = false
                when (command) {
                    WorkspaceCommand.CHAT -> selectedTab = WorkspaceTab.CHAT
                    WorkspaceCommand.FILES -> {
                        selectedTab = WorkspaceTab.FILES
                        onRefreshFiles()
                    }
                    WorkspaceCommand.TERMINAL -> {
                        selectedTab = WorkspaceTab.TERMINAL
                        onTerminalOpened()
                    }
                    WorkspaceCommand.CHANGES -> selectedTab = WorkspaceTab.CHANGES
                    WorkspaceCommand.PREVIEW -> selectedTab = WorkspaceTab.PREVIEW
                    WorkspaceCommand.REFRESH_FILES -> onRefreshFiles()
                    WorkspaceCommand.BIND_FOLDER -> bindFolderLauncher.launch(null)
                }
            },
        )
    }

    state.pendingTerminalCommand?.let { command ->
        AlertDialog(
            onDismissRequest = onTerminalCancel,
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Run potentially destructive command?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("This command can delete files, rewrite Git history, or change the project significantly.")
                    // Medium: the preview used to be a hardcoded dark slab
                    // (dark island in light mode). Theme surfaces now.
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            command,
                            Modifier.fillMaxWidth().padding(10.dp),
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            },
            confirmButton = { Button(onClick = onTerminalConfirm) { Text("Run anyway") } },
            dismissButton = { TextButton(onClick = onTerminalCancel) { Text("Cancel") } },
        )
    }
    Scaffold(
        // Ctrl+K opens Quick open from anywhere in the workspace.
        modifier = Modifier.onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == InputKey.K) {
                showCommandPalette = true
                true
            } else {
                false
            }
        },
        topBar = {
            if (selectedTab != WorkspaceTab.PREVIEW && selectedTab != WorkspaceTab.TERMINAL && selectedTab != WorkspaceTab.STUDIO) {
                ConzyxHeader(
                    onMenuClick = onOpenDrawer,
                    menuItems = buildList {
                        if (isAndroidProject) {
                            add(
                                HeaderMenuItem(
                                    "Build and run Android app",
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                                            !context.packageManager.canRequestPackageInstalls()
                                        ) {
                                            unknownAppsLauncher.launch(
                                                Intent(
                                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                                    Uri.parse("package:${context.packageName}"),
                                                ),
                                            )
                                        } else {
                                            onBuildAndRunAndroid()
                                        }
                                    },
                                    enabled = !state.androidBuildRunning && !state.isRunning && !state.projectTerminalRunning,
                                ),
                            )
                        }
                        add(HeaderMenuItem("Command") { selectedTab = WorkspaceTab.COMMAND })
                        add(HeaderMenuItem("Project chats") { showChats = true })
                        add(HeaderMenuItem("Command palette") { showCommandPalette = true })
                        add(HeaderMenuItem("Back to Projects") { onBack() })
                    },
                    isWorking = state.isRunning,
                    // Workspace quick-switch, on the chat top bar only:
                    // Chat is the current screen, so it is not listed.
                    workspaceMenuItems = if (selectedTab == WorkspaceTab.CHAT) {
                        listOf(
                            HeaderMenuItem("Files") { selectedTab = WorkspaceTab.FILES },
                            HeaderMenuItem("Studio") { selectedTab = WorkspaceTab.STUDIO },
                            HeaderMenuItem("Browser") { selectedTab = WorkspaceTab.PREVIEW },
                            HeaderMenuItem("Command") { selectedTab = WorkspaceTab.COMMAND },
                            HeaderMenuItem("Changes") { selectedTab = WorkspaceTab.CHANGES },
                            HeaderMenuItem("Terminal") { selectedTab = WorkspaceTab.TERMINAL },
                        )
                    } else {
                        null
                    },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.runtimeRecoveryStatus != null) {
                Surface(
                    onClick = { recoveryExpanded = !recoveryExpanded },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(state.runtimeRecoveryStatus, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = if (recoveryExpanded) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (state.runtimeRecoveryCanResume) "Your task state is preserved." else "Conzyx is reconnecting without discarding the task.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                maxLines = if (recoveryExpanded) Int.MAX_VALUE else 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (state.runtimeRecoveryCanResume) {
                            Button(
                                onClick = onResumeTask,
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(8.dp),
                                // Medium: this used to read "Resume", identical
                                // to the interrupted-session banner below it.
                            ) { Text("Resume task", fontSize = 12.sp, maxLines = 1) }
                        } else {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                    }
                }
            }
            if (state.interruptedSession != null) {
                Surface(
                    onClick = { interruptedExpanded = !interruptedExpanded },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Interrupted session", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "Task: \"${if (interruptedExpanded) state.interruptedSession.initialPrompt else state.interruptedSession.initialPrompt.take(60)}\" in ${state.interruptedSession.projectTitle}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = if (interruptedExpanded) Int.MAX_VALUE else 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onResumeInterruptedSession,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            Text("Resume", fontSize = 12.sp, maxLines = 1)
                        }
                        IconButton(
                            onClick = onDismissInterruptedSession,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            if (selectedTab == WorkspaceTab.CHAT && state.changes.isNotEmpty()) {
                val added = state.changes.sumOf { it.additions }
                val deleted = state.changes.sumOf { it.deletions }
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clickable { selectedTab = WorkspaceTab.CHANGES },
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Code, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Files changed", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text("+$added", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(8.dp))
                            Text("-$deleted", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Review changes", Modifier.size(18.dp))
                        }
                        Text(
                            state.changes.take(4).joinToString(" · ") { it.path } +
                                if (state.changes.size > 4) " +${state.changes.size - 4} more" else "",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (selectedTab) {
                WorkspaceTab.CHAT -> ChatTab(
                    messages = state.messages,
                    approval = state.pendingApproval,
                    liveProcess = state.liveProcess,
                    isRunning = state.isRunning,
                    streamingMessageId = state.streamingMessageId,
                    onSend = onSend,
                    onStop = onStop,
                    onApproval = onApproval,
                    listState = chatListState,
                    taskStartedAtMillis = state.workSegmentStartedAtMillis ?: state.taskStartedAtMillis,
                    taskFinishedAtMillis = state.taskFinishedAtMillis,
                    thinkingActive = state.liveThinking,
                    agentKind = state.agentKind,
                    workspaceFiles = state.workspaceFiles,
                    pendingAttachments = state.pendingAttachments,
                    onAttach = {
                        attachmentLauncher.launch(arrayOf("*/*"))
                    },
                    onPrepareCameraPhoto = onPrepareCameraPhoto,
                    onCameraPhotoTaken = onCameraPhotoTaken,
                    sharedTextPrefill = sharedTextPrefill,
                    onSharedTextPrefillConsumed = onSharedTextPrefillConsumed,
                    requestVoiceCommands = state.requestVoiceCommands,
                    onConsumeVoiceCommandsRequest = onConsumeVoiceCommandsRequest,
                    onRemoveAttachment = onRemoveAttachment,
                    onOpenAttachment = onOpenAttachment,
                    onSaveAttachment = {
                        saveTargetAttachment = it
                        saveAttachmentLauncher.launch(it.displayName)
                    },
                    onRunInTerminal = { command ->
                        selectedTab = WorkspaceTab.TERMINAL
                        onTerminalOpened()
                        onTerminalPrepare(command)
                    },
                    executionMode = state.executionMode,
                    onSelectExecutionMode = onSelectExecutionMode,
                    onOpenModel = onOpenModel,
                    scratchpadItems = state.scratchpadItems,
                    scratchpadExpanded = state.scratchpadExpanded,
                    onToggleScratchpad = onToggleScratchpad,
                    onAddRoadmapComment = onAddRoadmapComment,
                    onApproveAndBuildRoadmap = onApproveAndBuildRoadmap,
                    onEnsureMessageRoadmap = onEnsureMessageRoadmap,
                    orchestratorSnapshot = state.orchestratorSnapshot,
                    lastTaskOutcome = state.lastTaskOutcome,
                    acknowledgedBannerEventKeys = state.acknowledgedBannerEventKeys,
                    onDismissTaskOutcome = onDismissTaskOutcome,
                    onRollbackToBaseline = onRollbackToBaseline,
                    emergencyKillSwitchActive = state.emergencyKillSwitchActive,
                    onResetEmergencyKillSwitch = onResetEmergencyKillSwitch,
                    onApprovalWithLevel = onApprovalWithLevel,
                    onOpenFileByPath = onOpenFileByPath,
                    queuedPrompts = state.queuedPrompts,
                    onCancelQueuedPrompt = { viewModel?.cancelQueuedPrompt(it) },
                    onMoveQueuedPrompt = { id, index -> viewModel?.reorderQueuedPrompt(id, index) },
                    onSendQueuedPromptNow = { viewModel?.sendQueuedPromptNow(it) },
                    onOpenCommandCenter = { selectedTab = WorkspaceTab.COMMAND },
                    onResumeInterruptedSession = onResumeInterruptedSession,
                    onOpenVoice = onOpenVoice,
                    onNewProject = onNewProject,
                    projectName = state.activeProject?.name,
                    branch = state.gitBranches.firstOrNull { it.isCurrent }?.name,
                    modelName = if (state.agentKind == AgentKind.ANTIGRAVITY) {
                        state.antigravityModel.ifBlank { state.agentKind.title }
                    } else {
                        state.provider.model
                    },
                    workflowRuns = state.gitWorkflowRuns,
                    checkpointSaved = checkpointSavedBeforeEdit,
                )
                WorkspaceTab.COMMAND -> CommandCenterScreen(
                    state = state,
                    onStop = onStop,
                    onResumeInterruptedSession = onResumeInterruptedSession,
                    onDismissInterruptedSession = onDismissInterruptedSession,
                    onCancelQueuedPrompt = { viewModel?.cancelQueuedPrompt(it) },
                    onSendQueuedPromptNow = { viewModel?.sendQueuedPromptNow(it) },
                    onOpenProject = { project -> viewModel?.openProject(project) },
                )
                WorkspaceTab.FILES -> FilesTab(
                    files = state.workspaceFiles,
                    loading = state.filesLoading,
                    filesError = state.filesError,
                    suggestedProjectRoot = state.suggestedProjectRoot,
                    onRefresh = onRefreshFiles,
                    onOpenFile = onOpenFile,
                    onUseSuggestedProjectRoot = onUseSuggestedProjectRoot,
                    onExport = {
                        exportProjectLauncher.launch("${state.activeProject?.slug ?: "project"}.zip")
                    },
                    onBindFolder = { bindFolderLauncher.launch(null) },
                    onSetProjectRootDirectory = onSetProjectRootDirectory,
                    onCreateFile = onCreateFile,
                    onCreateFolder = onCreateFolder,
                    onRenameEntry = onRenameFile,
                    onMoveEntry = onMoveEntry,
                    onDeleteEntry = onDeleteFile,
                    onDuplicateEntry = onDuplicateFile,
                    onGitStatus = onGitStatus,
                    onGitCommit = onGitCommit,
                    onGitCheckout = onGitCheckout,
                    onGitDiff = onGitDiff,
                    onGitBranchList = onGitBranchList,
                    onGitPush = onGitPush,
                    onGitPull = onGitPull,
                    onSendPrompt = onSend,
                    onOpenFileAtLine = { path, line -> onOpenFileByPath(path, line) },
                    workspaceDir = workspaceDir,
                    onGitRemoteOriginUrl = { cb -> viewModel?.gitRemoteOriginUrl(onResult = cb) },
                    resolveGitHubToken = { viewModel?.gitHubToken().orEmpty() },
                    // The connected repo is the one refreshGitStudio derived
                    // from this folder's remote origin; never another repo.
                    fallbackRepoFullName = state.gitConnectedRepo,
                    allowFileDeletion = state.allowFileDeletion,
                )
                // GitHub Studio lives here now, as a tab of this project:
                // the single entry point, fed by this project's git state.
                // Push is pre-gated by the screen itself via allowGitPush,
                // so by the time onPush fires the user has confirmed or the
                // toggle allowed it — hence confirmed=true here.
                WorkspaceTab.STUDIO -> {
                    LaunchedEffect(Unit) {
                        viewModel?.refreshGitStudio()
                        viewModel?.refreshGitHubRepositories()
                    }
                    GitHubStudioScreen(
                        statusInfo = state.gitStatusInfo,
                        onOpenDrawer = onOpenDrawer,
                        branches = state.gitBranches,
                        commits = state.gitCommits,
                        issues = state.gitIssues,
                        pullRequests = state.gitPullRequests,
                        workflowRuns = state.gitWorkflowRuns,
                        releases = state.gitReleases,
                        workflowState = state.gitWorkflowState,
                        connectedRepo = state.gitConnectedRepo,
                        rawDiffOutput = state.gitRawDiff,
                        onBack = { selectedTab = WorkspaceTab.FILES },
                        onRefresh = { viewModel?.refreshGitStudio() },
                        onStageFile = { viewModel?.gitStageFile(it) },
                        onStageAll = { viewModel?.gitStageAll() },
                        onUnstageFile = { viewModel?.gitUnstageFile(it) },
                        onUnstageAll = { viewModel?.gitUnstageAll() },
                        onDiscardFile = { viewModel?.gitDiscardFile(it) },
                        onDiscardAll = { viewModel?.gitDiscardAll() },
                        onCommit = { message, amend, signOff -> viewModel?.gitCommitDetailed(message, amend, signOff) },
                        onCreateBranch = { viewModel?.gitCreateBranch(it) },
                        onCheckoutBranch = { viewModel?.gitCheckoutBranch(it) },
                        onDeleteBranch = { viewModel?.gitDeleteBranch(it) },
                        onMergeBranch = { viewModel?.gitMergeBranch(it) },
                        onRebaseBranch = { viewModel?.gitRebaseBranch(it) },
                        onPush = { viewModel?.gitPush(confirmed = true) },
                        onPull = { viewModel?.gitPull() },
                        onResetToCommit = { hash, mode -> viewModel?.gitResetBranch(hash, mode) },
                        onCreateIssue = { title, body -> viewModel?.createGitHubIssue(title, body) },
                        onMergePullRequest = { number, method -> viewModel?.mergeGitHubPullRequest(number, method) },
                        onStartAutonomousWorkflow = { viewModel?.startAutonomousIssueWorkflow(it) },
                        allowGitPush = state.allowGitPush,
                        githubLogin = state.githubLogin,
                        githubAuthStatus = state.githubAuthStatus,
                        repositories = state.githubRepositories,
                        repositoriesLoading = state.githubRepositoriesLoading,
                        repositoriesMessage = state.githubMessage,
                        onRefreshRepositories = { viewModel?.refreshGitHubRepositories() },
                        onImportGitHubRepo = { repo, branch, linkPushes ->
                            viewModel?.cloneGitHubRepository(repo, branch, linkPushes)
                        },
                        onFetchRepoBranches = { repo -> viewModel?.gitHubRepoBranches(repo) ?: emptyList() },
                        onFetchRepoPreview = { repo, branch -> viewModel?.gitHubRepoImportPreview(repo, branch) },
                        checkpoints = state.gitCheckpoints,
                        onRestoreCheckpoint = { viewModel?.restoreGitCheckpoint(it) },
                        onCreateCheckpoint = { viewModel?.createWorkspaceCheckpoint(it) },
                        prStats = state.gitPrStats,
                        onOpenUrl = { url ->
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        },
                    )
                }
                WorkspaceTab.TERMINAL -> TerminalScreen(
                    lines = state.projectTerminalLines,
                    isRunning = state.projectTerminalRunning,
                    onOpenDrawer = onOpenDrawer,
                    onRun = onTerminalRun,
                    onInput = onTerminalInput,
                    onInterrupt = onTerminalInterrupt,
                    onClear = onTerminalClear,
                    onToggleTheme = { viewModel?.toggleTheme() },
                    themeMode = state.themeMode,
                    title = "Terminal",
                    subtitle = state.activeProject?.let { project ->
                        val branch = state.gitStatusInfo.currentBranch.takeIf {
                            state.gitStatusInfo.isGitRepo && it.isNotBlank()
                        }
                        val path = "~" + state.projectTerminalCwd.removePrefix("/workspace")
                        if (branch != null) "${project.slug}@$branch — $path" else "${project.slug} — $path"
                    } ?: "${state.projectTerminalCwd} · ${RuntimeInstaller.GUEST_OS_LABEL} · Conzyx ${BuildConfig.VERSION_NAME}",
                    liveOutput = state.projectTerminalLiveOutput,
                    currentCommand = state.projectTerminalCommand,
                    commandDraft = state.projectTerminalDraft,
                    onCommandDraftConsumed = onTerminalDraftConsumed,
                    promptPath = state.projectTerminalCwd,
                    onStop = onTerminalStop,
                    showThemeAction = true,
                    showQuickCommands = false,
                    compactHeader = true,
                    sessions = state.terminalSessions,
                    activeSessionId = state.activeTerminalSessionId,
                    onSelectSession = onSelectTerminalSession,
                    onNewSession = onNewTerminalSession,
                    onCloseSession = onCloseTerminalSession,
                    runningSinceMillis = state.projectTerminalStartedAtMillis,
                    onShareLogToChat = viewModel?.let { { log -> it.shareTerminalLogToChat(log) } },
                    projectScoped = true,
                )
                WorkspaceTab.CHANGES -> ChangesTab(
                    state.changes,
                    onUndoChanges,
                    onKeepChanges,
                    onUndoFileChange,
                    onKeepFileChange,
                    onOpenFile = onOpenFile,
                    checkpoints = viewModel?.listWorkspaceCheckpoints() ?: emptyList(),
                    onCreateCheckpoint = { label -> viewModel?.createWorkspaceCheckpoint(label) },
                    onRollbackCheckpoint = { id -> viewModel?.rollbackWorkspaceCheckpoint(id) ?: false },
                    onDeleteCheckpoint = { id -> viewModel?.deleteWorkspaceCheckpoint(id) ?: false },
                )
                WorkspaceTab.PREVIEW -> PreviewTab(
                    ready = state.previewReady,
                    url = state.previewUrl,
                    detectedPorts = detectedPorts,
                    onScanPorts = onScanPorts,
                    onAttachVisualInspection = onAttachVisualInspection,
                    projectRoot = workspaceDir ?: state.activeProject?.let { viewModel?.projectWorkspaceRoot(it) },
                    visualConsoleLogs = viewModel?.visualConsoleLogs?.collectAsStateWithLifecycle()?.value ?: emptyList(),
                    visualNetworkLogs = viewModel?.visualNetworkLogs?.collectAsStateWithLifecycle()?.value ?: emptyList(),
                    inspectedDomElement = viewModel?.inspectedDomElement?.collectAsStateWithLifecycle()?.value,
                    detectedPortInfos = viewModel?.detectedPortInfos?.collectAsStateWithLifecycle()?.value ?: emptyList(),
                    visualSnapshots = viewModel?.visualSnapshots?.collectAsStateWithLifecycle()?.value ?: emptyList(),
                    visualComparisonPair = viewModel?.visualComparisonPair?.collectAsStateWithLifecycle()?.value,
                    activeViewportPreset = viewModel?.activeViewportPreset?.collectAsStateWithLifecycle()?.value ?: com.codeair.mhe.visual.ViewportPreset.RESPONSIVE,
                    onRecordConsoleLog = { viewModel?.recordVisualConsoleLog(it) },
                    onRecordNetworkLog = { viewModel?.recordVisualNetworkLog(it) },
                    onSetInspectedDomElement = { viewModel?.setInspectedDomElement(it) },
                    onClearVisualLogs = { viewModel?.clearVisualLogs() },
                    onSetViewportPreset = { viewModel?.setViewportPreset(it) },
                    onSaveVisualSnapshot = { bmp, title, u, cb -> viewModel?.saveVisualSnapshot(bmp, title, u, cb) },
                    onSetBaselineSnapshot = { viewModel?.setBaselineComparisonSnapshot(it) },
                    onSetComparisonSnapshot = { viewModel?.setAfterComparisonSnapshot(it) },
                    onDispatchAiVisualBugReport = { u, notes, snap, cb -> viewModel?.dispatchAiVisualBugReport(u, notes, snap, cb) },
                    onRequestSwitchToChat = { selectedTab = WorkspaceTab.CHAT },
                    agentDrive = viewModel?.agentBrowserDrive?.collectAsStateWithLifecycle()?.value,
                    focusAttachedTabTick = focusAttachedTabTick,
                    onTakeOverBrowserTab = { viewModel?.takeOverBrowserTab() },
                    // Meta Automation login flow: navigate once to the login
                    // page, then clear the request.
                    openUrlRequest = metaAutomationUrlRequest,
                    onOpenUrlRequestConsumed = onOpenUrlRequestConsumed,
                )
                }
                // CDP live entry (Phase A): floating button at the top of the
                // tab content while the agent drives a browser tab. Tap jumps
                // straight to the live tab. Hidden on PREVIEW itself, where
                // the attached tab is already showing.
                if (agentDrive != null && selectedTab != WorkspaceTab.PREVIEW) {
                    Surface(
                        onClick = openLiveBrowserTab,
                        modifier = Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 12.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shadowElevation = 6.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Default.Language,
                                contentDescription = "Live browser",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Box(
                                Modifier.align(Alignment.TopEnd).padding(top = 9.dp, end = 9.dp).size(8.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class WorkspaceCommand(val title: String, val keywords: String) {
    CHAT("Go to Chat", "chat conversation agent"),
    FILES("Go to Files", "files explorer project"),
    TERMINAL("Open Terminal", "terminal shell command"),
    CHANGES("Review Changes", "changes diff undo keep"),
    PREVIEW("Open Preview", "preview browser localhost"),
    REFRESH_FILES("Refresh Project Files", "refresh files reload"),
    BIND_FOLDER("Bind Folder from Device", "open folder bind directory storage import external"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkspaceCommandPalette(
    onDismiss: () -> Unit,
    onSelect: (WorkspaceCommand) -> Unit,
    files: List<WorkspaceEntry> = emptyList(),
    skills: List<SkillInfo> = emptyList(),
    onOpenFile: (String) -> Unit = {},
    onOpenSkill: () -> Unit = {},
    onSaveCheckpoint: () -> Unit = {},
    onOpenCheckpoints: () -> Unit = {},
    onOpenWorkflows: () -> Unit = {},
    projectName: String? = null,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val normalized = query.trim().lowercase()
    // One flat list so arrow keys + Enter work across files, actions,
    // skills and screens alike.
    val rows = remember(normalized, files, skills) {
        buildList {
            files.filter { !it.isDirectory && (normalized.isBlank() || it.path.lowercase().contains(normalized)) }
                .take(8)
                .forEach { file ->
                    add(PaletteRow("file_${file.path}", file.name, file.path, "File") { onOpenFile(file.path) })
                }
            WorkspaceCommand.entries.filter { command ->
                normalized.isBlank() ||
                    command.title.lowercase().contains(normalized) ||
                    command.keywords.contains(normalized)
            }.forEach { command ->
                add(PaletteRow("cmd_${command.name}", command.title, "Workspace screen", "Screen") { onSelect(command) })
            }
            if (normalized.isBlank() || "open checkpoints".contains(normalized) || "checkpoint".contains(normalized)) {
                add(PaletteRow("act_checkpoints", "Open Checkpoints", "${projectName ?: "Project"} project", "Action") { onOpenCheckpoints() })
            }
            if (normalized.isBlank() || "save a checkpoint now".contains(normalized) || "checkpoint".contains(normalized)) {
                add(PaletteRow("act_checkpoint", "Save a checkpoint now", "Snapshot of the current project", "Action") { onSaveCheckpoint() })
            }
            if (normalized.isBlank() || "check github workflows".contains(normalized) || "workflow".contains(normalized)) {
                add(PaletteRow("act_workflows", "Check GitHub workflows", "Open GitHub Studio", "Action") { onOpenWorkflows() })
            }
            if (normalized.isNotBlank()) {
                skills.filter {
                    it.name.lowercase().contains(normalized) || it.description.lowercase().contains(normalized)
                }.take(5).forEach { skill ->
                    add(PaletteRow("skill_${skill.name}", "${skill.name} skill", "Skill, installed", "Skill") { onOpenSkill() })
                }
            }
        }
    }
    var selectedIndex by remember { mutableStateOf(0) }
    LaunchedEffect(rows) { selectedIndex = 0 }
    fun activate(index: Int) {
        rows.getOrNull(index)?.let { row ->
            onDismiss()
            row.run()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 260.dp, max = 520.dp)
                .padding(horizontal = 18.dp)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown || rows.isEmpty()) return@onPreviewKeyEvent false
                    when (event.key) {
                        InputKey.DirectionDown -> {
                            selectedIndex = (selectedIndex + 1) % rows.size
                            true
                        }
                        InputKey.DirectionUp -> {
                            selectedIndex = (selectedIndex - 1 + rows.size) % rows.size
                            true
                        }
                        InputKey.Enter -> {
                            activate(selectedIndex)
                            true
                        }
                        else -> false
                    }
                },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Quick open", style = MaterialTheme.typography.headlineSmall, maxLines = 1, softWrap = false)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Text(
                        "Ctrl K",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Text(
                "Jump between engineering tools without leaving the workspace.",
                Modifier.padding(top = 3.dp, bottom = 12.dp),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search files, actions, skills, screens") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            )
            Spacer(Modifier.height(10.dp))
            if (rows.isEmpty()) {
                Text(
                    "No files, actions or skills match \"$query\".",
                    Modifier.padding(vertical = 18.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    // Crashlytics hardening: same as CommandPalette, cap the
                    // list itself so it can never see infinite constraints,
                    // independent of the sheet Column's heightIn cap.
                    modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).weight(1f, fill = false),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(rows, key = { _, row -> row.key }) { index, row ->
                        val selected = index == selectedIndex
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activate(index) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                MaterialTheme.colorScheme.outline,
                            ),
                        ) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        row.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        row.subtitle,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.padding(start = 6.dp),
                                ) {
                                    Text(
                                        row.kind,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                if (selected) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.padding(start = 6.dp),
                                    ) {
                                        Text(
                                            "Enter",
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurface,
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
            Text(
                "Type to jump to any file, action, skill or screen. Arrow keys move, Enter opens.",
                Modifier.padding(vertical = 10.dp),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private data class PaletteRow(
    val key: String,
    val title: String,
    val subtitle: String,
    val kind: String,
    val run: () -> Unit,
)

@Composable
private fun ChatSwitcherDialog(
    chats: List<ProjectChat>,
    activeChatId: String?,
    switchingEnabled: Boolean,
    onDismiss: () -> Unit,
    onCreate: () -> Unit,
    onSwitch: (String) -> Unit,
    onRename: (String, String) -> Unit = { _, _ -> },
    onDelete: (String) -> Unit = {},
    allowCreate: Boolean = true,
) {
    var renamingChatId by rememberSaveable { mutableStateOf<String?>(null) }
    var renameTitle by rememberSaveable { mutableStateOf("") }
    var deletingChatId by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Project chats") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (allowCreate) {
                    Button(onClick = onCreate, enabled = true, modifier = Modifier.fillMaxWidth(), colors = pocketCtaColors()) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(8.dp))
                        Text("New chat")
                    }
                }
                if (!switchingEnabled) {
                    Text("New conversations can be created now. Switch to them after the running task finishes.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Medium: no empty state — zero chats used to show only the
                // "New chat" button with no explanation.
                if (chats.isEmpty()) {
                    Text("No chats yet. Tap New chat to start your first conversation.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(chats, key = { it.id }) { chat ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable(enabled = switchingEnabled) { onSwitch(chat.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (chat.id == activeChatId) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(chat.title, fontWeight = if (chat.id == activeChatId) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (chat.id == activeChatId) "Current chat" else "Saved conversation",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (allowCreate && switchingEnabled) {
                                    IconButton(
                                        onClick = {
                                            renamingChatId = chat.id
                                            renameTitle = chat.title
                                        },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Rename chat", modifier = Modifier.size(16.dp))
                                    }
                                    if (chats.size > 1) {
                                        IconButton(
                                            onClick = {
                                                deletingChatId = chat.id
                                            },
                                            modifier = Modifier.size(48.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete chat",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                                if (chat.id == activeChatId) {
                                    Icon(Icons.Default.Check, "Current", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )

    if (renamingChatId != null) {
        AlertDialog(
            onDismissRequest = { renamingChatId = null },
            title = { Text("Rename chat") },
            text = {
                OutlinedTextField(
                    value = renameTitle,
                    onValueChange = { renameTitle = it },
                    label = { Text("Chat title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        renamingChatId?.let { id -> onRename(id, renameTitle) }
                        renamingChatId = null
                    },
                    enabled = renameTitle.isNotBlank(),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingChatId = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (deletingChatId != null) {
        AlertDialog(
            onDismissRequest = { deletingChatId = null },
            title = { Text("Delete this chat?") },
            text = { Text("All messages and roadmap progress in this conversation will be permanently deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingChatId?.let { id -> onDelete(id) }
                        deletingChatId = null
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingChatId = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun FilesTab(
    files: List<WorkspaceEntry>,
    loading: Boolean,
    filesError: String? = null,
    suggestedProjectRoot: String?,
    onRefresh: () -> Unit,
    onOpenFile: (WorkspaceEntry) -> Unit,
    onUseSuggestedProjectRoot: () -> Unit,
    onExport: () -> Unit,
    onBindFolder: () -> Unit = {},
    onSetProjectRootDirectory: (String) -> Unit = {},
    onCreateFile: (String) -> Unit = {},
    onCreateFolder: (String) -> Unit = {},
    onRenameEntry: (String, String) -> Unit = { _, _ -> },
    onMoveEntry: (String, String) -> Unit = { _, _ -> },
    onDeleteEntry: (String) -> Unit = {},
    onDuplicateEntry: (String) -> Unit = {},
    onGitStatus: ((String) -> Unit) -> Unit = {},
    onGitCommit: (String, (Boolean, String) -> Unit) -> Unit = { _, _ -> },
    onGitCheckout: (String, Boolean, (Boolean, String) -> Unit) -> Unit = { _, _, _ -> },
    onGitDiff: ((String) -> Unit) -> Unit = {},
    onGitBranchList: ((List<String>) -> Unit) -> Unit = {},
    onGitPush: (confirmed: Boolean, onResult: (Boolean, String) -> Unit) -> Unit = { _, _ -> },
    onGitPull: (((Boolean, String) -> Unit) -> Unit) = {},
    onSendPrompt: (String) -> Unit = {},
    onOpenFileAtLine: (String, Int) -> Unit = { _, _ -> },
    workspaceDir: java.io.File? = null,
    onGitRemoteOriginUrl: ((String?) -> Unit) -> Unit = {},
    // Blocking `gh auth token` call — invoked only inside LaunchedEffect on Dispatchers.IO.
    resolveGitHubToken: () -> String = { "" },
    fallbackRepoFullName: String? = null,
    allowFileDeletion: Boolean = false,
) {
    var expandedDirectories by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var fileQuery by rememberSaveable { mutableStateOf("") }
    var showCreateFileDialog by rememberSaveable { mutableStateOf(false) }
    var showCreateFolderDialog by rememberSaveable { mutableStateOf(false) }
    var showGitDialog by rememberSaveable { mutableStateOf(false) }
    var showGitHubIssues by rememberSaveable { mutableStateOf(false) }
    var targetParentDir by rememberSaveable { mutableStateOf<String?>(null) }
    var entryToRename by remember { mutableStateOf<WorkspaceEntry?>(null) }
    var entryToMove by remember { mutableStateOf<WorkspaceEntry?>(null) }
    var entryToDelete by remember { mutableStateOf<WorkspaceEntry?>(null) }
    // GitHub Issues sheet inputs, resolved when the sheet opens: the
    // project's remote (via `git config --get remote.origin.url`, falling
    // back to the connected repo) and the `gh auth token` ("" when GitHub
    // is not signed in — public repos still load).
    var issuesRepoFullName by remember { mutableStateOf("") }
    var issuesToken by remember { mutableStateOf("") }
    LaunchedEffect(showGitHubIssues) {
        if (!showGitHubIssues) return@LaunchedEffect
        issuesToken = withContext(Dispatchers.IO) { resolveGitHubToken() }
        onGitRemoteOriginUrl { url ->
            issuesRepoFullName = url?.let { repoFullNameFromRemoteUrl(it) } ?: fallbackRepoFullName.orEmpty()
        }
    }
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    LaunchedEffect(files.map { it.path }) {
        val directories = files.asSequence().filter { it.isDirectory }.map { it.path }.toSet()
        expandedDirectories = expandedDirectories.filter { it in directories }
    }
    val expandedSet = expandedDirectories.toSet()
    val normalizedQuery = fileQuery.trim().lowercase()
    val visibleFiles = if (normalizedQuery.isBlank()) {
        files.filter { entry ->
            val segments = entry.path.split('/')
            segments.size == 1 || (1 until segments.size).all { depth ->
                segments.take(depth).joinToString("/") in expandedSet
            }
        }
    } else {
        files.filter { entry ->
            !entry.isDirectory && entry.path.lowercase().contains(normalizedQuery)
        }
    }
    val directChildCounts = files.filter { candidate ->
        candidate.path.contains('/')
    }.groupingBy { candidate -> candidate.path.substringBeforeLast('/') }.eachCount()

    // Content search runs alongside the path filter, on the same
    // GlobalSearchEngine GlobalSearchDialog uses, off the UI thread.
    var useRegexSearch by rememberSaveable { mutableStateOf(false) }
    var contentSearch by remember { mutableStateOf<SearchResult?>(null) }
    var contentSearching by remember { mutableStateOf(false) }
    LaunchedEffect(normalizedQuery, useRegexSearch, workspaceDir) {
        if (normalizedQuery.isBlank() || workspaceDir == null) {
            contentSearch = null
            contentSearching = false
            return@LaunchedEffect
        }
        contentSearching = true
        contentSearch = withContext(Dispatchers.IO) {
            GlobalSearchEngine.search(workspaceDir, normalizedQuery, isRegex = useRegexSearch)
        }
        contentSearching = false
    }
    // Content matches grouped by file, excluding files the path filter
    // already shows above so no file is listed twice.
    val contentFiles = (contentSearch?.matches.orEmpty())
        .groupBy { it.filePath }
        .filterKeys { path -> visibleFiles.none { it.path == path } }

    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                ),
            ) {
                // Single header row: title left, all actions right on
                // the same row. The icon cluster scrolls only if it
                // overflows the remaining width on narrow phones; the
                // cap keeps room for the title.
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Files",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Row(
                        modifier = Modifier.widthIn(max = 250.dp).horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { targetParentDir = null; showCreateFileDialog = true }) {
                            Icon(Icons.Default.Add, "New file")
                        }
                        IconButton(onClick = { targetParentDir = null; showCreateFolderDialog = true }) {
                            Icon(Icons.Default.Folder, "New folder")
                        }
                        if (expandedDirectories.isNotEmpty()) {
                            TextButton(onClick = { expandedDirectories = emptyList() }) {
                                Icon(Icons.Default.KeyboardArrowUp, null, Modifier.size(17.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Collapse all", fontSize = 11.sp)
                            }
                        }
                        IconButton(onClick = onBindFolder) { Icon(Icons.Default.Folder, "Bind folder from device") }
                        if (!loading && files.any { !it.isDirectory }) {
                            IconButton(onClick = onExport) { Icon(Icons.Default.Download, "Export project as ZIP") }
                        }
                        IconButton(onClick = { showGitDialog = true }) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_git_logo),
                                contentDescription = "Git operations",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (loading) {
                            CircularProgressIndicator(Modifier.padding(12.dp).size(20.dp), strokeWidth = 2.dp)
                        } else {
                            IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, "Refresh files") }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            // §6.7: the real match count for the filter — path matches
            // plus content matches in files the path filter hid.
            val found = if (fileQuery.isNotBlank()) visibleFiles.size + contentFiles.size else 0
            OutlinedTextField(
                value = fileQuery,
                onValueChange = { fileQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Filter files, try workflow") },
                placeholder = { Text("Search by path, filename, or contents") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { useRegexSearch = !useRegexSearch }) {
                            Text(
                                "Regex",
                                fontSize = 11.sp,
                                color = if (useRegexSearch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (fileQuery.isNotEmpty()) {
                            TextButton(onClick = { fileQuery = "" }) { Text("Clear") }
                        }
                        if (fileQuery.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    "$found found",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                },
            )
        }
        if (suggestedProjectRoot != null) {
            item(key = "suggested-project-root") {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Project folder detected", fontWeight = FontWeight.Bold)
                        Text(
                            "Use $suggestedProjectRoot as the project root so Chat, Terminal, Changes, and Preview all run from the same folder.",
                            fontSize = 13.sp,
                        )
                        Button(onClick = onUseSuggestedProjectRoot, modifier = Modifier.fillMaxWidth()) {
                            Text("Use $suggestedProjectRoot as project root")
                        }
                    }
                }
            }
        }
        if (!loading && filesError != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.error)
                        Text("Could not load project files", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            filesError,
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = onRefresh, shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
            }
        }
        if (!loading && files.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(36.dp), tint = PocketOrange)
                        Text("No files in workspace yet", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "Ask the agent to create files, or open and bind an existing project folder from your phone storage.",
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onBindFolder,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open / Bind folder from device")
                        }
                    }
                }
            }
        } else if (!loading && normalizedQuery.isNotBlank() && visibleFiles.isEmpty() && contentFiles.isEmpty() && !contentSearching) {
            item { EmptyState(Icons.Default.Search, "No matching files", "Try a different filename, path, or search term.") }
        }
        if (!loading && normalizedQuery.isNotBlank() && visibleFiles.isNotEmpty()) {
            item(key = "file-search-count") {
                val label = visibleFiles.size.toString() + " matching file" + if (visibleFiles.size == 1) "" else "s"
                Text(
                    label,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (!loading && normalizedQuery.isNotBlank() && contentSearching) {
            item(key = "content-searching") {
                Text(
                    "Searching file contents…",
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (!loading && normalizedQuery.isNotBlank() && contentFiles.isNotEmpty()) {
            item(key = "content-search-header") {
                val shownMatches = contentFiles.values.sumOf { it.size }
                Text(
                    "$shownMatches content match" + (if (shownMatches == 1) "" else "es") + " in ${contentFiles.size} file" + (if (contentFiles.size == 1) "" else "s"),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(contentFiles.entries.toList(), key = { entry -> "content:${entry.key}" }) { (path, matches) ->
                val first = matches.first()
                val entry = files.firstOrNull { it.path == path }
                    ?: WorkspaceEntry(path = path, name = path.substringAfterLast('/'), isDirectory = false, depth = path.count { it == '/' })
                Row(
                    Modifier.fillMaxWidth().clickable { onOpenFileAtLine(path, first.lineNumber) }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Description, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(entry.name, color = MaterialTheme.colorScheme.primary)
                        Text(
                            "Line ${first.lineNumber}: ${first.lineContent}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (matches.size > 1) {
                        Spacer(Modifier.width(8.dp))
                        Text("+${matches.size - 1} more", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), modifier = Modifier.padding(start = 42.dp))
            }
        }
        items(visibleFiles, key = { it.path }) { entry ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (entry.isDirectory) {
                            expandedDirectories = if (entry.path in expandedSet) {
                                expandedDirectories.filterNot { it == entry.path || it.startsWith("${entry.path}/") }
                            } else {
                                expandedDirectories + entry.path
                            }
                        } else {
                            onOpenFile(entry)
                        }
                    }
                    .padding(start = (entry.depth * 20).dp)
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (entry.isDirectory) {
                    Icon(
                        if (entry.path in expandedSet) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        if (entry.path in expandedSet) "Collapse folder" else "Expand folder",
                        Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Icon(
                    if (entry.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                    null,
                    tint = if (entry.isDirectory) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(11.dp))
                Text(
                    if (entry.isDirectory) "${entry.name} (${directChildCounts[entry.path] ?: 0})" else entry.name,
                    Modifier.weight(1f),
                    color = if (!entry.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                if (entry.isDirectory) {
                    IconButton(
                        onClick = { onSetProjectRootDirectory(entry.path) },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = "Set as working directory",
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        )
                    }
                }
                if (!entry.isDirectory) {
                    Spacer(Modifier.width(8.dp))
                    Text(formatFileSize(entry.sizeBytes), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FileEntryContextMenu(
                    entry = entry,
                    onNewFileInDir = { dir ->
                        targetParentDir = dir
                        showCreateFileDialog = true
                    },
                    onNewFolderInDir = { dir ->
                        targetParentDir = dir
                        showCreateFolderDialog = true
                    },
                    onRename = { entryToRename = it },
                    onMove = { entryToMove = it },
                    onDuplicate = { onDuplicateEntry(it.path) },
                    // Prompt semantics: toggle on deletes immediately; toggle
                    // off shows the DeleteEntryDialog confirmation below,
                    // which is the prompt the toggle requires. No second prompt.
                    onDelete = { if (allowFileDeletion) onDeleteEntry(it.path) else entryToDelete = it },
                    onCopyPath = { path ->
                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(path))
                    },
                )
            }
            if (!entry.isDirectory) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), modifier = Modifier.padding(start = (entry.depth * 20 + 42).dp))
            }
        }
    }

    if (showCreateFileDialog) {
        CreateFileDialog(
            parentDirectory = targetParentDir,
            onDismiss = { showCreateFileDialog = false },
            onConfirm = { fullPath ->
                showCreateFileDialog = false
                onCreateFile(fullPath)
            },
        )
    }

    if (showCreateFolderDialog) {
        CreateFolderDialog(
            parentDirectory = targetParentDir,
            onDismiss = { showCreateFolderDialog = false },
            onConfirm = { fullPath ->
                showCreateFolderDialog = false
                onCreateFolder(fullPath)
            },
        )
    }

    entryToRename?.let { entry ->
        RenameEntryDialog(
            entry = entry,
            onDismiss = { entryToRename = null },
            onConfirm = { newRelativePath ->
                entryToRename = null
                onRenameEntry(entry.path, newRelativePath)
            },
        )
    }

    entryToMove?.let { entry ->
        // "Move to" picker rows: the real directories sharing the entry's
        // parent, excluding the entry itself and its descendants, so a
        // folder can never be moved into itself.
        val entryPath = entry.path.trim('/')
        val parent = entryPath.substringBeforeLast('/', "")
        val siblingFolders = files.filter { it.isDirectory }
            .map { it.path.trim('/') }
            .filter { it.substringBeforeLast('/', "") == parent }
            .filter { !entry.isDirectory || (it != entryPath && !it.startsWith("$entryPath/")) }
            .distinct()
            .sorted()
        MoveEntryDialog(
            entry = entry,
            siblingFolders = siblingFolders,
            onDismiss = { entryToMove = null },
            onConfirm = { targetPath, newName ->
                entryToMove = null
                // Target is a folder; the new name is the final segment.
                val folder = targetPath.trim('/').trim()
                val finalPath = if (folder.isEmpty()) newName else "$folder/$newName"
                onMoveEntry(entry.path, finalPath)
            },
        )
    }

    entryToDelete?.let { entry ->
        DeleteEntryDialog(
            entry = entry,
            onDismiss = { entryToDelete = null },
            onConfirm = {
                entryToDelete = null
                onDeleteEntry(entry.path)
            },
        )
    }

    if (showGitDialog) {
        GitOperationsDialog(
            onDismiss = { showGitDialog = false },
            onStatus = onGitStatus,
            onCommit = onGitCommit,
            onCheckout = onGitCheckout,
            onDiff = onGitDiff,
            onBranchList = onGitBranchList,
            onPush = onGitPush,
            onPull = onGitPull,
            onOpenIssues = {
                showGitDialog = false
                showGitHubIssues = true
            },
        )
    }

    if (showGitHubIssues) {
        GitHubIssuesBottomSheet(
            repoFullName = issuesRepoFullName,
            token = issuesToken,
            onDismiss = { showGitHubIssues = false },
            onSolveWithAI = { issuePrompt ->
                showGitHubIssues = false
                onSendPrompt(issuePrompt)
            },
        )
    }
}

/** Chat sub-screens: the message list stays one job (chat); the plan,
 * the live run and a pending approval each get their own screen, reached
 * from a short row in the chat. Mirrors AgentSubScreen. */
internal enum class ChatSubScreen { CHAT, PLAN, RUN, APPROVALS }

/** Parent sub-screen for back navigation (null = chat). */
internal fun chatSubScreenParent(sub: ChatSubScreen): ChatSubScreen? = when (sub) {
    ChatSubScreen.CHAT -> null
    else -> ChatSubScreen.CHAT
}

/** Back bar for a chat sub-screen: back arrow + short title. */
@Composable
private fun ChatSubScreenBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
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

/** One-line row that opens a chat sub-screen: title + subtitle + chevron. */
@Composable
private fun ChatNavRow(title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(AstryxRadiusContainer),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Phase 5: the real status screen "show status" opens — current task and session state. */
@Composable
private fun VoiceStatusDialog(
    agentKind: AgentKind,
    isRunning: Boolean,
    thinkingActive: Boolean,
    orchestratorSnapshot: com.codeair.mhe.session.OrchestratorSnapshot?,
    lastTaskOutcome: TaskOutcome?,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Status") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Agent: ${agentKind.title}")
                Text(
                    "Task: " + when {
                        isRunning && thinkingActive -> "Running — thinking"
                        isRunning -> "Running"
                        else -> "No task running"
                    }
                )
                val snapshot = orchestratorSnapshot
                if (snapshot != null) {
                    Text("Step: ${snapshot.state.name} (${snapshot.currentIteration}/${snapshot.maxIterations})")
                    snapshot.currentTaskGoal?.let { Text("Goal: $it") }
                    snapshot.planSteps.getOrNull(snapshot.currentStepIndex)?.let { Text("Current step: $it") }
                    snapshot.failureSummary?.let { Text("Last failure: $it") }
                    if (snapshot.pendingApproval != null) Text("Waiting for your approval")
                    if (snapshot.isPaused) Text("Paused")
                }
                lastTaskOutcome?.let { Text("Last outcome: ${it.title} — ${it.state.name}") }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun ChatTab(
    messages: List<ChatMessage>,
    approval: ToolRequest?,
    liveProcess: List<ActivityItem>,
    isRunning: Boolean,
    streamingMessageId: String?,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onApproval: (Boolean) -> Unit,
    listState: LazyListState,
    taskStartedAtMillis: Long?,
    taskFinishedAtMillis: Long?,
    thinkingActive: Boolean,
    agentKind: AgentKind,
    workspaceFiles: List<WorkspaceEntry>,
    pendingAttachments: List<ChatAttachment>,
    onAttach: () -> Unit,
    // P2b: camera capture (see WorkspaceScreen for the contract).
    onPrepareCameraPhoto: () -> Uri? = { null },
    onCameraPhotoTaken: (Uri, Boolean) -> Unit = { _, _ -> },
    // P2c: text shared from another app, prefilled into the composer once.
    sharedTextPrefill: String? = null,
    onSharedTextPrefillConsumed: () -> Unit = {},
    // Settings → Integrations voice row: open the commands list once.
    requestVoiceCommands: Boolean = false,
    onConsumeVoiceCommandsRequest: () -> Unit = {},
    onRemoveAttachment: (String) -> Unit,
    onOpenAttachment: (ChatAttachment) -> Unit,
    onSaveAttachment: (ChatAttachment) -> Unit = {},
    onRunInTerminal: (String) -> Unit,
    onOpenFileByPath: (String, Int?) -> Unit = { _, _ -> },
    readOnly: Boolean = false,
    readOnlyBlocked: Boolean = false,
    onContinueHere: () -> Unit = {},
    executionMode: ExecutionMode = ExecutionMode.UNIFIED,
    onSelectExecutionMode: (ExecutionMode) -> Unit = {},
    onOpenModel: () -> Unit = {},
    scratchpadItems: List<ScratchpadItem> = emptyList(),
    scratchpadExpanded: Boolean = false,
    onToggleScratchpad: () -> Unit = {},
    onAddRoadmapComment: (roadmapId: String, text: String, stepId: String?) -> Unit = { _, _, _ -> },
    onApproveAndBuildRoadmap: (roadmap: ActiveRoadmap, additionalInstructions: String?) -> Unit = { _, _ -> },
    onEnsureMessageRoadmap: (String) -> Unit = {},
    orchestratorSnapshot: com.codeair.mhe.session.OrchestratorSnapshot? = null,
    lastTaskOutcome: TaskOutcome? = null,
    acknowledgedBannerEventKeys: Set<String> = emptySet(),
    onDismissTaskOutcome: () -> Unit = {},
    onRollbackToBaseline: () -> Unit = {},
    emergencyKillSwitchActive: Boolean = false,
    onResetEmergencyKillSwitch: () -> Unit = {},
    onApprovalWithLevel: (com.codeair.mhe.security.PermissionLevel, Boolean) -> Unit = { _, _ -> },
    // P1 prompt queue (2026-11-11): the prompts waiting under the running
    // task in this chat. Defaults keep the read-only ChatTab call site
    // working untouched.
    queuedPrompts: List<QueuedPrompt> = emptyList(),
    onCancelQueuedPrompt: (String) -> Unit = {},
    onMoveQueuedPrompt: (String, Int) -> Unit = { _, _ -> },
    onSendQueuedPromptNow: (String) -> Unit = {},
    // Phase 5: voice commands (see VoiceCommandParser) need the same
    // navigation + resume actions the command center tab already has.
    onOpenCommandCenter: () -> Unit = {},
    onResumeInterruptedSession: () -> Unit = {},
    onOpenVoice: () -> Unit = {},
    onNewProject: () -> Unit = {},
    // Gap fix (home 1.9/1.14): real project, branch and model for the
    // new-chat mode explanation; real workflow runs and the checkpoint
    // flag for the live-trace summary rows.
    projectName: String? = null,
    branch: String? = null,
    modelName: String = "",
    workflowRuns: List<com.codeair.mhe.network.GitHubWorkflowRun> = emptyList(),
    checkpointSaved: Boolean = false,
) {
    val view = LocalView.current
    // Keep the screen on while the selected agent is working in this chat. Released automatically
    // when the task finishes or the user leaves the chat tab.
    DisposableEffect(isRunning) {
        view.keepScreenOn = isRunning
        onDispose { view.keepScreenOn = false }
    }
    var prompt by rememberSaveable { mutableStateOf("") }

    // P2c: text shared from another app lands in the composer.
    LaunchedEffect(sharedTextPrefill) {
        val prefill = sharedTextPrefill
        if (!prefill.isNullOrBlank()) {
            prompt = if (prompt.isBlank()) prefill else "$prompt\n$prefill"
            onSharedTextPrefillConsumed()
        }
    }
    var inputFocused by remember { mutableStateOf(false) }
    var inputLineCount by remember { mutableStateOf(1) }
    var inputSectionHeight by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    var showWorkspaceControls by rememberSaveable { mutableStateOf(false) }
    var toolsOpen by rememberSaveable { mutableStateOf(false) }
    var toolsMenuHeightPx by remember { mutableStateOf(0) }
    val plusRotation by animateFloatAsState(
        targetValue = if (toolsOpen) 45f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tools_toggle_rotation",
    )
    var showYouTubeDialog by rememberSaveable { mutableStateOf(false) }
    // Phase 5: voice commands — the new six-command Voice screen opens
    // instead of the old four-phrase dialog.
    LaunchedEffect(requestVoiceCommands) {
        if (requestVoiceCommands) {
            onOpenVoice()
            onConsumeVoiceCommandsRequest()
        }
    }
    var showVoiceStatus by rememberSaveable { mutableStateOf(false) }
    var mentionQuery by remember { mutableStateOf<String?>(null) }
    var activeCommentTarget by remember { mutableStateOf<Triple<String, String?, String>?>(null) }
    val chatScope = rememberCoroutineScope()

    if (showYouTubeDialog) {
        YouTubeVideoDialog(
            initialUrl = if (YouTubeUrlValidator.isValid(prompt)) prompt.trim() else "",
            onDismiss = { showYouTubeDialog = false },
            onAnalyze = { videoInfo, userQuery, focusMode ->
                val videoPrompt = YouTubeUrlValidator.buildGeminiVideoPrompt(
                    info = videoInfo,
                    userQuery = userQuery,
                    focusMode = focusMode,
                )
                onSend(videoPrompt)
                prompt = ""
            },
        )
    }

    if (showVoiceStatus) {
        VoiceStatusDialog(
            agentKind = agentKind,
            isRunning = isRunning,
            thinkingActive = thinkingActive,
            orchestratorSnapshot = orchestratorSnapshot,
            lastTaskOutcome = lastTaskOutcome,
            onDismiss = { showVoiceStatus = false },
        )
    }

    activeCommentTarget?.let { (roadmapId, stepId, stepTitle) ->
        AddRoadmapCommentDialog(
            stepTitle = stepTitle.takeIf(String::isNotBlank),
            onDismiss = { activeCommentTarget = null },
            onSubmit = { commentText ->
                onAddRoadmapComment(roadmapId, commentText, stepId)
                activeCommentTarget = null
            },
        )
    }

    // P5: @-mention picker. Typing @ in the composer lists matching
    // workspace files AND folders; tapping one inserts the mention, and
    // resolveMentionedWorkspacePaths() turns it into agent context.
    val mentionCandidates = remember(workspaceFiles, mentionQuery) {
        val query = mentionQuery?.trim()?.lowercase() ?: return@remember emptyList<WorkspaceEntry>()
        workspaceFiles
            .asSequence()
            .filter { query.isBlank() || it.path.lowercase().contains(query) }
            .take(8)
            .toList()
    }

    fun updateMentionQuery(nextPrompt: String) {
        val token = nextPrompt.substringAfterLast(' ').substringAfterLast('\n')
        mentionQuery = if (token.startsWith("@") && token.length <= 160) token.drop(1) else null
    }

    val context = LocalContext.current

    // P2b: camera capture. The launcher lives here, next to the tools menu
    // that opens it; the ViewModel owns the photo file.
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            val uri = pendingCameraUri
            pendingCameraUri = null
            if (uri != null) onCameraPhotoTaken(uri, success)
        },
    )
    val hasCamera = remember {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                // Phase 5: control phrases act instead of being dictated.
                when (val command = VoiceCommandParser.parse(spokenText)) {
                    is VoiceCommand.Dictate -> {
                        prompt = if (prompt.isBlank()) command.text else "$prompt ${command.text}"
                        updateMentionQuery(prompt)
                    }
                    VoiceCommand.StopTask -> onStop()
                    VoiceCommand.ResumeSession -> onResumeInterruptedSession()
                    VoiceCommand.OpenCommandCenter -> onOpenCommandCenter()
                    VoiceCommand.ShowStatus -> showVoiceStatus = true
                }
            }
        }
    }

    val recordAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        if (isGranted) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Conzyx…")
            }
            try {
                speechRecognizerLauncher.launch(intent)
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, "Voice recognition not supported on this device", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Microphone permission is required for voice input", Toast.LENGTH_SHORT).show()
        }
    }

    val onStartVoiceInput = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
        ) {
            recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Conzyx…")
            }
            try {
                speechRecognizerLauncher.launch(intent)
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, "Voice recognition not supported on this device", Toast.LENGTH_SHORT).show()
            }
        }
    }
    var chatSubScreen by rememberSaveable { mutableStateOf(ChatSubScreen.CHAT) }
    BackHandler(enabled = chatSubScreen != ChatSubScreen.CHAT) {
        chatSubScreenParent(chatSubScreen)?.let { chatSubScreen = it }
    }
    val activeRoadmapMessage = messages.lastOrNull { !it.fromUser && it.roadmap != null }
    val pendingApproval = approval?.takeIf { lastTaskOutcome == null }
    if (chatSubScreen != ChatSubScreen.CHAT) {
        when (chatSubScreen) {
            ChatSubScreen.PLAN -> {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ChatSubScreenBar(title = "Plan", onBack = { chatSubScreen = ChatSubScreen.CHAT })
                    activeRoadmapMessage?.roadmap?.let { roadmap ->
                        RoadmapCard(
                            roadmap = roadmap,
                            onAddComment = { stepId ->
                                val stepTitle = roadmap.steps.firstOrNull { it.id == stepId }?.title ?: ""
                                activeCommentTarget = Triple(roadmap.id, stepId, stepTitle)
                            },
                            onApproveAndBuild = { onApproveAndBuildRoadmap(roadmap, null) },
                            actionsEnabled = RoadmapParser.roadmapActionsEnabled(messages, messages.indexOf(activeRoadmapMessage), lastTaskOutcome?.finishedAtMillis),
                        )
                    }
                }
            }
            ChatSubScreen.RUN -> {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ChatSubScreenBar(title = "Run", onBack = { chatSubScreen = ChatSubScreen.CHAT })
                    LiveClaudeProcess(
                        processItems = liveProcess,
                        isRunning = isRunning,
                        startedAtMillis = taskStartedAtMillis,
                        finishedAtMillis = taskFinishedAtMillis,
                        thinkingActive = thinkingActive,
                        workflowRuns = workflowRuns,
                    )
                    if (isRunning) {
                        OutlinedButton(
                            onClick = onStop,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                        ) { Text("Stop run", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
            ChatSubScreen.APPROVALS -> {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ChatSubScreenBar(title = "Approval", onBack = { chatSubScreen = ChatSubScreen.CHAT })
                    pendingApproval?.let { request ->
                        ApprovalCard(request, onApproval, onApprovalWithLevel)
                    }
                }
            }
            ChatSubScreen.CHAT -> {}
        }
        return
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        AnimatedVisibility(
            visible = showWorkspaceControls && scratchpadItems.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ScratchpadPill(
                        items = scratchpadItems,
                        isRunning = isRunning,
                        isExpanded = scratchpadExpanded,
                        onToggleExpand = onToggleScratchpad,
                    )
                }
                if (scratchpadExpanded) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 2.dp),
                    ) {
                        ScratchpadCard(
                            items = scratchpadItems,
                            onCollapse = onToggleScratchpad,
                        )
                    }
                }
            }
        }
        val bannerSnapshot = bannerSnapshotFor(
            live = orchestratorSnapshot,
            outcome = lastTaskOutcome,
            taskFinishedAtMillis = taskFinishedAtMillis,
            acknowledgedEventKeys = acknowledgedBannerEventKeys,
        )
        // The banner is a completion event whenever it renders a terminal
        // state for a finished task — regardless of whether the snapshot came
        // from the stored outcome or from the orchestrator snapshot latched
        // at COMPLETED/FAILED. (v3.4.9 keyed this off the outcome only, and
        // the latched live snapshot shadowed the outcome in exactly that
        // case, so the timer and the dismiss button never applied to the
        // banner the user actually saw — it stayed pinned forever.)
        val bannerEventKeys = completionEventKeys(orchestratorSnapshot, lastTaskOutcome, taskFinishedAtMillis)
        val bannerIsCompletion = bannerSnapshot != null && bannerEventKeys.isNotEmpty() &&
            bannerSnapshot.state.isTerminalBannerState()
        LaunchedEffect(bannerEventKeys) {
            if (bannerIsCompletion && bannerSnapshot?.state == com.codeair.mhe.session.EngineeringState.COMPLETED) {
                delay(3_000)
                onDismissTaskOutcome()
            }
        }
        // Phase 3 — detailed agent activity timeline: the dialog reads the
        // LIVE orchestrator history (populated during real tasks), falling
        // back to the banner snapshot's history. The banner's synthetic
        // completion snapshot carries an empty history and is never the
        // primary source.
        var showTimeline by remember { mutableStateOf(false) }
        val timelineHistory = orchestratorSnapshot?.history?.takeIf { it.isNotEmpty() }
            ?: bannerSnapshot?.history.orEmpty()
        if (bannerSnapshot != null && bannerSnapshot.state != com.codeair.mhe.session.EngineeringState.IDLE) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
            ) {
                EngineeringStateBanner(
                    snapshot = bannerSnapshot,
                    onRollbackToBaseline = if (bannerIsCompletion &&
                        bannerSnapshot.state != com.codeair.mhe.session.EngineeringState.FAILED
                    ) null else onRollbackToBaseline,
                    onDismiss = if (bannerIsCompletion) onDismissTaskOutcome else null,
                    onShowTimeline = if (timelineHistory.isNotEmpty()) {
                        { showTimeline = true }
                    } else {
                        null
                    },
                )
            }
        }
        if (showTimeline) {
            AgentActivityTimelineDialog(
                history = timelineHistory,
                onDismiss = { showTimeline = false },
            )
        }
        if (emergencyKillSwitchActive) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Emergency Kill Switch Active",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            "All agent tools and processes are blocked.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                        )
                    }
                    TextButton(onClick = onResetEmergencyKillSwitch) {
                        Text("Reset", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
        Box(Modifier.weight(1f)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Crash fix (2026-10-13): keys must be unique even if the message
                // list ever holds two rows with the same id (duplicate ids used
                // to throw IllegalArgumentException and kill the app). The index
                // suffix guarantees uniqueness; the id prefix keeps item identity
                // stable for the append-only chat list.
                if (messages.isEmpty() && !isRunning && liveProcess.isEmpty() && !thinkingActive && approval == null) {
                    item {
                        // Artifact Home empty state: title plus starter chips
                        // that fill the composer when tapped.
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                "What can I help build?",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                "Start a project, run an agent, or open the terminal. Your repos and checkpoints stay in sync.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onNewProject,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                colors = pocketCtaColors(),
                            ) {
                                Text(
                                    "+ New project",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    "Fix a failing workflow",
                                    "Build a landing page",
                                    "Review my repo",
                                    "Run terminal task",
                                ).forEach { suggestion ->
                                    SuggestionChip(
                                        onClick = { prompt = suggestion },
                                        label = { Text(suggestion, maxLines = 1, softWrap = false) },
                                    )
                                }
                            }
                            // Gap fix (home 1.9): the "New chat" mode
                            // explanation, with the real current mode,
                            // project, branch and model — not example values.
                            ModeExplanationCard(
                                isCodeMode = executionMode != ExecutionMode.PLAN,
                                projectName = projectName,
                                branch = branch,
                                agentKind = agentKind,
                                modelName = modelName,
                                onSelectMode = onSelectExecutionMode,
                                onOpenModel = onOpenModel,
                            )
                        }
                    }
                }
                itemsIndexed(messages, key = { index, msg -> "${msg.id}#$index" }) { messageIndex, rawMessage ->
                    val message = rawMessage
                    LaunchedEffect(rawMessage.id, rawMessage.text, rawMessage.roadmap) {
                        // Late-button fix (2026-10-24): same relaxation as
                        // MainViewModel.ensureMessageRoadmap. While a message streams,
                        // allow the roadmap parse once its closing line has arrived,
                        // so the buttons render together with the finished roadmap
                        // text instead of waiting for SessionCompleted.
                        if (!rawMessage.fromUser && rawMessage.roadmap == null &&
                            (rawMessage.id != streamingMessageId || RoadmapParser.isRoadmapTextComplete(rawMessage.text)) &&
                            rawMessage.workItems.isEmpty() &&
                            rawMessage.text.isNotBlank() && rawMessage.text.length <= 30000
                        ) {
                            onEnsureMessageRoadmap(rawMessage.id)
                        }
                    }
                    if (message.workItems.isNotEmpty()) {
                        WorkBlockCard(
                            message = message,
                            workflowRuns = workflowRuns,
                            taskStartedAtMillis = taskStartedAtMillis,
                            checkpointSaved = checkpointSaved,
                        )
                    } else {
                        MessageBubble(
                            message = message,
                            isStreaming = rawMessage.id == streamingMessageId,
                            onRunInTerminal = onRunInTerminal,
                            onOpenAttachment = onOpenAttachment,
                            onSaveAttachment = onSaveAttachment,
                            onAddRoadmapComment = { stepId ->
                                val stepTitle = message.roadmap?.steps?.firstOrNull { it.id == stepId }?.title ?: ""
                                message.roadmap?.let { r ->
                                    activeCommentTarget = Triple(r.id, stepId, stepTitle)
                                }
                            },
                            onApproveAndBuildRoadmap = {
                                message.roadmap?.let { r ->
                                    onApproveAndBuildRoadmap(r, null)
                                }
                            },
                            onOpenFileLink = onOpenFileByPath,
                            roadmapActionsEnabled = RoadmapParser.roadmapActionsEnabled(
                                messages,
                                messageIndex,
                                lastTaskOutcome?.finishedAtMillis,
                            ),
                            roadmapCompact = true,
                            onOpenPlan = { chatSubScreen = ChatSubScreen.PLAN },
                        )
                    }
                }
                if (liveProcess.isNotEmpty() || thinkingActive) {
                    item(key = "live-claude-process") {
                        ChatNavRow(
                            title = if (thinkingActive) "Thinking…" else "Working…",
                            subtitle = "Tap to watch the run",
                            onClick = { chatSubScreen = ChatSubScreen.RUN },
                        )
                    }
                }
                // A recorded task outcome means the task is finished: a stale
                // approval left over from that run must never render its
                // Approve/Deny actions on a completed task.
                approval?.takeIf { lastTaskOutcome == null }?.let { request ->
                    item {
                        ChatNavRow(
                            title = "Approval needed",
                            subtitle = "Review and approve or deny",
                            onClick = { chatSubScreen = ChatSubScreen.APPROVALS },
                        )
                    }
                }
            }
            // Scroll-to-latest: visible only while the user has scrolled up
            // away from the latest message (there is more content below).
            // One tap animates to the last item; once there, canScrollForward
            // is false again, so the button hides on its own.
            if (listState.canScrollForward) {
                SmallFloatingActionButton(
                    onClick = {
                        chatScope.launch {
                            val lastIndex = listState.layoutInfo.totalItemsCount - 1
                            if (lastIndex >= 0) listState.animateScrollToItem(lastIndex)
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 12.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Scroll to latest")
                }
            }
        }
        if (readOnly) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Default.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(Modifier.weight(1f)) {
                        Text("Read-only history", fontWeight = FontWeight.SemiBold)
                        Text(
                            if (readOnlyBlocked) {
                                "Another project has a running task. You can read this chat, but cannot send a message."
                            } else {
                                "The other task finished. Open this project to continue chatting."
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!readOnlyBlocked) {
                        TextButton(onClick = onContinueHere) { Text("Open") }
                    }
                }
            }
        } else Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                AnimatedVisibility(
                    visible = showWorkspaceControls,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    ModeSelectorBar(
                        currentMode = executionMode,
                        onModeSelected = onSelectExecutionMode,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                if (pendingAttachments.isNotEmpty()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pendingAttachments.forEach { attachment ->
                            AttachmentChip(
                                attachment = attachment,
                                onOpen = null,
                                onRemove = { onRemoveAttachment(attachment.id) },
                            )
                        }
                    }
                }

                // P1: prompts queued under the running task, in start order.
                if (queuedPrompts.isNotEmpty()) {
                    QueuedPromptsSection(
                        queuedPrompts = queuedPrompts,
                        onCancelQueuedPrompt = onCancelQueuedPrompt,
                        onMoveQueuedPrompt = onMoveQueuedPrompt,
                        onSendQueuedPromptNow = onSendQueuedPromptNow,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }

                val canSend = prompt.isNotBlank() || pendingAttachments.isNotEmpty()

                if (mentionCandidates.isNotEmpty()) {
                    Surface(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(
                                "Mention a file",
                                Modifier.padding(start = 14.dp, top = 10.dp, bottom = 5.dp),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            mentionCandidates.forEach { candidate ->
                                TextButton(
                                    onClick = {
                                        val currentToken = prompt.substringAfterLast(' ').substringAfterLast('\n')
                                        val prefix = prompt.dropLast(currentToken.length)
                                        prompt = prefix + "@" + candidate.path + " "
                                        mentionQuery = null
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(candidate.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            candidate.path,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (toolsOpen) {
                    Popup(
                        alignment = Alignment.TopStart,
                        offset = IntOffset(
                            with(density) { 14.dp.roundToPx() },
                            -toolsMenuHeightPx - with(density) { 8.dp.roundToPx() },
                        ),
                        onDismissRequest = { toolsOpen = false },
                        properties = PopupProperties(focusable = true),
                    ) {
                    Surface(
                        modifier = Modifier.onGloballyPositioned { toolsMenuHeightPx = it.size.height },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 8.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .width(IntrinsicSize.Max)
                                .padding(vertical = 4.dp),
                        ) {
                            val attachEnabled = pendingAttachments.size < AgentChatController.MAX_ATTACHMENTS_PER_MESSAGE
                            Row(
                                modifier = Modifier
                                    .clickable {
                                        if (attachEnabled) {
                                            toolsOpen = false
                                            onAttach()
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AttachFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = if (pendingAttachments.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Attach files",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (attachEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            // P2b: camera capture. Hidden on devices with no camera.
                            if (hasCamera) {
                                Row(
                                    modifier = Modifier
                                        .clickable {
                                            toolsOpen = false
                                            val uri = onPrepareCameraPhoto()
                                            if (uri != null) {
                                                pendingCameraUri = uri
                                                takePictureLauncher.launch(uri)
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Take photo",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .clickable {
                                        toolsOpen = false
                                        showWorkspaceControls = !showWorkspaceControls
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = if (showWorkspaceControls) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (scratchpadItems.isNotEmpty() && !showWorkspaceControls) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .align(Alignment.TopEnd)
                                                .background(PocketOrange, CircleShape),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Customize",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clickable {
                                        toolsOpen = false
                                        showYouTubeDialog = true
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SmartDisplay,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = YouTubeBrandRed,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "YouTube",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (canSend) PocketOrange.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { toolsOpen = !toolsOpen },
                            modifier = Modifier.size(40.dp).align(if (inputLineCount > 1) Alignment.Bottom else Alignment.CenterVertically),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = if (toolsOpen) "Hide tools" else "Show tools",
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { rotationZ = plusRotation },
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BasicTextField(
                            value = prompt,
                            onValueChange = {
                                prompt = it
                                updateMentionQuery(it)
                            },
                            onTextLayout = { inputLineCount = it.lineCount },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp)
                                .heightIn(min = 24.dp, max = 150.dp)
                                .onFocusChanged { inputFocused = it.isFocused },
                            maxLines = if (inputFocused) Int.MAX_VALUE else 1,
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                            decorationBox = { innerTextField ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (prompt.isEmpty()) {
                                        Text(
                                            text = if (executionMode != ExecutionMode.PLAN) "Ask Conzyx to code..." else "Ask Conzyx...",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                        )
                        IconButton(
                            onClick = onStartVoiceInput,
                            modifier = Modifier.size(40.dp).align(if (inputLineCount > 1) Alignment.Bottom else Alignment.CenterVertically),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice input",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        // Phase 5: the voice commands list lives on the
                        // Voice screen, next to the mic that accepts them.
                        IconButton(
                            onClick = onOpenVoice,
                            modifier = Modifier.size(40.dp).align(if (inputLineCount > 1) Alignment.Bottom else Alignment.CenterVertically),
                        ) {
                            Icon(
                                imageVector = Icons.Default.HelpOutline,
                                contentDescription = "Voice commands",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        // P1: the composer stays live while a task runs — the
                        // send button queues the prompt under the running task
                        // (onSend routes to the queue while isRunning) and the
                        // red Stop button stays right next to it. No keyboard
                        // shortcut: the on-screen button IS the queue action.
                        Box(
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable(
                                    enabled = canSend,
                                    onClick = {
                                        if (canSend) {
                                            onSend(prompt)
                                            prompt = ""
                                            mentionQuery = null
                                        }
                                    },
                                )
                                .align(Alignment.Bottom),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        // Artifact: the send button is the green accent.
                                        color = if (canSend) PocketOrange else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowUpward,
                                    contentDescription = if (isRunning) "Queue prompt" else "Send",
                                    tint = if (canSend) Color(0xFF241107) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        if (isRunning) {
                            Box(
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clickable(onClick = onStop)
                                    .align(Alignment.Bottom),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.error,
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = "Stop AI task",
                                        tint = MaterialTheme.colorScheme.onError,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * P1 prompt queue chips (2026-11-11): the prompts waiting under the running
 * task, in start order. Touch gestures only — there is no keyboard on a
 * phone, so every action is an on-screen gesture or button:
 * - long-press the chip body to cancel it,
 * - long-press the drag handle, then drag up/down to reorder,
 * - "Send now" stops the current task and starts this prompt immediately.
 * The handle is a sibling of the chip body, never nested inside the cancel
 * gesture, so a drag can never accidentally cancel a prompt.
 */
@Composable
private fun QueuedPromptsSection(
    queuedPrompts: List<QueuedPrompt>,
    onCancelQueuedPrompt: (String) -> Unit,
    onMoveQueuedPrompt: (String, Int) -> Unit,
    onSendQueuedPromptNow: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        queuedPrompts.forEachIndexed { index, queued ->
            QueuedPromptChip(
                queued = queued,
                position = index + 1,
                index = index,
                count = queuedPrompts.size,
                onCancel = {
                    onCancelQueuedPrompt(queued.id)
                    Toast.makeText(context, "Queued prompt cancelled", Toast.LENGTH_SHORT).show()
                },
                onMove = { toIndex -> onMoveQueuedPrompt(queued.id, toIndex) },
                onSendNow = { onSendQueuedPromptNow(queued.id) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QueuedPromptChip(
    queued: QueuedPrompt,
    position: Int,
    index: Int,
    count: Int,
    onCancel: () -> Unit,
    onMove: (Int) -> Unit,
    onSendNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var dragOffsetY by remember { mutableStateOf(0f) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(0, dragOffsetY.roundToInt()) }
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp),
            )
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = {},
                onLongClick = onCancel,
            )
            .padding(start = 4.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Drag handle only: long-press here starts a drag (the reorder
        // commits once, on release, from the total drag distance), while a
        // long-press on the chip body cancels. The two gestures never share
        // a touch target.
        Icon(
            imageVector = Icons.Default.DragHandle,
            contentDescription = "Drag to reorder",
            modifier = Modifier
                .size(40.dp)
                .pointerInput(queued.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { dragOffsetY = 0f },
                        onDragEnd = {
                            val chipHeightPx = with(density) { 56.dp.toPx() }
                            val step = (dragOffsetY / chipHeightPx).roundToInt()
                            dragOffsetY = 0f
                            if (step != 0) onMove((index + step).coerceIn(0, count - 1))
                        },
                        onDragCancel = { dragOffsetY = 0f },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragOffsetY += dragAmount.y
                        },
                    )
                }
                .padding(10.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = "Queued $position",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = queued.text,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (queued.attachments.isNotEmpty()) {
                Text(
                    text = "${queued.attachments.size} file${if (queued.attachments.size == 1) "" else "s"} attached",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onSendNow) {
            Text("Send now", fontSize = 13.sp)
        }
    }
}

@Composable
private fun ModeExplanationCard(
    isCodeMode: Boolean,
    projectName: String?,
    branch: String?,
    agentKind: AgentKind,
    modelName: String,
    onSelectMode: (ExecutionMode) -> Unit = {},
    onOpenModel: () -> Unit = {},
) {
    val context = LocalContext.current
    // The global auto-checkpoints default, the same setting the Settings
    // screen writes; a new agent task reads the project's own value.
    var autoCheckpoints by remember {
        mutableStateOf(AppPreferences(context).autoCheckpointsEnabled)
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("New chat", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        ModeSegOption("Code", active = isCodeMode, onClick = { onSelectMode(ExecutionMode.CODE) })
                        ModeSegOption("Chat", active = !isCodeMode, onClick = { onSelectMode(ExecutionMode.PLAN) })
                    }
                }
            }
            Text(
                if (isCodeMode) "Code mode gives the agent your repo, terminal and GitHub tools."
                else "Chat mode answers questions only, with no file changes.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Repo and terminal access are Code mode itself: Chat mode
            // answers without changing files, so both switches follow it.
            val setMode: (Boolean) -> Unit = { on -> onSelectMode(if (on) ExecutionMode.CODE else ExecutionMode.PLAN) }
            ModeToggleRow(
                label = "Repo access",
                subtitle = if (branch != null) "${projectName ?: "No project open"} / $branch branch"
                else (projectName ?: "No project open"),
                checked = isCodeMode,
                onCheckedChange = setMode,
            )
            ModeToggleRow(
                label = "Terminal access",
                subtitle = "Run commands in this project",
                checked = isCodeMode,
                onCheckedChange = setMode,
            )
            ModeToggleRow(
                label = "Auto checkpoints",
                subtitle = "Save a checkpoint before every edit",
                checked = autoCheckpoints,
                onCheckedChange = {
                    AppPreferences(context).autoCheckpointsEnabled = it
                    autoCheckpoints = it
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenModel),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Model", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, softWrap = false)
                    Text(
                        if (modelName.isNotBlank()) "$modelName (${agentKind.title}), full tools"
                        else "${agentKind.title}, full tools",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(
                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (isCodeMode) "Code mode is on. Ask for a change and I will edit, test and commit it here."
                    else "Chat mode is on. Ask a question and I will answer without changing files.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun ModeSegOption(label: String, active: Boolean, onClick: () -> Unit) {
    if (active) {
        Surface(shape = RoundedCornerShape(16.dp), color = PocketOrange, onClick = onClick) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF241107), maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp))
        }
    } else {
        TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp)) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun ModeToggleRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, softWrap = false)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LiveClaudeProcess(
    processItems: List<ActivityItem>,
    isRunning: Boolean,
    startedAtMillis: Long?,
    finishedAtMillis: Long?,
    thinkingActive: Boolean,
    workflowRuns: List<com.codeair.mhe.network.GitHubWorkflowRun> = emptyList(),
) {
    val elapsedSeconds = if (processItems.isEmpty() && startedAtMillis != null) {
        rememberLiveElapsedSeconds(startedAtMillis).toLong()
    } else {
        startedAtMillis?.let { ((System.currentTimeMillis() - it) / 1000L).coerceAtLeast(0) } ?: 0L
    }
    // Gap fix (home 1.14): a workflow run started during this task, from
    // the real fetched runs — its detail feeds the trace's workflow row.
    val taskRun = latestWorkflowRunForTask(workflowRuns, startedAtMillis)
    val workflowDetail = taskRun?.let {
        "Workflow run ${it.runNumber} started on branch ${it.headBranch}. " +
            when (it.status) {
                "queued" -> "Build job queued."
                "completed" -> "Build job ${it.conclusion ?: "completed"}."
                else -> "Build job running."
            }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Working for ${formatDuration(elapsedSeconds)}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                softWrap = false,
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isRunning) PocketGreen else MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Text(
                    if (isRunning) "Live" else "Done",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isRunning) Color(0xFF061400) else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        ClaudeActivityDisclosure(
            items = processItems,
            headline = activityHeadline(processItems, elapsedSeconds, thinkingActive),
            isRunning = isRunning,
            workflowDetail = workflowDetail,
        )
    }
}

@Composable
private fun WorkBlockCard(
    message: ChatMessage,
    workflowRuns: List<com.codeair.mhe.network.GitHubWorkflowRun> = emptyList(),
    taskStartedAtMillis: Long? = null,
    checkpointSaved: Boolean = false,
) {
    val seconds = (message.workedMillis / 1_000L).coerceAtLeast(1L)
    val lastTitle = message.workItems.lastOrNull()?.title.orEmpty()
    val isStopped = lastTitle.startsWith("Task stopped", ignoreCase = true)
    // Gap fix (home 1.14): the run this task started, if it passed.
    val taskRun = latestWorkflowRunForTask(workflowRuns, taskStartedAtMillis)
    Column {
        ClaudeActivityDisclosure(
            items = message.workItems,
            headline = activityHeadline(message.workItems, seconds, message.workItems.isEmpty()),
            workflowDetail = taskRun?.let {
                val elapsed = workflowRunElapsed(it)
                "Workflow run ${it.runNumber} ${it.conclusion ?: it.status}" + if (elapsed != null) " in $elapsed" else ""
            },
        )
        if (!isStopped) {
            Text(
                "Done.",
                modifier = Modifier.padding(start = 29.dp),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = if (isStopped) "Task stopped · Worked for ${formatDuration(seconds)}" else "Task completed · Worked for ${formatDuration(seconds)}",
            modifier = Modifier.padding(start = 29.dp, bottom = 6.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
        )
        if (!isStopped && checkpointSaved) {
            Text(
                "Checkpoint saved before the edit. You can restore it any time from Checkpoints.",
                modifier = Modifier.padding(start = 29.dp, end = 8.dp, bottom = 6.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
        if (!isStopped && taskRun != null && taskRun.conclusion == "success") {
            val elapsed = workflowRunElapsed(taskRun)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().padding(start = 29.dp, end = 4.dp, bottom = 6.dp),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Workflow run ${taskRun.runNumber} passed",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "Build and test jobs green" + if (elapsed != null) " in $elapsed" else "" + ".",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ClaudeActivityDisclosure(
    items: List<ActivityItem>,
    headline: String,
    isRunning: Boolean = false,
    workflowDetail: String? = null,
) {
    var expandedItems by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    // Gap fix (home 1.11-1.13): the trace also shows synthesized summary
    // rows derived from the real steps — the Thought row, the Ran tools
    // count with the real tool names, and the repo files actually read.
    // All four rows always render; a missing source shows a pending state
    // instead of hiding the row.
    val displayItems = remember(items, workflowDetail) {
        val summary = summarizeLiveTrace(items)
        val extra = mutableListOf<ActivityItem>()
        extra += ActivityItem("Thought", summary.thought ?: "Waiting for the agent to think…")
        if (summary.tools.isNotEmpty()) {
            val suffix = if (summary.allToolsCompleted) "All completed without errors."
            else "Some steps did not complete — see the steps above."
            extra += ActivityItem(
                "Ran tools",
                "${summary.tools.size} tools — ${summary.tools.joinToString(", ")}. $suffix",
            )
        } else {
            extra += ActivityItem("Ran tools", "No tools run yet")
        }
        if (summary.readFiles.isNotEmpty()) {
            extra += ActivityItem("Read repo files", summary.readFiles.joinToString(", "))
        } else {
            extra += ActivityItem("Read repo files", "No repo files read yet")
        }
        extra += ActivityItem("Ran GitHub workflow", workflowDetail ?: "No workflow run started yet")
        items + extra
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
        if (displayItems.isEmpty()) {
            ActivitySummaryRow(
                item = null,
                text = headline,
                expanded = 0 in expandedItems,
                showProgress = isRunning,
                onToggle = {
                    expandedItems = if (0 in expandedItems) expandedItems - 0 else expandedItems + 0
                },
            )
            if (0 in expandedItems) ActivityExpandedDetail(null, "Reviewing the request and planning the next action.")
        } else {
            displayItems.forEachIndexed { index, item ->
                val summaryText = remember(item) { compactActivityText(item) }
                ActivitySummaryRow(
                    item = item,
                    text = summaryText,
                    expanded = index in expandedItems,
                    showProgress = isRunning && !item.isComplete,
                    onToggle = {
                        expandedItems = if (index in expandedItems) expandedItems - index else expandedItems + index
                    },
                )
                if (index in expandedItems) ActivityExpandedDetail(item, activityDetail(item))
            }
        }
    }
}

@Composable
private fun AnimatedThinkingDots(
    modifier: Modifier = Modifier,
    dotColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val transition = rememberInfiniteTransition(label = "thinking_dots")
    val dot1Offset by transition.animateFloat(
        initialValue = 0f,
        targetValue = -3.5f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1100
                0f at 0
                -3.5f at 220
                0f at 440
                0f at 1100
            },
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(0),
        ),
        label = "dot1",
    )
    val dot2Offset by transition.animateFloat(
        initialValue = 0f,
        targetValue = -3.5f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1100
                0f at 0
                -3.5f at 220
                0f at 440
                0f at 1100
            },
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(180),
        ),
        label = "dot2",
    )
    val dot3Offset by transition.animateFloat(
        initialValue = 0f,
        targetValue = -3.5f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1100
                0f at 0
                -3.5f at 220
                0f at 440
                0f at 1100
            },
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(360),
        ),
        label = "dot3",
    )

    val dot1Alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1100
                0.35f at 0
                1f at 220
                0.35f at 440
                0.35f at 1100
            },
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(0),
        ),
        label = "dot1_alpha",
    )
    val dot2Alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1100
                0.35f at 0
                1f at 220
                0.35f at 440
                0.35f at 1100
            },
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(180),
        ),
        label = "dot2_alpha",
    )
    val dot3Alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1100
                0.35f at 0
                1f at 220
                0.35f at 440
                0.35f at 1100
            },
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(360),
        ),
        label = "dot3_alpha",
    )

    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(3.5.dp)
                .graphicsLayer { translationY = dot1Offset * density }
                .background(dotColor.copy(alpha = dot1Alpha), CircleShape),
        )
        Box(
            Modifier
                .size(3.5.dp)
                .graphicsLayer { translationY = dot2Offset * density }
                .background(dotColor.copy(alpha = dot2Alpha), CircleShape),
        )
        Box(
            Modifier
                .size(3.5.dp)
                .graphicsLayer { translationY = dot3Offset * density }
                .background(dotColor.copy(alpha = dot3Alpha), CircleShape),
        )
    }
}

@Composable
private fun ActivitySummaryRow(
    item: ActivityItem?,
    text: String,
    expanded: Boolean,
    showProgress: Boolean,
    onToggle: () -> Unit,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).clickable(onClick = onToggle).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            activityIcon(item),
            null,
            Modifier.size(16.dp),
            tint = muted,
        )
        Spacer(Modifier.width(9.dp))
        Text(text, Modifier.weight(1f), fontSize = 13.sp, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (showProgress) {
            AnimatedThinkingDots(dotColor = muted)
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            if (expanded) "Collapse activity" else "Expand activity",
            Modifier.size(18.dp),
            tint = muted,
        )
    }
}

private fun activityIcon(item: ActivityItem?): ImageVector {
    if (item == null) return Icons.Default.AutoAwesome
    val task = item.title
        .removePrefix("Running ")
        .removeSuffix(" completed")
        .trim()
    return when {
        item.isCommand || task.equals("Bash", ignoreCase = true) -> Icons.Default.Terminal
        task.equals("Write", ignoreCase = true) ||
            task.equals("Edit", ignoreCase = true) ||
            task.equals("NotebookEdit", ignoreCase = true) -> Icons.Default.Edit
        task.equals("Read", ignoreCase = true) -> Icons.Default.Description
        task.equals("Glob", ignoreCase = true) ||
            task.equals("Grep", ignoreCase = true) -> Icons.Default.Search
        task.contains("file", ignoreCase = true) -> Icons.Default.Description
        else -> Icons.Default.AutoAwesome
    }
}

@Composable
private fun ActivityExpandedDetail(item: ActivityItem?, detail: String) {
    if (item?.isCommand == true) {
        Text(
            detail,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 25.dp, end = 8.dp, bottom = 8.dp),
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = FontFamily.Monospace,
        )
    } else {
        MarkdownText(
            markdown = detail,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 25.dp, end = 8.dp, bottom = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun compactActivityText(item: ActivityItem): String = "${activityName(item)} · ${activityDetail(item).replace(Regex("\\s+"), " ").take(105)}"

private fun activityDetail(item: ActivityItem): String {
    if (item.title == "Think" && item.detail.contains("reasoning tokens processed", true)) {
        return "Reviewed the request and planned the next action"
    }
    return item.detail.ifBlank { item.title }
}

private fun activityHeadline(items: List<ActivityItem>, seconds: Long, thinking: Boolean): String {
    val latest = items.lastOrNull()
    if (latest == null) return "Think · Analyzing the request · ${formatDuration(seconds)}"
    if (thinking && latest.title == "Think") return "Thought · ${latest.detail.replace(Regex("\\s+"), " ").trim().take(120)} · ${formatDuration(seconds)}"
    val detail = latest.detail.replace(Regex("\\s+"), " ").trim().ifBlank { latest.title }
    return "${activityName(latest)} · ${detail.take(100)} · ${formatDuration(seconds)}"
}

private fun activityName(item: ActivityItem): String = when (item.title) {
    // Gap fix (home 1.11): the agent's thinking renders as a "Thought" row.
    "Think" -> "Thought"
    else -> item.title
        .removePrefix("Running ")
        .removeSuffix(" completed")
        .replaceFirstChar { it.uppercase() }
}

private fun completedProcessSummary(
    processItems: List<ActivityItem>,
    startedAtMillis: Long?,
    finishedAtMillis: Long?,
): String {
    val stopped = processItems.lastOrNull()?.title?.startsWith("Task stopped") == true
    val outcome = if (stopped) "Task stopped" else "Task completed"
    val steps = "${processItems.size} step${if (processItems.size == 1) "" else "s"}"
    val duration = startedAtMillis?.let { start ->
        val end = finishedAtMillis ?: System.currentTimeMillis()
        formatDuration(((end - start) / 1000L).coerceAtLeast(0))
    }
    return if (duration != null) "$outcome · $duration · $steps" else "$outcome · $steps"
}

@Composable
private fun rememberLiveElapsedSeconds(startedAtMillis: Long): Int {
    var seconds by remember(startedAtMillis) {
        mutableIntStateOf(((System.currentTimeMillis() - startedAtMillis) / 1000L).toInt().coerceAtLeast(0))
    }
    LaunchedEffect(startedAtMillis) {
        while (true) {
            delay(1_000)
            seconds = ((System.currentTimeMillis() - startedAtMillis) / 1000L).toInt().coerceAtLeast(0)
        }
    }
    return seconds
}

private fun formatDuration(totalSeconds: Long): String = when {
    totalSeconds >= 3_600 -> "${totalSeconds / 3_600}h ${(totalSeconds % 3_600) / 60}m"
    totalSeconds >= 60 -> "${totalSeconds / 60}m ${totalSeconds % 60}s"
    else -> "${totalSeconds}s"
}

private const val MAX_STREAMING_DISPLAY_CHARS = 30_000

@Composable
private fun MessageBubble(
    message: ChatMessage,
    isStreaming: Boolean = false,
    onRunInTerminal: (String) -> Unit,
    onOpenAttachment: (ChatAttachment) -> Unit,
    onSaveAttachment: (ChatAttachment) -> Unit = {},
    onAddRoadmapComment: (stepId: String?) -> Unit = {},
    onApproveAndBuildRoadmap: () -> Unit = {},
    onOpenFileLink: (String, Int?) -> Unit = { _, _ -> },
    roadmapActionsEnabled: Boolean = true,
    roadmapCompact: Boolean = false,
    onOpenPlan: () -> Unit = {},
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    val uriHandler = LocalUriHandler.current
    // Every chat link routes through classifyChatLink: workspace files open
    // in the in-app editor, only real web links leave for the browser. The
    // old handler received URLs already mangled by normalizeMarkdownUrl
    // (https:// prepended to file paths), matched nothing, and handed the
    // raw file:// path to Chrome.
    val fileLinkHandler: (String) -> Unit = remember(onOpenFileLink, uriHandler, context) {
        { rawUrl: String ->
            when (val target = classifyChatLink(rawUrl)) {
                is ChatLinkTarget.WorkspaceFile -> {
                    if (!target.isArchive) {
                        // Phase 3 — deep links: pass the #L line through so
                        // the editor jumps to it instead of the file top.
                        try { onOpenFileLink(target.relativePath, target.line) } catch (_: Throwable) { }
                    }
                }
                is ChatLinkTarget.Web -> {
                    try { uriHandler.openUri(target.url) } catch (_: Throwable) {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target.url)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        } catch (_: Throwable) { }
                    }
                }
                ChatLinkTarget.Ignored -> Unit
            }
        }
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start) {
        Surface(
            // Artifact: the user chat bubble is the orange accent.
            color = if (message.fromUser) PocketOrange else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(if (message.fromUser) .82f else .92f),
        ) {
            Column(Modifier.padding(top = 12.dp, bottom = 10.dp)) {
                val hugeText = message.text.length > 100000
                val displayText = if (hugeText) message.text.take(100000) + "\n\n… (message truncated for display)" else message.text
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                // Roadmap-only display (2026-10-24): when a message parsed into a
                // roadmap, the card below already carries title, summary, steps
                // and files, so the raw prose above it is pure duplication. Hide
                // it and render only the card. The copy button is also hidden
                // for roadmap messages: it sat at the card header's top-right
                // and wasted space; regular messages keep their copy button.
                val roadmapOnly = !message.fromUser && message.roadmap != null
                // Explain-first intro (PLAN mode): the prose before the
                // roadmap header is shown above the card; only the roadmap
                // section itself stays hidden to avoid duplicating steps.
                val roadmapIntro = if (roadmapOnly) remember(message) {
                    RoadmapParser.preRoadmapText(message.text)
                } else ""
                if (!roadmapOnly || roadmapIntro.isNotBlank()) {
                if (hugeText) {
                    MarkdownText(
                        markdown = if (roadmapOnly) roadmapIntro else displayText,
                        modifier = Modifier.padding(start = 14.dp, end = 44.dp),
                        color = if (message.fromUser) Color(0xFF241107) else MaterialTheme.colorScheme.onSurface,
                        onOpenUri = fileLinkHandler,
                    )
                } else SelectionContainer {
                    if (message.fromUser) {
                        MarkdownText(
                            markdown = message.text,
                            modifier = Modifier.padding(start = 14.dp, end = 44.dp),
                            color = Color(0xFF241107),
                            onOpenUri = fileLinkHandler,
                        )
                    } else if (isStreaming) {
                        val streamDisplayText = if (message.text.length > MAX_STREAMING_DISPLAY_CHARS) {
                            message.text.take(MAX_STREAMING_DISPLAY_CHARS) + "\n… (output continues; full text renders on completion)"
                        } else {
                            message.text
                        }
                        Text(
                            text = streamDisplayText,
                            modifier = Modifier.padding(start = 14.dp, end = 44.dp),
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    } else {
                        MarkdownText(
                            markdown = if (roadmapOnly) roadmapIntro else message.text,
                            modifier = Modifier.padding(start = 14.dp, end = 44.dp),
                            color = MaterialTheme.colorScheme.onSurface,
                            onRunCode = onRunInTerminal,
                            onOpenUri = fileLinkHandler,
                        )
                    }
                }
                }
                if (!roadmapOnly) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 8.dp)
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable {
                                clipboardManager.setText(AnnotatedString(message.text))
                                copied = true
                                val label = if (message.fromUser) "Prompt copied to clipboard" else "Response copied to clipboard"
                                Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = if (message.fromUser) "Copy prompt" else "Copy response",
                            tint = if (message.fromUser) Color(0xFF241107).copy(alpha = 0.7f)
                            else if (copied) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
                }
                if (!message.fromUser && message.roadmap != null) {
                    if (roadmapCompact) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).clickable { onOpenPlan() },
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.RocketLaunch, null, tint = PocketOrange, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(message.roadmap.title.ifBlank { "Plan" }, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${message.roadmap.steps.size} steps · ${if (message.roadmap.isApproved) "Approved" else "Review plan"}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        RoadmapCard(
                            roadmap = message.roadmap,
                            onAddComment = onAddRoadmapComment,
                            onApproveAndBuild = onApproveAndBuildRoadmap,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            actionsEnabled = roadmapActionsEnabled,
                        )
                    }
                }
                if (message.attachments.isNotEmpty()) {
                    Column(
                        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        message.attachments.forEach { attachment ->
                            AttachmentChip(attachment = attachment, onOpen = { onOpenAttachment(attachment) }, onSave = { onSaveAttachment(attachment) }, onRemove = null)
                        }
                    }
                }

                if (!message.fromUser && message.workedMillis > 0L) {
                    Text(
                        text = "Worked for ${formatDuration((message.workedMillis / 1_000L).coerceAtLeast(1L))}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        fontSize = 10.sp,
                        modifier = Modifier.padding(start = 14.dp, top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AttachmentChip(
    attachment: ChatAttachment,
    onOpen: (() -> Unit)?,
    onSave: (() -> Unit)? = null,
    onRemove: (() -> Unit)?,
) {
    val icon = when {
        attachment.mimeType.startsWith("image/") -> Icons.Default.Image
        else -> Icons.Default.Description
    }
    Surface(
        modifier = Modifier.then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(start = 9.dp, end = if (onRemove == null) 10.dp else 3.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(17.dp), tint = PocketOrange)
            Spacer(Modifier.width(7.dp))
            Column(Modifier.widthIn(max = 180.dp)) {
                Text(attachment.displayName, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatFileSize(attachment.sizeBytes), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onSave != null) {
                IconButton(onClick = onSave, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Save, "Save to", Modifier.size(15.dp))
                }
            }
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, "Remove attachment", Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
private fun ApprovalCard(
    request: ToolRequest,
    onApproval: (Boolean) -> Unit,
    onApprovalWithLevel: (com.codeair.mhe.security.PermissionLevel, Boolean) -> Unit = { _, _ -> },
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, null, tint = PocketOrange)
                Spacer(Modifier.width(8.dp)); Text("Review this action", fontWeight = FontWeight.Bold)
            }
            Text(request.explanation)
            request.affectedPaths.forEach { Text("• $it", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        onApproval(false)
                        onApprovalWithLevel(com.codeair.mhe.security.PermissionLevel.DENY, false)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Reject", fontSize = 12.sp)
                }

                // Chat: same approval, but the grant is scoped to this
                // conversation (project + chat), so later task runs in the
                // same chat do not prompt again, while a new chat does.
                // Mirrors Session: only the leveled approval runs, the
                // pending launch completes through it.
                OutlinedButton(
                    onClick = {
                        onApprovalWithLevel(com.codeair.mhe.security.PermissionLevel.CHAT, true)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Chat", fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        onApproval(true)
                        onApprovalWithLevel(com.codeair.mhe.security.PermissionLevel.ONCE, true)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Once", fontSize = 12.sp)
                }
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes < 1_024 -> "$bytes B"
    bytes < 1_048_576 -> "%.1f KB".format(bytes / 1_024.0)
    else -> "%.1f MB".format(bytes / 1_048_576.0)
}

@Composable
private fun ChangesTab(
    changes: List<ChangeItem>,
    onUndo: () -> Unit,
    onKeep: () -> Unit,
    onUndoFile: (String) -> Unit,
    onKeepFile: (String) -> Unit,
    onOpenFile: (WorkspaceEntry) -> Unit,
    checkpoints: List<WorkspaceCheckpoint> = emptyList(),
    onCreateCheckpoint: (String) -> WorkspaceCheckpoint? = { null },
    onRollbackCheckpoint: (String) -> Boolean = { false },
    onDeleteCheckpoint: (String) -> Boolean = { false },
) {
    var expandedPath by rememberSaveable { mutableStateOf<String?>(null) }
    var newCheckpointLabel by rememberSaveable { mutableStateOf("") }
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text("Changes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Review everything the AI changed.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (changes.isEmpty()) item { EmptyState(Icons.Default.Code, "No changes yet", "Ask Conzyx to update your project.") }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Checkpoints", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Snapshots of the whole workspace. Rolling back restores every file to the checkpoint.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newCheckpointLabel,
                            onValueChange = { newCheckpointLabel = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("Checkpoint name (optional)") },
                        )
                        Button(onClick = {
                            // Blank is fine: the manager names it "Checkpoint: HH:mm:ss".
                            onCreateCheckpoint(newCheckpointLabel)
                            newCheckpointLabel = ""
                        }) { Text("Create") }
                    }
                    if (checkpoints.isEmpty()) {
                        Text("No checkpoints yet.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        checkpoints.forEach { checkpoint ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(checkpoint.label, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${checkpoint.formattedDate} · ${checkpoint.fileCount} files",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                OutlinedButton(onClick = { onRollbackCheckpoint(checkpoint.id) }) {
                                    Text("Rollback")
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(onClick = { onDeleteCheckpoint(checkpoint.id) }) {
                                    Text("Delete")
                                }
                            }
                        }
                    }
                }
            }
        }
        items(changes, key = { it.path }) { change ->
            val expanded = expandedPath == change.path
            Card(Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        Modifier.fillMaxWidth().clickable { expandedPath = if (expanded) null else change.path }.padding(15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Description, null)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(change.path, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (expanded) "Hide line-by-line diff" else "Tap to review diff",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = {
                            val depth = change.path.count { it == '/' }
                            onOpenFile(
                                WorkspaceEntry(
                                    path = change.path,
                                    name = change.path.substringAfterLast('/'),
                                    isDirectory = false,
                                    depth = depth,
                                )
                            )
                        }) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open file")
                        }
                        Text("+${change.additions}", color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(7.dp))
                        Text("-${change.deletions}", color = MaterialTheme.colorScheme.error)
                    }
                    if (expanded) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(
                            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)).horizontalScroll(rememberScrollState()),
                        ) {
                            change.diffLines.forEach { line -> DiffLineRow(line) }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    expandedPath = null
                                    onUndoFile(change.path)
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Undo file") }
                            Button(
                                onClick = {
                                    expandedPath = null
                                    onKeepFile(change.path)
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Keep file") }
                        }
                    }
                }
            }
        }
        if (changes.isNotEmpty()) item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedButton(onClick = onUndo, Modifier.weight(1f)) { Text("Undo task") }
                Button(onClick = onKeep, Modifier.weight(1f)) { Text("Keep changes") }
            }
        }
    }
}

@Composable
private fun DiffLineRow(line: DiffLine) {
    val marker = when (line.type) {
        DiffLineType.ADDITION -> "+"
        DiffLineType.DELETION -> "-"
        DiffLineType.CONTEXT -> " "
        DiffLineType.INFO -> "·"
    }
    // Medium: diff colors were hardcoded dark-only values — a dark
    // island in light mode. Theme containers are the same hues with
    // a designed pairing for each theme.
    val background = when (line.type) {
        DiffLineType.ADDITION -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
        DiffLineType.DELETION -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
        else -> Color.Transparent
    }
    val foreground = when (line.type) {
        DiffLineType.ADDITION -> MaterialTheme.colorScheme.onTertiaryContainer
        DiffLineType.DELETION -> MaterialTheme.colorScheme.onErrorContainer
        DiffLineType.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
        DiffLineType.CONTEXT -> MaterialTheme.colorScheme.onSurface
    }
    val oldNumber = line.oldLine?.toString().orEmpty().padStart(4)
    val newNumber = line.newLine?.toString().orEmpty().padStart(4)
    Text(
        text = "$oldNumber $newNumber  $marker ${line.text}",
        modifier = Modifier.fillMaxWidth().background(background).padding(horizontal = 8.dp, vertical = 2.dp),
        color = foreground,
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        softWrap = false,
    )
}

@Composable
private fun EmptyState(icon: ImageVector, title: String, body: String) {
    Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Text(title, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun BrandMark(modifier: Modifier = Modifier, compact: Boolean = false) {
    val size = if (compact) 32.dp else 42.dp
    val cornerRadius = if (compact) 9.dp else 12.dp

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Image(
            painter = painterResource(id = R.drawable.conzyx_logo),
            contentDescription = "Conzyx",
            modifier = Modifier.fillMaxSize(),
        )
    }
}

