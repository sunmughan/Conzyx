package com.codeair.mhe.ui

import com.codeair.mhe.AppCrashLogger

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import com.codeair.mhe.runtime.BackgroundProtectionHelper
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.BuildConfig
import com.codeair.mhe.model.AgentKind
import com.codeair.mhe.model.DEEPSEEK_HARNESS_PROVIDERS
import com.codeair.mhe.model.DSH_PROTOCOL_PROVIDERS
import com.codeair.mhe.model.DevStack
import com.codeair.mhe.model.EDITOR_FONT_SIZE_OPTIONS
import com.codeair.mhe.model.ExecutionMode
import com.codeair.mhe.model.availableTerminalShells
import com.codeair.mhe.model.providersForAgent
import com.codeair.mhe.model.terminalShellLabel
import com.codeair.mhe.data.AppPreferences
import com.codeair.mhe.runtime.AntigravityAuthStatus
import com.codeair.mhe.runtime.EnvironmentComponentState
import com.codeair.mhe.runtime.EnvironmentManifestComponent
import com.codeair.mhe.runtime.EnvironmentUpdateManager
import com.codeair.mhe.runtime.RuntimeInstallProgress
import com.codeair.mhe.runtime.RuntimeInstaller
import com.codeair.mhe.ui.theme.AppThemeMode
import com.codeair.mhe.ui.theme.AstryxRadiusContainer
import com.codeair.mhe.ui.theme.PocketOrange
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.codeair.mhe.runtime.MetaAutomationRunner
import com.codeair.mhe.update.AppUpdateInfo
import com.codeair.mhe.auth.model.AppUser
import com.codeair.mhe.auth.model.AuthState
import com.codeair.mhe.auth.model.AuthProviderType
import com.codeair.mhe.auth.ui.AuthViewModel
import com.codeair.mhe.auth.ui.ChangePasswordDialog
import com.codeair.mhe.auth.ui.DeleteAccountDialog
import com.codeair.mhe.auth.ui.EditDisplayNameDialog

