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
import com.codeair.mhe.browser.BrowserControlState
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
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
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
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import androidx.compose.ui.unit.DpOffset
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
import com.codeair.mhe.model.agentForProvider
import com.codeair.mhe.model.allAgentChoices
import com.codeair.mhe.model.allProviderChoices
import com.codeair.mhe.model.ToolRequest
import com.codeair.mhe.model.WorkspaceEntry
import com.codeair.mhe.model.projectSlug
import com.codeair.mhe.runtime.RuntimeExecutionService
import com.codeair.mhe.runtime.RuntimeInstaller
import com.codeair.mhe.runtime.SkillInfo
import com.codeair.mhe.runtime.skillAutocompleteQuery
import com.codeair.mhe.runtime.skillAutocompleteSuggestions
import com.codeair.mhe.runtime.NotificationCoordinator
import com.codeair.mhe.runtime.RuntimeSetupService
import com.codeair.mhe.runtime.supportsArm64Runtime
import com.codeair.mhe.runtime.AntigravityAuthStatus
import com.codeair.mhe.runtime.downloadProgressInfo
import com.codeair.mhe.runtime.downloadProgressLine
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
import com.codeair.mhe.session.RecentChatHit
import com.codeair.mhe.session.exportChatFileName
import com.codeair.mhe.session.sortRecents
import com.codeair.mhe.session.visibleRecents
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
    // Guest choice is persisted, not per process: choosing guest once
    // must not bring the login screen back on every cold start.
    val guestPrefs = remember { com.codeair.mhe.data.AppPreferences(context) }
    var guestDismissedAuth by rememberSaveable {
        mutableStateOf(guestPrefs.guestAuthDismissed)
    }
    var showAuthModal by rememberSaveable { mutableStateOf(false) }
    // Milestone 1: overlay navigation separated into PocketDevNavigator.
    val navigator = remember { com.codeair.mhe.ui.navigation.PocketDevNavigator() }
    // Root tab, hoisted here (not inside RootScreenHost) so an overlay
    // can navigate to a tab — e.g. provider setup
    // on the Agent tab when no AI provider is configured.
    var rootScreen by rememberSaveable { mutableStateOf(RootScreen.HOME) }
    // Home "+ New project" lives here (not in RootScreenHost) so it can
    // leave the workspace.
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
    // Current workspace tab, hoisted so the global approval banner knows
    // when the in chat approval card is already on screen (Chat tab).
    var workspaceTab by rememberSaveable { mutableStateOf(WorkspaceTab.CHAT) }
    // Drawer (Freebuff layout): one drawer for every screen, hoisted here
    // (not in RootScreenHost) so the workspace and overlays open the same
    // menu as the root screens. The quick terminal state lives here for
    // the same reason.
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    var showQuickTerminal by rememberSaveable { mutableStateOf(false) }
    var showGlobalSearch by rememberSaveable { mutableStateOf(false) }
    // Root-cause fix: the quick terminal / search overlays render above
    // the root screens, so every navigation must drop them first —
    // otherwise a stale overlay keeps showing no matter which menu
    // option is tapped.
    val clearOverlays: () -> Unit = {
        showQuickTerminal = false
        showGlobalSearch = false
    }
    // Root back stack: forward root-screen moves push the current screen,
    // system back pops it. The app exits only at Home with an empty stack.
    val rootBackStack = remember { mutableStateListOf<RootScreen>() }
    val selectRootScreen: (RootScreen) -> Unit = {
        if (it != rootScreen) {
            rootBackStack.add(rootScreen)
            if (rootBackStack.size > 20) rootBackStack.removeAt(0)
        }
        viewModel.hideWorkspace()
        clearOverlays()
        rootScreen = it
    }
    val popRootScreen: () -> Unit = {
        val previous = rootBackStack.removeLastOrNull()
        clearOverlays()
        rootScreen = previous ?: RootScreen.HOME
    }
    // System back at root level: pop the root-screen stack. Registered
    // before the drawer content so sub-screen, dialog and workspace
    // handlers (registered later) win while they are enabled. Disabled
    // at Home with an empty stack, so back still exits the app there.
    BackHandler(enabled = rootBackStack.isNotEmpty() || rootScreen != RootScreen.HOME) {
        popRootScreen()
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

    // A finished setup never gates on account login again: an expired
    // session or a guest choice lands on the dashboard and signing in
    // again happens from Settings. Only an unfinished setup, or an
    // explicit sign in request, shows this screen.
    val showAuthScreen = state.startupStage != StartupStage.CHECKING &&
        com.codeair.mhe.model.shouldGateWithAuth(
            onboardingComplete = state.onboardingComplete,
            guestDismissed = guestDismissedAuth,
            unauthenticated = authState is AuthState.Unauthenticated,
            explicitRequest = showAuthModal,
        )

    if (showAuthScreen) {
        AuthScreen(
            viewModel = authViewModel,
            onContinueAsGuest = {
                guestDismissedAuth = true
                guestPrefs.guestAuthDismissed = true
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

    // What's New: once after an update, never on a fresh install.
    val whatsNewPrefs = remember { com.codeair.mhe.data.AppPreferences(context) }
    var showWhatsNew by remember {
        mutableStateOf(
            state.startupStage == StartupStage.READY &&
                shouldShowWhatsNew(whatsNewPrefs.lastSeenVersionCode, BuildConfig.VERSION_CODE),
        )
    }
    androidx.compose.runtime.LaunchedEffect(state.startupStage) {
        if (state.startupStage == StartupStage.READY) {
            if (whatsNewPrefs.lastSeenVersionCode == 0) {
                whatsNewPrefs.lastSeenVersionCode = BuildConfig.VERSION_CODE
            } else if (shouldShowWhatsNew(whatsNewPrefs.lastSeenVersionCode, BuildConfig.VERSION_CODE)) {
                showWhatsNew = true
            }
        }
    }
    if (showWhatsNew) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                whatsNewPrefs.lastSeenVersionCode = BuildConfig.VERSION_CODE
                showWhatsNew = false
            },
            title = { Text(androidx.compose.ui.res.stringResource(com.codeair.mhe.R.string.whats_new)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WHATS_NEW_NOTES.forEach { note -> Text("• $note") }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    whatsNewPrefs.lastSeenVersionCode = BuildConfig.VERSION_CODE
                    showWhatsNew = false
                }) { Text(androidx.compose.ui.res.stringResource(com.codeair.mhe.R.string.got_it)) }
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
                recents = state.sessionHistory,
                onRenameRecent = viewModel::renameRecentChat,
                onDeleteRecent = viewModel::deleteRecentChat,
                onPinRecent = viewModel::setRecentChatPinned,
                onArchiveRecent = viewModel::setRecentChatArchived,
                onShareRecent = viewModel::shareRecentChat,
                onExportRecent = { session ->
                    exportChatFileName(session.recentTitle) to viewModel.exportTextForRecent(session)
                },
                onSearchRecents = viewModel::searchRecentChats,
                onCompose = { clearOverlays(); viewModel.createQuickProject() },
                onSearch = { clearOverlays(); showGlobalSearch = true },
                executionMode = state.executionMode,
                onSelectExecutionMode = viewModel::setExecutionMode,
                onOpenBrowser = {
                    val project = state.activeProject
                    if (project != null) {
                        clearOverlays()
                        requestedWorkspaceTab = WorkspaceTab.PREVIEW
                        viewModel.openProject(project)
                    } else {
                        viewModel.showToast("Open a project first to use Browser")
                        selectRootScreen(RootScreen.PROJECTS)
                    }
                },
                onClose = { drawerScope.launch { drawerState.close() } },
                drawerOpen = drawerState.targetValue == DrawerValue.Open,
                pendingApproval = state.pendingApproval != null,
                onOpenApproval = {
                    clearOverlays()
                    requestedWorkspaceTab = WorkspaceTab.CHAT
                    state.activeProject?.let { viewModel.openProject(it) }
                },
            )
        },
    ) {
    Box(Modifier.fillMaxSize()) {
    when {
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
            selectedAgent = state.onboardingAgentKind ?: state.agentKind,
            selectedProvider = state.onboardingProviderKind ?: state.provider.kind,
            initialStep = state.onboardingStep,
            missingCoreChecks = state.startupMissingChecks,
            themeMode = state.themeMode,
            onToggleTheme = viewModel::toggleTheme,
            onToggleStack = viewModel::toggleDevStack,
            onSelectAgent = viewModel::selectAgent,
            onProgress = viewModel::saveOnboardingProgress,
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
                onExploreFirst = viewModel::exploreWithoutApiKey,
                onToggleTheme = viewModel::toggleTheme,
                onBackToSetup = viewModel::backToSetup,
            )
        state.startupStage == StartupStage.MODEL_SETUP -> ProviderSetupScreen(
            initial = state.provider,
            onboarding = true,
            agentKind = state.agentKind,
            initialStep = state.onboardingStep,
            initialProviderKind = state.onboardingProviderKind,
            initialAgentKind = state.onboardingAgentKind,
            onProgress = viewModel::saveOnboardingProgress,
            onSave = viewModel::finishOnboarding,
            onExploreFirst = viewModel::exploreWithoutApiKey,
            onDiscover = viewModel::discoverModels,
            onValidate = viewModel::validateProvider,
            onSelectAgent = viewModel::chooseOnboardingAgent,
            onBack = viewModel::backToSetup,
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
                onCreateFirstProject = {
                    viewModel.finishAppTour()
                    viewModel.createQuickProject()
                },
            )
        state.readOnlyProject != null -> ReadOnlyProjectScreen(
            state = state,
            onBack = viewModel::closeReadOnlyProject,
            onContinueHere = viewModel::activateReadOnlyProject,
            onNewChat = viewModel::openReadOnlyProjectNewChat,
            onSwitchChat = viewModel::switchReadOnlyChat,
            onRenameChat = viewModel::renameReadOnlyChat,
            onDeleteChat = viewModel::deleteReadOnlyChat,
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
            onReadAttachment = viewModel::readChatAttachmentPreview,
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
            onOpenDrawer = { drawerScope.launch { drawerState.open() } },
            onNewProject = {
                viewModel.closeProject()
                projectCreateRequested = true
                selectRootScreen(RootScreen.PROJECTS)
            },
            viewModel = viewModel,
            initialWorkspaceTab = requestedWorkspaceTab,
            onWorkspaceTabConsumed = { requestedWorkspaceTab = null },
            onSelectedTabChanged = { workspaceTab = it },
            )
        }
        else -> RootScreenHost(
            state = state,
            viewModel = viewModel,
            screen = rootScreen,
            onSelectScreen = selectRootScreen,
            dailyHoursText = formatDailyHours(dailyMillis),
            projectCreateRequested = projectCreateRequested,
            onProjectCreateRequestedChange = { projectCreateRequested = it },
            projectsListState = projectsListState,
            authViewModel = authViewModel,
            onNavigateToAuth = { showAuthModal = true },
            onOpenDiagnostics = { navigator.openDiagnostics() },
            showQuickTerminal = showQuickTerminal,
            onQuickTerminalChange = { showQuickTerminal = it },
            onOpenDrawer = { drawerScope.launch { drawerState.open() } },
        )
    }
    // Approval must be visible outside the chat too: a pending approval
    // blocks the agent, so it shows as a banner on Home, Projects, the
    // chat list screens and every workspace tab except Chat itself,
    // where the in chat card already shows. Buttons work right here,
    // the user never has to hunt inside a chat to approve.
    val approvalRequest = state.pendingApproval
    if (approvalRequest != null && state.startupStage == StartupStage.READY &&
        !(state.workspaceVisible && workspaceTab == WorkspaceTab.CHAT)
    ) {
        ApprovalBanner(
            request = approvalRequest,
            projectName = state.activeProject?.name,
            onApprovalWithLevel = viewModel::answerApprovalWithLevel,
            modifier = Modifier.align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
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
    // System back with the drawer open closes the drawer. Registered
    // last in this composition so it wins over the content handlers
    // while the drawer is open; the drawer is closed by the time any
    // dialog it opened is showing, so it never steals a dialog's back.
    BackHandler(enabled = drawerState.isOpen) {
        drawerScope.launch { drawerState.close() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AntigravityOnboardingScreen(
    state: AppUiState,
    onStartLogin: () -> Unit,
    onSubmitCode: (String) -> Unit,
    onContinue: () -> Unit,
    onToggleTheme: () -> Unit,
    onBackToSetup: () -> Unit = {},
    onExploreFirst: (() -> Unit)? = null,
) {
    // System back returns to setup; no back icon in the header.
    BackHandler(onBack = onBackToSetup)
    val clipboard = LocalClipboardManager.current
    var code by rememberSaveable { mutableStateOf("") }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(compact = true)
                        Spacer(Modifier.width(9.dp))
                        Text("Set up Antigravity", fontWeight = FontWeight.Bold)
                    }
                },
                actions = { IconButton(onClick = onToggleTheme) { Icon(Icons.Default.DarkMode, "Toggle theme") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OnboardingLogo()
            Text("STEP 5 OF 5", color = PocketOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("Connect your Google account", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Conzyx runs Google's official agy CLI inside its private Linux environment. Google handles authentication and agy owns the saved session.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (state.antigravityAuth.status) {
                AntigravityAuthStatus.SIGNED_OUT, AntigravityAuthStatus.ERROR -> {
                    state.antigravityAuth.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = onStartLogin, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text("Google sign-in")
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
                            Text("Copy URL")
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
            if (onExploreFirst != null &&
                state.antigravityAuth.status != AntigravityAuthStatus.SIGNED_IN
            ) {
                ExploreFirstBlock(onExploreFirst)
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
    // Auto checked on return from Settings. No user attestation button.
    val batteryGranted = batteryWhitelisted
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
        // Auto check on return, then the primary button becomes Continue.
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
        1 -> "Let Conzyx keep working in the background.\nIn Settings, set App battery usage to Unrestricted."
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
                    if (currentStep != 1) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Shield, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(currentPrivacyNote, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 15.sp)
                        }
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
                                1 -> if (batterySettingsOpened) {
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
                                0 -> if (notificationGranted) "Next" else if (notificationDenied) "Open settings" else "Allow"
                                1 -> if (batterySettingsOpened) "Continue" else "Open settings"
                                else -> "Finish"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(18.dp))
                    }
                    if (currentStep == 1 && BackgroundProtectionHelper.isXiaomiDevice()) {
                        TextButton(
                            onClick = { BackgroundProtectionHelper.openOemBackgroundSettings(context) },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) {
                            Text("Open settings", fontSize = 12.sp)
                        }
                    }
                }
            }

            if (currentStep != 1) {
                Spacer(Modifier.height(16.dp))
                Text(
                    "You can change these settings later. Android may still stop exceptionally heavy work when the device is low on memory.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.5.sp,
                    lineHeight = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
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
    selectedProvider: ProviderKind = ProviderKind.CUSTOM,
    initialStep: Int = 1,
    missingCoreChecks: List<String> = emptyList(),
    themeMode: AppThemeMode = AppThemeMode.DARK,
    onToggleTheme: () -> Unit = {},
    onToggleStack: (DevStack) -> Unit,
    onSelectAgent: (AgentKind) -> Unit = {},
    onProgress: (Int, ProviderKind, AgentKind) -> Unit = { _, _, _ -> },
    onDownload: () -> Unit,
) {
    val arm64 = supportsArm64Runtime(Build.SUPPORTED_ABIS, System.getProperty("os.arch"))
    var step by rememberSaveable { mutableIntStateOf(initialStep.coerceIn(1, 4)) }
    var provider by rememberSaveable(selectedProvider) { mutableStateOf(selectedProvider) }
    val scrollState = rememberScrollState()
    LaunchedEffect(step) { scrollState.scrollTo(0) }
    LaunchedEffect(step, provider, selectedAgent) { onProgress(step, provider, selectedAgent) }
    if (step > 1) BackHandler { step -= 1 }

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
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp).verticalScroll(scrollState),
        ) {
            OnboardingLogo()
            Text("STEP $step OF 5", color = PocketOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            when (step) {
                1 -> {
                    Text("Choose agent", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Pick one coding agent.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column {
                            allAgentChoices().forEachIndexed { index, agent ->
                                AgentChoiceRow(
                                    agent = agent,
                                    selected = selectedAgent == agent,
                                    onClick = {
                                        if (agent != AgentKind.ANTIGRAVITY && provider !in providersForAgent(agent)) {
                                            provider = when (agent) {
                                                AgentKind.CODEX -> ProviderKind.OPENAI
                                                AgentKind.CUSTOM -> ProviderKind.CUSTOM
                                                AgentKind.DEEPSEEK_HARNESS -> ProviderKind.DEEPSEEK
                                                else -> ProviderKind.CLAUDE
                                            }
                                        }
                                        onSelectAgent(agent)
                                    },
                                )
                                if (index != allAgentChoices().lastIndex) {
                                    HorizontalDivider(modifier = Modifier.padding(start = 62.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
                2 -> {
                    Text("Connect AI", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (selectedAgent == AgentKind.ANTIGRAVITY) "Google login happens after install." else "Pick one AI provider.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(16.dp))
                    if (selectedAgent == AgentKind.ANTIGRAVITY) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Google account", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Antigravity uses your Google account. No API key is needed.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                )
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(420.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            LazyColumn(Modifier.fillMaxSize()) {
                                itemsIndexed(allProviderChoices()) { index, item ->
                                    ProviderChoiceRow(
                                        provider = item,
                                        selected = provider == item,
                                        note = if (item !in providersForAgent(selectedAgent)) {
                                            "Uses ${agentForProvider(item, selectedAgent).title}"
                                        } else null,
                                        onClick = {
                                            provider = item
                                            onSelectAgent(agentForProvider(item, selectedAgent))
                                        },
                                    )
                                    if (index != allProviderChoices().lastIndex) {
                                        HorizontalDivider(modifier = Modifier.padding(start = 54.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    Text("Choose tools", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Optional tools start off. Pick only what you need.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp)
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column {
                            val tools = DevStack.entries.filter { it != DevStack.BROWSER }
                            tools.forEachIndexed { index, stack ->
                                DevStackChoiceRow(
                                    stack = stack,
                                    selected = stack == DevStack.WEB || stack in selectedStacks,
                                    locked = stack == DevStack.WEB,
                                    lockedReason = if (stack == DevStack.WEB) "Web is included with Core runtime." else null,
                                    onClick = { onToggleStack(stack) },
                                )
                                if (index != tools.lastIndex) {
                                    HorizontalDivider(modifier = Modifier.padding(start = 62.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
                else -> {
                    val optionalTools = selectedStacks.filter { it != DevStack.WEB && it != DevStack.BROWSER }.toSet()
                    val totalMb = com.codeair.mhe.model.setupDownloadMb(selectedAgent, optionalTools)
                    Text("Review setup", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Only this will download.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SummaryRow("Core runtime", "69 MB")
                            SummaryRow(selectedAgent.title, if (selectedAgent == AgentKind.CUSTOM) "Included" else "${com.codeair.mhe.model.agentDownloadMb(selectedAgent)} MB")
                            SummaryRow(
                                if (selectedAgent == AgentKind.ANTIGRAVITY) "Google account" else provider.title,
                                "After install",
                            )
                            optionalTools.forEach { tool ->
                                SummaryRow(tool.label, "${com.codeair.mhe.model.toolDownloadMb(tool)} MB")
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            SummaryRow("Total download", "$totalMb MB", bold = true)
                            SummaryRow("Estimated time", setupTimeEstimate(optionalTools))
                        }
                    }
                    if (missingCoreChecks.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text("Setup check found:", color = PocketOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        missingCoreChecks.forEach { check ->
                            Text("• $check", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                    if (!arm64) {
                        Spacer(Modifier.height(12.dp))
                        Text("This device is not supported.", color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (step > 1) {
                    OutlinedButton(onClick = { step -= 1 }, modifier = Modifier.weight(1f).height(52.dp)) {
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        if (step < 4) step += 1 else {
                            onProgress(5, provider, selectedAgent)
                            onDownload()
                        }
                    },
                    enabled = step < 4 || arm64,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(if (step < 4) "Continue" else if (arm64) "Install Conzyx" else "Not supported", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.width(12.dp))
        Text(value, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontSize = 14.sp)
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
            Text(conciseDescription, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 15.sp)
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
            val agentIcon = when (agent) {
                AgentKind.CLAUDE_CODE -> R.drawable.ic_agent_claude
                AgentKind.DEEPSEEK_HARNESS -> R.drawable.ic_agent_deepseek
                AgentKind.ANTIGRAVITY -> R.drawable.ic_agent_antigravity
                AgentKind.CODEX -> R.drawable.ic_agent_codex
                AgentKind.CUSTOM -> null
            }
            if (agentIcon != null) {
                androidx.compose.foundation.Image(
                    painter = painterResource(id = agentIcon),
                    contentDescription = agent.title,
                    modifier = Modifier.size(24.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                )
            } else {
                Icon(Icons.Default.Code, agent.title, tint = accent, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Column {
                Text(
                    agent.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
                if (agent == AgentKind.DEEPSEEK_HARNESS) {
                    Spacer(Modifier.height(4.dp))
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
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(agent.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 15.sp)
            Spacer(Modifier.height(1.dp))
            if (agent.downloadNote.isNotBlank()) Text(agent.downloadNote, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 15.sp)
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
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "INSTALLING",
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
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Estimated ${setupTimeEstimate(state.selectedDevStacks)}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    state.startupBytes?.let { (downloaded, total) ->
                        Spacer(Modifier.height(3.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.weight(1f))
                            // Percent, size, speed and time left from
                            // the real bytes, same line everywhere.
                            Text(
                                downloadProgressLine(
                                    downloadProgressInfo(
                                        downloaded,
                                        total,
                                        state.startupSpeedBytesPerSec,
                                    ),
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            // Stall warning: if no new byte arrives for 15 seconds the user
            // sees exactly that, instead of a silent frozen screen.
            var lastBytesSeen by remember { mutableLongStateOf(-1L) }
            var lastBytesAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
            var stallSeconds by remember { mutableLongStateOf(0L) }
            val currentBytes = state.startupBytes?.first ?: -1L
            LaunchedEffect(currentBytes) {
                if (currentBytes != lastBytesSeen) {
                    lastBytesSeen = currentBytes
                    lastBytesAt = System.currentTimeMillis()
                    stallSeconds = 0L
                }
            }
            LaunchedEffect(Unit) {
                while (true) {
                    delay(1_000L)
                    stallSeconds = (System.currentTimeMillis() - lastBytesAt) / 1_000L
                }
            }
            if (currentBytes >= 0L && stallSeconds >= 15L) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "No data for $stallSeconds seconds. Check internet, download resumes automatically from where it stopped.",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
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
                    ) { Text("Latest") }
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
    // System back returns to setup; no back icon in the header.
    BackHandler(onBack = onBackToSetup)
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
                    Text("Copy logs")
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
                    Text("Internet settings")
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
                Text("Setup options")
            }
        }
    }
}

private fun formatMegabytes(bytes: Long): String = "%.1f MB".format(bytes / 1_048_576.0)

// Download progress in MB alone reads "0.0 MB · 0%" for the first ~50 KB
// and on slow links for minutes, which looks exactly like a stuck
// download. Show KB until the first megabyte so movement is visible.
private fun formatDownloadBytes(bytes: Long): String =
    if (bytes < 1_048_576) "${bytes / 1024} KB" else formatMegabytes(bytes)

@OptIn(ExperimentalMaterial3Api::class)
// Drawer: Chat first, destinations, Daily hours, and Recents.
/** One item inside a screen's three-dot menu. */
data class HeaderMenuItem(
    val label: String,
    val enabled: Boolean = true,
    val icon: ImageVector? = null,
    val onClick: () -> Unit,
)

/**
 * The one header on every screen: hamburger left, page name beside it.
 * Papa order 30 Dec 2026: no back icon in any header on any page.
 * System back (gesture or button) returns to the previous screen.
 * On chat screens the right cluster is exactly chat plus then the
 * three-dot menu, so the scratchpad pill and working spinner sit in
 * the left cluster beside the page name. Workspace destinations live
 * in the three-dot menu. On other screens existing actions sit before
 * the three-dot menu. A long page name never shrinks: on chat
 * screens only the first word shows, whole, at normal size beside
 * the hamburger, token chip beside it on the left; on other screens
 * it stays at normal size in a capped width and scrolls slowly as
 * a marquee.
 */
@Composable
fun ConzyxHeader(
    onMenuClick: () -> Unit,
    menuItems: List<HeaderMenuItem>,
    title: String? = null,
    onNewChat: (() -> Unit)? = null,
    chatPlusIcon: Boolean = false,
    isWorking: Boolean = false,
    workspaceMenuItems: List<HeaderMenuItem>? = null,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    headerAction: @Composable () -> Unit = {},
    applyStatusBarsPadding: Boolean = true,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val chatPlus = onNewChat != null && chatPlusIcon
    // Existing actions other than back, chat plus and the three-dot
    // menu: New chat text button, headerAction (scratchpad pill on
    // workspace chat, refresh on Projects GitHub), working spinner and
    // Workspace grid. Their placement is decided by the clusters below.
    val otherActions: @Composable () -> Unit = {
        if (onNewChat != null && !chatPlusIcon) {
            OutlinedButton(
                onClick = onNewChat,
                modifier = Modifier.height(36.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            ) {
                Text(
                    "New chat",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.width(4.dp))
        }
        headerAction()
        if (isWorking) {
            CircularProgressIndicator(
                Modifier.padding(end = 4.dp).size(18.dp),
                strokeWidth = 2.dp,
            )
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyStatusBarsPadding) Modifier.statusBarsPadding() else Modifier)
            .height(48.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMenuClick, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.Menu, contentDescription = "Open menu")
        }
        if (chatPlus) {
            // LEFT CLUSTER: page name, then scratchpad pill and working
            // spinner beside it. The whole left cluster is ONE weighted
            // row that fills every pixel before the right cluster, so
            // chat plus and the three-dot menu sit at the extreme
            // right end with zero empty space after them. Root cause
            // of the 31 Dec 2026 screenshot: title weight(1f,
            // fill = false) beside Spacer(weight(1f)) split the free
            // width in two, the short title left its half unused, and
            // that unused half landed after the three-dot icon.
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!title.isNullOrBlank()) {
                    // Chat header: only the first word of the chat
                    // name, whole, at normal size. No weight and no
                    // width cap, so the word takes its natural width
                    // first and is never cut or shrunk. The token
                    // chip in otherActions stays right beside it on
                    // the left, the spacer absorbs the rest.
                    HeaderPageTitle(title, firstWordOnly = true)
                }
                otherActions()
                Spacer(Modifier.weight(1f))
            }
        } else if (title.isNullOrBlank()) {
            Spacer(Modifier.weight(1f))
        } else {
            HeaderPageTitle(title, Modifier.weight(1f))
        }
        // RIGHT CLUSTER: chat screens show chat plus then the
        // three-dot menu only. Other screens show existing actions,
        // three-dot menu last. No back icon anywhere (30 Dec 2026).
        if (chatPlus) {
            IconButton(onClick = { onNewChat?.invoke() }, modifier = Modifier.size(40.dp)) {
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Filled.Chat,
                        contentDescription = "Project chats",
                        modifier = Modifier.size(22.dp),
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.BottomEnd).size(13.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }
            }
        } else {
            otherActions()
        }
        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.MoreVert, contentDescription = "More options")
        }
        // Papa order 1 Jan 2027, repeated 2 Jan 2027: the three dot
        // menu opens as a clean drawer in the centre of the screen,
        // wide, never as a narrow dropdown stuck to the right edge.
        if (menuExpanded) {
            Dialog(onDismissRequest = { menuExpanded = false },
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(0.88f).widthIn(max = 420.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        items(menuItems + workspaceMenuItems.orEmpty()) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (item.enabled) 1f else 0.4f)
                                    .clickable(enabled = item.enabled) {
                                        menuExpanded = false
                                        item.onClick()
                                    }
                                    .padding(horizontal = 20.dp, vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (item.icon != null) {
                                    Icon(
                                        item.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.width(16.dp))
                                }
                                Text(item.label, fontSize = 16.sp, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Page name beside the hamburger. Papa order 2 Jan 2027: never show
 * the full chat name squeezed in tiny text wasting header space.
 * Chat screens (firstWordOnly): only the first word of the chat
 * name, whole, at normal 18sp size, no marquee, no shrink even if
 * that one word is long; the token chip stays beside it on the
 * left. Ellipsis at the same 18sp is only the fallback if a single
 * word alone is wider than the whole header space.
 * Other screens: normal 18sp in a capped 120dp width, a longer
 * name scrolls slowly as a marquee instead of shrinking, and a
 * short name that fits does not scroll.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HeaderPageTitle(
    title: String,
    modifier: Modifier = Modifier,
    firstWordOnly: Boolean = false,
) {
    val displayTitle = if (firstWordOnly) {
        title.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
    } else {
        title
    }
    Box(
        modifier = modifier.padding(end = 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = displayTitle,
            modifier = if (firstWordOnly) {
                Modifier
            } else {
                Modifier
                    .widthIn(max = 120.dp)
                    .basicMarquee(
                        iterations = Int.MAX_VALUE,
                        initialDelayMillis = 1_200,
                        delayMillis = 1_200,
                        velocity = 20.dp,
                    )
            },
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConzyxDrawer(
    currentScreen: RootScreen,
    onNavigate: (RootScreen) -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenGitHub: () -> Unit = {},
    onOpenMetaBridge: () -> Unit = {},
    onOpenRecent: (com.codeair.mhe.session.PersistedAgentSession) -> Unit = {},
    dailyHoursText: String = "0 min",
    recents: List<com.codeair.mhe.session.PersistedAgentSession> = emptyList(),
    onRenameRecent: (com.codeair.mhe.session.PersistedAgentSession, String) -> Unit = { _, _ -> },
    onDeleteRecent: (com.codeair.mhe.session.PersistedAgentSession) -> Unit = {},
    onPinRecent: (com.codeair.mhe.session.PersistedAgentSession, Boolean) -> Unit = { _, _ -> },
    onArchiveRecent: (com.codeair.mhe.session.PersistedAgentSession, Boolean) -> Unit = { _, _ -> },
    onShareRecent: (com.codeair.mhe.session.PersistedAgentSession) -> Unit = {},
    onExportRecent: (com.codeair.mhe.session.PersistedAgentSession) -> Pair<String, String> = { "chat.md" to "" },
    onSearchRecents: suspend (String) -> List<RecentChatHit> = { visibleRecents(recents) },
    onCompose: () -> Unit = {},
    onSearch: () -> Unit = {},
    executionMode: ExecutionMode = ExecutionMode.UNIFIED,
    onSelectExecutionMode: (ExecutionMode) -> Unit = {},
    onOpenBrowser: () -> Unit = {},
    onClose: () -> Unit,
    // True while the drawer is open: the drawer content slides + fades in
    // with it (Freebuff video 22-26s), instead of popping in instantly.
    drawerOpen: Boolean = false,
    pendingApproval: Boolean = false,
    onOpenApproval: () -> Unit = {},
) {
    var drawerSearchOpen by remember { mutableStateOf(false) }
    var drawerSearchQuery by remember { mutableStateOf("") }
    var recentActionSession by remember { mutableStateOf<com.codeair.mhe.session.PersistedAgentSession?>(null) }
    // Full transcript search: blank query is the default Recents list
    // (archived hidden, pinned on top); a query searches message words
    // too and includes archived chats, off the main thread.
    var recentHits by remember { mutableStateOf(visibleRecents(recents)) }
    LaunchedEffect(drawerSearchQuery, recents) {
        if (drawerSearchQuery.isBlank()) {
            recentHits = visibleRecents(recents)
        } else {
            delay(250)
            recentHits = onSearchRecents(drawerSearchQuery)
        }
    }
    // Export saves the chat file where the user picks. No permission.
    val drawerContext = LocalContext.current
    var pendingExportText by remember { mutableStateOf<String?>(null) }
    val exportChatLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown"),
        onResult = { uri ->
            val text = pendingExportText
            pendingExportText = null
            if (uri != null && text != null) {
                val written = runCatching {
                    drawerContext.contentResolver.openOutputStream(uri)?.use { output ->
                        output.write(text.toByteArray(Charsets.UTF_8))
                    } ?: error("No output stream")
                }.isSuccess
                Toast.makeText(
                    drawerContext,
                    if (written) "Chat exported" else "Export failed",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        },
    )
    recentActionSession?.let { session ->
        RecentTitleActionsDialog(
            session = session,
            onDismiss = { recentActionSession = null },
            onRename = { title -> onRenameRecent(session, title); recentActionSession = null },
            onDelete = { onDeleteRecent(session); recentActionSession = null },
            onPin = { pinned -> onPinRecent(session, pinned); recentActionSession = null },
            onArchive = { archived -> onArchiveRecent(session, archived); recentActionSession = null },
            onShare = { onShareRecent(session); recentActionSession = null },
            onExport = {
                val (fileName, text) = onExportRecent(session)
                pendingExportText = text
                recentActionSession = null
                exportChatLauncher.launch(fileName)
            },
        )
    }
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
            DrawerNavItem("Chat", Icons.AutoMirrored.Filled.Chat, currentScreen == RootScreen.HOME) { onNavigate(RootScreen.HOME); onClose() }
            if (pendingApproval) {
                DrawerNavItem("Approval needed", Icons.Default.Warning, false, badge = "1", subtitle = "Agent is waiting for your decision") { onOpenApproval(); onClose() }
            }
            DrawerNavItem("Projects", Icons.Default.Folder, currentScreen == RootScreen.PROJECTS) { onNavigate(RootScreen.PROJECTS); onClose() }
            DrawerNavItem("Agents", Icons.Default.SmartToy, currentScreen == RootScreen.AGENT) { onNavigate(RootScreen.AGENT); onClose() }
            DrawerNavItem("Browser", Icons.Default.Language, false) { onOpenBrowser(); onClose() }
            DrawerNavItem("Skills", Icons.Default.Extension, currentScreen == RootScreen.SKILLS) { onNavigate(RootScreen.SKILLS); onClose() }
            DrawerNavItem("Meta bridge", Icons.Default.SmartToy, false) { onOpenMetaBridge(); onClose() }
            if (recentHits.isEmpty() && drawerSearchQuery.isNotBlank() && recents.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text(
                    "No chats found",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
                )
            }
            if (recentHits.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text(
                    "Recents",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
                )
                recentHits.take(if (drawerSearchQuery.isBlank()) 6 else 20).forEach { hit ->
                    val session = hit.session
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                onClick = { onOpenRecent(session); onClose() },
                                onLongClick = { recentActionSession = session },
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (session.pinned) {
                            Icon(
                                Icons.Default.PushPin,
                                contentDescription = "Pinned",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                session.recentTitle,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subtitle = hit.snippet
                                ?: if (session.archived) "Archived" else null
                            if (subtitle != null) {
                                Text(
                                    if (session.archived && hit.snippet != null) {
                                        "Archived · $subtitle"
                                    } else subtitle,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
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
                }
            }
        }
        }
        // Bottom bar: new chat edit
        // icon, search icon that becomes a cross while search is open,
        // settings icon, and the Search chats box under it.
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { onCompose(); onClose() }, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "New chat", modifier = Modifier.size(24.dp))
                }
                IconButton(
                    onClick = {
                        drawerSearchOpen = !drawerSearchOpen
                        if (!drawerSearchOpen) drawerSearchQuery = ""
                    },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        if (drawerSearchOpen) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = if (drawerSearchOpen) "Close search" else "Search",
                        modifier = Modifier.size(24.dp),
                    )
                }
                IconButton(onClick = { onNavigate(RootScreen.SETTINGS); onClose() }, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", modifier = Modifier.size(24.dp))
                }
            }
            if (drawerSearchOpen) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = drawerSearchQuery,
                    onValueChange = { drawerSearchQuery = it },
                    placeholder = { Text("Search chats") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        }
    }
}

/** Papa order 2 Jan 2027: long press a Recent chat title for Rename
 * and Delete. Chat management adds Pin, Archive, Share and Export in
 * the same menu. Clean centred menu, then rename field or delete
 * confirm. Buttons stay 1 or 2 words. */
@Composable
private fun RecentTitleActionsDialog(
    session: com.codeair.mhe.session.PersistedAgentSession,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onPin: (Boolean) -> Unit = {},
    onArchive: (Boolean) -> Unit = {},
    onShare: () -> Unit = {},
    onExport: () -> Unit = {},
) {
    var step by remember(session.sessionId) { mutableStateOf("menu") }
    var title by remember(session.sessionId) { mutableStateOf(session.recentTitle) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.88f).widthIn(max = 420.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
                when (step) {
                    "rename" -> {
                        Text("Rename chat", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onDismiss) { Text("Cancel", maxLines = 1, softWrap = false) }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = { if (title.isNotBlank()) onRename(title.trim()) }, enabled = title.isNotBlank()) {
                                Text("Save", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                    "delete" -> {
                        Text("Delete chat", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "This conversation will be permanently removed.",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onDismiss) { Text("Cancel", maxLines = 1, softWrap = false) }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = onDelete,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            ) { Text("Delete", maxLines = 1, softWrap = false) }
                        }
                    }
                    else -> {
                        Text(
                            session.recentTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(8.dp))
                        RecentActionRow(
                            icon = Icons.Default.PushPin,
                            label = if (session.pinned) "Unpin" else "Pin",
                        ) { onPin(!session.pinned) }
                        RecentActionRow(
                            icon = Icons.Default.Archive,
                            label = if (session.archived) "Unarchive" else "Archive",
                        ) { onArchive(!session.archived) }
                        RecentActionRow(
                            icon = Icons.Default.Share,
                            label = "Share",
                        ) { onShare() }
                        RecentActionRow(
                            icon = Icons.Default.Download,
                            label = "Export",
                        ) { onExport() }
                        RecentActionRow(
                            icon = Icons.Default.Edit,
                            label = "Rename",
                        ) { step = "rename" }
                        RecentActionRow(
                            icon = Icons.Default.Delete,
                            label = "Delete",
                            tint = MaterialTheme.colorScheme.error,
                        ) { step = "delete" }
                    }
                }
            }
        }
    }
}

/** One long press menu row: icon and label centred as one group. */
@Composable
private fun RecentActionRow(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = tint ?: MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.width(16.dp))
        Text(
            label,
            fontSize = 16.sp,
            color = tint ?: MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun DrawerNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badge: String? = null,
    trailing: String? = null,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp), tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, softWrap = false)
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
    projectCreateRequested: Boolean = false,
    onProjectCreateRequestedChange: (Boolean) -> Unit = {},
    // Hoisted to the app root with the drawer, so the workspace and
    // overlays open the same menu as the root screens.
    showQuickTerminal: Boolean = false,
    onQuickTerminalChange: (Boolean) -> Unit = {},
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
                    onStartGitHubImport = viewModel::startGitHubImportWithOptions,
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
                RootScreen.SKILLS -> key(screen) {
                SkillsScreen(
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
                    skillFolders = state.skillFolders,
                    onInstallBuiltinSkill = viewModel::installBuiltinSkill,
                    onSetSkillFolder = viewModel::setSkillFolder,
                    onSkillCapabilities = viewModel::skillCapabilities,
                    activeAgentKindTitle = state.agentKind.title,
                    activeProjectName = state.activeProject?.name.orEmpty(),
                    activeProjectId = state.activeProject?.id,
                    onOpenDrawer = onOpenDrawer,
                    onNewChat = viewModel::createQuickProject,
                )
                }
                RootScreen.SETTINGS -> SettingsScreen(
                    state = state,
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
                    onInstallAppUpdate = viewModel::installAppUpdate,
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
                    onUpdateToolPermission = viewModel::updateToolPermission,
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
        // Papa 2 Jan 2027: Terminal is its own full screen, never a
        // half open bottom sheet over Home.
        BackHandler(onBack = { onQuickTerminalChange(false) })
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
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
                compactHeader = false,
                title = "Terminal",
                onShareLogToChat = viewModel.let { vm -> { log -> vm.shareTerminalLogToChat(log) } },
            )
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
    initialProviderKind: ProviderKind? = null,
    initialAgentKind: AgentKind? = null,
    onProgress: (Int, ProviderKind, AgentKind) -> Unit = { _, _, _ -> },
    onBack: (() -> Unit)? = null,
    onSave: (ProviderProfile, String) -> Unit,
    onDiscover: suspend (ProviderProfile, String) -> ModelDiscoveryResult,
    onValidate: suspend (ProviderProfile, String, List<DiscoveredModel>) -> ConnectionValidation,
    onSelectAgent: (AgentKind) -> Unit,
    onToggleTheme: (() -> Unit)? = null,
    themeMode: AppThemeMode = AppThemeMode.DARK,
    onExploreFirst: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    // Agent and provider were already asked once in setup steps 1 and 2.
    // Onboarding here is login only, step 5. It never recreates the agent
    // or provider screens. Settings keeps provider then details.
    var step by rememberSaveable(agentKind) {
        mutableIntStateOf(if (onboarding) 3 else 2)
    }
    var selectedAgent by rememberSaveable(agentKind, initialAgentKind) {
        mutableStateOf(initialAgentKind ?: agentKind)
    }
    var selected by rememberSaveable(agentKind, initialProviderKind) {
        mutableStateOf(initialProviderKind ?: initial.kind)
    }
    var baseUrl by rememberSaveable(agentKind, selected) {
        mutableStateOf(
            if (initial.kind == selected) initial.baseUrl.ifBlank { selected.defaultBaseUrl }
            else selected.defaultBaseUrl,
        )
    }
    var model by rememberSaveable(agentKind, selected) {
        mutableStateOf(
            if (initial.kind == selected) initial.model.ifBlank { selected.defaultModel }
            else selected.defaultModel,
        )
    }
    var dshApi by rememberSaveable(agentKind, selected) {
        mutableStateOf(if (initial.kind == selected) initial.dshApi.ifBlank { "anthropic-messages" } else "anthropic-messages")
    }
    var apiKey by rememberSaveable(agentKind) { mutableStateOf("") }

    LaunchedEffect(step, selected, selectedAgent) {
        if (onboarding) onProgress(if (step == 3) 5 else step, selected, selectedAgent)
    }

    val handleBack: (() -> Unit)? = when {
        !onboarding && step > 2 -> { { step = 2 } }
        onBack != null -> onBack
        else -> null
    }

    if (handleBack != null) {
        BackHandler(onBack = handleBack)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(compact = true)
                        Spacer(Modifier.width(9.dp))
                        Text(if (onboarding) "Set up Conzyx" else "AI Provider & Settings", fontWeight = FontWeight.Bold)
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
            if (onboarding) {
                OnboardingLogo()
                StepDots(5, 5)
            }
            Spacer(Modifier.height(16.dp))
            when (step) {
                2 -> ProviderChoiceStep(
                    selected = selected,
                    selectedAgent = selectedAgent,
                    onSelected = {
                        if (selected != it) {
                            selected = it
                            selectedAgent = agentForProvider(it, selectedAgent)
                            baseUrl = it.defaultBaseUrl
                            model = it.defaultModel
                            apiKey = ""
                        }
                    },
                    onBack = null,
                    onContinue = {
                        val targetAgent = if (selectedAgent == AgentKind.ANTIGRAVITY) {
                            AgentKind.ANTIGRAVITY
                        } else {
                            agentForProvider(selected, selectedAgent)
                        }
                        selectedAgent = targetAgent
                        if (onboarding) onProgress(5, selected, targetAgent)
                        step = 3
                        if (targetAgent != agentKind) onSelectAgent(targetAgent)
                    },
                )
                else -> ProviderCredentialsStep(
                    stepLabel = if (onboarding) "STEP 5 OF 5" else "STEP 3 OF 3",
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
                )
            }
            if (onboarding && onExploreFirst != null) {
                ExploreFirstBlock(onExploreFirst)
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
private fun StepDots(step: Int, total: Int = 3) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(total) { index ->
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
    selectedAgent: AgentKind,
    onSelected: (ProviderKind) -> Unit,
    onBack: (() -> Unit)? = null,
    onContinue: () -> Unit,
) {
    Column {
        Text("STEP 2 OF 3", color = PocketOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(10.dp))
        Text("Connect AI", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            if (selectedAgent == AgentKind.ANTIGRAVITY) "Google login happens next." else "Pick one AI provider.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(16.dp))
        if (selectedAgent == AgentKind.ANTIGRAVITY) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Google account", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Antigravity uses your Google account. No API key is needed.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth().height(420.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(allProviderChoices()) { index, provider ->
                        ProviderChoiceRow(
                            provider = provider,
                            selected = selected == provider,
                            note = if (provider !in providersForAgent(selectedAgent)) {
                                "Uses ${agentForProvider(provider, selectedAgent).title}"
                            } else null,
                            onClick = { onSelected(provider) },
                        )
                        if (index != allProviderChoices().lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(start = 54.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (onBack != null) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f).height(52.dp)) { Text("Back") }
            }
            Button(onClick = onContinue, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(14.dp)) {
                Text("Continue", fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ProviderChoiceRow(
    provider: ProviderKind,
    selected: Boolean,
    note: String? = null,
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
            Icon(
                when (provider) {
                    ProviderKind.CUSTOM -> Icons.Default.Code
                    ProviderKind.LLM_ROUTER -> Icons.Default.Hub
                    ProviderKind.NVIDIA_NIM -> Icons.Default.Memory
                    ProviderKind.OPENCODE_ZEN -> Icons.Default.Terminal
                    else -> Icons.Default.AutoAwesome
                },
                provider.title,
                tint = accent,
                modifier = Modifier.size(19.dp),
            )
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
                note ?: provider.subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                lineHeight = 15.sp,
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
    stepLabel: String = "STEP 3 OF 3",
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
            stepLabel = stepLabel,
            token = apiKey,
            hasStoredToken = hasStoredSecret,
            onToken = onApiKey,
            onSave = onSave,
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
                Text(stepLabel, color = PocketOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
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
                        supportingText = { Text("Exact model ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = { if (models.isEmpty()) discoverModels() else showModels = true },
                enabled = baseUrl.isNotBlank() && hasKey && !isDiscovering && !isValidating,
                modifier = Modifier.height(54.dp),
            ) { Text("Models") }
            Button(
                    onClick = {
                        if (model.isBlank()) { discoverModels(); return@Button }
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
                    enabled = baseUrl.isNotBlank() && hasKey && !isDiscovering && !isValidating,
                    modifier = Modifier.weight(1f).height(54.dp),
                ) {
                    if (isValidating) {
                        CircularProgressIndicator(Modifier.size(17.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(7.dp))
                    }
                    Text(if (isValidating || isDiscovering) "Checking" else "Continue")
            }
            }
    }
}

@Composable
private fun ClaudeSubscriptionCredentialsStep(
    stepLabel: String = "STEP 3 OF 3",
    token: String,
    hasStoredToken: Boolean,
    onToken: (String) -> Unit,
    onSave: () -> Unit,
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
                Text(stepLabel, color = PocketOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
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
                Text("Continue")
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
            Text(
                "YouTube Brief",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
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
    else -> ProjectSubScreen.LIST
}

/** Composer right slot: exactly one action. After a prompt is sent the
 * field is empty and the task runs, so the slot shows Stop only, never
 * Send beside it. Typing a new prompt while running brings Send back in
 * the same slot so the queue action stays reachable. */
internal enum class ComposerAction { SEND, STOP }

internal fun composerAction(isRunning: Boolean, canSend: Boolean): ComposerAction =
    if (isRunning && !canSend) ComposerAction.STOP else ComposerAction.SEND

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
    onNewChat: () -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    var prompt by rememberSaveable { mutableStateOf("") }
    var toolsOpen by rememberSaveable { mutableStateOf(false) }
    var showYouTubeBrief by rememberSaveable { mutableStateOf(false) }
    val homeKeyboard = LocalSoftwareKeyboardController.current
    val homeFocus = LocalFocusManager.current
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
                homeKeyboard?.hide()
                homeFocus.clearFocus()
                onStartPrompt(videoPrompt)
            },
        )
        return
    }
    Scaffold(
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                title = "Home",
                menuItems = listOf(
                    HeaderMenuItem("New chat") { onNewChat() },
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
                androidx.compose.foundation.Image(
                    painter = painterResource(id = R.drawable.conzyx_logo),
                    contentDescription = "Conzyx logo",
                    modifier = Modifier.size(58.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                )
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
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(
                                enabled = homeCanSend,
                                onClick = {
                                    val text = prompt.trim()
                                    if (text.isNotBlank()) {
                                        prompt = ""
                                        homeKeyboard?.hide()
                                        homeFocus.clearFocus()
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
    onStartGitHubImport: (String, Boolean) -> Unit = { _, _ -> },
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
    var showRecents by rememberSaveable { mutableStateOf(false) }
    var showNewProjectSheet by rememberSaveable { mutableStateOf(false) }
    var projectSearchQuery by rememberSaveable { mutableStateOf("") }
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
    if (showRecents) {
        RecentsScreen(
            sessions = state.sessionHistory,
            projects = projects,
            onBack = { showRecents = false },
            onOpenProject = { project -> onOpen(project) },
            onOpenDrawer = onOpenDrawer,
        )
    } else if (projectSubScreen != ProjectSubScreen.LIST) {
        Scaffold(
            topBar = {
                ConzyxHeader(
                    onMenuClick = onOpenDrawer,
                    title = when (projectSubScreen) {
                        ProjectSubScreen.NEW -> "New project"
                        ProjectSubScreen.IMPORT -> "Import project"
                        ProjectSubScreen.IMPORT_GIT -> "Clone Git repository"
                        ProjectSubScreen.IMPORT_GITHUB -> "GitHub"
                        ProjectSubScreen.UPDATE -> "App update"
                        ProjectSubScreen.LIST -> null
                    },
                    menuItems = listOf(
                        HeaderMenuItem("Search projects") { showGlobalSearch = true },
                        HeaderMenuItem("Toggle theme") { onToggleTheme() },
                        HeaderMenuItem("Settings") { onSettings() },
                    ),
                    headerAction = {
                        if (projectSubScreen == ProjectSubScreen.IMPORT_GITHUB &&
                            state.githubAuthStatus == GitHubAuthStatus.CONNECTED
                        ) {
                            IconButton(
                                onClick = onRefreshGitHub,
                                enabled = !state.githubRepositoriesLoading,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(Icons.Default.Refresh, "Refresh repositories")
                            }
                        }
                    },
                    onBack = {
                        when (projectSubScreen) {
                            ProjectSubScreen.NEW -> {
                                projectSubScreen = ProjectSubScreen.LIST
                                startFrom = "blank"
                                defaultBranch = "main"
                                autoCheckpoints = true
                                selectedSkillTemplate = ""
                                selectedFolderUri = null
                                selectedFolderName = null
                                selectedTemplate = com.codeair.mhe.workspace.ProjectTemplate.NONE
                            }
                            ProjectSubScreen.IMPORT_GIT,
                            ProjectSubScreen.IMPORT_GITHUB -> projectSubScreen = ProjectSubScreen.LIST
                            else -> projectSubScreen = ProjectSubScreen.LIST
                        }
                    },
                )
            },
        ) { padding ->
        when (projectSubScreen) {
            ProjectSubScreen.NEW -> {
                Column(
                    Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
                            Text("Select folder", fontSize = 12.sp)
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
                    ) { Text(if (startFrom == "github") "Continue" else "Create project", maxLines = 1, softWrap = false) }
                }
            }
            ProjectSubScreen.IMPORT -> {
                Column(
                    Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
                    Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
                                projectSubScreen = ProjectSubScreen.LIST
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text(if (state.gitCloneRunning) "Cancel clone" else "Cancel") }
                        Button(
                            enabled = gitUrl.isNotBlank() && !state.gitCloneRunning,
                            onClick = { onCloneGit(gitUrl); projectSubScreen = ProjectSubScreen.LIST; gitUrl = "" },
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
                    Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
                            Button(onClick = onStartGitHubLogin, modifier = Modifier.fillMaxWidth()) {
                                Text(if (state.githubAuthStatus == GitHubAuthStatus.ERROR) "Try again" else "Sign in")
                            }
                        }
                        GitHubAuthStatus.STARTING -> Column(modifier = Modifier.fillMaxWidth()) {
                            // Real progress, never a bare spinner: percent,
                            // downloaded size, total size, speed, time left.
                            DownloadProgressCard(
                                message = state.githubMessage ?: "Starting GitHub sign-in…",
                                fraction = state.githubInstallFraction ?: 0f,
                                downloadedBytes = state.githubDownloadedBytes,
                                totalBytes = state.githubTotalBytes,
                                bytesPerSecond = state.githubBytesPerSecond,
                            )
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
                                Text("New code")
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
                                            projectSubScreen = ProjectSubScreen.LIST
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
                            TextButton(onClick = { onCancelGitClone(); projectSubScreen = ProjectSubScreen.LIST }) { Text("Cancel clone") }
                        } else {
                            if (state.githubAuthStatus == GitHubAuthStatus.CONNECTED) {
                                // Proper styled buttons, not plain text.
                                Button(onClick = { projectSubScreen = ProjectSubScreen.LIST }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Close") }
                                OutlinedButton(onClick = { onDisconnectGitHub(); projectSubScreen = ProjectSubScreen.LIST }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Disconnect") }
                            } else if (state.githubAuthStatus != GitHubAuthStatus.STARTING) {
                                TextButton(onClick = { projectSubScreen = ProjectSubScreen.LIST }) { Text("Cancel") }
                            }
                        }
                    }
                }
            }
            ProjectSubScreen.UPDATE -> {
                state.appUpdate?.let { update ->
                Column(
                    Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    // Issue 9 anchoring: every line anchors to the start
                    // edge, full width, left aligned. Nothing hugs the
                    // right edge or gets clipped.
                    horizontalAlignment = Alignment.Start,
                ) {
                        val canInstall = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()
                        val downloading = state.appUpdateStatus == AppUpdateStatus.DOWNLOADING
                        val installing = state.appUpdateStatus == AppUpdateStatus.INSTALLING
                        val readyToInstall = state.appUpdateStatus == AppUpdateStatus.READY_TO_INSTALL ||
                            state.appUpdateStatus == AppUpdateStatus.PERMISSION_REQUIRED
                        val total = state.appUpdateTotalBytes
                        val downloaded = state.appUpdateDownloadedBytes
                        val progress = if (total > 0) (downloaded.toFloat() / total).coerceIn(0f, 1f) else 0f
                    Text("What is new", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                    // The What's-new list is the REAL release notes from the
                    // manifest / GitHub release body, split into lines.
                    // Blank notes fall back to one honest line, never to
                    // invented changelog entries.
                    val whatsNew = update.notes.lineSequence()
                        .map { it.trim().trimStart('-', '•', '*').trim() }
                        .filter { it.isNotBlank() }
                        .toList()
                    if (whatsNew.isEmpty()) {
                        Text("Get the latest improvements and fixes for Conzyx.", fontSize = 13.sp, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
                            whatsNew.forEach { line ->
                                Text("• $line", fontSize = 13.sp, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                    if (update.sizeBytes > 0) Text("Download size: ${formatMegabytes(update.sizeBytes)}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                    Text(
                        "The update also arrives as a system notification if you close the app.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!canInstall && readyToInstall) {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Allow ‘Install unknown apps’ for Conzyx. Without this permission, Android will not install the update.", fontSize = 13.sp, textAlign = TextAlign.Start, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    if (downloading) {
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                        Text(
                            "Downloading " + downloadProgressLine(
                                downloadProgressInfo(
                                    downloaded,
                                    total.takeIf { it > 0L },
                                    state.appUpdateBytesPerSecond,
                                ),
                            ),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (readyToInstall) Text("Download verified. Tap Install update to open the Android installer.", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                    if (installing) Text("Android installer opened. Tap Install in the system prompt to finish. If no prompt appeared, tap Open installer again.", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                    state.appUpdateError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth()) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (downloading) {
                            OutlinedButton(onClick = onCancelUpdateDownload, modifier = Modifier.weight(1f).height(52.dp)) {
                                Text("Cancel", color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                            }
                        }
                        OutlinedButton(onClick = { projectSubScreen = ProjectSubScreen.LIST }, modifier = Modifier.weight(1f).height(52.dp)) {
                            Text("Later", textAlign = TextAlign.Center)
                        }
                        Button(
                            enabled = !downloading,
                            colors = pocketCtaColors(),
                            onClick = {
                                if (!canInstall && (readyToInstall || installing) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    // Install step only: system permission
                                    // screen for Conzyx, then straight back
                                    // into the installer on return.
                                    permissionLauncher.launch(
                                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")),
                                    )
                                } else {
                                    onInstallUpdate()
                                }
                            },
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) {
                            Text(textAlign = TextAlign.Center, text = when {
                                downloading -> "Downloading…"
                                !canInstall && (readyToInstall || installing) -> "Grant permission"
                                readyToInstall -> "Install update"
                                installing -> "Open installer"
                                state.appUpdateError != null -> "Retry update"
                                else -> "Update now"
                            })
                        }
                    }
                }
                }
            }
            ProjectSubScreen.LIST -> {}
        }
        }
    } else {
    Scaffold(
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                title = "Projects",
                menuItems = listOf(
                    HeaderMenuItem("Search projects") { showGlobalSearch = true },
                    HeaderMenuItem("Toggle theme") { onToggleTheme() },
                    HeaderMenuItem("Settings") { onSettings() },
                ),
                onBack = onBackHome,
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewProjectSheet = true },
                shape = RoundedCornerShape(18.dp),
                containerColor = PocketOrange,
                contentColor = Color.Black,
                modifier = Modifier.size(56.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = "New project", modifier = Modifier.size(28.dp))
            }
        },
    ) { padding ->
        val visibleProjects = if (projectSearchQuery.isBlank()) projects else projects.filter {
            it.name.contains(projectSearchQuery.trim(), ignoreCase = true)
        }
        Box(Modifier.fillMaxSize().padding(padding)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                OutlinedTextField(
                    value = projectSearchQuery,
                    onValueChange = { projectSearchQuery = it },
                    placeholder = { Text("Search projects", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(19.dp)) },
                    trailingIcon = {
                        if (projectSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { projectSearchQuery = "" }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                )
                if (state.projectImporting || state.gitCloneRunning) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = PocketOrange)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (state.gitCloneRunning) "Cloning\u2026" else "Importing\u2026",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                (state.projectImportMessage ?: state.gitCloneMessage)?.let { message ->
                    Spacer(Modifier.height(6.dp))
                    Text(message, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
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
            if (visibleProjects.isEmpty()) {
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
                                if (projectSearchQuery.isBlank()) "No projects yet" else "No matching projects",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                if (projectSearchQuery.isBlank()) "Tap + to create your first project." else "Try a different search.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp,
                            )
                        }
                    }
                }
            } else {
                items(visibleProjects, key = { it.id }) { project ->
                    ProjectCard(
                        project = project,
                        taskRunning = state.isRunning && state.activeProject?.id == project.id,
                        terminalRunning = state.projectTerminalRunning && state.activeProject?.id == project.id,
                        onOpen = { onOpen(project) },
                        onRename = { onRenameProject(project.id, it) },
                        onDelete = { onDeleteProject(project.id) },
                        onNewChat = { onNewChat(project) },
                    )
                }
            }
        }
        // Smooth scrolling blur: content fades at top and bottom edges
        // as it scrolls under them, in both directions.
        Box(
            Modifier.fillMaxWidth().height(28.dp).align(Alignment.TopCenter)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(MaterialTheme.colorScheme.background, Color.Transparent),
                    ),
                ),
        )
        Box(
            Modifier.fillMaxWidth().height(36.dp).align(Alignment.BottomCenter)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(Color.Transparent, MaterialTheme.colorScheme.background),
                    ),
                ),
        )
        }
        if (showNewProjectSheet) {
            ModalBottomSheet(onDismissRequest = { showNewProjectSheet = false }) {
                Column(
                    Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 10.dp),
                ) {
                    NewProjectSheetRow(Icons.Default.Edit, "Create new") {
                        showNewProjectSheet = false
                        projectSubScreen = ProjectSubScreen.NEW
                    }
                    NewProjectSheetRow(Icons.Default.Code, "Import from GitHub") {
                        showNewProjectSheet = false
                        projectSubScreen = ProjectSubScreen.IMPORT_GITHUB
                        if (state.githubAuthStatus == GitHubAuthStatus.CONNECTED && state.githubRepositories.isEmpty()) onRefreshGitHub()
                    }
                    NewProjectSheetRow(Icons.Default.Download, "Import from ZIP", showDivider = false) {
                        showNewProjectSheet = false
                        importZipLauncher.launch("*/*")
                    }
                }
            }
        }
    }
    } // else: project list
}

@Composable
private fun NewProjectSheetRow(
    icon: ImageVector,
    label: String,
    showDivider: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(shape = RoundedCornerShape(11.dp), color = PocketOrange.copy(alpha = 0.14f), modifier = Modifier.size(38.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = PocketOrange, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
    if (showDivider) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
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
        Row(Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(12.dp), color = PocketOrange.copy(alpha = 0.14f), modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Folder, null, Modifier.size(22.dp), tint = PocketOrange)
                }
            }
            Spacer(Modifier.width(12.dp))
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
                        text = { Text("New chat", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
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
    // Archived chats leave Recents (search still finds them); pinned
    // chats sit in their own group on top.
    val visibleSessions = sessions.filterNot { it.archived }
    val grouped = visibleSessions.filterNot { it.pinned }
        .sortedByDescending { it.updatedAt }.groupBy { session ->
            when (session.updatedAt / 86_400_000L) {
                todayDay -> "Today"
                todayDay - 1 -> "Yesterday"
                else -> "Earlier"
            }
        } + mapOf("Pinned" to sortRecents(visibleSessions.filter { it.pinned }))
    val order = listOf("Pinned", "Today", "Yesterday", "Earlier")
    Scaffold(
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                title = "Recents",
                menuItems = listOf(
                    HeaderMenuItem("Search projects") { showGlobalSearch = true },
                ),
                onBack = onBack,
            )
        },
    ) { padding ->
        if (visibleSessions.isEmpty()) {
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
                                        session.recentTitle.ifBlank { "Agent run" },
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
                                    if (session.pinned) DetailBadge("Pinned")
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
    onContinueHere: () -> Unit,
    onNewChat: () -> Unit,
    onSwitchChat: (String) -> Unit = {},
    onRenameChat: (String, String) -> Unit = { _, _ -> },
    onDeleteChat: (String) -> Unit = {},
    onOpenDrawer: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val project = state.readOnlyProject ?: return
    val activeChat = state.readOnlyProjectChats.firstOrNull { it.id == state.readOnlyChatId }
    val listState = rememberLazyListState()
    var chatSubScreen by rememberSaveable(saver = ChatSubScreenSaver) { mutableStateOf(ChatSubScreen.CHAT) }
    var showChats by rememberSaveable { mutableStateOf(false) }

    if (showChats) {
        ChatSwitcherDialog(
            chats = state.readOnlyProjectChats,
            activeChatId = state.readOnlyChatId,
            switchingEnabled = true,
            onDismiss = { showChats = false },
            onCreate = {
                showChats = false
                onNewChat()
            },
            onSwitch = { chatId ->
                onSwitchChat(chatId)
                showChats = false
                chatSubScreen = ChatSubScreen.CHAT
            },
            onRename = onRenameChat,
            onDelete = onDeleteChat,
        )
    }

    LaunchedEffect(state.readOnlyChatId) {
        if (state.readOnlyMessages.isNotEmpty()) listState.scrollToItem(state.readOnlyMessages.lastIndex)
    }

    Scaffold(
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                title = when (chatSubScreen) {
                    ChatSubScreen.PLAN -> "Plan"
                    ChatSubScreen.APPROVALS -> "Approval"
                    ChatSubScreen.CHAT -> activeChat?.title?.takeIf { it.isNotBlank() } ?: project.name
                },
                onNewChat = { showChats = true },
                chatPlusIcon = true,
                menuItems = listOf(
                    HeaderMenuItem("Open project") { onContinueHere() },
                ),
                onBack = if (chatSubScreen != ChatSubScreen.CHAT) {
                    { chatSubScreen = ChatSubScreen.CHAT }
                } else {
                    onBack
                },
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
                chatSubScreen = chatSubScreen,
                onChatSubScreenChange = { chatSubScreen = it },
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
    onSwitchChat: (String) -> Unit = {},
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
    onReadAttachment: suspend (ChatAttachment) -> String = { "" },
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
    onSelectedTabChanged: (WorkspaceTab) -> Unit = {},
) {
    val context = LocalContext.current
    var showTerminalLeavePrompt by remember { mutableStateOf(false) }
    val requestLeave: () -> Unit = {
        if (state.projectTerminalRunning) showTerminalLeavePrompt = true else onBack()
    }
    if (showTerminalLeavePrompt) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showTerminalLeavePrompt = false },
            title = { Text("Terminal is running") },
            text = { Text("Stop it, or keep it running in the background?") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showTerminalLeavePrompt = false
                    onTerminalStop()
                    onBack()
                }) { Text("Stop") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showTerminalLeavePrompt = false
                    onBack()
                }) { Text("Keep running") }
            },
        )
    }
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
        if (chatItemCount <= 0) return@LaunchedEffect
        if (shouldAutoScrollChat(userScrolledUp, chatListState.canScrollForward, chatListState.isScrollInProgress)) {
            chatListState.scrollToItem(chatItemCount - 1)
        }
    }

    var selectedTab by rememberSaveable { mutableStateOf(WorkspaceTab.CHAT) }
    var showUsageDetail by remember { mutableStateOf(false) }
    var showTaskBoard by remember { mutableStateOf(false) }
    if (showUsageDetail) {
        UsageDetailDialog(state.providerUsage) { showUsageDetail = false }
    }
    if (showTaskBoard) {
        TaskBoardDialog(
            entries = buildTaskBoard(
                history = state.sessionHistory,
                activeRunning = state.isRunning,
                activeProjectId = state.activeProject?.id,
                activeProjectTitle = state.activeProject?.name,
                activeChatId = state.activeChatId,
                activeTaskTitle = state.currentTaskRequest,
                nowMillis = System.currentTimeMillis(),
            ),
            onOpenEntry = { entry ->
                showTaskBoard = false
                val project = state.projects.firstOrNull { it.id == entry.projectId }
                if (project != null) {
                    viewModel?.openProject(project)
                    if (entry.chatId.isNotBlank()) viewModel?.switchChat(entry.chatId)
                    selectedTab = WorkspaceTab.CHAT
                }
            },
            onDismiss = { showTaskBoard = false },
        )
    }
    var chatSubScreen by rememberSaveable(saver = ChatSubScreenSaver) { mutableStateOf(ChatSubScreen.CHAT) }
    LaunchedEffect(selectedTab) { onSelectedTabChanged(selectedTab) }
    // Agent terminal sync: bash opens the live terminal panel inside
    // chat. No tab jump, no auto return. Other projects only badge.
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
    // CDP live entry (Phase A): the agent's attached browser tab, if any.
    // Null when no attach file exists. The floating live-browser button and
    // the bottom Browser nav both land on the attached tab through this.
    val agentDrive by (viewModel?.agentBrowserDrive?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<AgentBrowserAttachState?>(null) })
    val browserControl by (viewModel?.browserControl?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<BrowserControlState?>(null) })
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
        if (selectedTab != WorkspaceTab.CHAT) selectedTab = WorkspaceTab.CHAT else requestLeave()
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
    var showRenameChat by rememberSaveable { mutableStateOf(false) }
    var renameChatText by rememberSaveable { mutableStateOf("") }
    var showCommandPalette by rememberSaveable { mutableStateOf(false) }
    // Modes shows the Build/Unified/Plan pills below and the Scratchpad
    // pill in the header together; toggling Modes off hides both.
    var showWorkspaceControls by rememberSaveable { mutableStateOf(false) }
    var dismissedScratchpadKey by rememberSaveable { mutableStateOf<String?>(null) }
    val scratchpadKey = scratchpadDismissalKey(state.scratchpadItems)
    val scratchpadVisibility = scratchpadHeaderVisibility(
        items = state.scratchpadItems,
        isRunning = state.isRunning,
        modesVisible = showWorkspaceControls,
        dismissed = dismissedScratchpadKey == scratchpadKey,
    )
    // A completed task list stays highlighted briefly, then leaves on
    // its own. Clicking the highlighted pill dismisses it sooner.
    LaunchedEffect(scratchpadVisibility, scratchpadKey) {
        if (scratchpadVisibility == ScratchpadHeaderVisibility.COMPLETED_HIGHLIGHT) {
            delay(5_000)
            dismissedScratchpadKey = scratchpadKey
        }
    }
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
            pendingApproval = state.pendingApproval != null,
            switchingEnabled = !state.isRunning,
            onDismiss = { showChats = false },
            onCreate = {
                onCreateChat()
                if (!state.isRunning) {
                    showChats = false
                    chatSubScreen = ChatSubScreen.CHAT
                    selectedTab = WorkspaceTab.CHAT
                }
            },
            onSwitch = { chatId ->
                onSwitchChat(chatId)
                showChats = false
                chatSubScreen = ChatSubScreen.CHAT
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
    if (showRenameChat && state.activeChatId != null) {
        AlertDialog(
            onDismissRequest = { showRenameChat = false },
            title = { Text("Rename chat") },
            text = {
                OutlinedTextField(
                    value = renameChatText,
                    onValueChange = { renameChatText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.activeChatId?.let { onRenameChat(it, renameChatText.trim()) }
                        showRenameChat = false
                    },
                    enabled = renameChatText.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameChat = false }) { Text("Cancel") }
            },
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
                    title = when {
                        selectedTab == WorkspaceTab.CHAT && chatSubScreen == ChatSubScreen.PLAN -> "Plan"
                        selectedTab == WorkspaceTab.CHAT && chatSubScreen == ChatSubScreen.APPROVALS -> "Approval"
                        selectedTab == WorkspaceTab.CHAT ->
                            state.projectChats.firstOrNull { it.id == state.activeChatId }?.title
                                ?.takeIf { it.isNotBlank() }
                                ?: state.activeProject?.name
                                ?: "Chat"
                        else -> selectedTab.label
                    },
                    onNewChat = { showChats = true },
                    chatPlusIcon = true,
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
                    },
                    isWorking = state.isRunning,
                    headerAction = {
                        if (selectedTab == WorkspaceTab.CHAT) {
                            UsageMeterChip(state.providerUsage) { showUsageDetail = true }
                        }
                        if (selectedTab == WorkspaceTab.CHAT &&
                            scratchpadVisibility != ScratchpadHeaderVisibility.HIDDEN
                        ) {
                            val completed = scratchpadVisibility ==
                                ScratchpadHeaderVisibility.COMPLETED_HIGHLIGHT
                            ScratchpadPill(
                                isExpanded = state.scratchpadExpanded,
                                isCompletedHighlight = completed,
                                onClick = {
                                    if (completed) {
                                        dismissedScratchpadKey = scratchpadKey
                                    } else {
                                        onToggleScratchpad()
                                    }
                                },
                            )
                        }
                    },
                    onBack = if (selectedTab == WorkspaceTab.CHAT && chatSubScreen != ChatSubScreen.CHAT) {
                        { chatSubScreen = ChatSubScreen.CHAT }
                    } else {
                        requestLeave
                    },
                    // Workspace quick-switch, on the chat top bar only:
                    // Chat is the current screen, so it is not listed.
                    workspaceMenuItems = if (selectedTab == WorkspaceTab.CHAT) {
                        buildList {
                            add(HeaderMenuItem("Browser", icon = Icons.Default.Language) {
                                selectedTab = WorkspaceTab.PREVIEW
                            })
                            add(HeaderMenuItem("Open in browser", icon = Icons.Default.OpenInNew) {
                                val target = state.previewUrl?.takeIf { it.isNotBlank() }
                                    ?: "https://www.google.com"
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(target)),
                                    )
                                }
                            })
                            add(HeaderMenuItem("Files", icon = Icons.Default.Folder) {
                                selectedTab = WorkspaceTab.FILES
                            })
                            add(HeaderMenuItem("Studio", icon = Icons.Default.CallMerge) {
                                selectedTab = WorkspaceTab.STUDIO
                            })
                            add(HeaderMenuItem("Changes", icon = Icons.Default.Code) {
                                selectedTab = WorkspaceTab.CHANGES
                            })
                            add(
                                HeaderMenuItem(
                                    if (state.agentTerminalRunningProjects.isNotEmpty() ||
                                        state.agentTerminalDoneProjects.isNotEmpty()
                                    ) "Terminal ●" else "Terminal",
                                    icon = Icons.Default.Terminal,
                                ) { selectedTab = WorkspaceTab.TERMINAL },
                            )
                            add(HeaderMenuItem("Tasks", icon = Icons.Default.Schedule) {
                                showTaskBoard = true
                            })
                            add(HeaderMenuItem("Share preview", icon = Icons.Default.Share) {
                                val shareable = shareablePreviewUrl(state.previewUrl)
                                if (shareable == null) {
                                    Toast.makeText(
                                        context,
                                        "Preview is local only. No public deploy link exists yet.",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                } else {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareable)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(send, "Share preview"))
                                    }
                                }
                            })
                            if (state.activeChatId != null) {
                                add(HeaderMenuItem("Rename", icon = Icons.Default.Edit) {
                                    renameChatText = state.projectChats
                                        .firstOrNull { it.id == state.activeChatId }
                                        ?.title.orEmpty()
                                    showRenameChat = true
                                })
                            }
                            if (state.isRunning) {
                                add(HeaderMenuItem("End session", icon = Icons.Default.Stop) {
                                    onStop()
                                })
                            }
                        }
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
                    chatSubScreen = chatSubScreen,
                    onChatSubScreenChange = { chatSubScreen = it },
                    listState = chatListState,
                    taskStartedAtMillis = state.workSegmentStartedAtMillis ?: state.taskStartedAtMillis,
                    taskFinishedAtMillis = state.taskFinishedAtMillis,
                    thinkingActive = state.liveThinking,
                    agentKind = state.agentKind,
                    workspaceFiles = state.workspaceFiles,
                    skills = state.skills,
                    pendingAttachments = state.pendingAttachments,
                    onAttach = {
                        attachmentLauncher.launch(arrayOf("*/*"))
                    },
                    onPrepareCameraPhoto = onPrepareCameraPhoto,
                    onCameraPhotoTaken = onCameraPhotoTaken,
                    sharedTextPrefill = sharedTextPrefill,
                    onSharedTextPrefillConsumed = onSharedTextPrefillConsumed,
                    onRemoveAttachment = onRemoveAttachment,
                    onOpenAttachment = onOpenAttachment,
                    onReadAttachment = onReadAttachment,
                    onSaveAttachment = {
                        saveTargetAttachment = it
                        saveAttachmentLauncher.launch(it.displayName)
                    },
                    onRunInTerminal = { command ->
                        // Run it now: preparing a draft left the command sitting
                        // in the terminal input until the user pressed Send.
                        selectedTab = WorkspaceTab.TERMINAL
                        onTerminalOpened()
                        onTerminalRun(command)
                    },
                    executionMode = state.executionMode,
                    onSelectExecutionMode = onSelectExecutionMode,
                    onOpenModel = onOpenModel,
                    scratchpadItems = state.scratchpadItems,
                    scratchpadExpanded = state.scratchpadExpanded,
                    scratchpadVisible =
                        scratchpadVisibility != ScratchpadHeaderVisibility.HIDDEN,
                    onToggleScratchpad = onToggleScratchpad,
                    showWorkspaceControls = showWorkspaceControls,
                    onToggleWorkspaceControls = {
                        showWorkspaceControls = !showWorkspaceControls
                    },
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
                    terminalLines = state.projectTerminalLines,
                    terminalLiveOutput = state.projectTerminalLiveOutput,
                    terminalRunning = state.projectTerminalRunning,
                    terminalCommand = state.projectTerminalCommand,
                    terminalCwd = state.projectTerminalCwd,
                    terminalExitCode = state.agentTerminalExitCode,
                    terminalPanelVisible = state.agentTerminalPanelProjectId ==
                        state.activeProject?.id && state.activeProject != null,
                    otherTerminalRunning = state.agentTerminalRunningProjects
                        .count { it != state.activeProject?.id },
                    onTerminalInput = { viewModel?.sendAgentTerminalInput(it) },
                    onTerminalStop = { viewModel?.stopAgentTerminal() },
                    liveBrowserAttach = agentDrive,
                    liveBrowserControl = browserControl,
                    onTakeOverBrowser = { viewModel?.takeOverBrowserTab() },
                    onStopBrowser = { viewModel?.stopBrowserTab() },
                    onResumeBrowser = { viewModel?.resumeBrowserTab() },
                    onOpenFullBrowser = openLiveBrowserTab,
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
                        onUndoStep = { viewModel?.undoLastStep() },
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
                    browserControl = browserControl,
                    onStopBrowserTab = { viewModel?.stopBrowserTab() },
                    onResumeBrowserTab = { viewModel?.resumeBrowserTab() },
                    // Meta Automation login flow: navigate once to the login
                    // page, then clear the request.
                    openUrlRequest = metaAutomationUrlRequest,
                    onOpenUrlRequestConsumed = onOpenUrlRequestConsumed,
                    onOpenDrawer = onOpenDrawer,
                )
                }
                // CDP live entry (Phase A): floating button at the top of the
                // tab content while the agent drives a browser tab. Tap jumps
                // straight to the live tab. Hidden on PREVIEW itself, where
                // the attached tab is already showing.
                if ((agentDrive != null || browserControl != null) && selectedTab != WorkspaceTab.PREVIEW && selectedTab != WorkspaceTab.CHAT) {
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
    pendingApproval: Boolean = false,
) {
    var renamingChatId by rememberSaveable { mutableStateOf<String?>(null) }
    var renameTitle by rememberSaveable { mutableStateOf("") }
    var deletingChatId by rememberSaveable { mutableStateOf<String?>(null) }
    // Pinned chats on top; archived chats hidden unless open right now,
    // so archiving the open chat never makes it vanish from under the user.
    val visibleChats = chats
        .filter { !it.archived || it.id == activeChatId }
        .sortedWith(
            compareByDescending<ProjectChat> { it.pinned }
                .thenByDescending { it.updatedAtMillis },
        )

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
                if (visibleChats.isEmpty()) {
                    Text("No chats yet. Tap New chat to start your first conversation.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(visibleChats, key = { it.id }) { chat ->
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
                                        if (chat.id == activeChatId && pendingApproval) "Approval needed in this chat"
                                        else if (chat.archived) "Archived"
                                        else if (chat.id == activeChatId) "Current chat" else "Saved conversation",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (chat.pinned) {
                                    Icon(
                                        Icons.Default.PushPin,
                                        contentDescription = "Pinned",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary,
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
                                if (chat.id == activeChatId && pendingApproval) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = PocketOrange) {
                                        Text("1 approval", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF241107), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), maxLines = 1, softWrap = false)
                                    }
                                } else if (chat.id == activeChatId) {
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
                            Text("Use folder")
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
                            Text("Bind folder")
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

/** Chat sub-screens: the message list stays one job (chat); the plan
 * and a pending approval each get their own screen. The live process
 * stays inline in the chat. Mirrors AgentSubScreen. */
internal enum class ChatSubScreen { CHAT, PLAN, APPROVALS }

/** Old saved RUN state from before the inline process change restores to chat. */
private val ChatSubScreenSaver =
    androidx.compose.runtime.saveable.Saver<androidx.compose.runtime.MutableState<ChatSubScreen>, String>(
        save = { it.value.name },
        restore = {
            mutableStateOf(
                runCatching { ChatSubScreen.valueOf(it) }.getOrDefault(ChatSubScreen.CHAT),
            )
        },
    )

/** Parent sub-screen for back navigation (null = chat). */
internal fun chatSubScreenParent(sub: ChatSubScreen): ChatSubScreen? = when (sub) {
    ChatSubScreen.CHAT -> null
    else -> ChatSubScreen.CHAT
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
    chatSubScreen: ChatSubScreen = ChatSubScreen.CHAT,
    onChatSubScreenChange: (ChatSubScreen) -> Unit = {},
    listState: LazyListState,
    taskStartedAtMillis: Long?,
    taskFinishedAtMillis: Long?,
    thinkingActive: Boolean,
    agentKind: AgentKind,
    workspaceFiles: List<WorkspaceEntry>,
    // Issue 10: installed skills for /skill autocomplete in the composer.
    skills: List<SkillInfo> = emptyList(),
    pendingAttachments: List<ChatAttachment>,
    onAttach: () -> Unit,
    // P2b: camera capture (see WorkspaceScreen for the contract).
    onPrepareCameraPhoto: () -> Uri? = { null },
    onCameraPhotoTaken: (Uri, Boolean) -> Unit = { _, _ -> },
    // P2c: text shared from another app, prefilled into the composer once.
    sharedTextPrefill: String? = null,
    onSharedTextPrefillConsumed: () -> Unit = {},
    // Settings → Integrations voice row: open the commands list once.
    onRemoveAttachment: (String) -> Unit,
    onOpenAttachment: (ChatAttachment) -> Unit,
    onReadAttachment: suspend (ChatAttachment) -> String = { "" },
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
    scratchpadVisible: Boolean = false,
    onToggleScratchpad: () -> Unit = {},
    showWorkspaceControls: Boolean = false,
    onToggleWorkspaceControls: () -> Unit = {},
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
    onNewProject: () -> Unit = {},
    // Gap fix (home 1.9/1.14): real project, branch and model for the
    // new-chat mode explanation; real workflow runs and the checkpoint
    // flag for the live-trace summary rows.
    projectName: String? = null,
    branch: String? = null,
    modelName: String = "",
    workflowRuns: List<com.codeair.mhe.network.GitHubWorkflowRun> = emptyList(),
    checkpointSaved: Boolean = false,
    terminalLines: List<TerminalOutputLine> = emptyList(),
    terminalLiveOutput: String = "",
    terminalRunning: Boolean = false,
    terminalCommand: String? = null,
    terminalCwd: String = "/workspace",
    terminalExitCode: Int? = null,
    terminalPanelVisible: Boolean = false,
    otherTerminalRunning: Int = 0,
    onTerminalInput: (String) -> Unit = {},
    onTerminalStop: () -> Unit = {},
    liveBrowserAttach: AgentBrowserAttachState? = null,
    liveBrowserControl: BrowserControlState? = null,
    onTakeOverBrowser: () -> Unit = {},
    onStopBrowser: () -> Unit = {},
    onResumeBrowser: () -> Unit = {},
    onOpenFullBrowser: () -> Unit = {},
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
    var toolsOpen by rememberSaveable { mutableStateOf(false) }
    var toolsMenuHeightPx by remember { mutableStateOf(0) }
    val plusRotation by animateFloatAsState(
        targetValue = if (toolsOpen) 45f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tools_toggle_rotation",
    )
    var showYouTubeDialog by rememberSaveable { mutableStateOf(false) }
    var showVoiceStatus by rememberSaveable { mutableStateOf(false) }
    var mentionQuery by remember { mutableStateOf<String?>(null) }
    var activeCommentTarget by remember { mutableStateOf<Triple<String, String?, String>?>(null) }
    val chatScope = rememberCoroutineScope()
    val chatKeyboard = LocalSoftwareKeyboardController.current
    val chatFocus = LocalFocusManager.current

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
                chatKeyboard?.hide()
                chatFocus.clearFocus()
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
    BackHandler(enabled = chatSubScreen != ChatSubScreen.CHAT) {
        chatSubScreenParent(chatSubScreen)?.let { onChatSubScreenChange(it) }
    }
    val activeRoadmapMessage = messages.lastOrNull { !it.fromUser && it.roadmap != null }
    val pendingApproval = approval?.takeIf { lastTaskOutcome == null }
    if (chatSubScreen != ChatSubScreen.CHAT) {
        when (chatSubScreen) {
            ChatSubScreen.PLAN -> {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
            ChatSubScreen.APPROVALS -> {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
            visible = scratchpadVisible && scratchpadExpanded && scratchpadItems.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column {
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
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Crash fix (2026-10-13): keys must be unique even if the message
                // list ever holds two rows with the same id (duplicate ids used
                // to throw IllegalArgumentException and kill the app). The index
                // suffix guarantees uniqueness; the id prefix keeps item identity
                // stable for the append-only chat list.
                if (messages.isEmpty() && !isRunning && liveProcess.isEmpty() && !thinkingActive && approval == null && liveBrowserAttach == null && liveBrowserControl == null) {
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
                    }
                    if (message.text.isNotBlank() || message.attachments.isNotEmpty() ||
                        message.workItems.isEmpty()
                    ) {
                        MessageBubble(
                            message = message,
                            isStreaming = rawMessage.id == streamingMessageId,
                            onRunInTerminal = onRunInTerminal,
                            onOpenAttachment = onOpenAttachment,
                            onReadAttachment = onReadAttachment,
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
                            onOpenPlan = { onChatSubScreenChange(ChatSubScreen.PLAN) },
                        )
                    }
                }
                if (liveProcess.isNotEmpty() || thinkingActive) {
                    item(key = "live-claude-process") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                }
                if (liveBrowserAttach != null || liveBrowserControl != null) {
                    item(key = "live-browser-card") {
                        LiveBrowserCard(
                            attach = liveBrowserAttach,
                            control = liveBrowserControl,
                            onTakeOver = onTakeOverBrowser,
                            onStop = onStopBrowser,
                            onResume = onResumeBrowser,
                            onOpenFullBrowser = onOpenFullBrowser,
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
                            onClick = { onChatSubScreenChange(ChatSubScreen.APPROVALS) },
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
        if (terminalPanelVisible) {
            EmbeddedTerminalPanel(
                lines = terminalLines,
                liveOutput = terminalLiveOutput,
                isRunning = terminalRunning,
                command = terminalCommand,
                cwd = terminalCwd,
                exitCode = terminalExitCode,
                otherRunning = otherTerminalRunning,
                onInput = onTerminalInput,
                onStop = onTerminalStop,
            )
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
                    visible = modesControlsVisibility(showWorkspaceControls).showModePills,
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

                // Issue 10: /skill autocomplete. Shows while the skill name
                // is being typed; a tap fills the name so the task can be
                // written after it. Hidden once the task starts.
                val skillQuery = skillAutocompleteQuery(prompt)
                val skillSuggestions = if (skillQuery == null) {
                    emptyList()
                } else {
                    skillAutocompleteSuggestions(skills, skillQuery)
                }
                if (skillSuggestions.isNotEmpty()) {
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
                                "Skills",
                                Modifier.padding(start = 14.dp, top = 10.dp, bottom = 5.dp),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            skillSuggestions.forEach { suggestion ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            prompt = suggestion.insertText
                                            mentionQuery = null
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(
                                            "/skill ${suggestion.name}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            suggestion.description,
                                            fontSize = 11.sp,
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
                            var webSearchOn by remember { mutableStateOf(AppPreferences(context).webSearchEnabled) }
                            Row(
                                modifier = Modifier
                                    .clickable {
                                        webSearchOn = !webSearchOn
                                        AppPreferences(context).webSearchEnabled = webSearchOn
                                        toolsOpen = false
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = if (webSearchOn) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (webSearchOn) "WebSearch: On" else "WebSearch: Off",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clickable {
                                        toolsOpen = false
                                        onToggleWorkspaceControls()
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
                                    text = "Modes",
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

                        // One slot only (Papa, 2 Jan 2027): after send, the
                        // empty composer shows Stop in the send position,
                        // never Send beside Stop eating pill width. Typing
                        // a new prompt while running swaps Send back into
                        // the same slot, so queueing still works.
                        when (composerAction(isRunning, canSend)) {
                            ComposerAction.STOP -> Box(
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
                            ComposerAction.SEND -> Box(
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clickable(
                                        enabled = canSend,
                                        onClick = {
                                            if (canSend) {
                                                onSend(prompt)
                                                prompt = ""
                                                mentionQuery = null
                                                // Send ke baad keyboard neeche:
                                                // aadha screen khaali karo taaki
                                                // kaam dikhe (Papa, 2 Jan 2027).
                                                chatKeyboard?.hide()
                                                chatFocus.clearFocus()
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
                        ModeSegOption("Build", active = isCodeMode, onClick = { onSelectMode(ExecutionMode.BUILD) })
                        ModeSegOption("Chat", active = !isCodeMode, onClick = { onSelectMode(ExecutionMode.PLAN) })
                    }
                }
            }
            Text(
                if (isCodeMode) "Build mode gives the agent your repo, terminal and GitHub tools."
                else "Chat mode answers questions only, with no file changes.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Repo and terminal access are Build mode itself: Chat mode
            // answers without changing files, so both switches follow it.
            val setMode: (Boolean) -> Unit = { on -> onSelectMode(if (on) ExecutionMode.BUILD else ExecutionMode.PLAN) }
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
                    if (isCodeMode) "Build mode is on. Ask for a change and I will edit, test and commit it here."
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
    val elapsedSeconds = startedAtMillis?.let { rememberLiveElapsedSeconds(it).toLong() } ?: 0L
    ClaudeActivityDisclosure(
        items = processItems,
        headline = activityHeadline(processItems, elapsedSeconds, thinkingActive),
        isRunning = isRunning,
        elapsedSeconds = elapsedSeconds,
    )
}

@Composable
private fun WorkBlockCard(
    message: ChatMessage,
    workflowRuns: List<com.codeair.mhe.network.GitHubWorkflowRun> = emptyList(),
    taskStartedAtMillis: Long? = null,
    checkpointSaved: Boolean = false,
) {
    // Papa reference 1 Jan 2027: every step its own line, coloured icon
    // left, bold name, light detail, chevron right, expandable outline card.
    ActivityRows(
        items = message.workItems,
        headerText = if (message.workedMillis > 0L) {
            "Worked for ${formatWorkDuration((message.workedMillis / 1_000L).coerceAtLeast(1L))}"
        } else {
            null
        },
        isRunning = false,
    )
}

@Composable
private fun ClaudeActivityDisclosure(
    items: List<ActivityItem>,
    headline: String,
    isRunning: Boolean = false,
    workflowDetail: String? = null,
    elapsedSeconds: Long = 0L,
) {
    // Papa reference 1 Jan 2027: Working header, then one line per step,
    // Thought, Run, Find files, Read, Workspace, each expandable.
    if (!isRunning && items.isEmpty()) return
    val liveItems = if (items.isEmpty()) {
        listOf(ActivityItem("Think", headline, false))
    } else {
        items
    }
    ActivityRows(
        items = liveItems,
        headerText = if (isRunning) {
            "Working for ${formatWorkDuration(elapsedSeconds.coerceAtLeast(0L))}"
        } else {
            null
        },
        isRunning = isRunning,
    )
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
    onReadAttachment: suspend (ChatAttachment) -> String = { "" },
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
    var previewAttachment by remember { mutableStateOf<ChatAttachment?>(null) }
    var userTextExpanded by remember(message.id) { mutableStateOf(false) }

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
            // Papa 2 Jan 2027: orange is the app primary, so the user
            // message sits on PocketOrange, never green. The assistant
            // message stays plain with no coloured background.
            color = if (message.fromUser) PocketOrange else Color.Transparent,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(if (message.fromUser) .88f else 1f),
        ) {
            Column(Modifier.padding(top = 12.dp, bottom = 10.dp)) {
                // Chat screen only: raw tool call markup never renders.
                val cleanText = if (message.fromUser) message.text else cleanAssistantChatText(message.text)
                val hugeText = cleanText.length > 100000
                val displayText = if (hugeText) cleanText.take(100000) + "\n\n… (message truncated for display)" else cleanText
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
                    RoadmapParser.preRoadmapText(cleanText)
                } else ""
                if (!roadmapOnly || roadmapIntro.isNotBlank()) {
                if (hugeText) {
                    MarkdownText(
                        markdown = if (roadmapOnly) roadmapIntro else displayText,
                        modifier = Modifier.padding(start = 14.dp, end = 44.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        onOpenUri = fileLinkHandler,
                    )
                } else SelectionContainer {
                    if (message.fromUser) {
                        val longUserText = message.text.length > 600
                        Column(Modifier.padding(start = 14.dp, end = 14.dp)) {
                            MarkdownText(
                                markdown = if (longUserText && !userTextExpanded) {
                                    message.text.take(600).trimEnd() + "..."
                                } else {
                                    message.text
                                },
                                color = Color.White,
                                onOpenUri = fileLinkHandler,
                            )
                            if (longUserText) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.Black.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.30f)),
                                    modifier = Modifier.clickable {
                                        userTextExpanded = !userTextExpanded
                                    },
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            if (userTextExpanded) "Show less" else "Show more",
                                            fontSize = 13.sp,
                                            color = Color(0xFF241107),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            if (userTextExpanded) Icons.Default.KeyboardArrowUp
                                            else Icons.Default.KeyboardArrowDown,
                                            null,
                                            Modifier.size(16.dp),
                                            tint = Color(0xFF241107),
                                        )
                                    }
                                }
                            }
                        }
                    } else if (isStreaming) {
                        val streamDisplayText = if (cleanText.length > MAX_STREAMING_DISPLAY_CHARS) {
                            cleanText.take(MAX_STREAMING_DISPLAY_CHARS) + "\n… (output continues; full text renders on completion)"
                        } else {
                            cleanText
                        }
                        Text(
                            text = streamDisplayText,
                            modifier = Modifier.padding(start = 14.dp, end = 44.dp),
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    } else {
                        MarkdownText(
                            markdown = if (roadmapOnly) roadmapIntro else cleanText,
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
                                clipboardManager.setText(AnnotatedString(cleanText))
                                copied = true
                                val label = if (message.fromUser) "Prompt copied to clipboard" else "Response copied to clipboard"
                                Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = if (message.fromUser) "Copy prompt" else "Copy response",
                            tint = when {
                                copied -> MaterialTheme.colorScheme.primary
                                message.fromUser -> Color(0xFF241107).copy(alpha = 0.85f)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            },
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
                            AttachmentChip(attachment = attachment, onOpen = { previewAttachment = attachment }, onSave = { onSaveAttachment(attachment) }, onRemove = null)
                        }
                    }
                }

                if (!message.fromUser && message.workedMillis > 0L && message.workItems.isEmpty()) {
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
    previewAttachment?.let { attachment ->
        AttachmentPreviewSheet(
            attachment = attachment,
            loadText = onReadAttachment,
            onOpenExternal = { onOpenAttachment(attachment) },
            onDismiss = { previewAttachment = null },
        )
    }
}

@Composable
private fun AttachmentChip(
    attachment: ChatAttachment,
    onOpen: (() -> Unit)?,
    onSave: (() -> Unit)? = null,
    onRemove: (() -> Unit)?,
) {
    AttachmentCard(
        attachment = attachment,
        onOpen = onOpen,
        onSave = onSave,
        onRemove = onRemove,
    )
}

@Composable
private fun ApprovalBanner(
    request: ToolRequest,
    projectName: String?,
    onApprovalWithLevel: (com.codeair.mhe.security.PermissionLevel, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, PocketOrange),
        shadowElevation = 8.dp,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, null, tint = PocketOrange, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Approval needed", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(10.dp), color = PocketOrange) {
                    Text("1", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF241107), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }
            Text(
                listOfNotNull(projectName, request.explanation).joinToString(": "),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onApprovalWithLevel(com.codeair.mhe.security.PermissionLevel.DENY, false) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text("Reject", fontSize = 13.sp, maxLines = 1) }
                OutlinedButton(
                    onClick = { onApprovalWithLevel(com.codeair.mhe.security.PermissionLevel.CHAT, true) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text("Chat", fontSize = 13.sp, maxLines = 1) }
                Button(
                    onClick = { onApprovalWithLevel(com.codeair.mhe.security.PermissionLevel.ONCE, true) },
                    modifier = Modifier.weight(1.2f).heightIn(min = 48.dp),
                ) { Text("Approve once", fontSize = 13.sp, maxLines = 1) }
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
    // Rollback is a separate section below the files, collapsed by default,
    // so tapping "Files changed" lands on the file list, not checkpoints.
    var rollbackExpanded by rememberSaveable { mutableStateOf(false) }
    var showAllCheckpoints by rememberSaveable { mutableStateOf(false) }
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
        // Files first: this is what "Files changed" opens.
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Files changed (${changes.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("Tap a file to review its diff. Keep or undo below.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (changes.isEmpty()) item { EmptyState(Icons.Default.Code, "No changes yet", "Ask Conzyx to update your project.") }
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
        // Rollback / Checkpoints: separate section, after the files.
        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(6.dp))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clickable { rollbackExpanded = !rollbackExpanded },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Rollback / Checkpoints (${checkpoints.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Snapshots of the whole workspace. Rolling back restores every file to the checkpoint.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            if (rollbackExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (rollbackExpanded) "Hide checkpoints" else "Show checkpoints",
                        )
                    }
                    if (rollbackExpanded) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newCheckpointLabel,
                                onValueChange = { newCheckpointLabel = it },
                                modifier = Modifier.weight(1f).height(44.dp),
                                singleLine = true,
                                placeholder = { Text("Checkpoint name (optional)", fontSize = 13.sp) },
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                                shape = RoundedCornerShape(8.dp),
                            )
                            Button(
                                onClick = {
                                    // Blank is fine: the manager names it "Checkpoint: HH:mm:ss".
                                    onCreateCheckpoint(newCheckpointLabel)
                                    newCheckpointLabel = ""
                                },
                                modifier = Modifier.height(44.dp),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            ) { Text("Create", fontSize = 13.sp) }
                        }
                        if (checkpoints.isEmpty()) {
                            Text("No checkpoints yet.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            visibleCheckpoints(checkpoints, showAllCheckpoints).forEach { checkpoint ->
                                Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                    Text(
                                        checkpointDisplayLabel(checkpoint.label),
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "${checkpoint.formattedDate} · ${checkpoint.fileCount} files",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                        )
                                        TextButton(
                                            onClick = { onRollbackCheckpoint(checkpoint.id) },
                                            modifier = Modifier.height(32.dp),
                                            shape = RoundedCornerShape(6.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        ) { Text("Rollback", fontSize = 12.sp) }
                                        TextButton(
                                            onClick = { onDeleteCheckpoint(checkpoint.id) },
                                            modifier = Modifier.height(32.dp),
                                            shape = RoundedCornerShape(6.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error,
                                            ),
                                        ) { Text("Delete", fontSize = 12.sp) }
                                    }
                                }
                            }
                            if (checkpoints.size > CHECKPOINT_VISIBLE_LIMIT) {
                                TextButton(
                                    onClick = { showAllCheckpoints = !showAllCheckpoints },
                                    modifier = Modifier.height(32.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                ) {
                                    Text(
                                        if (showAllCheckpoints) "Show less" else "Show all ${checkpoints.size} checkpoints",
                                        fontSize = 12.sp,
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
private fun OnboardingLogo() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(12.dp))
        androidx.compose.foundation.Image(
            painter = painterResource(id = R.drawable.conzyx_logo),
            contentDescription = "Conzyx logo",
            modifier = Modifier.size(72.dp),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
        )
        Spacer(Modifier.height(12.dp))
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

