package com.codeair.mhe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.BuildConfig
import com.codeair.mhe.runtime.RuntimeInstaller
import com.codeair.mhe.ui.theme.AppThemeMode
import com.codeair.mhe.ui.theme.AstryxRadiusElement
import com.codeair.mhe.ui.theme.PocketGreen
import com.codeair.mhe.ui.theme.PocketOrange

/**
 * Terminal is one purpose per screen: TERMINAL is the console, input and
 * actions; SESSIONS is the session list; QUICK_COMMANDS is the quick
 * command list; KEYS is the keyboard map; LOG is the timestamped output
 * log. Every section of the old single screen lives on exactly one of
 * these; back always returns to TERMINAL.
 */
internal enum class TerminalSubScreen { TERMINAL, SESSIONS, QUICK_COMMANDS, KEYS, LOG }


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreen(
    lines: List<TerminalOutputLine>,
    isRunning: Boolean,
    onRun: (String) -> Unit,
    onInput: (String) -> Unit = {},
    onInterrupt: (() -> Unit)? = null,
    onClear: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    themeMode: AppThemeMode,
    title: String = "Terminal",
    // Subtitle shows the real app version (BuildConfig.VERSION_NAME) and
    // the guest OS label derived from the bundled rootfs version
    // (RuntimeInstaller.GUEST_OS_LABEL), never hardcoded version strings.
    subtitle: String = "Conzyx ${BuildConfig.VERSION_NAME} · ${RuntimeInstaller.GUEST_OS_LABEL} · PRoot Sandbox",
    liveOutput: String = "",
    currentCommand: String? = null,
    commandDraft: String? = null,
    onCommandDraftConsumed: () -> Unit = {},
    promptPath: String = "/workspace",
    onStop: (() -> Unit)? = null,
    showThemeAction: Boolean = false,
    showQuickCommands: Boolean = true,
    compactHeader: Boolean = false,
    sessions: List<TerminalSessionTab> = emptyList(),
    activeSessionId: String? = null,
    onSelectSession: (String) -> Unit = {},
    onNewSession: () -> Unit = {},
    onCloseSession: (String) -> Unit = {},
    /** Wall-clock start of the running command, for the stop dialog's real elapsed time. */
    runningSinceMillis: Long? = null,
    /** Shares the formatted log into the active project's chat; null when there is no chat to share into. */
    onShareLogToChat: ((String) -> Unit)? = null,
    /** True for the project terminal (commands run inside the project only). */
    projectScoped: Boolean = false,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var subScreen by rememberSaveable { mutableStateOf(TerminalSubScreen.TERMINAL) }
    var showStopDialog by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = subScreen != TerminalSubScreen.TERMINAL) {
        subScreen = TerminalSubScreen.TERMINAL
    }
    var stopElapsedSeconds by remember { mutableStateOf(0L) }
    var commandInput by remember { mutableStateOf(TextFieldValue()) }
    var undoStack by remember { mutableStateOf(emptyList<TextFieldValue>()) }
    var commandHistory by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var historyIndex by rememberSaveable { mutableStateOf(-1) }
    var escClearedBuffer by rememberSaveable { mutableStateOf("") }
    var altActive by rememberSaveable { mutableStateOf(false) }
    var ctrlActive by rememberSaveable { mutableStateOf(false) }
    val terminalScrollState = rememberScrollState()
    val inputFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val scope = rememberCoroutineScope()
    val terminalPromptPath = if (promptPath == "/workspace") "~/conzyx" else "~/conzyx${promptPath.removePrefix("/workspace")}"
    val openTerminalKeyboard = {
        inputFocusRequester.requestFocus()
        scope.launch {
            delay(80)
            keyboardController?.show()
        }
    }
    val submitCommand = {
        if (commandInput.text.isNotBlank()) {
            val submitted = commandInput.text
            if (isRunning) {
                onInput(submitted)
            } else {
                onRun(submitted)
                commandHistory = (commandHistory + submitted).takeLast(50)
                historyIndex = -1
            }
            commandInput = TextFieldValue()
        }
    }

    LaunchedEffect(commandDraft) {
        if (!commandDraft.isNullOrBlank()) {
            commandInput = TextFieldValue(commandDraft, TextRange(commandDraft.length))
            historyIndex = -1
            onCommandDraftConsumed()
        }
    }

    val displayedLines = remember(lines, searchQuery) {
        if (searchQuery.isBlank()) lines
        else lines.filter { it.command.contains(searchQuery, ignoreCase = true) || it.output.contains(searchQuery, ignoreCase = true) }
    }

    // Auto-scroll to bottom whenever scrollable content grows
    LaunchedEffect(Unit) {
        snapshotFlow { terminalScrollState.maxValue }
            .collect { maxValue ->
                terminalScrollState.scrollTo(maxValue)
            }
    }
    // Also trigger scroll when key state changes (e.g. isRunning toggling)
    LaunchedEffect(displayedLines.size, isRunning, commandInput.text.length) {
        delay(100)
        terminalScrollState.scrollTo(terminalScrollState.maxValue)
    }

    val quickCommands = listOf(
        "uname -a",
        "ls -la",
        "pwd",
        "node -v",
        "python3 --version",
        "df -h",
        "free -m",
        "claude --version",
    )

    Scaffold(
        modifier = if (compactHeader) Modifier else Modifier.statusBarsPadding(),
        contentWindowInsets = if (compactHeader) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (subScreen != TerminalSubScreen.TERMINAL || !compactHeader) {
                ConzyxHeader(
                    onMenuClick = onOpenDrawer,
                    title = when (subScreen) {
                        TerminalSubScreen.TERMINAL -> "Terminal"
                        TerminalSubScreen.SESSIONS -> "Sessions"
                        TerminalSubScreen.QUICK_COMMANDS -> "Quick commands"
                        TerminalSubScreen.KEYS -> "Keyboard map"
                        TerminalSubScreen.LOG -> "Output log"
                    },
                    menuItems = buildList {
                        add(
                            HeaderMenuItem("Search terminal output") {
                                if (subScreen == TerminalSubScreen.TERMINAL) {
                                    searchOpen = !searchOpen
                                } else {
                                    searchOpen = true
                                    subScreen = TerminalSubScreen.TERMINAL
                                }
                            },
                        )
                        if (showThemeAction) add(HeaderMenuItem("Toggle theme") { onToggleTheme() })
                    },
                    onBack = if (subScreen != TerminalSubScreen.TERMINAL) {
                        { subScreen = TerminalSubScreen.TERMINAL }
                    } else {
                        null
                    },
                    applyStatusBarsPadding = !compactHeader,
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                // Medium: imePadding used to be dropped in compact-header
                // mode, so the keyboard covered the input line there.
                .imePadding(),
        ) {
            when (subScreen) {
                TerminalSubScreen.TERMINAL -> {
            // Sessions live on their own screen; Terminal shows only
            // which session is active. Hidden when there are no sessions
            // (the standalone terminal has none), so no dead entry.
            if (sessions.isNotEmpty()) {
                val activeSession = sessions.firstOrNull { it.id == activeSessionId } ?: sessions.first()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { subScreen = TerminalSubScreen.SESSIONS }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (activeSession.isRunning) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                        )
                    }
                    Text(
                        text = activeSession.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${sessions.size} session${if (sessions.size == 1) "" else "s"}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open sessions",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // Labeled actions (HTML §5.3–5.5, 5.8–5.10): Stop opens the
            // stop confirmation; Clear wipes the output; Keys opens the
            // keyboard map; Log opens the timestamped output log.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onStop != null) {
                    Button(
                        onClick = { showStopDialog = true },
                        enabled = isRunning,
                        modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Stop", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }
                Button(
                    onClick = onClear,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Clear", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = { subScreen = TerminalSubScreen.KEYS },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Keys", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
                // Deliberate extra, not in the HTML: the only path to the
                // timestamped Output log phone.
                OutlinedButton(
                    onClick = { subScreen = TerminalSubScreen.LOG },
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Log", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
            }
            // Stop confirmation (HTML §5.6): real elapsed time, and the
            // stop itself only kills the process — output and checkpoints stay.
            if (showStopDialog) {
                LaunchedEffect(showStopDialog, runningSinceMillis) {
                    while (showStopDialog) {
                        stopElapsedSeconds = runningSinceMillis?.let {
                            ((System.currentTimeMillis() - it) / 1000).coerceAtLeast(0)
                        } ?: 0L
                        delay(1000)
                    }
                }
                AlertDialog(
                    onDismissRequest = { showStopDialog = false },
                    title = { Text("Still running", maxLines = 1, softWrap = false) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                buildString {
                                    if (runningSinceMillis != null) append("Still running, ${stopElapsedSeconds}s elapsed — ")
                                    append("Press Stop to end this job safely. The last completed step stays saved.")
                                },
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                            )
                            Text(
                                "On stop — Process ends, output stays, checkpoint is kept.",
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "Stopping never deletes files. You can rerun the same command right after.",
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showStopDialog = false
                                onStop?.invoke()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                        ) {
                            Text("Stop command", maxLines = 1, softWrap = false)
                        }
                    },
                    dismissButton = {
                        Button(
                            onClick = { showStopDialog = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) {
                            Text("Keep running", maxLines = 1, softWrap = false)
                        }
                    },
                )
            }
            if (searchOpen) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                            ),
                            decorationBox = { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        "Filter terminal output...",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    )
                                }
                                innerTextField()
                            },
                        )
                        if (searchQuery.isNotEmpty()) {
                            Text(
                                "${displayedLines.size} matches",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                searchQuery = ""
                                searchOpen = false
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close search", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
            // Quick commands live on their own screen; Terminal keeps one
            // entry row. Same gating as the old chips: standalone only,
            // hidden while the keyboard is up.
            if (showQuickCommands && !keyboardVisible) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { subScreen = TerminalSubScreen.QUICK_COMMANDS }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Quick commands",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${quickCommands.size} commands",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open quick commands",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            }

            val isDark = when (themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val terminalBg = if (isDark) Color(0xFF090D14) else MaterialTheme.colorScheme.surface
            val promptGreen = MaterialTheme.colorScheme.onSurface
            val commandTextColor = if (isDark) Color(0xFFF0F6FC) else MaterialTheme.colorScheme.onSurface
            val outputTextColor = if (isDark) Color(0xFFC9D1D9) else MaterialTheme.colorScheme.onSurface
            val emptyStateColor = if (isDark) Color(0xFF8B949E) else MaterialTheme.colorScheme.onSurfaceVariant

            // Console output area
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .border(1.dp, if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                color = terminalBg,
                shape = RoundedCornerShape(12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(terminalScrollState)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (displayedLines.isEmpty()) {
                                Text(
                                    if (searchQuery.isNotEmpty()) "No matching terminal output found."
                                    else "Conzyx Terminal ready.\nType a bash command below or tap a quick command chip above.",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = emptyStateColor,
                                )
                            }

                            displayedLines.forEach { item ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TerminalCommandPrompt(promptPath = terminalPromptPath, command = item.command, isDark = isDark)
                                    if (item.output.isNotEmpty()) {
                                        Text(
                                            text = sanitizeTerminalOutput(item.output),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp,
                                            color = if (item.exitCode != 0) MaterialTheme.colorScheme.error else outputTextColor,
                                            modifier = Modifier.padding(start = 8.dp),
                                        )
                                    }
                                }
                            }

                            if (isRunning && currentCommand != null) {
                                TerminalCommandPrompt(promptPath = terminalPromptPath, command = currentCommand, isDark = isDark)
                            }

                            if (liveOutput.isNotBlank()) {
                                Text(
                                    sanitizeTerminalOutput(liveOutput),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = outputTextColor,
                                )
                            }

                        }
                    }
                    run {
                        // While a process is running, keep the input surface visually
                        // empty until the user types. A permanent prompt/cursor here
                        // changed the console height and made auto-scroll look like a
                        // full terminal refresh on every blink.
                        val prefix = if (isRunning) "" else "conzyx@main $terminalPromptPath\$ "
                        val prefixVisualTransformation = remember(prefix, isDark) {
                            VisualTransformation { text ->
                                val transformed = buildAnnotatedString {
                                    withStyle(SpanStyle(color = promptGreen, fontWeight = FontWeight.Bold)) {
                                        append(prefix)
                                    }
                                    withStyle(SpanStyle(color = commandTextColor, fontWeight = FontWeight.SemiBold)) {
                                        append(text.text)
                                    }
                                }
                                val offsetMapping = object : OffsetMapping {
                                    override fun originalToTransformed(offset: Int): Int =
                                        (offset + prefix.length).coerceIn(0, prefix.length + text.length)

                                    override fun transformedToOriginal(offset: Int): Int =
                                        (offset - prefix.length).coerceIn(0, text.length)
                                }
                                TransformedText(transformed, offsetMapping)
                            }
                        }

                        BasicTextField(
                            value = commandInput,
                            onValueChange = { next ->
                                if (next.text != commandInput.text) {
                                    undoStack = (undoStack + commandInput).takeLast(20)
                                }
                                if (ctrlActive && next.text.length > commandInput.text.length) {
                                    val inserted = next.text.substring(
                                        commandInput.selection.start.coerceAtMost(next.text.length),
                                        next.selection.end.coerceAtMost(next.text.length),
                                    )
                                    if (inserted.any { it.equals('c', ignoreCase = true) }) {
                                        if (isRunning) {
                                            onInterrupt?.invoke()
                                        } else {
                                            // A shell with no foreground process uses
                                            // Ctrl+C to cancel the current command line.
                                            commandInput = TextFieldValue()
                                        }
                                        ctrlActive = false
                                    } else {
                                        commandInput = next
                                        ctrlActive = false
                                    }
                                } else {
                                    // ALT only modifies the next arrow press;
                                    // typing a plain character clears it so
                                    // the highlight never goes stale.
                                    if (altActive) altActive = false
                                    commandInput = next
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(inputFocusRequester),
                            singleLine = false,
                            visualTransformation = prefixVisualTransformation,
                            cursorBrush = SolidColor(promptGreen),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = commandTextColor,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = { submitCommand() },
                                onDone = { submitCommand() },
                                onGo = { submitCommand() },
                            ),
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }

            // Keyboard helper row. These operate on the command draft, so they are
            // useful even when the phone keyboard does not expose terminal keys.
            if (!keyboardVisible) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TerminalKeyButton("↑", "Previous command") {
                        commandHistory.getOrNull(if (historyIndex < 0) commandHistory.lastIndex else (historyIndex - 1).coerceAtLeast(0))?.let {
                            historyIndex = if (historyIndex < 0) commandHistory.lastIndex else (historyIndex - 1).coerceAtLeast(0)
                            commandInput = TextFieldValue(it, TextRange(it.length))
                        }
                    }
                    TerminalKeyButton("↓", "Next command") {
                        if (historyIndex >= 0) {
                            historyIndex = (historyIndex + 1).takeIf { it < commandHistory.size } ?: -1
                            commandInput = TextFieldValue(commandHistory.getOrNull(historyIndex) ?: "", TextRange((commandHistory.getOrNull(historyIndex) ?: "").length))
                        }
                    }
                    TerminalIconKeyButton(Icons.AutoMirrored.Filled.ArrowBack, "Move cursor left") {
                        // Medium: ALT was a dead control (highlighted but
                        // never consumed). It now modifies the arrows:
                        // Alt+arrow moves by word, like a real terminal.
                        val target = if (altActive) prevWordStart(commandInput.text, commandInput.selection.start)
                            else (commandInput.selection.start - 1).coerceAtLeast(0)
                        altActive = false
                        commandInput = commandInput.copy(selection = TextRange(target))
                    }
                    TerminalIconKeyButton(Icons.AutoMirrored.Filled.ArrowForward, "Move cursor right") {
                        val target = if (altActive) nextWordEnd(commandInput.text, commandInput.selection.end)
                            else (commandInput.selection.end + 1).coerceAtMost(commandInput.text.length)
                        altActive = false
                        commandInput = commandInput.copy(selection = TextRange(target))
                    }
                    TerminalKeyButton("ALT", "Alt modifier; arrows move by word", active = altActive, fixedWidth = true) { altActive = !altActive }
                    TerminalKeyButton("ESC", "Escape; press again on empty input to restore") {
                        if (commandInput.text.isEmpty() && escClearedBuffer.isNotEmpty()) {
                            commandInput = TextFieldValue(escClearedBuffer, TextRange(escClearedBuffer.length))
                            escClearedBuffer = ""
                        } else {
                            escClearedBuffer = commandInput.text
                            commandInput = TextFieldValue()
                        }
                    }
                    TerminalKeyButton("CTRL", "Control modifier; press C to interrupt", active = ctrlActive, fixedWidth = true) {
                        ctrlActive = !ctrlActive
                        if (ctrlActive) openTerminalKeyboard()
                    }
                }
            }
            // HTML §5.11 footer note (project terminal only).
            if (projectScoped) {
                Text(
                    "Commands run inside this project only. Long jobs can be stopped any time.",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 10.dp),
                    maxLines = 2,
                )
            }
                }
                TerminalSubScreen.SESSIONS -> {
                    Column(Modifier.fillMaxSize()) {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            sessions.forEach { session ->
                                val isSelected = session.id == activeSessionId
                                Surface(
                                    onClick = {
                                        onSelectSession(session.id)
                                        subScreen = TerminalSubScreen.TERMINAL
                                    },
                                    shape = RoundedCornerShape(AstryxRadiusElement),
                                    color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                                    border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (session.isRunning) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                                            )
                                        }
                                        Text(
                                            text = session.title,
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (sessions.size > 1) {
                                            IconButton(
                                                onClick = { onCloseSession(session.id) },
                                                modifier = Modifier.size(48.dp),
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Close session",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    onNewSession()
                                    subScreen = TerminalSubScreen.TERMINAL
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                shape = RoundedCornerShape(AstryxRadiusElement),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("New session", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                TerminalSubScreen.QUICK_COMMANDS -> {
                    Column(Modifier.fillMaxSize()) {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            quickCommands.forEach { cmd ->
                                // Description empty: the chip is the command,
                                // "Run" is the action.
                                TerminalKeyMapRow(cmd, "") {
                                    if (isRunning) onInput(cmd) else onRun(cmd)
                                    subScreen = TerminalSubScreen.TERMINAL
                                }
                            }
                        }
                    }
                }
                TerminalSubScreen.KEYS -> {
                    Column(Modifier.fillMaxSize()) {
                        // HTML §5.7 keyboard command map. Every row runs its
                        // real action on the command line (or on the running
                        // job), then returns to Terminal. Commands run once
                        // through bash -c, not in an interactive shell, so
                        // the keys act on the draft line and the job.
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                "Keys the on screen keyboard sends to the terminal.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TerminalKeyMapRow("Ctrl+C", "Stop a running job") {
                                if (isRunning) onInterrupt?.invoke() else commandInput = TextFieldValue()
                                subScreen = TerminalSubScreen.TERMINAL
                            }
                            TerminalKeyMapRow("Ctrl+D", "End input") {
                                if (isRunning) {
                                    onInput("\u0004")
                                } else {
                                    val (text, cursor) = deleteCharAtCursor(commandInput.text, commandInput.selection.start)
                                    commandInput = TextFieldValue(text, TextRange(cursor))
                                }
                                subScreen = TerminalSubScreen.TERMINAL
                            }
                            TerminalKeyMapRow("Ctrl+Z", "Undo in shell line") {
                                val previous = undoStack.lastOrNull()
                                if (previous != null) {
                                    undoStack = undoStack.dropLast(1)
                                    commandInput = previous
                                }
                                subScreen = TerminalSubScreen.TERMINAL
                            }
                            TerminalKeyMapRow("Ctrl+L", "Clear screen") {
                                onClear()
                                subScreen = TerminalSubScreen.TERMINAL
                            }
                            TerminalKeyMapRow("Ctrl+R", "Search history") {
                                reverseHistorySearch(commandHistory, commandInput.text, historyIndex)?.let { found ->
                                    historyIndex = found
                                    commandInput = TextFieldValue(commandHistory[found], TextRange(commandHistory[found].length))
                                }
                                subScreen = TerminalSubScreen.TERMINAL
                            }
                            TerminalKeyMapRow("Ctrl+A", "Move to line start") {
                                commandInput = commandInput.copy(selection = TextRange(0))
                                subScreen = TerminalSubScreen.TERMINAL
                            }
                            TerminalKeyMapRow("Ctrl+E", "Move to line end") {
                                commandInput = commandInput.copy(selection = TextRange(commandInput.text.length))
                                subScreen = TerminalSubScreen.TERMINAL
                            }
                            TerminalKeyMapRow("Tab", "Autocomplete") {
                                completeCommand(commandInput.text, commandInput.selection.start, commandHistory, quickCommands)?.let { completed ->
                                    commandInput = TextFieldValue(completed, TextRange(completed.length))
                                }
                                subScreen = TerminalSubScreen.TERMINAL
                            }
                            TerminalKeyMapRow("Up", "Previous command") {
                                commandHistory.getOrNull(if (historyIndex < 0) commandHistory.lastIndex else (historyIndex - 1).coerceAtLeast(0))?.let {
                                    historyIndex = if (historyIndex < 0) commandHistory.lastIndex else (historyIndex - 1).coerceAtLeast(0)
                                    commandInput = TextFieldValue(it, TextRange(it.length))
                                }
                                subScreen = TerminalSubScreen.TERMINAL
                            }
                            // No Down row (HTML §5.7): the ↓ key still moves
                            // to the next command from the helper row.
                            Text(
                                "Keys control the command line.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                TerminalSubScreen.LOG -> {
                    TerminalLogScreen(
                        lines = lines,
                        currentCommand = if (isRunning) currentCommand else null,
                        liveOutput = liveOutput,
                        onShareLogToChat = onShareLogToChat,
                        onBack = { subScreen = TerminalSubScreen.TERMINAL },
                    )
                }
            }
        }
    }
}

/**
 * QA: word-boundary helpers for the terminal ALT modifier.
 * Alt+Left moves the cursor to the start of the previous word;
 * Alt+Right moves it to the end of the next word — the same
 * semantics as readline Alt+B / Alt+F in a real terminal.
 * Pure functions so the movement is unit-testable.
 */
internal fun prevWordStart(text: String, cursor: Int): Int {
    var i = cursor.coerceIn(0, text.length)
    while (i > 0 && text[i - 1].isWhitespace()) i--
    while (i > 0 && !text[i - 1].isWhitespace()) i--
    return i
}

internal fun nextWordEnd(text: String, cursor: Int): Int {
    var i = cursor.coerceIn(0, text.length)
    while (i < text.length && text[i].isWhitespace()) i++
    while (i < text.length && !text[i].isWhitespace()) i++
    return i
}

/** Ctrl+D on the draft: delete the character at the cursor (readline). Pure. */
internal fun deleteCharAtCursor(text: String, cursor: Int): Pair<String, Int> {
    val at = cursor.coerceIn(0, text.length)
    if (at >= text.length) return text to at
    return text.removeRange(at, at + 1) to at
}

/** Ctrl+R: previous history entry starting with [prefix], searching back from [fromIndex]. Pure. */
internal fun reverseHistorySearch(history: List<String>, prefix: String, fromIndex: Int): Int? {
    if (history.isEmpty()) return null
    var i = if (fromIndex < 0) history.lastIndex else (fromIndex - 1).coerceAtMost(history.lastIndex)
    while (i >= 0) {
        if (history[i].startsWith(prefix)) return i
        i--
    }
    return null
}

/** Longest common prefix of the candidates; "" when they share nothing. Pure. */
internal fun longestCommonPrefix(candidates: List<String>): String {
    if (candidates.isEmpty()) return ""
    var prefix = candidates.first()
    for (candidate in candidates.drop(1)) {
        prefix = prefix.commonPrefixWith(candidate)
        if (prefix.isEmpty()) return ""
    }
    return prefix
}

/**
 * Tab: complete the draft from history and quick commands. Returns the
 * completed text, or null when there is nothing to complete to. Pure.
 */
internal fun completeCommand(text: String, cursor: Int, history: List<String>, quickCommands: List<String>): String? {
    val prefix = text.substring(0, cursor.coerceIn(0, text.length))
    if (prefix.isBlank()) return null
    val candidates = (history + quickCommands).filter { it.startsWith(prefix) && it != prefix }.distinct()
    if (candidates.isEmpty()) return null
    if (candidates.size == 1) return candidates.first() + text.substring(cursor.coerceIn(0, text.length))
    val common = longestCommonPrefix(candidates)
    if (common.length <= prefix.length) return null
    return common + text.substring(cursor.coerceIn(0, text.length))
}

/** "HH:mm:ss" for a log timestamp; "" when the entry predates timestamps. Pure. */
internal fun formatTerminalLogTime(millis: Long?): String {
    if (millis == null) return ""
    val sdf = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(millis))
}

/** Full log text for Copy log / Share to chat: real timestamps and exit codes, nothing invented. Pure. */
internal fun formatTerminalLog(lines: List<TerminalOutputLine>): String = buildString {
    lines.forEach { line ->
        val time = formatTerminalLogTime(line.startedAtMillis)
        if (time.isNotEmpty()) append("[$time] ")
        append("$ ${line.command}\n")
        if (line.output.isNotBlank()) append(line.output.trimEnd()).append("\n")
        append("Exit code ${line.exitCode}\n")
    }
}.trimEnd()

/**
 * HTML §5.8–5.10: timestamped terminal output log, with Copy log
 * (real clipboard) and Share to chat (posts the log into the chat).
 * A Terminal sub-screen, not a dialog.
 */
@Composable
private fun TerminalLogScreen(
    lines: List<TerminalOutputLine>,
    currentCommand: String?,
    liveOutput: String,
    onShareLogToChat: ((String) -> Unit)?,
    onBack: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val logText = remember(lines) { formatTerminalLog(lines) }
    Column(Modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
                if (lines.isEmpty() && currentCommand == null) {
                    Text(
                        "No terminal output yet.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                lines.forEach { line ->
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val time = formatTerminalLogTime(line.startedAtMillis)
                            if (time.isNotEmpty()) {
                                Text(time, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                "$ ${line.command}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (line.output.isNotBlank()) {
                            Text(
                                line.output.trim(),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (currentCommand != null) {
                    Text(
                        "$ $currentCommand — still running…",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = PocketOrange,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (liveOutput.isNotBlank()) {
                    Text(
                        liveOutput.trim(),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // One trailing exit-code line from the last finished
                // command's real exit code.
                lines.lastOrNull()?.let { last ->
                    Text(
                        "Exit code ${last.exitCode}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (last.exitCode == 0) PocketGreen else MaterialTheme.colorScheme.error,
                        maxLines = 1,
                    )
                }
            }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(logText))
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                shape = RoundedCornerShape(AstryxRadiusElement),
            ) { Text("Copy log", maxLines = 1, softWrap = false) }
            if (onShareLogToChat != null) {
                Button(
                    onClick = {
                        onShareLogToChat("Terminal log\n$logText")
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PocketOrange,
                        contentColor = Color(0xFF0D0D0D),
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                    shape = RoundedCornerShape(AstryxRadiusElement),
                ) { Text("Share", maxLines = 1, softWrap = false) }
            }
        }
    }
}

@Composable
private fun TerminalKeyButton(
    label: String,
    description: String,
    active: Boolean = false,
    fixedWidth: Boolean = false,
    onClick: () -> Unit,
) {
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        modifier = Modifier.heightIn(min = 48.dp).then(if (fixedWidth) Modifier.width(78.dp) else Modifier),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            containerColor = if (active) PocketOrange.copy(alpha = 0.18f) else Color.Transparent,
            contentColor = if (active) PocketOrange else MaterialTheme.colorScheme.onSurface,
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (active) PocketOrange else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Text(
            if (active) "$label ✓" else label,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun TerminalIconKeyButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun TerminalKeyMapRow(key: String, description: String, onRun: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onRun).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Text(
                key,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text("Run", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PocketOrange, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun TerminalCommandPrompt(promptPath: String, command: String, isDark: Boolean = true) {
    val promptGreen = MaterialTheme.colorScheme.onSurface
    val commandColor = if (isDark) Color(0xFFF0F6FC) else MaterialTheme.colorScheme.onSurface
    val promptText = remember(promptPath, command, isDark) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = promptGreen, fontWeight = FontWeight.Bold)) {
                append("conzyx@main $promptPath\$ ")
            }
            withStyle(SpanStyle(color = commandColor, fontWeight = FontWeight.SemiBold)) {
                append(command)
            }
        }
    }
    Text(
        text = promptText,
        modifier = Modifier.fillMaxWidth(),
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        softWrap = true,
    )
}

/**
 * Live terminal panel inside chat. Same session state as the full
 * terminal screen: same lines, live output, command, cwd and running
 * flag from AppUiState, so both views always show one session.
 * Compact header, expandable body, input and stop act on that session.
 */
@Composable
fun EmbeddedTerminalPanel(
    lines: List<TerminalOutputLine>,
    liveOutput: String,
    isRunning: Boolean,
    command: String?,
    cwd: String,
    exitCode: Int?,
    otherRunning: Int,
    onInput: (String) -> Unit,
    onStop: () -> Unit,
) {
    var expanded by rememberSaveable(isRunning) { mutableStateOf(true) }
    var input by rememberSaveable { mutableStateOf("") }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF101418),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 40.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Default.Terminal,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    "Terminal",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    when {
                        isRunning -> "Running"
                        exitCode == 0 -> "Done"
                        exitCode != null -> "Failed"
                        else -> "Ready"
                    },
                    color = if (isRunning) PocketOrange else PocketGreen,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false,
                )
                if (otherRunning > 0) {
                    Text(
                        "+$otherRunning running",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Text(
                    cwd,
                    modifier = Modifier.weight(1f),
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                )
                // Icon only at the right end, no Close/Open word.
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp
                    else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse terminal" else "Expand terminal",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (expanded) {
                val scroll = rememberScrollState()
                LaunchedEffect(liveOutput, lines.size, command) {
                    scroll.animateScrollTo(scroll.maxValue)
                }
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 180.dp)
                        .verticalScroll(scroll)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    lines.takeLast(3).forEach { line ->
                        Text(
                            "$ ${line.command}",
                            color = PocketGreen,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                        )
                        if (line.output.isNotBlank()) {
                            Text(
                                line.output.takeLast(4000),
                                color = Color.White.copy(alpha = 0.9f),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    if (isRunning && !command.isNullOrBlank()) {
                        Text(
                            "$ $command",
                            color = PocketGreen,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                        )
                        if (liveOutput.isNotBlank()) {
                            Text(
                                liveOutput.takeLast(4000),
                                color = Color.White.copy(alpha = 0.9f),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
                if (isRunning) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                            ),
                            cursorBrush = SolidColor(Color.White),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (input.isNotBlank()) {
                                    onInput(input)
                                    input = ""
                                }
                            }),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (input.isEmpty()) {
                                        Text(
                                            "Type input",
                                            color = Color.White.copy(alpha = 0.5f),
                                            fontSize = 13.sp,
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                        TextButton(onClick = {
                            if (input.isNotBlank()) {
                                onInput(input)
                                input = ""
                            }
                        }) { Text("Send", color = Color.White) }
                        TextButton(onClick = onStop) {
                            Text("Stop", color = PocketOrange)
                        }
                    }
                }
            }
        }
    }
}