private enum class SettingsSection { ACCOUNT, GENERAL, USAGE, APPEARANCE, TOOLS, RUNTIME, ENVIRONMENT, CONTRIBUTORS, PERMISSIONS, PERMISSION_CHECKS, NOTIFICATIONS, INTEGRATIONS, APP_UPDATE, LEGAL }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: AppUiState,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetExecutionMode: (ExecutionMode) -> Unit = {},
    onClearTerminal: () -> Unit,
    onInstallDevStack: (DevStack) -> Unit = {},
    onUpdateDevStack: (DevStack) -> Unit = {},
    onRemoveDevStack: (DevStack) -> Unit = {},
    onRefreshInstalledAgents: () -> Unit = {},
    onStartAntigravityLogin: () -> Unit = {},
    onSubmitAntigravityCode: (String) -> Unit = {},
    onLogoutAntigravity: () -> Unit = {},
    onRefreshAntigravityModels: () -> Unit = {},
    onSetAntigravityModel: (String) -> Unit = {},
    onSetAntigravityEffort: (String) -> Unit = {},
    onStartAntigravityAddAccount: () -> Unit = {},
    onSwitchAntigravityAccount: (String) -> Unit = {},
    onRemoveAntigravityAccount: (String) -> Unit = {},
    onToggleAntigravityAutoRoundRobin: (Boolean) -> Unit = {},
    initialUpdateManifestUrl: String = "",
    initialUpdateAuthToken: String = "",
    onSetUpdateManifestUrl: (String) -> Unit = {},
    onClearUpdateManifestUrl: () -> Unit = {},
    onSetUpdateAuthToken: (String) -> Unit = {},
    onCheckForUpdate: () -> Unit = {},
    initialDebugUpdateManifestUrl: String = "",
    onSetDebugUpdateManifestUrl: (String) -> Unit = {},
    onClearDebugUpdateManifestUrl: () -> Unit = {},
    onToggleAutoUpdateToolsAndSkills: (Boolean) -> Unit = {},
    onUpdateAllToolsAndSkills: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenTermsOfUse: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    authViewModel: AuthViewModel? = null,
    onNavigateToAuth: () -> Unit = {},
    onBackupWorkspaces: () -> Unit = {},
    onRestoreWorkspaces: () -> Unit = {},
    onTogglePermissionPolicy: (com.codeair.mhe.security.PermissionCategory, Boolean) -> Unit = { _, _ -> },
    onClearSecurityAuditLogs: () -> Unit = {},
    onReplayAppTour: () -> Unit = {},
    onOpenTricks: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onNewChat: () -> Unit = {},
    onConnectGitHub: () -> Unit = {},
    onOpenGitHub: () -> Unit = {},
    onOpenMeta: () -> Unit = {},
    onInstallAppUpdate: () -> Unit = {},
) {
    val context = LocalContext.current
    // Entry rows need these too (they used to live inside the accordion
    // item blocks); computed once here so list and detail agree.
    val installedCount = state.installedDevStacks.count { it != DevStack.WEB }
    val user = authViewModel?.authState?.collectAsStateWithLifecycle()?.value?.let { authState ->
        when (authState) {
            is AuthState.Authenticated -> authState.user
            is AuthState.EmailVerificationRequired -> authState.user
            else -> null
        }
    }
    val runtimeInstaller = remember { RuntimeInstaller(context) }
    val appPrefs = remember { AppPreferences(context) }
    var agentBrowserDriveEnabled by remember { mutableStateOf(appPrefs.agentBrowserDriveEnabled) }
    var quietHoursEnabled by remember { mutableStateOf(appPrefs.notificationQuietHoursEnabled) }
    val installedEnvVersions = remember(state.installedDevStacks) {
        runCatching { runtimeInstaller.installedEnvironmentVersions() }.getOrDefault(emptyMap())
    }
    var expanded by rememberSaveable { mutableStateOf<SettingsSection?>(null) }
    BackHandler(enabled = expanded != null) { expanded = null }
    var terminalCleared by remember { mutableStateOf(false) }
    var showReliabilityHelp by rememberSaveable { mutableStateOf(false) }
    var stackPendingRemoval by remember { mutableStateOf<DevStack?>(null) }
    var showAuditLogSheet by rememberSaveable { mutableStateOf(false) }
    var showLicenses by rememberSaveable { mutableStateOf(false) }
    // About screen (SE-23) and Smart notifications screen (SE-14) are
    // shown in place of the settings list; no navigation change needed.
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var showSmartNotifications by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { onRefreshInstalledAgents() }

    stackPendingRemoval?.let { stack ->
        AlertDialog(
            onDismissRequest = { stackPendingRemoval = null },
            title = { Text("Remove ${stack.label}?") },
            text = {
                Text("This removes the toolchain and its runtime caches to free storage. Your projects and source files will not be deleted.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        stackPendingRemoval = null
                        onRemoveDevStack(stack)
                    },
                ) { Text("Remove", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { stackPendingRemoval = null }) { Text("Cancel") } },
        )
    }

    authViewModel?.let { authVm ->
        val authUiState by authVm.uiState.collectAsStateWithLifecycle()
        val authStateVal by authVm.authState.collectAsStateWithLifecycle()
        val userVal = when (authStateVal) {
            is AuthState.Authenticated -> (authStateVal as AuthState.Authenticated).user
            is AuthState.EmailVerificationRequired -> (authStateVal as AuthState.EmailVerificationRequired).user
            else -> null
        }

        if (authUiState.showEditNameDialog && userVal != null) {
            EditDisplayNameDialog(
                currentName = userVal.displayName ?: "",
                isLoading = authUiState.isLoading,
                onDismiss = { authVm.showEditName(false) },
                onSubmit = { newName -> authVm.updateDisplayName(newName) },
            )
        }
        if (authUiState.showChangePasswordDialog) {
            ChangePasswordDialog(
                isLoading = authUiState.isLoading,
                onDismiss = { authVm.showChangePassword(false) },
                onSubmit = { cur, new, confirm -> authVm.changePassword(cur, new, confirm) },
            )
        }
        if (authUiState.showDeleteAccountDialog) {
            val isEmail = userVal?.provider == AuthProviderType.EMAIL
            DeleteAccountDialog(
                isEmailProvider = isEmail,
                isLoading = authUiState.isLoading,
                onDismiss = { authVm.showDeleteAccount(false) },
                onConfirm = { pass -> authVm.deleteAccount(pass) },
            )
        }
    }


    Scaffold(
        topBar = {
            // The About / Smart notifications screens bring their own
            // top bar; hide the Settings one while either is showing.
            if (!showAbout && !showSmartNotifications) {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                menuItems = listOf(
                    HeaderMenuItem("New chat") { onNewChat() },
                    HeaderMenuItem("Replay app tour") { onReplayAppTour() },
                    HeaderMenuItem("Diagnostics") { onOpenDiagnostics() },
                    HeaderMenuItem("Privacy Policy") { onOpenPrivacyPolicy() },
                    HeaderMenuItem("Terms of use") { onOpenTermsOfUse() },
                ),
            )
            }
        },
    ) { padding ->
        if (showAbout) {
            AboutScreen(
                onBack = { showAbout = false },
                onOpenLicenses = { showLicenses = true },
                onOpenDrawer = onOpenDrawer,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                onOpenTermsOfUse = onOpenTermsOfUse,
                onOpenDiagnostics = onOpenDiagnostics,
            )
        } else if (showSmartNotifications) {
            // No run data is passed in from Settings: the screen shows its
            // honest empty state until a run has happened.
            SmartNotificationsScreen(
                runTitle = null,
                runDetail = null,
                runTimeLabel = null,
                runUpdates = emptyList(),
                needsYouTitle = null,
                needsYouDetail = null,
                needsYouTimeLabel = null,
                onOpenRun = {},
                onBack = { showSmartNotifications = false },
            )
        } else {
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).imePadding(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (expanded == null) {
                item {
                    val headerTricksStore = remember { TricksStore(context) }
                    val headerTricks = remember { headerTricksStore.loadTricks() }
                    val headerRunDays = remember { headerTricksStore.loadRunDays() }
                    val headerStreak = currentStreak(headerRunDays)
                    val headerUser = authViewModel?.authState?.collectAsStateWithLifecycle()?.value?.let { auth ->
                        when (auth) {
                            is AuthState.Authenticated -> auth.user
                            is AuthState.EmailVerificationRequired -> auth.user
                            else -> null
                        }
                    }
                    val headerName = headerUser?.displayName?.takeIf { it.isNotBlank() } ?: "sunmughan swamy"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().clickable { onOpenTricks() },
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(PocketOrange.copy(alpha = 0.15f), shape = CircleShape)
                                    .border(1.dp, PocketOrange.copy(alpha = 0.4f), shape = CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    headerName.take(1).uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = PocketOrange,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    headerName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${headerTricks.size} tricks built, $headerStreak day trick streak",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                item {
                    SettingsGroupLabel("App")
                }
                item {
                    SettingsRow(
                        title = "General",
                        subtitle = "Mode, checkpoints, editor & terminal",
                        icon = Icons.Default.Tune,
                        onClick = { expanded = SettingsSection.GENERAL },
                    )
                }
                item {
                    SettingsRow(
                        title = "Notifications",
                        subtitle = if (quietHoursEnabled) "Quiet hours on · 10pm-7am" else "Quiet hours off",
                        icon = Icons.Default.Notifications,
                        onClick = { expanded = SettingsSection.NOTIFICATIONS },
                    )
                }
                item {
                    SettingsRow(
                        title = "Account",
                        subtitle = user?.displayName?.ifBlank { null } ?: user?.email ?: if (user != null) "Signed in" else "Guest mode · Local only",
                        icon = Icons.Default.Person,
                        onClick = { expanded = SettingsSection.ACCOUNT },
                    )
                }
                item {
                    SettingsRow(
                        title = "Usage",
                        subtitle = "Run history and trick streak",
                        icon = Icons.Default.Bolt,
                        onClick = { expanded = SettingsSection.USAGE },
                    )
                }
                item {
                    SettingsGroupLabel("Connected")
                }
                item {
                    SettingsRow(
                        title = "Integrations",
                        subtitle = "GitHub and Meta bridge",
                        icon = Icons.Default.Code,
                        onClick = { expanded = SettingsSection.INTEGRATIONS },
                    )
                }
                item {
                    SettingsRow(
                        title = "Appearance",
                        subtitle = when (state.themeMode) { AppThemeMode.DARK -> "Dark theme"; AppThemeMode.LIGHT -> "Light theme"; AppThemeMode.SYSTEM -> "Follow system" },
                        icon = Icons.Default.DarkMode,
                        onClick = { expanded = SettingsSection.APPEARANCE },
                    )
                }
                item {
                    SettingsRow(
                        title = "Developer tools",
                        subtitle = "Core tools + $installedCount optional toolchain${if (installedCount == 1) "" else "s"}",
                        icon = Icons.Default.Code,
                        onClick = { expanded = SettingsSection.TOOLS },
                    )
                }
                item {
                    SettingsRow(
                        title = "Linux runtime",
                        subtitle = "Ubuntu 20.04 PRoot · ARM64",
                        icon = Icons.Default.Terminal,
                        onClick = { expanded = SettingsSection.RUNTIME },
                    )
                }
                item {
                    SettingsRow(
                        title = "Environment updates",
                        subtitle = "Core, Python, Android & AI agent runtimes",
                        icon = Icons.Default.Refresh,
                        onClick = { expanded = SettingsSection.ENVIRONMENT },
                    )
                }
                item {
                    SettingsRow(
                        title = "App update",
                        subtitle = "Update channel and manifest",
                        icon = Icons.Default.Download,
                        onClick = { expanded = SettingsSection.APP_UPDATE },
                    )
                }
                item {
                    SettingsRow(
                        title = "Permissions & Safety",
                        subtitle = "Granular execution boundaries & audit trails",
                        icon = Icons.Default.Lock,
                        onClick = { expanded = SettingsSection.PERMISSIONS },
                    )
                }
                item {
                    SettingsRow(
                        title = "Permissions checks",
                        subtitle = "System & agent permissions",
                        icon = Icons.Default.Lock,
                        onClick = { expanded = SettingsSection.PERMISSION_CHECKS },
                    )
                }
                item {
                    SettingsRow(
                        title = "Contributors",
                        subtitle = "People building Conzyx",
                        icon = Icons.Default.Person,
                        onClick = { expanded = SettingsSection.CONTRIBUTORS },
                    )
                }
                item {
                    SettingsGroupLabel("Legal")
                }
                item {
                    SettingsRow(
                        title = "Legal",
                        subtitle = "Privacy Policy and About",
                        icon = Icons.Default.PrivacyTip,
                        onClick = { expanded = SettingsSection.LEGAL },
                    )
                }
            } else {
                item {
                    SettingsBackBar(
                        title = when (expanded) {
                            SettingsSection.GENERAL -> "General"
                            SettingsSection.NOTIFICATIONS -> "Notifications"
                            SettingsSection.ACCOUNT -> "Account"
                            SettingsSection.USAGE -> "Usage"
                            SettingsSection.INTEGRATIONS -> "Integrations"
                            SettingsSection.APPEARANCE -> "Appearance"
                            SettingsSection.TOOLS -> "Developer tools"
                            SettingsSection.RUNTIME -> "Linux runtime"
                            SettingsSection.ENVIRONMENT -> "Environment updates"
                            SettingsSection.APP_UPDATE -> "App update"
                            SettingsSection.PERMISSIONS -> "Permissions & Safety"
                            SettingsSection.PERMISSION_CHECKS -> "Permissions checks"
                            SettingsSection.CONTRIBUTORS -> "Contributors"
                            SettingsSection.LEGAL -> "Legal"
                            null -> "Settings"
                        },
                        onBack = { expanded = null },
                    )
                }
                when (expanded) {
                    SettingsSection.GENERAL -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                var autoCheckpoints by remember { mutableStateOf(appPrefs.autoCheckpointsEnabled) }
                                var editorFontSize by remember { mutableStateOf(appPrefs.editorFontSize) }
                                var terminalShell by remember { mutableStateOf(appPrefs.terminalShell) }
                                var appLanguage by remember { mutableStateOf(appPrefs.appLanguage) }
                                var picker by rememberSaveable { mutableStateOf<GeneralPicker?>(null) }
                                // Shells really present in the installed rootfs; only these are offered.
                                val shells = remember {
                                    runCatching { availableTerminalShells(runtimeInstaller.installedRuntimeOrNull()?.rootfs) }
                                        .getOrDefault(listOf("bash"))
                                }
                                    GeneralPickerRow(
                                        label = "Default mode",
                                        subtitle = "New chats open in ${state.executionMode.title} mode",
                                        value = state.executionMode.title,
                                        onClick = { picker = GeneralPicker.MODE },
                                        valueAsBadge = true,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Auto checkpoints", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                            Text("Before every agent edit", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = autoCheckpoints,
                                            onCheckedChange = {
                                                appPrefs.autoCheckpointsEnabled = it
                                                autoCheckpoints = it
                                            },
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Confirm before push", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                            Text("Ask before pushing to main", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = !state.allowGitPush,
                                            onCheckedChange = { onTogglePermissionPolicy(com.codeair.mhe.security.PermissionCategory.GIT_PUSH, !it) },
                                        )
                                    }
                                    GeneralPickerRow(
                                        label = "Editor font size",
                                        subtitle = editorFontSize,
                                        value = null,
                                        onClick = { picker = GeneralPicker.FONT },
                                    )
                                    GeneralPickerRow(
                                        label = "Terminal shell",
                                        subtitle = "Default project shell",
                                        value = terminalShellLabel(terminalShell),
                                        onClick = { picker = GeneralPicker.SHELL },
                                    )
                                    GeneralPickerRow(
                                        label = "Language",
                                        subtitle = if (appLanguage == "hi") "Hindi" else "English",
                                        value = null,
                                        onClick = { picker = GeneralPicker.LANGUAGE },
                                    )
                                    var showBackupRestore by remember { mutableStateOf(false) }
                                    GeneralPickerRow(
                                        label = "Backup & Restore",
                                        subtitle = "Projects, chats and settings in one file",
                                        value = null,
                                        onClick = { showBackupRestore = true },
                                    )
                                    if (showBackupRestore) {
                                        BackupRestoreDialog(onDismiss = { showBackupRestore = false })
                                    }
                                    when (picker) {
                                        GeneralPicker.MODE -> GeneralPickerDialog(
                                            title = "Default mode",
                                            options = listOf(ExecutionMode.CODE, ExecutionMode.PLAN, ExecutionMode.BUILD, ExecutionMode.UNIFIED).map { it.title },
                                            selected = state.executionMode.title,
                                            onDismiss = { picker = null },
                                            onSelect = { title ->
                                                ExecutionMode.entries.firstOrNull { it.title == title }?.let(onSetExecutionMode)
                                                picker = null
                                            },
                                        )
                                        GeneralPicker.FONT -> GeneralPickerDialog(
                                            title = "Editor font size",
                                            options = EDITOR_FONT_SIZE_OPTIONS,
                                            selected = editorFontSize,
                                            onDismiss = { picker = null },
                                            onSelect = {
                                                appPrefs.editorFontSize = it
                                                editorFontSize = it
                                                picker = null
                                            },
                                        )
                                        GeneralPicker.SHELL -> GeneralPickerDialog(
                                            title = "Terminal shell",
                                            options = shells.map(::terminalShellLabel),
                                            selected = terminalShellLabel(terminalShell),
                                            onDismiss = { picker = null },
                                            onSelect = { label ->
                                                shells.firstOrNull { terminalShellLabel(it) == label }?.let {
                                                    appPrefs.terminalShell = it
                                                    terminalShell = it
                                                }
                                                picker = null
                                            },
                                        )
                                        GeneralPicker.LANGUAGE -> GeneralPickerDialog(
                                            title = "Language",
                                            options = listOf("English", "Hindi"),
                                            selected = if (appLanguage == "hi") "Hindi" else "English",
                                            note = null,
                                            onDismiss = { picker = null },
                                            onSelect = { label ->
                                                val code = if (label == "Hindi") "hi" else "en"
                                                appPrefs.appLanguage = code
                                                appLanguage = code
                                                picker = null
                                                (context as? android.app.Activity)?.recreate()
                                            },
                                        )
                                        null -> Unit
                                    }
                            }
                        }
                    }
                    SettingsSection.NOTIFICATIONS -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Per-event toggles (10.23-10.27). Each one is persisted
                                // in AppPreferences and really gates its sender; the two
                                // events with no sender yet (Workflow result, Team
                                // updates) are stored and labelled honestly below.
                                var runFinishedOn by remember { mutableStateOf(appPrefs.notificationRunFinishedEnabled) }
                                var runNeedsInputOn by remember { mutableStateOf(appPrefs.notificationRunNeedsInputEnabled) }
                                var workflowResultOn by remember { mutableStateOf(appPrefs.notificationWorkflowResultEnabled) }
                                var streakReminderOn by remember { mutableStateOf(appPrefs.notificationTrickStreakReminderEnabled) }
                                var teamUpdatesOn by remember { mutableStateOf(appPrefs.notificationTeamUpdatesEnabled) }
                                NotificationToggleRow(
                                    title = "Run finished",
                                    subtitle = "When an agent run ends",
                                    checked = runFinishedOn,
                                    onCheckedChange = { appPrefs.notificationRunFinishedEnabled = it; runFinishedOn = it },
                                )
                                NotificationToggleRow(
                                    title = "Run needs input",
                                    subtitle = "Agent is waiting on you",
                                    checked = runNeedsInputOn,
                                    onCheckedChange = { appPrefs.notificationRunNeedsInputEnabled = it; runNeedsInputOn = it },
                                )
                                NotificationToggleRow(
                                    title = "Workflow result",
                                    subtitle = "Pass or fail from GitHub",
                                    checked = workflowResultOn,
                                    onCheckedChange = { appPrefs.notificationWorkflowResultEnabled = it; workflowResultOn = it },
                                )
                                NotificationToggleRow(
                                    title = "Trick streak reminder",
                                    subtitle = "Evening nudge if no trick yet",
                                    checked = streakReminderOn,
                                    onCheckedChange = { appPrefs.notificationTrickStreakReminderEnabled = it; streakReminderOn = it },
                                )
                                NotificationToggleRow(
                                    title = "Team updates",
                                    subtitle = "Each agent step change",
                                    checked = teamUpdatesOn,
                                    onCheckedChange = { appPrefs.notificationTeamUpdatesEnabled = it; teamUpdatesOn = it },
                                )
                                Text(
                                    "Workflow result and Team updates have no notification sender in the app yet, so those two toggles are saved for when one exists. The other three control real notifications.",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "Smart notifications group small updates into one summary instead of buzzing for every step.",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { showSmartNotifications = true }.padding(vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Smart notifications", fontWeight = FontWeight.Medium, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Grouped run summaries instead of every step", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Quiet hours", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                        Text("Task results arrive silently 10pm-7am. Failures and approval requests still alert.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = quietHoursEnabled,
                                        onCheckedChange = {
                                            appPrefs.notificationQuietHoursEnabled = it
                                            quietHoursEnabled = it
                                        },
                                    )
                                }
                            }
                        }
                    }
                    SettingsSection.ACCOUNT -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val currentAuth = authViewModel?.authState?.collectAsStateWithLifecycle()?.value ?: AuthState.Unauthenticated
                                val user = when (currentAuth) {
                                    is AuthState.Authenticated -> currentAuth.user
                                    is AuthState.EmailVerificationRequired -> currentAuth.user
                                    else -> null
                                }
                                    if (authViewModel != null) {
                                        AccountSectionContent(
                                            viewModel = authViewModel,
                                            authState = currentAuth,
                                            onNavigateToAuth = onNavigateToAuth,
                                            githubAuthStatus = state.githubAuthStatus,
                                            githubLogin = state.githubLogin,
                                            onConnectGitHub = onConnectGitHub,
                                            onOpenGitHub = onOpenGitHub,
                                        )
                                    } else {
                                        Text(
                                            "Authentication service not initialized.",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                            }
                        }
                    }
                    SettingsSection.USAGE -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val tricksStore = remember { TricksStore(context) }
                                val tricks = remember { tricksStore.loadTricks() }
                                val runDays = remember { tricksStore.loadRunDays() }
                                val sessions = state.sessionHistory
                                val nowMillis = System.currentTimeMillis()
                                val todaySummary = todayRunSummary(sessions, nowMillis)
                                val activeByProject = activeTimeByProject(sessions, nowMillis)
                                val activeTotalMillis = activeByProject.sumOf { it.second }
                                val longest = longestSession(sessions)
                                val weekStripDays = weekDays()
                                val todayEpochDay = nowMillis / 86_400_000L
                                    // Tricks built (SE-10): the count is a badge, not plain text.
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("Tricks built", fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                        ) {
                                            Text(
                                                "${tricks.size} tricks",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                    Text(
                                        "Across all your projects",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    // Today (10.18): real counts from today's sessions only.
                                    // "Today" is its own label (SE-11); "Agent runs" is a
                                    // standalone row below it.
                                    Text("Today", fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("Agent runs", fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp))
                                        Text(
                                            "${todaySummary.total} runs, ${todaySummary.passed} passed, ${todaySummary.stopped} stopped, ${todaySummary.failed} failed",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    // Active time (10.19): real per-project breakdown.
                                    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text("Active time", fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                if (activeByProject.isEmpty()) "No runs today"
                                                else "${formatDurationMs(activeTotalMillis)} across ${activeByProject.size} project${if (activeByProject.size == 1) "" else "s"}",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        activeByProject.forEach { (project, millis) ->
                                            Row(
                                                Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(project, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp))
                                                Text(formatDurationMs(millis), fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                    // Trick streak this week (10.20): real done days.
                                    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Trick streak this week", fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                            weekStripDays.forEachIndexed { index, day ->
                                                val ran = day in runDays
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(34.dp)
                                                        .background(
                                                            color = if (ran) PocketOrange else MaterialTheme.colorScheme.surface,
                                                            shape = RoundedCornerShape(9.dp),
                                                        )
                                                        .border(
                                                            width = 1.dp,
                                                            color = if (day == todayEpochDay && !ran) PocketOrange else MaterialTheme.colorScheme.outline,
                                                            shape = RoundedCornerShape(9.dp),
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        weekDayLetters[index],
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (ran) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    // Longest run (10.21): the real longest recorded session.
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("Longest run", fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp))
                                        Text(
                                            if (longest == null) "No runs yet"
                                            else "${sessionDisplayName(longest)}, ${formatDurationMs((longest.updatedAt - longest.startedAt).coerceAtLeast(0L))}, ${formatWeekdayShort(longest.startedAt)}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        "Build or run a trick each day to keep your trick streak going.",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                            }
                        }
                    }
                    SettingsSection.INTEGRATIONS -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Integrations (10.8, 10.29-10.33): one row per connection
                                // with its REAL live status. Meta status is read from the
                                // guest worker when this accordion opens (a status exec, not
                                // a guess); while it loads the row says so.
                                val integrationsScope = rememberCoroutineScope()
                                var metaLiveState by remember { mutableStateOf<String?>(null) }
                                LaunchedEffect(expanded == SettingsSection.INTEGRATIONS) {
                                    if (expanded == SettingsSection.INTEGRATIONS && metaLiveState == null) {
                                        metaLiveState = "Checking…"
                                        integrationsScope.launch {
                                            val status = runCatching {
                                                withContext(Dispatchers.IO) {
                                                    MetaAutomationRunner(RuntimeInstaller(context)).status()
                                                }
                                            }.getOrNull()
                                            metaLiveState = when {
                                                status == null -> "Not installed"
                                                status.socialRunning || status.jobRunning -> "Live"
                                                else -> "Stopped"
                                            }
                                        }
                                    }
                                }
                                    IntegrationRow(
                                        title = "GitHub",
                                        subtitle = "Repos, workflows, PRs, issues",
                                        status = when (state.githubAuthStatus) {
                                            GitHubAuthStatus.CONNECTED -> "Live"
                                            GitHubAuthStatus.STARTING, GitHubAuthStatus.AWAITING_USER -> "Connecting…"
                                            GitHubAuthStatus.ERROR -> "Error"
                                            else -> "Not connected"
                                        },
                                        statusDetail = state.githubLogin?.let { "@$it" },
                                        onClick = {
                                            if (state.githubAuthStatus == GitHubAuthStatus.CONNECTED) onOpenGitHub()
                                            else onConnectGitHub()
                                        },
                                    )
                                    IntegrationRow(
                                        title = "Meta bridge",
                                        subtitle = "Facebook and LinkedIn checks",
                                        status = metaLiveState ?: "Checking…",
                                        onClick = onOpenMeta,
                                    )
                                    Button(
                                        onClick = {
                                            // Manage connections: the first thing that needs
                                            // managing wins — GitHub sign-in when disconnected,
                                            // otherwise the Meta bridge dialog.
                                            if (state.githubAuthStatus != GitHubAuthStatus.CONNECTED) onConnectGitHub()
                                            else onOpenMeta()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2A2A), contentColor = Color.White),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("Manage connections", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                    }
                            }
                        }
                    }
                    SettingsSection.APPEARANCE -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ModernThemeChoice("Dark", Icons.Default.DarkMode, state.themeMode == AppThemeMode.DARK, { onSetThemeMode(AppThemeMode.DARK) }, Modifier.weight(1f))
                                    ModernThemeChoice("Light", Icons.Default.LightMode, state.themeMode == AppThemeMode.LIGHT, { onSetThemeMode(AppThemeMode.LIGHT) }, Modifier.weight(1f))
                                    ModernThemeChoice("System", Icons.Default.PhoneAndroid, state.themeMode == AppThemeMode.SYSTEM, { onSetThemeMode(AppThemeMode.SYSTEM) }, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    SettingsSection.TOOLS -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val installedCount = state.installedDevStacks.count { it != DevStack.WEB }
                                    // Top Overview Card matching EnvironmentUpdateCenter
                                    Surface(
                                        shape = RoundedCornerShape(13.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    ) {
                                        Column(
                                            Modifier.fillMaxWidth().padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text("Runtime resources", fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "Core Linux tooling is included. Optional development stacks are isolated in PRoot userspace.",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            listOf(
                                                "Ubuntu 20.04 ARM64" to "Included",
                                                "Node.js + npm" to "Included",
                                                "Git + OpenSSL + curl" to "Included",
                                                "Claude Code Engine" to "Included",
                                            ).forEach { (label, detail) ->
                                                RuntimeInfoRow(label, detail)
                                            }
                                        }
                                    }

                                    // Auto-update Card matching EnvironmentUpdateCenter card style
                                    Surface(
                                        shape = RoundedCornerShape(13.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    ) {
                                        Column(
                                            Modifier.fillMaxWidth().padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text("Auto-update tools & skills", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                                    Text(
                                                        state.toolsAutoUpdateMessage ?: "Automatically keep installed toolchains, tools, and skills up to date",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                Switch(
                                                    checked = state.autoUpdateToolsAndSkills,
                                                    onCheckedChange = onToggleAutoUpdateToolsAndSkills,
                                                    enabled = !state.autoUpdatingToolsOrSkills,
                                                )
                                            }
                                            if (state.autoUpdatingToolsOrSkills) {
                                                LinearProgressIndicator(
                                                    modifier = Modifier.fillMaxWidth().height(4.dp),
                                                    color = PocketOrange,
                                                )
                                            }
                                        }
                                    }

                                    // Linear-style list rows with dividers: one line per toolchain.
                                    // Tap a row to expand install / update / remove actions.
                                    val devStacks = DevStack.entries
                                    devStacks.forEachIndexed { index, stack ->
                                        val installed = stack in state.installedDevStacks
                                        val installing = state.devStackInstalling == stack
                                        val removing = installing && state.devStackRemoving
                                        var expanded by remember(stack) { mutableStateOf(false) }

                                        val versionBadge = if (installed) {
                                            when (stack) {
                                                DevStack.WEB -> "v24"
                                                // Lookup miss = unknown, never an invented version.
                                                DevStack.PYTHON -> installedEnvVersions["python"]?.substringBefore(" (pip")?.let { "v$it" } ?: "Unknown version"
                                                DevStack.ANDROID -> installedEnvVersions["android"]?.let { "v$it" } ?: "Unknown version"
                                                DevStack.CPP -> installedEnvVersions["cpp"]?.let { "v$it" } ?: "Unknown version"
                                                DevStack.PHP -> installedEnvVersions["php"]?.let { "v$it" } ?: "Unknown version"
                                                DevStack.BROWSER -> installedEnvVersions["browser"]?.let { "v$it" } ?: "Unknown version"
                                            }
                                        } else null

                                        val statusLabel = when {
                                            removing -> "REMOVING"
                                            installing -> "INSTALLING"
                                            installed && stack == DevStack.WEB -> "INCLUDED"
                                            installed -> "INSTALLED"
                                            else -> "AVAILABLE"
                                        }

                                        Column(
                                            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth()
                                                    .heightIn(min = 56.dp)
                                                    .padding(horizontal = 4.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(stack.label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                    Text(
                                                        when {
                                                            !installed -> "Not installed"
                                                            versionBadge != null -> "$versionBadge · Ready in PRoot"
                                                            stack == DevStack.WEB -> "Included in base rootfs"
                                                            else -> "Installed & ready in PRoot"
                                                        },
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                Text(
                                                    statusLabel,
                                                    fontSize = 11.sp,
                                                    color = if (installed) MaterialTheme.colorScheme.onSurface else PocketOrange,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Icon(
                                                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                    contentDescription = if (expanded) "Collapse" else "Expand",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            AnimatedVisibility(visible = expanded) {
                                                Column(
                                                    Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Text(
                                                        stack.installsSummary,
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                    Text(
                                                        "Target environment: PRoot Debian/Ubuntu userspace",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                    when {
                                                        removing -> {
                                                            Text("Removing toolchain…", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                        }
                                                        installing -> {
                                                            Text("${(state.devStackProgress * 100).toInt()}%", color = PocketOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                            LinearProgressIndicator(
                                                                progress = { state.devStackProgress.coerceIn(0f, 1f) },
                                                                modifier = Modifier.fillMaxWidth().height(7.dp),
                                                                color = PocketOrange,
                                                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                                            )
                                                            state.devStackBytes?.let { (downloaded, total) ->
                                                                Surface(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    shape = RoundedCornerShape(10.dp),
                                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                                ) {
                                                                    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                                            Text(
                                                                                "${formatTransferMb(downloaded)} of ${formatTransferMb(total)}",
                                                                                fontSize = 12.sp,
                                                                                fontWeight = FontWeight.SemiBold,
                                                                                fontFamily = FontFamily.Monospace,
                                                                            )
                                                                            state.devStackBytesPerSecond?.takeIf { it > 0L }?.let { speed ->
                                                                                Text(
                                                                                    "${formatTransferSpeed(speed)} · ${formatTransferEta(downloaded, total, speed)} left",
                                                                                    fontSize = 11.sp,
                                                                                    color = PocketOrange,
                                                                                    fontFamily = FontFamily.Monospace,
                                                                                )
                                                                            }
                                                                        }
                                                                        Text(
                                                                            state.devStackMessage ?: "Downloading…",
                                                                            fontSize = 11.sp,
                                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        )
                                                                    }
                                                                }
                                                            } ?: Text(
                                                                state.devStackMessage ?: "Processing…",
                                                                fontSize = 11.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            )
                                                        }
                                                        installed && stack == DevStack.WEB -> {
                                                            Text(
                                                                "Bundled in Core Rootfs",
                                                                fontSize = 12.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.fillMaxWidth(),
                                                            )
                                                        }
                                                        installed -> {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            ) {
                                                                Button(
                                                                    onClick = { onUpdateDevStack(stack) },
                                                                    enabled = state.devStackInstalling == null,
                                                                    modifier = Modifier.weight(1f),
                                                                ) {
                                                                    Text("Update", fontSize = 12.sp)
                                                                }
                                                                OutlinedButton(
                                                                    onClick = { stackPendingRemoval = stack },
                                                                    enabled = state.devStackInstalling == null,
                                                                    modifier = Modifier.weight(1f),
                                                                ) {
                                                                    Text("Remove", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                                                }
                                                            }
                                                        }
                                                        else -> {
                                                            Button(
                                                                onClick = { onInstallDevStack(stack) },
                                                                enabled = state.devStackInstalling == null,
                                                                modifier = Modifier.fillMaxWidth(),
                                                            ) {
                                                                Text("Install Stack", fontSize = 12.sp)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (index < devStacks.size - 1) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        }
                                    }

                                    state.devStackMessage?.takeIf { state.devStackInstalling == null && it.isNotBlank() }?.let { statusMsg ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (statusMsg.contains("could not", ignoreCase = true) || statusMsg.contains("failed", ignoreCase = true))
                                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                                            else
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    if (statusMsg.contains("could not", ignoreCase = true) || statusMsg.contains("failed", ignoreCase = true))
                                                        Icons.Default.Info
                                                    else
                                                        Icons.Default.Check,
                                                    null,
                                                    modifier = Modifier.size(15.dp),
                                                    tint = if (statusMsg.contains("could not", ignoreCase = true) || statusMsg.contains("failed", ignoreCase = true))
                                                        MaterialTheme.colorScheme.error
                                                    else
                                                        PocketOrange,
                                                )
                                                Spacer(Modifier.width(7.dp))
                                                Text(
                                                    statusMsg,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (statusMsg.contains("could not", ignoreCase = true) || statusMsg.contains("failed", ignoreCase = true))
                                                        MaterialTheme.colorScheme.onErrorContainer
                                                    else
                                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                            }
                        }
                    }
                    SettingsSection.RUNTIME -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                RuntimeInfoRow("Architecture", "ARM64 (aarch64)")
                                RuntimeInfoRow("Environment", "Ubuntu 20.04 PRoot")
                                RuntimeInfoRow(
                                    "Active agent",
                                    state.agentKind.title + if (state.installedAgentVersions.containsKey(state.agentKind)) "" else " · Not installed",
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Text(
                                    "Installed agents",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (state.installedAgentVersions.isEmpty()) {
                                    RuntimeInfoRow("Status", "No verified agent installation")
                                } else {
                                    AgentKind.entries.forEach { agent ->
                                        state.installedAgentVersions[agent]?.let { version ->
                                            RuntimeInfoRow(agent.title, "v$version")
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { onClearTerminal(); terminalCleared = true },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Default.DeleteSweep, null, Modifier.size(17.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text(if (terminalCleared) "Terminal history cleared" else "Clear terminal history", maxLines = 1, softWrap = false)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Text(
                                    "Workspace Data Protection & Rollback",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedButton(
                                    onClick = onBackupWorkspaces,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Default.Upload, null, Modifier.size(17.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text("Backup all projects to storage", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = onRestoreWorkspaces,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Default.Download, null, Modifier.size(17.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text("Restore projects from backup", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = { showReliabilityHelp = !showReliabilityHelp },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Advanced runtime reliability", maxLines = 1, softWrap = false)
                                }
                                AnimatedVisibility(showReliabilityHelp) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            "Ensure tasks never pause when switching to recent apps or locking the phone.",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                // Open the real system screen path (app info -> App battery
                                                // usage -> Unrestricted). The old code launched the
                                                // REQUEST_IGNORE dialog here, which grants only the Doze
                                                // whitelist and never touches the Unrestricted radio.
                                                val intent = BackgroundProtectionHelper.getAppBatteryUsageIntent(context)
                                                runCatching { context.startActivity(intent.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }) }
                                                    .onFailure {
                                                        runCatching {
                                                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                                                        }.onFailure {
                                                            Toast.makeText(context, "Could not open battery settings", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(Icons.Default.BatterySaver, null, Modifier.size(17.dp))
                                            Spacer(Modifier.width(7.dp))
                                            Text("Battery optimization (Unrestricted)", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (BackgroundProtectionHelper.isOemDeviceWithAggressiveKiller()) {
                                            OutlinedButton(
                                                onClick = { BackgroundProtectionHelper.openOemBackgroundSettings(context) },
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Icon(Icons.Default.Settings, null, Modifier.size(17.dp))
                                                Spacer(Modifier.width(7.dp))
                                                Text("Configure ${BackgroundProtectionHelper.getOemName()} Autostart", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        Text(
                                            "If large builds stop unexpectedly, Android Developer options may provide a child-process restriction toggle.",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Button(
                                            onClick = {
                                                runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
                                                    .onFailure { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) { Text("Open Developer options", maxLines = 1, softWrap = false) }
                                    }
                                }
                            }
                        }
                    }
                    SettingsSection.ENVIRONMENT -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                EnvironmentUpdateCenter()
                            }
                        }
                    }
                    SettingsSection.APP_UPDATE -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                AppUpdateChannelSection(
                                    initialUrl = initialUpdateManifestUrl.ifBlank { initialDebugUpdateManifestUrl },
                                    initialToken = initialUpdateAuthToken,
                                    onSave = { url, token ->
                                        onSetUpdateManifestUrl(url)
                                        onSetUpdateAuthToken(token)
                                    },
                                    onClear = {
                                        onClearUpdateManifestUrl()
                                        onSetUpdateAuthToken("")
                                        onClearDebugUpdateManifestUrl()
                                    },
                                    onCheckNow = onCheckForUpdate,
                                    onInstallAppUpdate = onInstallAppUpdate,
                                    appUpdate = state.appUpdate,
                                    appUpdateStatus = state.appUpdateStatus,
                                    lastCheckMillis = appPrefs.lastAppUpdateCheckMillis,
                                )
                            }
                        }
                    }
                    SettingsSection.PERMISSIONS -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        "These toggles are enforced for Claude Code only. Antigravity and DeepSeek run headless with their CLI defaults (full access, no per-action prompts). The emergency kill switch below blocks new sessions for all agents.",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Shell execution", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                            Text("Allow agent to execute terminal commands", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = state.allowShellExec,
                                            onCheckedChange = { onTogglePermissionPolicy(com.codeair.mhe.security.PermissionCategory.SHELL_EXEC, it) },
                                        )
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Network access", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                            Text("Allow agent outbound HTTP and curl requests", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = state.allowNetworkAccess,
                                            onCheckedChange = { onTogglePermissionPolicy(com.codeair.mhe.security.PermissionCategory.NETWORK, it) },
                                        )
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Auto-delete files", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                            Text("Require explicit user prompt before deleting files", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = state.allowFileDeletion,
                                            onCheckedChange = { onTogglePermissionPolicy(com.codeair.mhe.security.PermissionCategory.FILE_DELETE, it) },
                                        )
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Git push", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                            Text("Require prompt before pushing commits to remote", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = state.allowGitPush,
                                            onCheckedChange = { onTogglePermissionPolicy(com.codeair.mhe.security.PermissionCategory.GIT_PUSH, it) },
                                        )
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Install device APKs", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                            Text("Allow background APK installations without prompt", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = state.allowApkInstall,
                                            onCheckedChange = { onTogglePermissionPolicy(com.codeair.mhe.security.PermissionCategory.INSTALL_APK, it) },
                                        )
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("External services", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                            Text("Allow calls to external APIs without prompt", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = state.allowExternalServices,
                                            onCheckedChange = { onTogglePermissionPolicy(com.codeair.mhe.security.PermissionCategory.EXTERNAL_SERVICES, it) },
                                        )
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Access environment variables", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                            Text("Allow reading environment variables without prompt", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = state.allowAccessEnv,
                                            onCheckedChange = { onTogglePermissionPolicy(com.codeair.mhe.security.PermissionCategory.ACCESS_ENV, it) },
                                        )
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Let agents drive the browser tab", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                            Text("Agents can control the visible browser tab with pocket-browser attach. You watch live and can take over anytime.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = agentBrowserDriveEnabled,
                                            onCheckedChange = {
                                                appPrefs.agentBrowserDriveEnabled = it
                                                agentBrowserDriveEnabled = it
                                                if (it) {
                                                    runCatching { android.webkit.WebView.setWebContentsDebuggingEnabled(true) }
                                                } else {
                                                    runCatching {
                                                        runtimeInstaller.installedRuntime().rootfs
                                                    }.getOrNull()?.let { rootfs ->
                                                        val tmp = java.io.File(rootfs, "tmp")
                                                        tmp.listFiles { f ->
                                                            f.name == "pocket-browser-attach.json" ||
                                                                (f.name.startsWith("pocket-browser-attach-") && f.name.endsWith(".json"))
                                                        }?.forEach { it.delete() }
                                                    }
                                                }
                                            },
                                        )
                                    }

                                    Spacer(Modifier.height(4.dp))

                                    Text(
                                        "Scope: per-tool approval above is enforced for Claude Code. Other agents run with their CLI defaults. The emergency kill switch blocks new agent sessions.",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                    Spacer(Modifier.height(4.dp))

                                    Button(
                                        onClick = { showAuditLogSheet = true },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("View Security Audit Log", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                    SettingsSection.PERMISSION_CHECKS -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Read live on every composition (no remember): the user may
                                // grant a permission in system settings and come straight back.
                                val notificationsOn = NotificationManagerCompat.from(context).areNotificationsEnabled()
                                val batteryUnrestricted = BackgroundProtectionHelper.isBatteryOptimizationIgnored(context)
                                    // Lead (SE-24): checks happen when a feature needs the
                                    // permission, not only at setup.
                                    Text(
                                        "Conzyx checks each permission at the moment a feature needs it, not only at setup.",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    PermissionCheckRow("Notifications", "Task results and approvals", if (notificationsOn) "Allowed" else "Ask")
                                    // Microphone (10.38): real runtime permission state.
                                    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    PermissionCheckRow("Microphone", "Needed for voice commands", if (micGranted) "Allowed" else "Ask")
                                    // Files (10.38): imports and exports go through the
                                    // system picker, so access is asked for on every pick —
                                    // "Ask" is the honest state, never "Allowed".
                                    PermissionCheckRow("Files", "Needed for imports and exports", "Ask")
                                    PermissionCheckRow("Battery optimization", "Background work while locked", if (batteryUnrestricted) "Allowed" else "Limited")
                                    // Background runs (SE-24): same battery-optimization
                                    // state as the row above, under the design's label.
                                    PermissionCheckRow("Background runs", "Some phones stop long jobs when the app is closed", if (batteryUnrestricted) "Allowed" else "Limited")
                                    PermissionCheckRow("Shell execution", "Agent terminal commands", if (state.allowShellExec) "Allowed" else "Ask")
                                    PermissionCheckRow("Network access", "Outbound HTTP and curl", if (state.allowNetworkAccess) "Allowed" else "Ask")
                                    PermissionCheckRow("Delete files", "Deleting files without a prompt", if (state.allowFileDeletion) "Allowed" else "Ask")
                                    PermissionCheckRow("Git push", "Pushing commits to remote", if (state.allowGitPush) "Allowed" else "Ask")
                                    PermissionCheckRow("Install device APKs", "Background APK installs", if (state.allowApkInstall) "Allowed" else "Ask")
                                    PermissionCheckRow("External services", "Calls to external APIs", if (state.allowExternalServices) "Allowed" else "Ask")
                                    PermissionCheckRow("Environment variables", "Reading env vars", if (state.allowAccessEnv) "Allowed" else "Ask")
                                    // Open system settings (SE-25): dark filled button.
                                    Button(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                                        .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
                                                )
                                            }.onFailure {
                                                runCatching {
                                                    context.startActivity(Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                                                }.onFailure {
                                                    Toast.makeText(context, "Could not open system settings", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2A2A), contentColor = Color.White),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("Open system settings", maxLines = 1, softWrap = false)
                                    }
                                    Text(
                                        "If a check fails, the feature shows why and what to tap, instead of failing silently.",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                            }
                        }
                    }
                    SettingsSection.CONTRIBUTORS -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CONTRIBUTORS.forEach { contributor ->
                                        ContributorCard(contributor)
                                    }
                                }
                            }
                        }
                    }
                    SettingsSection.LEGAL -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SettingsLegalRow(
                                    title = "Privacy Policy",
                                    subtitle = "How local data and AI provider requests are handled",
                                    onClick = onOpenPrivacyPolicy,
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                SettingsLegalRow(
                                    title = "About",
                                    subtitle = "Version ${BuildConfig.VERSION_NAME}, build ${BuildConfig.VERSION_CODE}",
                                    onClick = { showAbout = true },
                                )
                            }
                        }
                    }
                    null -> {}
                }
            }
        }
        }
    }

    if (showLicenses) {
        LicensesDialog(onDismiss = { showLicenses = false })
    }

    if (showAuditLogSheet) {
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var selectedCategory by rememberSaveable { mutableStateOf<com.codeair.mhe.security.PermissionCategory?>(null) }
        var selectedDecision by rememberSaveable { mutableStateOf<com.codeair.mhe.security.AuditDecision?>(null) }

        val filteredEntries = remember(state.securityAuditLogs, searchQuery, selectedCategory, selectedDecision) {
            val q = searchQuery.trim().lowercase(java.util.Locale.ROOT)
            state.securityAuditLogs.filter { entry ->
                if (selectedCategory != null && entry.category != selectedCategory) return@filter false
                if (selectedDecision != null && entry.decision != selectedDecision) return@filter false
                if (q.isNotEmpty()) {
                    val match = entry.action.lowercase(java.util.Locale.ROOT).contains(q) ||
                        entry.target.lowercase(java.util.Locale.ROOT).contains(q) ||
                        entry.reason.lowercase(java.util.Locale.ROOT).contains(q) ||
                        entry.category.name.lowercase(java.util.Locale.ROOT).contains(q) ||
                        entry.decision.name.lowercase(java.util.Locale.ROOT).contains(q)
                    if (!match) return@filter false
                }
                true
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showAuditLogSheet = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .padding(horizontal = 18.dp)
                    .imePadding(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Security Audit Trail", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Recent access evaluations, policy checks, and blocked dangerous actions",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.securityAuditLogs.isNotEmpty()) {
                        TextButton(
                            onClick = { onClearSecurityAuditLogs() },
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear logs", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(4.dp))
                            Text("Clear", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search action, target, reason...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                Spacer(Modifier.height(8.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null && selectedDecision == null,
                            onClick = {
                                selectedCategory = null
                                selectedDecision = null
                            },
                            label = { Text("All", fontSize = 11.sp) },
                        )
                    }
                    val filterCategories = listOf(
                        com.codeair.mhe.security.PermissionCategory.SHELL_EXEC,
                        com.codeair.mhe.security.PermissionCategory.NETWORK,
                        com.codeair.mhe.security.PermissionCategory.FILE_DELETE,
                        com.codeair.mhe.security.PermissionCategory.GIT_PUSH,
                        com.codeair.mhe.security.PermissionCategory.INSTALL_APK,
                        com.codeair.mhe.security.PermissionCategory.EXTERNAL_SERVICES,
                        com.codeair.mhe.security.PermissionCategory.ACCESS_ENV,
                        com.codeair.mhe.security.PermissionCategory.SECRETS,
                    )
                    items(filterCategories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.name, fontSize = 11.sp) },
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedDecision == com.codeair.mhe.security.AuditDecision.BLOCKED_DANGEROUS,
                            onClick = {
                                selectedDecision = if (selectedDecision == com.codeair.mhe.security.AuditDecision.BLOCKED_DANGEROUS) null else com.codeair.mhe.security.AuditDecision.BLOCKED_DANGEROUS
                            },
                            label = { Text("Blocked Only", fontSize = 11.sp) },
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                if (filteredEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (state.securityAuditLogs.isEmpty()) "No security events recorded yet." else "No matching security events found.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filteredEntries, key = { it.id }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                            ) {
                                                Text(
                                                    entry.category.name,
                                                    fontSize = 9.5.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                            Text(
                                                entry.action,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        Text(
                                            entry.decision.name,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            color = when (entry.decision) {
                                                com.codeair.mhe.security.AuditDecision.ALLOWED -> MaterialTheme.colorScheme.onSurface
                                                com.codeair.mhe.security.AuditDecision.BLOCKED_DANGEROUS, com.codeair.mhe.security.AuditDecision.DENIED -> MaterialTheme.colorScheme.error
                                                else -> PocketOrange
                                            },
                                        )
                                    }
                                    if (entry.target.isNotBlank()) {
                                        Spacer(Modifier.height(3.dp))
                                        Text("Target: " + entry.target, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                                    }
                                    if (entry.reason.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(entry.reason, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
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
private fun EnvironmentUpdateCenter() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val runtimeInspector = remember { RuntimeInstaller(context) }
    val manager = remember { runCatching { EnvironmentUpdateManager(context, runtimeInspector) }.getOrNull() }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var components by remember { mutableStateOf(emptyList<EnvironmentManifestComponent>()) }
    var componentStates by remember { mutableStateOf(emptyList<EnvironmentComponentState>()) }
    var busyId by remember { mutableStateOf<String?>(null) }
    var updateJob by remember { mutableStateOf<Job?>(null) }
    var operationMessage by remember { mutableStateOf<String?>(null) }
    var busyProgress by remember { mutableStateOf<RuntimeInstallProgress?>(null) }

    fun refresh() {
        val updateManager = manager ?: run {
            message = "Runtime is not installed yet."
            return
        }
        loading = true
        scope.launch {
            try {
                val candidateUrls = listOf(
                    BuildConfig.APP_UPDATE_MANIFEST_URL,
                ).filter { it.isNotBlank() && it.startsWith("https://") }

                var remoteBody: String? = null
                withContext(Dispatchers.IO) {
                    for (urlString in candidateUrls) {
                        try {
                            val connection = (java.net.URL(urlString).openConnection() as java.net.HttpURLConnection)
                            connection.connectTimeout = 8_000
                            connection.readTimeout = 12_000
                            connection.instanceFollowRedirects = true
                            connection.setRequestProperty("Accept", "application/json")
                            connection.setRequestProperty("User-Agent", "Mobile-Harness/" + BuildConfig.VERSION_NAME)
                            val code = connection.responseCode
                            if (code in 200..299) {
                                val text = connection.inputStream.bufferedReader().use { it.readText() }
                                connection.disconnect()
                                if (text.isNotBlank()) {
                                    remoteBody = text
                                    break
                                }
                            } else {
                                connection.disconnect()
                            }
                        } catch (_: Throwable) {
                            // Try next candidate or fall back to bundled catalog
                        }
                    }
                }

                val manifestComponents = withContext(Dispatchers.IO) {
                    if (remoteBody != null) {
                        val parsed = updateManager.parseManifest(remoteBody!!)
                        if (parsed.isNotEmpty()) parsed else null
                    } else null
                } ?: withContext(Dispatchers.IO) {
                    val assetJson = runCatching {
                        context.assets.open("runtime/manifest.json").bufferedReader().use { it.readText() }
                    }.getOrNull()
                    if (assetJson != null) {
                        updateManager.parseManifest(assetJson)
                    } else {
                        updateManager.defaultComponents()
                    }
                }

                val live = withContext(Dispatchers.IO) {
                    runCatching { updateManager.refreshManifest(manifestComponents) }.getOrDefault(manifestComponents)
                }

                val environmentComponents = live.filterNot { it.id in setOf("claude", "deepseek", "antigravity") }
                val inspected = withContext(Dispatchers.IO) { updateManager.inspect(environmentComponents) }

                components = environmentComponents
                componentStates = inspected
                message = if (remoteBody != null) "Catalog up to date." else "Loaded verified environment catalog."
            } catch (error: Throwable) {
                val fallbackComponents = updateManager.defaultComponents().filterNot { it.id in setOf("claude", "deepseek", "antigravity") }
                val inspected = withContext(Dispatchers.IO) { updateManager.inspect(fallbackComponents) }
                components = fallbackComponents
                componentStates = inspected
                message = "Showing verified local catalog."
            } finally {
                loading = false
            }
        }
    }

    fun refreshAfterEnvironmentAction() {
        scope.launch {
            components.takeIf { it.isNotEmpty() }?.let { current ->
                componentStates = withContext(Dispatchers.IO) { manager?.inspect(current).orEmpty() }
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Agents are managed only from the Agents screen. This page manages the Linux runtime, toolchains and development resources.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = {
                runtimeInspector.invalidateEnvironmentVersionCache()
                refresh()
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (loading) CircularProgressIndicator(Modifier.size(17.dp), strokeWidth = 2.dp)
            else Icon(Icons.Default.Refresh, null, Modifier.size(17.dp))
            Spacer(Modifier.width(7.dp))
            Text(if (loading) "Checking…" else "Check for updates")
        }
        message?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        operationMessage?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }

        // Medium: the "Runtime resources" card + DevStack list used to be
        // rendered twice on this one screen — here and in the Developer
        // tools accordion. The accordion's interactive list is the single
        // home; this section keeps only the update components below.
        components.forEach { component ->
            val installedState = componentStates.firstOrNull { it.id == component.id }
            val hasUpdate = installedState?.latestVersion != null && installedState.latestVersion != installedState.currentVersion
            val canInstallOrUpdate = component.id in setOf("core", "claude", "deepseek", "antigravity", "python", "android", "php", "cpp") || component.packageUrl.startsWith("https://")
            val updateAvailable = canInstallOrUpdate && (installedState?.currentVersion == null || hasUpdate)
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(component.label, fontWeight = FontWeight.SemiBold)
                            Text(
                                when {
                                    installedState?.currentVersion == null -> "Not installed · latest " + component.version
                                    hasUpdate -> "Installed " + installedState.currentVersion + " · latest " + component.version
                                    else -> "Up to date · v" + installedState.currentVersion
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(component.status.uppercase(), fontSize = 10.sp, color = PocketOrange, fontWeight = FontWeight.Bold)
                    }
                    if (component.notes.isNotBlank()) {
                        Text(component.notes, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (canInstallOrUpdate) {
                        Text("Package verification: SHA-256", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    busyId = component.id
                                    busyProgress = null
                                    val job = scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) {
                                                manager?.update(component) { progress ->
                                                    withContext(Dispatchers.Main.immediate) {
                                                        operationMessage = progress.message
                                                        busyProgress = progress
                                                    }
                                                }
                                            }
                                            if (!isActive) return@launch
                                            operationMessage = component.label + if (installedState?.currentVersion == null) " installed successfully." else " updated successfully."
                                        } catch (error: Throwable) {
                                            operationMessage = if (error is CancellationException) "Update cancelled."
                                            else error.message ?: "Update failed."
                                        } finally {
                                            busyId = null
                                            busyProgress = null
                                            refreshAfterEnvironmentAction()
                                        }
                                    }
                                    updateJob = job
                                    job.invokeOnCompletion { if (updateJob === job) updateJob = null }
                                },
                                enabled = busyId == null && updateAvailable,
                                modifier = Modifier.weight(1f),
                            ) {
                                if (busyId == component.id) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                else Text(if (installedState?.currentVersion == null) "Install" else "Update")
                            }
                            if (busyId == component.id) {
                                OutlinedButton(
                                    onClick = {
                                        updateJob?.cancel(CancellationException("Environment update cancelled"))
                                        updateJob = null
                                        manager?.cancelActiveDownloads()
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Cancel", color = MaterialTheme.colorScheme.error)
                                }
                            } else if (installedState?.rollbackAvailable == true) {
                                OutlinedButton(
                                    onClick = {
                                        busyId = component.id
                                        busyProgress = null
                                        scope.launch {
                                            try {
                                                withContext(Dispatchers.IO) {
                                                    manager?.rollback(component) { progress ->
                                                        withContext(Dispatchers.Main.immediate) {
                                                            operationMessage = progress.message
                                                            busyProgress = progress
                                                        }
                                                    }
                                                }
                                                operationMessage = component.label + " rollback completed."
                                            } catch (error: Throwable) {
                                                operationMessage = error.message ?: "Rollback unavailable."
                                            } finally {
                                                busyId = null
                                                busyProgress = null
                                                refreshAfterEnvironmentAction()
                                            }
                                        }
                                    },
                                    enabled = busyId == null,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Rollback")
                                }
                            }
                        }
                        if (busyId == component.id && busyProgress != null) {
                            val progress = busyProgress!!
                            if (progress.indeterminate) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().height(7.dp),
                                    color = PocketOrange,
                                )
                            } else {
                                LinearProgressIndicator(
                                    progress = { progress.fraction.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(7.dp),
                                    color = PocketOrange,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                )
                            }
                            val downloaded = progress.downloadedBytes
                            val total = progress.totalBytes
                            if (downloaded != null && total != null && total > 0L) {
                                Text(
                                    "${formatTransferMb(downloaded)} of ${formatTransferMb(total)}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        Text(
                            "Managed by the bundled runtime. No standalone update package is published for this component.",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun formatTransferMb(bytes: Long): String = "%.1f MB".format(bytes.coerceAtLeast(0L) / 1_048_576.0)

private fun formatTransferSpeed(bytesPerSecond: Long): String = when {
    bytesPerSecond >= 1_048_576L -> "%.1f MB/s".format(bytesPerSecond / 1_048_576.0)
    else -> "%.0f KB/s".format(bytesPerSecond / 1_024.0)
}

private fun formatTransferEta(downloaded: Long, total: Long, bytesPerSecond: Long): String {
    val seconds = ((total - downloaded).coerceAtLeast(0L) / bytesPerSecond.coerceAtLeast(1L)).coerceAtLeast(1L)
    return if (seconds >= 60L) "${seconds / 60}m ${seconds % 60}s" else "${seconds}s"
}

@Composable
private fun SettingsGroupLabel(label: String) {
    Text(
        label,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp),
    )
}

/**
 * One row in the Settings entry list: icon tile + short title + subtitle +
 * chevron. Tapping opens that section as its own sub-screen; nothing
 * expands inline anymore.
 */
@Composable
private fun SettingsRow(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(AstryxRadiusContainer),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = RoundedCornerShape(11.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface) }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Back bar for a Settings sub-screen: a short title, back arrow at the right end. */
@Composable
private fun SettingsBackBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
    }
}

@Composable
private fun SettingsLegalRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * About screen (SE-23): the real version from BuildConfig — never the
 * design's illustrative version. Release notes and Support open their real
 * GitHub destinations; Licenses opens the in-app notices dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutScreen(
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenTermsOfUse: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                menuItems = listOf(
                    HeaderMenuItem("Licenses") { onOpenLicenses() },
                ),
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(PocketOrange.copy(alpha = 0.15f), shape = CircleShape)
                        .border(1.dp, PocketOrange.copy(alpha = 0.4f), shape = CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("C", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = PocketOrange, maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Conzyx", fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, softWrap = false)
                    Text(
                        "Version ${BuildConfig.VERSION_NAME}, build ${BuildConfig.VERSION_CODE}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("What Conzyx does", fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(
                "Agents, skills, terminal and GitHub in one mobile workspace.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
            SettingsLegalRow(
                title = "Release notes",
                subtitle = "What changed in each Conzyx release",
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/sunmughan/Conzyx/releases")))
                    }.onFailure {
                        Toast.makeText(context, "Could not open release notes", Toast.LENGTH_SHORT).show()
                    }
                },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SettingsLegalRow(
                title = "Support",
                subtitle = "Report a problem or ask for help",
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/sunmughan/Conzyx/issues")))
                    }.onFailure {
                        Toast.makeText(context, "Could not open support", Toast.LENGTH_SHORT).show()
                    }
                },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SettingsLegalRow(
                title = "Licenses",
                subtitle = "Open source notices",
                onClick = onOpenLicenses,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SettingsLegalRow(
                title = "Privacy Policy",
                subtitle = "How local data and AI provider requests are handled",
                onClick = onOpenPrivacyPolicy,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SettingsLegalRow(
                title = "Terms of Use",
                subtitle = "What you can do with Conzyx, and what it does not promise",
                onClick = onOpenTermsOfUse,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SettingsLegalRow(
                title = "Diagnostics",
                subtitle = "Live app and sandbox error logs, copy or share",
                onClick = onOpenDiagnostics,
            )
        }
    }
}

@Composable
private fun SettingsAccordion(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(11.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), modifier = Modifier.size(40.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface) }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(expanded) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
                }
            }
        }
    }
}





@Composable
private fun SelectionDot(selected: Boolean) {
    Box(
        Modifier.size(20.dp).border(if (selected) 2.dp else 1.dp, if (selected) PocketOrange else MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(9.dp).background(PocketOrange, CircleShape))
    }
}

@Composable
private fun ModernThemeChoice(title: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) PocketOrange.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) PocketOrange else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(vertical = 13.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, title, Modifier.size(20.dp), tint = if (selected) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(5.dp))
            Text(title, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

private enum class GeneralPicker { MODE, FONT, SHELL, LANGUAGE }

@Composable
private fun GeneralPickerRow(label: String, subtitle: String, value: String?, onClick: () -> Unit, valueAsBadge: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(label, fontWeight = FontWeight.Medium, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        value?.let {
            if (valueAsBadge) {
                // Default mode (SE-28): the value is a dark badge, not
                // plain text + chevron.
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF2A2A2A),
                ) {
                    Text(
                        it,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Spacer(Modifier.width(6.dp))
            } else {
                Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                Spacer(Modifier.width(6.dp))
            }
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun GeneralPickerDialog(
    title: String,
    options: List<String>,
    selected: String,
    note: String? = null,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 1, softWrap = false) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                note?.let {
                    Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                options.forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onSelect(option) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            option,
                            Modifier.weight(1f),
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (option == selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", maxLines = 1, softWrap = false) } },
    )
}

@Composable
private fun IntegrationRow(
    title: String,
    subtitle: String,
    status: String,
    statusDetail: String? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            statusDetail?.let {
                Text(it, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        PermissionStateChip(status)
    }
}

@Composable
private fun NotificationToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, fontWeight = FontWeight.Medium, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Open-source notices: the real license texts bundled in assets/licenses. */
@Composable
private fun LicensesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val files = remember {
        runCatching { context.assets.list("licenses")?.sorted().orEmpty() }.getOrDefault(emptyList())
    }
    var selected by remember { mutableStateOf<String?>(null) }
    var selectedText by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Licenses", maxLines = 1, softWrap = false) },
        text = {
            if (selected == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Open source notices", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (files.isEmpty()) {
                        Text("No license files are bundled with this build.", fontSize = 12.sp)
                    } else {
                        files.forEach { file ->
                            OutlinedButton(
                                onClick = {
                                    selected = file
                                    selectedText = runCatching {
                                        context.assets.open("licenses/$file").bufferedReader().use { it.readText() }
                                    }.getOrNull() ?: "Could not read $file."
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(file, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(selected ?: "", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box(Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                        Text(selectedText ?: "", fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            if (selected != null) {
                TextButton(onClick = { selected = null; selectedText = null }) { Text("Back", maxLines = 1, softWrap = false) }
            } else {
                TextButton(onClick = onDismiss) { Text("Close", maxLines = 1, softWrap = false) }
            }
        },
    )
}

@Composable
private fun PermissionCheckRow(label: String, detail: String, state: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        PermissionStateChip(state)
    }
}

@Composable
private fun PermissionStateChip(state: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            state,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = when (state) {
                "Allowed" -> MaterialTheme.colorScheme.onSurface
                "Ask" -> PocketOrange
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun RuntimeInfoRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            Modifier.weight(1f, fill = false).padding(end = 8.dp),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = when {
                value.startsWith("Installed") -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                value.startsWith("Included") -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                else -> MaterialTheme.colorScheme.surfaceVariant
            },
        ) {
            Text(
                value,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = when {
                    value.startsWith("Installed") -> MaterialTheme.colorScheme.onSurface
                    value.startsWith("Included") -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun AppUpdateChannelSection(
    initialUrl: String = "",
    initialToken: String = "",
    onSave: (String, String) -> Unit = { _, _ -> },
    onClear: () -> Unit = {},
    onCheckNow: () -> Unit,
    onInstallAppUpdate: () -> Unit = {},
    appUpdate: AppUpdateInfo? = null,
    appUpdateStatus: AppUpdateStatus? = null,
    lastCheckMillis: Long = 0L,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val isOnline = BuildConfig.APP_VARIANT.equals("online", ignoreCase = true)
    var manifestUrl by rememberSaveable(initialUrl) { mutableStateOf(initialUrl) }
    var authToken by rememberSaveable(initialToken) { mutableStateOf(initialToken) }
    var tokenVisible by rememberSaveable { mutableStateOf(false) }

    SettingsAccordion(
        title = "App updates",
        subtitle = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) · ${if (isOnline) "Online" else "Offline"}",
        icon = Icons.Default.CloudDownload,
        expanded = expanded,
        onClick = { expanded = !expanded },
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Single pill: version first, then ONLINE / OFFLINE. Fully
                // rounded like the button beside it, and smaller than before.
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isOnline) PocketOrange else MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} ${if (isOnline) "ONLINE" else "OFFLINE"}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }

                // Play builds never self-update from a GitHub APK (Play policy):
                // no Check-now button, just the honest statement.
                if (BuildConfig.IS_PLAY_BUILD) {
                    Text(
                        "Managed by Google Play",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                } else {
                    // Check now (GR-6): a small neutral action, not a
                    // green primary CTA.
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable(onClick = onCheckNow),
                    ) {
                        Text(
                            text = "Check now",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // App update notification card: real check state, never a guessed
        // "up to date" — without a recorded check it says so.
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    when {
                        appUpdate != null && appUpdateStatus == AppUpdateStatus.AVAILABLE ->
                            "Update available: v${appUpdate.versionName}"
                        appUpdateStatus == AppUpdateStatus.DOWNLOADING -> "Downloading update…"
                        appUpdateStatus == AppUpdateStatus.READY_TO_INSTALL -> "Update downloaded — tap Install update"
                        appUpdateStatus == AppUpdateStatus.INSTALLING -> "Installing update…"
                        appUpdateStatus == AppUpdateStatus.ERROR -> "Last update check failed"
                        appUpdateStatus == AppUpdateStatus.PERMISSION_REQUIRED -> "Update needs install permission"
                        lastCheckMillis > 0L -> "No update found at last check"
                        else -> "Update status unknown"
                    },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                // What is new (SE-27): the real manifest notes, one row
                // per line — never a guessed changelog.
                val updateNotes = if (appUpdate != null && appUpdateStatus == AppUpdateStatus.AVAILABLE) appUpdate.notes else ""
                if (updateNotes.isNotBlank()) {
                    Text("What is new", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    updateNotes.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(top = 6.dp).size(4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant, shape = CircleShape),
                            )
                            Text(
                                line,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    Text(
                        when {
                            lastCheckMillis > 0L -> "Last checked " + java.text.SimpleDateFormat("d MMM yyyy, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(lastCheckMillis))
                            else -> "Tap Check now to look for a newer build."
                        },
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // Update now (10.39): starts the real download/install for
                // the available update; the system notification for it is
                // posted by the update check itself (see RuntimeCoordinator).
                if (appUpdate != null && appUpdateStatus in setOf(AppUpdateStatus.AVAILABLE, AppUpdateStatus.READY_TO_INSTALL, AppUpdateStatus.PERMISSION_REQUIRED, AppUpdateStatus.INSTALLING, AppUpdateStatus.ERROR) && !BuildConfig.IS_PLAY_BUILD) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onInstallAppUpdate,
                            colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(if (appUpdateStatus == AppUpdateStatus.AVAILABLE) "Update now" else "Install update", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                        // Later (SE-27): collapses this accordion; the
                        // update stays available and also arrives as a
                        // system notification.
                        Button(
                            onClick = { expanded = false },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2A2A), contentColor = Color.White),
                        ) {
                            Text("Later", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "Custom update channel",
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
        )
        Text(
            "Point app updates at your own manifest URL instead of the default release channel. The token is only sent to that manifest host.",
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = manifestUrl,
            onValueChange = { manifestUrl = it },
            label = { Text("Manifest URL") },
            placeholder = { Text("https://example.com/manifest.json") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = authToken,
            onValueChange = { authToken = it },
            label = { Text("Auth token (optional)") },
            singleLine = true,
            visualTransformation = if (tokenVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { tokenVisible = !tokenVisible }) {
                    Icon(
                        if (tokenVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (tokenVisible) "Hide token" else "Show token",
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onSave(manifestUrl.trim(), authToken.trim()) },
                enabled = manifestUrl.isNotBlank(),
                modifier = Modifier.weight(1f),
            ) {
                Text("Save channel")
            }
            OutlinedButton(
                onClick = {
                    manifestUrl = ""
                    authToken = ""
                    onClear()
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Clear channel")
            }
        }
    }
}
private data class ContributorLink(val label: String, val url: String)

private data class ContributorInfo(
    val name: String,
    val role: String,
    val handle: String,
    val avatarUrl: String,
    val initials: String,
    val links: List<ContributorLink>,
)

private val CONTRIBUTORS = listOf(
    ContributorInfo(
        name = "Sunmughan Swamy",
        role = "Founder · Technical Architect · Software Engineer",
        handle = "@sunmughan",
        avatarUrl = "https://github.com/sunmughan.png?size=256",
        initials = "SS",
        links = listOf(
            ContributorLink("GitHub", "https://github.com/sunmughan"),
            ContributorLink("Instagram", "https://instagram.com/sunmughan"),
            ContributorLink("Facebook", "https://www.facebook.com/sunmughan"),
        ),
    ),
    ContributorInfo(
        name = "Valerio",
        role = "Hi, I'm Valerio, but everyone calls me Massi!",
        handle = "@0xMassi",
        avatarUrl = "https://github.com/0xMassi.png?size=256",
        initials = "VM",
        links = listOf(
            ContributorLink("GitHub", "https://github.com/0xMassi"),
            ContributorLink("LinkedIn", "https://www.linkedin.com/in/valerio-massimiani/"),
        ),
    ),
    ContributorInfo(
        name = "Tech Jarves",
        role = "I break, tweak, and rebuild Android & Linux systems.",
        handle = "@techjarves",
        avatarUrl = "https://github.com/techjarves.png?size=256",
        initials = "TJ",
        links = listOf(
            ContributorLink("GitHub", "https://github.com/techjarves"),
            ContributorLink("Telegram", "https://t.me/jarvesusaram"),
            ContributorLink("YouTube", "https://youtube.com/techjarves"),
        ),
    ),
)

@Composable
private fun ContributorCard(info: ContributorInfo) {
    var avatar by remember(info.avatarUrl) { mutableStateOf<Bitmap?>(null) }

    androidx.compose.runtime.LaunchedEffect(info.avatarUrl) {
        avatar = withContext(Dispatchers.IO) {
            runCatching {
                val connection = URL(info.avatarUrl).openConnection() as HttpURLConnection
                connection.connectTimeout = 8_000
                connection.readTimeout = 12_000
                connection.instanceFollowRedirects = true
                connection.inputStream.use { BitmapFactory.decodeStream(it) }.also { connection.disconnect() }
            }.getOrNull()
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(58.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    avatar?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = info.name,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } ?: Box(contentAlignment = Alignment.Center) {
                        Text(info.initials, fontWeight = FontWeight.Bold, color = PocketOrange)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(info.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(info.role, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(info.handle, fontSize = 11.sp, color = PocketOrange, fontFamily = FontFamily.Monospace)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                info.links.forEach { link ->
                    ContributorLinkButton(link.label, link.url, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ContributorLinkButton(label: String, url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            // Medium: a failed open used to fail silently (runCatching
            // swallowed the error). The user now gets told it failed.
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }.onFailure {
                Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show()
            }
        },
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
    ) {
        Text(label, fontSize = 10.sp, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun AccountSectionContent(
    viewModel: AuthViewModel,
    authState: AuthState,
    onNavigateToAuth: () -> Unit,
    githubAuthStatus: GitHubAuthStatus = GitHubAuthStatus.DISCONNECTED,
    githubLogin: String? = null,
    onConnectGitHub: () -> Unit = {},
    onOpenGitHub: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val user = when (authState) {
        is AuthState.Authenticated -> authState.user
        is AuthState.EmailVerificationRequired -> authState.user
        else -> null
    }

    uiState.errorMessage?.let { error ->
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(error, fontSize = 12.sp, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                IconButton(onClick = viewModel::dismissError, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, "Dismiss", modifier = Modifier.size(14.dp))
                }
            }
        }
    }

    uiState.successMessage?.let { success ->
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(success, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                IconButton(onClick = viewModel::dismissSuccess, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, "Dismiss", modifier = Modifier.size(14.dp))
                }
            }
        }
    }

    if (user != null) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(PocketOrange.copy(alpha = 0.15f), shape = CircleShape)
                            .border(1.dp, PocketOrange.copy(alpha = 0.4f), shape = CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = (user.displayName?.take(1) ?: user.email?.take(1) ?: "U").uppercase(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = PocketOrange,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            user.displayName ?: "No display name set",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        Text(
                            "Display name shown on commits",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    // Small dark Edit beside the name (SE-5), not a
                    // full-width button.
                    Button(
                        onClick = { viewModel.showEditName(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2A2A), contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Provider", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    ) {
                        Text(
                            user.provider.title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Email Verification", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (user.emailVerified) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    ) {
                        Text(
                            if (user.emailVerified) "Verified" else "Unverified",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (user.emailVerified) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                if (!user.emailVerified && user.provider == AuthProviderType.EMAIL) {
                    OutlinedButton(
                        onClick = viewModel::resendEmailVerification,
                        enabled = !uiState.isLoading,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Send Verification Email", fontSize = 12.sp)
                    }
                }

                user.createdAt?.let { created ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Member Since", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val dateStr = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault()).format(java.util.Date(created))
                        Text(dateStr, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Email (10.12): the real verification state, not a static label.
        // Tapping an unverified email resends the verification email.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    if (!user.emailVerified && user.provider == AuthProviderType.EMAIL) {
                        viewModel.resendEmailVerification()
                    }
                }
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text("Email", fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    (user.email ?: "No email registered") + if (user.emailVerified) " · verified" else " · not verified",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }

        // GitHub account (10.13): the real GitHub auth state.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    if (githubAuthStatus == GitHubAuthStatus.CONNECTED) onOpenGitHub()
                    else onConnectGitHub()
                }
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text("GitHub account", fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when (githubAuthStatus) {
                        GitHubAuthStatus.CONNECTED -> "Connected"
                        GitHubAuthStatus.STARTING, GitHubAuthStatus.AWAITING_USER -> "Connecting…"
                        GitHubAuthStatus.ERROR -> "Connection failed"
                        else -> "Not connected"
                    } + (githubLogin?.let { " · @$it" } ?: ""),
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PermissionStateChip(if (githubAuthStatus == GitHubAuthStatus.CONNECTED) "Live" else "Off")
        }

        // Change password (SE-6): a chevron row for every signed-in user,
        // not a provider-gated button.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.showChangePassword(true) }
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Change password", fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }

        // Sign out (SE-7): filled red button.
        Button(
            onClick = viewModel::signOut,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, null, Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sign Out")
        }

        // Delete account warning card (SE-8): the warning lives in the
        // section, not only in the confirm dialog.
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Delete account", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                Text(
                    "Deletes your projects, checkpoints, skills and tricks. This cannot be undone.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { viewModel.showDeleteAccount(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.DeleteOutline, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Delete account", fontSize = 12.sp)
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = PocketOrange.copy(alpha = 0.12f),
                        ) {
                            Text(
                                "Offline / Guest Mode",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PocketOrange,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        "You are currently using Conzyx in local guest mode. All your projects, tools, and code run privately on this device.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Button(
                onClick = onNavigateToAuth,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
            ) {
                Text("Sign In / Create Account", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }
    }
}



