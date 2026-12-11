package com.codeair.mhe.ui

import com.codeair.mhe.runtime.SemanticCodeEngine
import java.io.File

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerticalSplit
import com.codeair.mhe.editor.CodeCompletionEngine
import com.codeair.mhe.editor.CodeFoldingEngine
import com.codeair.mhe.editor.CompletionItem
import com.codeair.mhe.editor.EditorUndoEntry
import com.codeair.mhe.editor.EditorUndoStack
import com.codeair.mhe.editor.FoldedText
import com.codeair.mhe.editor.KeyboardCommandMap
import com.codeair.mhe.editor.DiagnosticSeverity
import com.codeair.mhe.editor.EditorDiagnostic
import com.codeair.mhe.editor.EditorDiagnosticsEngine
import com.codeair.mhe.editor.FoldableRange
import com.codeair.mhe.model.WorkspaceEntry
import com.codeair.mhe.runtime.CodeSymbol
import com.codeair.mhe.runtime.SymbolGraph
import com.codeair.mhe.runtime.SymbolKind
import com.codeair.mhe.runtime.SymbolNode
import com.codeair.mhe.runtime.SymbolReference
import com.codeair.mhe.ui.theme.PocketOrange
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

private data class EditorSymbol(val name: String, val line: Int, val offset: Int, val kind: String = "DECLARATION")
private data class BracketPair(val cursor: Int, val match: Int)

/**
 * Workspace symbol walks (go to definition, references, implementations,
 * call hierarchy) read at most this many files under 1 MB each. 40 was too
 * small for real projects; 200 still bounds the IO burst on a phone.
 */
private const val MAX_SYMBOL_SEARCH_FILES = 200

/**
 * Editor is one purpose per screen (same split as Agents): EDITOR is the
 * text pane with its tabs strip and editing keys; FIND is find/replace;
 * SYMBOLS is the outline, go to line and symbol actions; SEARCH is the
 * project search; DIAGNOSTICS is the diagnostics list; COMMANDS is the
 * command palette. Nothing is hidden: every job of the old single screen
 * lives on exactly one of these.
 */
internal enum class EditorSubScreen { EDITOR, FIND, SYMBOLS, SEARCH, DIAGNOSTICS, COMMANDS }

/** Back goes to the editor; EDITOR is the entry. Pure. */
internal fun editorSubScreenParent(sub: EditorSubScreen): EditorSubScreen? = when (sub) {
    EditorSubScreen.EDITOR -> null
    else -> EditorSubScreen.EDITOR
}

/**
 * Back bar for an editor sub-screen: a short title, back arrow at the right end.
 * Every sub-screen shows this at the top so the way back is always visible.
 */
@Composable
private fun EditorSubScreenBar(title: String, onBack: () -> Unit) {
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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeEditorScreen(
    filePath: String,
    content: String?,
    loading: Boolean,
    openTabs: List<String> = listOf(filePath),
    onSelectTab: (String) -> Unit = {},
    onCloseTab: (String) -> Unit = {},
    onCloseOtherTabs: (String) -> Unit = {},
    onCloseAllTabs: () -> Unit = {},
    onClose: () -> Unit,
    onSave: suspend (String) -> Boolean,
    onOpenDrawer: () -> Unit = {},
    workspaceDir: File? = null,
    onNavigateToFileLine: ((String, Int) -> Unit)? = null,
    // Milestone 2 — persistent buffer wiring. All defaulted so existing call
    // sites keep working.
    initialViewState: com.codeair.mhe.editor.EditorViewState? = null,
    onContentChanged: (String) -> Unit = {},
    onViewStateChanged: (com.codeair.mhe.editor.EditorViewState) -> Unit = {},
    // Milestone 2 — rename undo via the coordinator.
    onUndoRename: suspend () -> Boolean = { false },
    // QA H1: palette actions that leave the editor (navigation, file ops,
    // build/test, health) are wired to real behavior by the parent — the
    // palette must never dismiss with nothing happening.
    onPaletteNavigate: (String) -> Unit = {},
    onCreateFile: (String) -> Boolean = { false },
    onCreateFolder: (String) -> Boolean = { false },
    onRefreshFiles: () -> Unit = {},
    onPrepareTerminalCommand: (String) -> Unit = {},
    // Palette Run Build / Run Tests prefill the detected command in the
    // terminal input and run it through the terminal's real run path
    // (requestProjectTerminalCommand, which still asks first for
    // destructive commands). Wired by the parent.
    onRunTerminalCommand: (String) -> Unit = {},
    // Command palette file quick open: the workspace file list, passed
    // through to the palette. Empty by default; the parent passes
    // state.workspaceFiles so matchingFiles is actually populated.
    workspaceFiles: List<WorkspaceEntry> = emptyList(),
    onShowToast: (String) -> Unit = {},
    // QA H3: pane-2 save goes to the parent (path-aware save).
    onSaveSecondary: suspend (String, String) -> Boolean = { _, _ -> false },
    // QA H1: runtime health snapshot for the Check Health dialog.
    onCheckRuntimeHealth: () -> RuntimeHealthSnapshot = { RuntimeHealthSnapshot() },
    // Settings → General editor font size, in sp (Small 11 / Medium 13 / Large 16).
    editorFontSizeSp: Float = 13f,
    // §6.10: the checkpoint number the last save snapshotted (null when
    // the last save reused an existing baseline or no save happened yet).
    lastSavedCheckpointNumber: Int? = null,
) {
    val source = content.orEmpty()
    val readOnly = loading || source.contains("[File truncated — too large to display fully]")
    val density = LocalDensity.current
    // Milestone 2: restore the persisted cursor/selection on first composition.
    var value by remember(filePath) {
        val restored = initialViewState?.clampedTo(source.length)
        val selection = if (restored != null && !readOnly) {
            TextRange(restored.cursorOffset, restored.selectionEnd)
        } else {
            TextRange.Zero
        }
        mutableStateOf(TextFieldValue(source, selection))
    }
    var savedText by remember(filePath) { mutableStateOf(source) }
    // Milestone 2: report edits and cursor moves for dirty-buffer tracking and
    // session persistence. Guarded so programmatic resets don't spam.
    var lastReportedText by remember(filePath) { mutableStateOf(source) }
    LaunchedEffect(value.text) {
        if (value.text != lastReportedText && !readOnly) {
            lastReportedText = value.text
            onContentChanged(value.text)
        }
    }
    LaunchedEffect(value.selection) {
        if (!readOnly) {
            onViewStateChanged(
                com.codeair.mhe.editor.EditorViewState(
                    cursorOffset = value.selection.start,
                    selectionEnd = value.selection.end,
                ),
            )
        }
    }
    var subScreen by rememberSaveable { mutableStateOf(EditorSubScreen.EDITOR) }
    var wordWrap by rememberSaveable(filePath) { mutableStateOf(true) }
    var find by rememberSaveable(filePath) { mutableStateOf("") }
    var replace by rememberSaveable(filePath) { mutableStateOf("") }
    var lineInput by rememberSaveable(filePath) { mutableStateOf("") }
    var searchInSelection by rememberSaveable(filePath) { mutableStateOf(false) }
    var selectionRangeAtSearch by remember(filePath) { mutableStateOf<TextRange?>(null) }
    var bracketPair by remember(filePath) { mutableStateOf<BracketPair?>(null) }
    // Undo/redo: one bounded stack per open file (remember keyed on
    // filePath). User edits go through applyEdit so the pre-edit state is
    // pushed; programmatic resets (source load, rename refresh) bypass it
    // and clear the stack instead. Pane 2 has no stack (primary pane only).
    val undoStack = remember(filePath) { EditorUndoStack() }
    var canUndo by remember(filePath) { mutableStateOf(false) }
    var canRedo by remember(filePath) { mutableStateOf(false) }
    fun refreshUndoState() {
        canUndo = undoStack.canUndo
        canRedo = undoStack.canRedo
    }
    fun applyEdit(next: TextFieldValue) {
        if (next.text != value.text) {
            undoStack.push(EditorUndoEntry(value.text, value.selection.start, value.selection.end))
        }
        value = next
        refreshUndoState()
    }
    fun undoEdit() {
        if (readOnly) return
        val current = EditorUndoEntry(value.text, value.selection.start, value.selection.end)
        val previous = undoStack.undo(current) ?: return
        value = TextFieldValue(previous.text, TextRange(previous.selectionStart, previous.selectionEnd))
        bracketPair = findBracketPair(previous.text, previous.selectionStart)
        refreshUndoState()
    }
    fun redoEdit() {
        if (readOnly) return
        val current = EditorUndoEntry(value.text, value.selection.start, value.selection.end)
        val next = undoStack.redo(current) ?: return
        value = TextFieldValue(next.text, TextRange(next.selectionStart, next.selectionEnd))
        bracketPair = findBracketPair(next.text, next.selectionStart)
        refreshUndoState()
    }
    var saving by rememberSaveable(filePath) { mutableStateOf(false) }
    var showDiscardDialog by rememberSaveable(filePath) { mutableStateOf(false) }
    var splitScreenOpen by rememberSaveable(filePath) { mutableStateOf(false) }
    // QA H1: palette-driven dialogs.
    var newFileDialogOpen by rememberSaveable(filePath) { mutableStateOf(false) }
    var newFolderDialogOpen by rememberSaveable(filePath) { mutableStateOf(false) }
    var healthDialogOpen by rememberSaveable(filePath) { mutableStateOf(false) }
    var newEntryName by rememberSaveable(filePath) { mutableStateOf("") }
    // QA H3: pane-2 discard confirmation targets.
    var secondaryDiscardForClose by rememberSaveable(filePath) { mutableStateOf(false) }
    var secondaryDiscardSwitchTo by rememberSaveable(filePath) { mutableStateOf<String?>(null) }
    var secondaryFilePath by rememberSaveable(filePath) {
        mutableStateOf(openTabs.firstOrNull { it != filePath } ?: filePath)
    }
    var secondaryValue by remember(secondaryFilePath) { mutableStateOf(TextFieldValue("")) }
    // QA H3: pane-2 tracks its own saved baseline, like the primary pane.
    var secondarySavedText by remember(secondaryFilePath) { mutableStateOf("") }
    var secondaryLoadError by remember(secondaryFilePath) { mutableStateOf<String?>(null) }
    // The pane content used to be read inside remember{} during composition,
    // freezing the editor on big files. It now loads off the main thread.
    LaunchedEffect(secondaryFilePath) {
        secondaryLoadError = null
        val result = if (secondaryFilePath == filePath) {
            Result.success(source)
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(secondaryFilePath)
                    require(f.exists() && f.isFile) { "File not found: $secondaryFilePath" }
                    f.readText()
                }
            }
        }
        result.onSuccess { text ->
            secondaryValue = TextFieldValue(text)
            secondarySavedText = text
        }.onFailure { e ->
            secondaryValue = TextFieldValue("")
            secondarySavedText = ""
            secondaryLoadError = e.message ?: "Could not read file"
        }
    }
    var savingSecondary by rememberSaveable(filePath) { mutableStateOf(false) }
    val secondaryVertical = rememberScrollState()
    val secondaryHorizontal = rememberScrollState()
    val secondaryLines = remember(secondaryValue.text) { secondaryValue.text.split('\n') }
    val secondaryLineNumbers = remember(secondaryLines.size) { (1..max(1, secondaryLines.size)).joinToString("\n") }
    val vertical = rememberScrollState()
    val horizontal = rememberScrollState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(source, filePath) {
        value = TextFieldValue(source)
        savedText = source
        bracketPair = null
        selectionRangeAtSearch = null
        // Milestone 2: a programmatic source reset is not a user edit.
        lastReportedText = source
        // A fresh file load invalidates the undo history for the old content.
        undoStack.clear()
        refreshUndoState()
    }

    val dirty = value.text != savedText
    // QA H3: pane-2 dirtiness is independent — except when both panes show
    // the same file, where they share one buffer (see the sync effect below).
    val secondaryDirty = splitScreenOpen && secondaryFilePath != filePath &&
        secondaryValue.text != secondarySavedText

    // QA H4: system back must hit the same unsaved-changes dialog as the
    // toolbar close. This handler registers after the parent's, so it wins
    // while enabled; when clean it stays disabled and the parent closes.
    BackHandler(enabled = (dirty || secondaryDirty) && !readOnly) {
        showDiscardDialog = true
    }

    // Sub-screen back wins over the discard dialog: back from Find,
    // Symbols, Search, Diagnostics or Commands returns to the editor.
    // Registered after the discard handler, so it takes precedence.
    BackHandler(enabled = subScreen != EditorSubScreen.EDITOR) {
        subScreen = editorSubScreenParent(subScreen) ?: EditorSubScreen.EDITOR
    }


    // QA H3: same file in both panes = one shared buffer. Programmatic
    // state sets do not fire EditorPane's onValueChange, so this cannot loop.
    LaunchedEffect(value.text) {
        if (splitScreenOpen && secondaryFilePath == filePath && secondaryValue.text != value.text) {
            secondaryValue = TextFieldValue(value.text, value.selection)
        }
    }
    val lines = remember(value.text) { value.text.split('\n') }
    val symbols = remember(value.text, filePath) { extractEditorSymbols(value.text, filePath) }

    var referencesOpen by rememberSaveable(filePath) { mutableStateOf(false) }
    var activeReferences by remember(filePath) { mutableStateOf(emptyList<SymbolReference>()) }
    var activeFolds by remember(filePath) { mutableStateOf(emptySet<FoldableRange>()) }

    var implementationsOpen by rememberSaveable(filePath) { mutableStateOf(false) }
    var activeImplementations by remember(filePath) { mutableStateOf(emptyList<SymbolNode>()) }
    var callHierarchyOpen by rememberSaveable(filePath) { mutableStateOf(false) }
    var activeCallers by remember(filePath) { mutableStateOf(emptyList<SymbolNode>()) }
    var activeCallees by remember(filePath) { mutableStateOf(emptyList<SymbolNode>()) }

    val language = remember(filePath) { SemanticCodeEngine.detectLanguage(filePath) }
    val foldableRanges = remember(value.text, language) {
        CodeFoldingEngine.findFoldableRanges(value.text, language)
    }
    // Folding: the visible text + gutter numbers with active folds collapsed.
    // Null when nothing is folded, so the pane renders exactly as before.
    val foldedText: FoldedText? = remember(value.text, activeFolds) {
        if (activeFolds.isEmpty()) null else CodeFoldingEngine.foldText(value.text, activeFolds)
    }
    // §9.3: one buffer line number per display line (null on a folded "…"
    // marker row), so the gutter can put a fold marker on fold-start lines.
    val paneBufferLines: List<Int?> = remember(foldedText, value.text) {
        foldedText?.lines?.map { if (it.isMarker) null else it.originalLineNumber }
            ?: List(value.text.lines().size) { it + 1 }
    }
    val diagnostics = remember(value.text, filePath) {
        EditorDiagnosticsEngine.analyzeDocument(value.text, filePath)
    }
    val completions = remember(value.text, value.selection.start, language, symbols) {
        val projectSyms = symbols.map { CodeSymbol(it.name, SymbolKind.FUNCTION, it.line) }
        CodeCompletionEngine.getCompletions(value.text, value.selection.start, language, projectSyms)
    }

    fun applyCompletion(item: CompletionItem) {
        val cursor = value.selection.start.coerceIn(0, value.text.length)
        val textBefore = value.text.substring(0, cursor)
        val prefix = textBefore.takeLastWhile { it.isLetterOrDigit() || it == '_' }
        val replaceStart = (cursor - prefix.length).coerceAtLeast(0)
        val newText = value.text.substring(0, replaceStart) + item.insertText + value.text.substring(cursor)
        val newCursor = (replaceStart + item.insertText.length).coerceAtMost(newText.length)
        applyEdit(TextFieldValue(newText, TextRange(newCursor)))
    }

    fun getSymbolUnderCursor(): String {
        val cursor = value.selection.start.coerceIn(0, value.text.length)
        val text = value.text
        if (text.isEmpty()) return ""
        var start = cursor
        while (start > 0 && (text[start - 1].isLetterOrDigit() || text[start - 1] == '_')) start--
        var end = cursor
        while (end < text.length && (text[end].isLetterOrDigit() || text[end] == '_')) end++
        return if (start < end) text.substring(start, end) else ""
    }

    fun goToDefinition() {
        val sym = getSymbolUnderCursor()
        if (sym.isBlank()) {
            onShowToast("Place the cursor on a symbol to go to its definition.")
            return
        }
        val dir = workspaceDir
        if (dir == null) {
            onShowToast("No workspace open.")
            return
        }
        scope.launch {
            val target = withContext(Dispatchers.IO) {
                val files = dir.walkTopDown().filter { it.isFile && it.length() < 1_000_000 }.take(MAX_SYMBOL_SEARCH_FILES).associate {
                    it.relativeTo(dir).invariantSeparatorsPath to runCatching { it.readText() }.getOrDefault("")
                }
                val summaries = files.map { (p, c) -> SemanticCodeEngine.parseFile(p, c) }
                SemanticCodeEngine.findDefinitions(sym, summaries, exactMatch = true).firstOrNull()
            }
            if (target == null) {
                onShowToast("No definition found for '$sym'.")
                return@launch
            }
            onNavigateToFileLine?.invoke(File(dir, target.first).absolutePath, target.second.line)
        }
    }

    fun findReferencesForSymbol() {
        val sym = getSymbolUnderCursor()
        val dir = workspaceDir
        if (dir == null) {
            onShowToast("No workspace open.")
            return
        }
        if (sym.isBlank()) {
            onShowToast("Place the cursor on a symbol to find references.")
            return
        }
        // QA H31: the workspace walk + per-file reads used to run on the
        // main thread (menu click). Disk work on IO, state on Main.
        scope.launch {
            val refs = withContext(Dispatchers.IO) {
                val files = dir.walkTopDown().filter { it.isFile && it.length() < 1_000_000 }.take(MAX_SYMBOL_SEARCH_FILES).associate {
                    it.relativeTo(dir).invariantSeparatorsPath to runCatching { it.readText() }.getOrDefault("")
                }
                val summaries = files.map { (p, c) -> SemanticCodeEngine.parseFile(p, c) }
                SemanticCodeEngine.findReferences(sym, summaries)
            }
            activeReferences = refs
            referencesOpen = true
        }
    }

    fun findImplementationsForSymbol() {
        val sym = getSymbolUnderCursor()
        if (sym.isBlank()) {
            onShowToast("Place the cursor on a symbol to find implementations.")
            return
        }
        val dir = workspaceDir
        scope.launch {
            val graph = withContext(Dispatchers.IO) {
                if (dir != null) {
                    val files = dir.walkTopDown().filter { it.isFile && it.length() < 800_000 }.take(MAX_SYMBOL_SEARCH_FILES).associate {
                        it.relativeTo(dir).invariantSeparatorsPath to runCatching { it.readText() }.getOrDefault("")
                    }
                    val summaries = files.map { (p, c) -> SemanticCodeEngine.parseFile(p, c) }
                    SymbolGraph.buildFromSummaries(summaries)
                } else {
                    val summary = SemanticCodeEngine.parseFile(filePath, value.text)
                    SymbolGraph.buildFromSummaries(listOf(summary))
                }
            }
            activeImplementations = graph.getImplementations(sym)
            if (activeImplementations.isEmpty()) {
                onShowToast("No implementations found for '$sym'.")
            }
            implementationsOpen = true
        }
    }

    fun showCallHierarchyForSymbol() {
        val sym = getSymbolUnderCursor()
        if (sym.isBlank()) {
            onShowToast("Place the cursor on a symbol to view its call hierarchy.")
            return
        }
        val dir = workspaceDir
        scope.launch {
            val graph = withContext(Dispatchers.IO) {
                if (dir != null) {
                    val files = dir.walkTopDown().filter { it.isFile && it.length() < 800_000 }.take(MAX_SYMBOL_SEARCH_FILES).associate {
                        it.relativeTo(dir).invariantSeparatorsPath to runCatching { it.readText() }.getOrDefault("")
                    }
                    val summaries = files.map { (p, c) -> SemanticCodeEngine.parseFile(p, c) }
                    SymbolGraph.buildFromSummaries(summaries)
                } else {
                    val summary = SemanticCodeEngine.parseFile(filePath, value.text)
                    SymbolGraph.buildFromSummaries(listOf(summary))
                }
            }
            activeCallers = graph.getCallers(sym)
            activeCallees = graph.getCallees(sym)
            callHierarchyOpen = true
        }
    }

    fun toggleFoldAtCursor() {
        val currentLine = value.text.take(value.selection.start.coerceIn(0, value.text.length)).count { it == '\n' } + 1
        val targetRange = foldableRanges.firstOrNull { it.startLine == currentLine || (currentLine in it.startLine..it.endLine) }
        if (targetRange != null) {
            activeFolds = if (targetRange in activeFolds) activeFolds - targetRange else activeFolds + targetRange
        }
    }

    val handleSaveShortcut: () -> Unit = {
        if (dirty && !readOnly && !saving) {
            val textToSave = value.text
            scope.launch {
                saving = true
                if (onSave(textToSave)) savedText = textToSave
                saving = false
            }
        }
    }

    // QA H3: pane-2 save. Same-file splits share the primary buffer, so
    // pane 2 is never dirty for them and this is a no-op there.
    val saveSecondary: () -> Unit = {
        if (secondaryDirty && !readOnly && !savingSecondary) {
            val pathToSave = secondaryFilePath
            val textToSave = secondaryValue.text
            scope.launch {
                savingSecondary = true
                if (onSaveSecondary(pathToSave, textToSave)) secondarySavedText = textToSave
                savingSecondary = false
            }
        }
    }

    fun switchSecondaryTab(tab: String) {
        // Clear first so the old tab's text never flashes; the
        // LaunchedEffect keyed on secondaryFilePath loads the file off
        // the main thread.
        secondaryValue = TextFieldValue("")
        secondarySavedText = ""
        secondaryFilePath = tab
    }

    // QA H1: Run Build / Run Tests resolve the project's real command and
    // run it through the terminal's real run path (which still asks first
    // for destructive commands), then switch to the Terminal tab so the
    // output is visible. No detectable command means honest feedback,
    // never an invented command.
    fun runPaletteCommand(forTests: Boolean) {
        val dir = workspaceDir
        if (dir == null) {
            onShowToast("No workspace open.")
            return
        }
        val command = detectPaletteBuildCommand(dir, forTests)
        if (command == null) {
            onShowToast(
                if (forTests) "No test command detected for this project."
                else "No build command detected for this project."
            )
            return
        }
        onRunTerminalCommand(command)
        onPaletteNavigate("terminal")
    }

    fun goToLine(line: Int) {
        val target = line.coerceIn(1, max(1, lines.size))
        val offset = value.text.split('\n')
            .take(target - 1)
            .sumOf { it.length + 1 }
            .coerceIn(0, value.text.length)
        value = value.copy(selection = TextRange(offset))
        // Medium: the scroll offset used to multiply by a hardcoded 3
        // (one phone's density) — on any other density it landed 3x too
        // far. The line height converts through the real density now.
        val lineHeightPx = with(density) { EDITOR_LINE_HEIGHT.toPx() }
        scope.launch { vertical.animateScrollTo(goToLineScrollOffset(target, lineHeightPx)) }
    }

    /** Jumps to a symbol-graph node: workspace-relative path, else this file. */
    fun navigateToSymbol(node: SymbolNode) {
        if (workspaceDir != null) {
            onNavigateToFileLine?.invoke(File(workspaceDir, node.filePath).absolutePath, node.line)
        } else {
            goToLine(node.line)
        }
    }

    // Phase 3 — deep links: jump once to the line requested by a chat or
    // stack-trace link (initialViewState.scrollLine, 0-based, set by the
    // coordinator when the link carries #L). This must sit AFTER goToLine
    // above: a local function is not visible before its declaration, so an
    // effect placed earlier fails compilation. It still runs after the
    // source-reset effect (declared earlier), so the jump waits for the
    // async content to land. Keyed on the requested line so a second tap on
    // the same open file with a different line jumps again. Edits never
    // re-jump: jumpedToLine remembers the line already served, and manual
    // scrolling never changes the stored target (scroll position is not
    // reported back as view state).
    var jumpedToLine by remember(filePath) { mutableStateOf<Int?>(null) }
    val targetScrollLine = initialViewState?.scrollLine ?: 0
    LaunchedEffect(filePath, value.text, targetScrollLine) {
        if (targetScrollLine > 0 && value.text.isNotBlank() && jumpedToLine != targetScrollLine) {
            jumpedToLine = targetScrollLine
            goToLine(targetScrollLine + 1)
        }
    }

    fun findMatch(from: Int, forward: Boolean): Int {
        if (find.isBlank()) return -1
        val text = value.text
        if (text.isEmpty()) return -1

        val selectionRange = selectionRangeAtSearch
        val range = if (searchInSelection && selectionRange != null) {
            selectionRange
        } else {
            TextRange(0, text.length)
        }
        val minIdx = range.min
        val maxIdx = range.max

        return if (forward) {
            val start = from.coerceIn(minIdx, maxIdx)
            val found = text.indexOf(find, startIndex = start, ignoreCase = true)
            if (found in minIdx..(maxIdx - find.length)) {
                found
            } else {
                val wrapped = text.indexOf(find, startIndex = minIdx, ignoreCase = true)
                if (wrapped in minIdx..(maxIdx - find.length)) wrapped else -1
            }
        } else {
            val start = (from - 1).coerceIn(minIdx, maxIdx)
            val found = text.lastIndexOf(find, startIndex = start, ignoreCase = true)
            if (found in minIdx..(maxIdx - find.length)) {
                found
            } else {
                val wrapped = text.lastIndexOf(find, startIndex = maxIdx - 1, ignoreCase = true)
                if (wrapped in minIdx..(maxIdx - find.length)) wrapped else -1
            }
        }
    }

    fun selectMatch(index: Int) {
        if (index < 0 || find.isBlank()) return
        value = value.copy(selection = TextRange(index, (index + find.length).coerceAtMost(value.text.length)))
    }

    fun findNext() = selectMatch(findMatch(value.selection.end, forward = true))
    fun findPrevious() = selectMatch(findMatch(value.selection.start, forward = false))

    fun replaceCurrent() {
        if (find.isBlank() || readOnly) return
        val start = value.selection.start
        val end = value.selection.end
        val selected = value.text.substring(start, end)
        if (!selected.equals(find, ignoreCase = true)) {
            findNext()
            return
        }
        val replaced = value.text.removeRange(start, end).let { before ->
            before.substring(0, start) + replace + before.substring(start)
        }
        val cursor = (start + replace.length).coerceAtMost(replaced.length)
        applyEdit(TextFieldValue(replaced, TextRange(cursor)))
        bracketPair = findBracketPair(replaced, cursor)
    }

    fun replaceAll() {
        if (find.isBlank() || readOnly) return
        val replaced = value.text.replace(find, replace, ignoreCase = true)
        if (replaced != value.text) {
            val cursor = value.selection.start.coerceAtMost(replaced.length)
            applyEdit(TextFieldValue(replaced, TextRange(cursor)))
            bracketPair = findBracketPair(replaced, cursor)
        }
    }


    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Unsaved changes") },
            text = {
                Text(
                    "Save your changes to " + filePath.substringAfterLast('/') + " before closing?" +
                        if (secondaryDirty) " Pane 2 (" + secondaryFilePath.substringAfterLast('/') + ") has unsaved changes too — saving will include them." else ""
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        scope.launch {
                            saving = true
                            val saved = onSave(value.text)
                            saving = false
                            if (saved) {
                                savedText = value.text
                                // QA H3: closing drops pane-2 edits too — save them as well.
                                if (secondaryDirty) {
                                    savingSecondary = true
                                    if (onSaveSecondary(secondaryFilePath, secondaryValue.text)) {
                                        secondarySavedText = secondaryValue.text
                                    }
                                    savingSecondary = false
                                }
                                showDiscardDialog = false
                                onClose()
                            }
                        }
                    },
                ) { Text("Save & close") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    enabled = !saving,
                    onClick = {
                        showDiscardDialog = false
                        onClose()
                    },
                ) { Text("Discard") }
            },
        )
    }

    // QA H1: palette New File / New Folder. Names are project-root-relative;
    // separators and `..` are rejected so a name can never escape the root.
    if (newFileDialogOpen) {
        AlertDialog(
            onDismissRequest = { newFileDialogOpen = false },
            title = { Text("New file") },
            text = {
                OutlinedTextField(
                    value = newEntryName,
                    onValueChange = { newEntryName = it },
                    singleLine = true,
                    label = { Text("File name") },
                    placeholder = { Text("e.g. notes.txt") },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = isValidNewEntryName(newEntryName),
                    onClick = {
                        val name = newEntryName.trim()
                        newFileDialogOpen = false
                        if (onCreateFile(name)) onShowToast("Created $name") else onShowToast("Could not create $name")
                    },
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { newFileDialogOpen = false }) { Text("Cancel") } },
        )
    }

    if (newFolderDialogOpen) {
        AlertDialog(
            onDismissRequest = { newFolderDialogOpen = false },
            title = { Text("New folder") },
            text = {
                OutlinedTextField(
                    value = newEntryName,
                    onValueChange = { newEntryName = it },
                    singleLine = true,
                    label = { Text("Folder name") },
                    placeholder = { Text("e.g. docs") },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = isValidNewEntryName(newEntryName),
                    onClick = {
                        val name = newEntryName.trim()
                        newFolderDialogOpen = false
                        if (onCreateFolder(name)) onShowToast("Created folder $name") else onShowToast("Could not create folder $name")
                    },
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { newFolderDialogOpen = false }) { Text("Cancel") } },
        )
    }

    // QA H1: Check Runtime Health shows a live snapshot — storage, rootfs,
    // memory — computed when the dialog opens, never estimated.
    if (healthDialogOpen) {
        val snapshot = remember { onCheckRuntimeHealth() }
        AlertDialog(
            onDismissRequest = { healthDialogOpen = false },
            title = { Text("Runtime Health") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Storage: ${snapshot.storageStatus} — ${formatBytes(snapshot.storageUsableBytes)} free of ${formatBytes(snapshot.storageTotalBytes)}")
                    snapshot.storageMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Rootfs: ${snapshot.rootfsStatus}")
                    if (snapshot.rootfsMissingPaths.isNotEmpty()) {
                        Text("Missing: " + snapshot.rootfsMissingPaths.joinToString(", "))
                    }
                    if (snapshot.rootfsCorruptedPaths.isNotEmpty()) {
                        Text("Corrupted: " + snapshot.rootfsCorruptedPaths.joinToString(", "))
                    }
                    Text("Memory: ${formatBytes(snapshot.memoryUsedBytes)} used of ${formatBytes(snapshot.memoryMaxBytes)} max")
                }
            },
            confirmButton = { TextButton(onClick = { healthDialogOpen = false }) { Text("Close") } },
        )
    }

    // QA H3: leaving split view / switching pane-2 files with unsaved
    // pane-2 edits asks first — Save, Discard, or Cancel (back / outside).
    if (secondaryDiscardForClose || secondaryDiscardSwitchTo != null) {
        val switching = !secondaryDiscardForClose
        AlertDialog(
            onDismissRequest = {
                secondaryDiscardForClose = false
                secondaryDiscardSwitchTo = null
            },
            title = { Text("Pane 2 has unsaved changes") },
            text = {
                Text(
                    "Save your changes to " + secondaryFilePath.substringAfterLast('/') +
                        " before " + if (switching) "switching files?" else "closing split view?"
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !savingSecondary,
                    onClick = {
                        val target = secondaryDiscardSwitchTo
                        scope.launch {
                            savingSecondary = true
                            if (onSaveSecondary(secondaryFilePath, secondaryValue.text)) {
                                secondarySavedText = secondaryValue.text
                            }
                            savingSecondary = false
                            if (switching) {
                                target?.let { switchSecondaryTab(it) }
                            } else {
                                splitScreenOpen = false
                            }
                            secondaryDiscardForClose = false
                            secondaryDiscardSwitchTo = null
                        }
                    },
                ) { Text("Save & continue") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        val target = secondaryDiscardSwitchTo
                        if (switching) {
                            target?.let { switchSecondaryTab(it) }
                        } else {
                            splitScreenOpen = false
                        }
                        secondaryDiscardForClose = false
                        secondaryDiscardSwitchTo = null
                    },
                ) { Text("Discard") }
            },
        )
    }




    if (referencesOpen) {
        ModalBottomSheet(onDismissRequest = { referencesOpen = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(460.dp)
                    .padding(horizontal = 18.dp),
            ) {
                Text("References to '${getSymbolUnderCursor()}'", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("${activeReferences.size} usages found in workspace", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                if (activeReferences.isEmpty()) {
                    Text("No external references found in open project files.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    androidx.compose.foundation.lazy.LazyColumn {
                        items(activeReferences.size) { idx ->
                            val ref = activeReferences[idx]
                            Surface(
                                onClick = {
                                    referencesOpen = false
                                    if (workspaceDir != null) {
                                        onNavigateToFileLine?.invoke(File(workspaceDir, ref.sourceFilePath).absolutePath, ref.line)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(ref.sourceFilePath, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("Line ${ref.line} (${ref.referenceType.name})", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }
    }


    if (implementationsOpen) {
        ModalBottomSheet(onDismissRequest = { implementationsOpen = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(440.dp)
                    .padding(horizontal = 18.dp),
            ) {
                Text("Implementations of '${getSymbolUnderCursor()}'", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                if (activeImplementations.isEmpty()) {
                    Text("No implementations found in workspace.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    androidx.compose.foundation.lazy.LazyColumn {
                        items(activeImplementations.size) { idx ->
                            val impl = activeImplementations[idx]
                            Surface(
                                onClick = {
                                    implementationsOpen = false
                                    if (workspaceDir != null) {
                                        onNavigateToFileLine?.invoke(File(workspaceDir, impl.filePath).absolutePath, impl.line)
                                    } else {
                                        goToLine(impl.line)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(impl.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("${impl.filePath}:${impl.line} (${impl.kind.name.lowercase()})", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (callHierarchyOpen) {
        ModalBottomSheet(onDismissRequest = { callHierarchyOpen = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(460.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
            ) {
                Text("Call Hierarchy: '${getSymbolUnderCursor()}'", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Incoming Callers (${activeCallers.size}):", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                if (activeCallers.isEmpty()) {
                    Text("No incoming callers detected.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    activeCallers.take(6).forEach { caller ->
                        Surface(
                            onClick = {
                                callHierarchyOpen = false
                                navigateToSymbol(caller)
                            },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        ) {
                            Text(
                                "• ${caller.name} in ${caller.filePath}:${caller.line}",
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Outgoing Calls (${activeCallees.size}):", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                if (activeCallees.isEmpty()) {
                    Text("No outgoing calls detected.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    activeCallees.take(6).forEach { callee ->
                        Surface(
                            onClick = {
                                callHierarchyOpen = false
                                navigateToSymbol(callee)
                            },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        ) {
                            Text(
                                "• ${callee.name} in ${callee.filePath}:${callee.line}",
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    // The parent owns navigation; the editor owns dirty-state confirmation.
    Scaffold(
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                menuItems = buildList {
                    if (dirty && !readOnly) {
                        add(
                            HeaderMenuItem(
                                "Save file",
                                onClick = {
                                    val textToSave = value.text
                                    scope.launch {
                                        saving = true
                                        if (onSave(textToSave)) savedText = textToSave
                                        saving = false
                                    }
                                },
                                enabled = !saving,
                            ),
                        )
                    }
                    add(HeaderMenuItem("Find and replace") { subScreen = EditorSubScreen.FIND })
                    add(HeaderMenuItem(if (splitScreenOpen) "Close split editor" else "Split editor") { splitScreenOpen = !splitScreenOpen })
                    add(HeaderMenuItem("Command palette") { subScreen = EditorSubScreen.COMMANDS })
                    add(HeaderMenuItem("Diagnostics (${diagnostics.size})") { subScreen = EditorSubScreen.DIAGNOSTICS })
                    add(HeaderMenuItem("Go to definition") { subScreen = EditorSubScreen.SYMBOLS })
                    add(HeaderMenuItem("Find references") { subScreen = EditorSubScreen.SYMBOLS })
                    add(
                        HeaderMenuItem("Undo rename") {
                            scope.launch {
                                if (!onUndoRename()) {
                                    onShowToast("Nothing to undo: no rename has been applied.")
                                }
                            }
                        },
                    )
                    add(HeaderMenuItem("Find implementations") { subScreen = EditorSubScreen.SYMBOLS })
                    add(HeaderMenuItem("Call hierarchy") { subScreen = EditorSubScreen.SYMBOLS })
                    add(HeaderMenuItem("Fold/unfold block") { toggleFoldAtCursor() })
                    add(HeaderMenuItem("Fold all blocks (${foldableRanges.size})") { activeFolds = foldableRanges.toSet() })
                    add(HeaderMenuItem("Unfold all blocks") { activeFolds = emptySet() })
                    if (workspaceDir != null) {
                        add(HeaderMenuItem("Project search & replace") { subScreen = EditorSubScreen.SEARCH })
                    }
                    add(HeaderMenuItem(if (wordWrap) "Word wrap: On" else "Word wrap: Off") { wordWrap = !wordWrap })
                    add(HeaderMenuItem("Symbol outline") { subScreen = EditorSubScreen.SYMBOLS })
                    add(HeaderMenuItem("Go to line") { subScreen = EditorSubScreen.SYMBOLS })
                    if (openTabs.size > 1) {
                        add(HeaderMenuItem("Close other tabs") { onCloseOtherTabs(filePath) })
                        add(HeaderMenuItem("Close all tabs") { onCloseAllTabs() })
                    }
                    add(
                        HeaderMenuItem("Close editor") {
                            if (dirty && !readOnly) showDiscardDialog = true else onClose()
                        },
                    )
                },
                isWorking = saving,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                // Medium: the keyboard used to cover the text field and the
                // bottom toolbar while editing.
                .imePadding(),
        ) {
            when (subScreen) {
                EditorSubScreen.EDITOR -> {
            if (openTabs.size > 1) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                ) {
                    val currentTabIdx = openTabs.indexOf(filePath)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { if (currentTabIdx > 0) onSelectTab(openTabs[currentTabIdx - 1]) },
                            enabled = currentTabIdx > 0,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous tab",
                                modifier = Modifier.size(14.dp),
                                tint = if (currentTabIdx > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                        openTabs.forEach { tabPath ->
                            val isSelected = tabPath == filePath
                            val fileName = tabPath.substringAfterLast('/')
                            Surface(
                                onClick = { onSelectTab(tabPath) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                                border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = fileName,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (isSelected && dirty) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(PocketOrange, CircleShape),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onCloseTab(tabPath) },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Close tab",
                                            modifier = Modifier.size(13.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    IconButton(
                        onClick = { if (currentTabIdx >= 0 && currentTabIdx < openTabs.size - 1) onSelectTab(openTabs[currentTabIdx + 1]) },
                        enabled = currentTabIdx >= 0 && currentTabIdx < openTabs.size - 1,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Next tab",
                            modifier = Modifier.size(14.dp),
                            tint = if (currentTabIdx >= 0 && currentTabIdx < openTabs.size - 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        )
                    }
                }
            }
        }

            if (readOnly && !loading) {
                Surface(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        "File limit note: Files over 1 MB open read only to keep the editor fast.",
                        Modifier.padding(11.dp),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!splitScreenOpen) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (loading) {
                        CircularProgressIndicator(Modifier.align(Alignment.Center))
                    } else {
                        EditorPane(
                            value = value,
                            onValueChange = {
                                if (!readOnly) {
                                    applyEdit(it)
                                    bracketPair = findBracketPair(it.text, it.selection.start)
                                }
                            },
                            bufferLines = paneBufferLines,
                            foldedText = foldedText,
                            foldableRanges = foldableRanges,
                            activeFolds = activeFolds,
                            onToggleFold = { range ->
                                activeFolds = if (range in activeFolds) activeFolds - range else activeFolds + range
                            },
                            vertical = vertical,
                            horizontal = horizontal,
                            wordWrap = wordWrap,
                            readOnly = readOnly,
                            bracketPair = bracketPair,
                            editorFontSizeSp = editorFontSizeSp,
                            onSaveShortcut = handleSaveShortcut,
                            onSearchShortcut = { subScreen = EditorSubScreen.FIND },
                            onPaletteShortcut = { subScreen = EditorSubScreen.COMMANDS },
                            onCloseShortcut = { if (dirty && !readOnly) showDiscardDialog = true else onClose() },
                            onSplitShortcut = { splitScreenOpen = !splitScreenOpen },
                            onUndoShortcut = ::undoEdit,
                            onRedoShortcut = ::redoEdit,
                            onCloseAllTabsShortcut = onCloseAllTabs,
                            onGoToLineShortcut = { subScreen = EditorSubScreen.SYMBOLS },
                            onProjectSearchShortcut = { subScreen = EditorSubScreen.SEARCH },
                            onToggleWordWrapShortcut = { wordWrap = !wordWrap },
                            onToggleOutlineShortcut = { subScreen = EditorSubScreen.SYMBOLS },
                        )
                    }
                }
            } else {
                Column(Modifier.weight(1f).fillMaxWidth()) {
                    // Pane 1: Top pane
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (loading) {
                            CircularProgressIndicator(Modifier.align(Alignment.Center))
                        } else {
                            EditorPane(
                                value = value,
                                onValueChange = {
                                    if (!readOnly) {
                                        applyEdit(it)
                                        bracketPair = findBracketPair(it.text, it.selection.start)
                                    }
                                },
                                bufferLines = paneBufferLines,
                                foldedText = foldedText,
                                foldableRanges = foldableRanges,
                                activeFolds = activeFolds,
                                onToggleFold = { range ->
                                    activeFolds = if (range in activeFolds) activeFolds - range else activeFolds + range
                                },
                                vertical = vertical,
                                horizontal = horizontal,
                                wordWrap = wordWrap,
                                readOnly = readOnly,
                                bracketPair = bracketPair,
                                editorFontSizeSp = editorFontSizeSp,
                                onSaveShortcut = handleSaveShortcut,
                                onSearchShortcut = { subScreen = EditorSubScreen.FIND },
                                onPaletteShortcut = { subScreen = EditorSubScreen.COMMANDS },
                                onCloseShortcut = { if (dirty && !readOnly) showDiscardDialog = true else onClose() },
                                onSplitShortcut = { splitScreenOpen = !splitScreenOpen },
                                onUndoShortcut = ::undoEdit,
                                onRedoShortcut = ::redoEdit,
                                onCloseAllTabsShortcut = onCloseAllTabs,
                                onGoToLineShortcut = { subScreen = EditorSubScreen.SYMBOLS },
                                onProjectSearchShortcut = { subScreen = EditorSubScreen.SEARCH },
                                onToggleWordWrapShortcut = { wordWrap = !wordWrap },
                                onToggleOutlineShortcut = { subScreen = EditorSubScreen.SYMBOLS },
                            )
                        }
                    }

                    // Divider bar (Portrait 1 column stacked separator)
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(36.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Default.VerticalSplit,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Pane 2: " + secondaryFilePath.substringAfterLast('/'),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                // QA H3: pane-2 dirty indicator.
                                if (secondaryDirty) {
                                    Text(
                                        text = "· Unsaved",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PocketOrange,
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                // QA H3: pane-2 save — edits used to be silently discarded.
                                if (secondaryDirty && !readOnly) {
                                    IconButton(
                                        enabled = !savingSecondary,
                                        onClick = saveSecondary,
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        if (savingSecondary) {
                                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(
                                                Icons.Default.Save,
                                                contentDescription = "Save Pane 2",
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                                if (openTabs.size > 1) {
                                    var switchMenuOpen by remember { mutableStateOf(false) }
                                    Box {
                                        TextButton(
                                            onClick = { switchMenuOpen = true },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        ) {
                                            Text("Switch tab", fontSize = 11.sp)
                                        }
                                        AnimatedDropdownMenu(
                                            expanded = switchMenuOpen,
                                            onDismissRequest = { switchMenuOpen = false },
                                        ) {
                                            openTabs.forEach { tab ->
                                                DropdownMenuItem(
                                                    text = { Text(tab.substringAfterLast('/'), fontSize = 12.sp) },
                                                    onClick = {
                                                        switchMenuOpen = false
                                                        // QA H3: switching pane-2 files with
                                                        // unsaved edits asks first.
                                                        if (secondaryDirty) {
                                                            secondaryDiscardSwitchTo = tab
                                                        } else {
                                                            switchSecondaryTab(tab)
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                                IconButton(
                                    // QA H3: closing split view with unsaved
                                    // pane-2 edits asks first.
                                    onClick = {
                                        if (secondaryDirty) secondaryDiscardForClose = true else splitScreenOpen = false
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Close Split",
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    // Pane 2: Bottom pane
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        Column(Modifier.fillMaxSize()) {
                            secondaryLoadError?.let { err ->
                                Text(
                                    text = err,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                            Box(Modifier.weight(1f).fillMaxWidth()) {
                                EditorPane(
                            value = secondaryValue,
                            onValueChange = {
                                secondaryValue = it
                                // QA H3: same file in both panes = one shared buffer.
                                if (secondaryFilePath == filePath) value = it
                            },
                            bufferLines = List(secondaryValue.text.lines().size) { it + 1 },
                            vertical = secondaryVertical,
                            horizontal = secondaryHorizontal,
                            wordWrap = wordWrap,
                            readOnly = false,
                            bracketPair = null,
                            editorFontSizeSp = editorFontSizeSp,
                            onSaveShortcut = saveSecondary,
                        )
                            }
                        }
                    }
                }
            }

            // E1: the HTML's explanatory row, below the code block.
            Text(
                "Tap a line to edit / Hierarchy is tappable, parent blocks fold together",
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )

            if (!readOnly && completions.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        completions.forEach { item ->
                            Surface(
                                onClick = { applyCompletion(item) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = item.label,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = item.kind.name.lowercase(),
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!readOnly) {
                CodingToolbar(
                    value = value,
                    onValueChange = {
                        applyEdit(it)
                        bracketPair = findBracketPair(it.text, it.selection.start)
                    },
                    canUndo = canUndo,
                    canRedo = canRedo,
                    onUndo = ::undoEdit,
                    onRedo = ::redoEdit,
                    onFold = { toggleFoldAtCursor() },
                    onFoldAll = { activeFolds = foldableRanges.toSet() },
                    onFind = { subScreen = EditorSubScreen.FIND },
                    onSave = { handleSaveShortcut() },
                    canSave = dirty,
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        (if (splitScreenOpen) "[Split] " else "") + statusText(value, dirty, bracketPair, lastSavedCheckpointNumber) + (if (splitScreenOpen) " | Pane 2: " + secondaryFilePath.substringAfterLast('/') else ""),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val errorCount = diagnostics.count { it.severity == DiagnosticSeverity.ERROR }
                    val warnCount = diagnostics.count { it.severity == DiagnosticSeverity.WARNING }
                    Surface(
                        onClick = { subScreen = EditorSubScreen.DIAGNOSTICS },
                        shape = RoundedCornerShape(4.dp),
                        color = if (errorCount > 0) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                if (errorCount > 0) Icons.Default.Error else if (warnCount > 0) Icons.Default.Warning else Icons.Default.Check,
                                contentDescription = "Diagnostics",
                                modifier = Modifier.size(12.dp),
                                tint = if (errorCount > 0) MaterialTheme.colorScheme.error else if (warnCount > 0) PocketOrange else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                if (errorCount > 0) "$errorCount err" else if (warnCount > 0) "$warnCount warn" else "0 err",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = if (errorCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
                }
                EditorSubScreen.FIND -> {
                    EditorSubScreenBar("Find and replace") { subScreen = EditorSubScreen.EDITOR }
                    // E2: every match offset (case-insensitive, non-overlapping,
                    // inside the searched range when "Sel" is on), so the bar
                    // can show the current position ("4 of 9") and list hits.
                    // Empty query shows no count.
                    val matchOffsets = if (find.isBlank()) emptyList() else buildList {
                        val range = if (searchInSelection) selectionRangeAtSearch else null
                        val minIdx = range?.min ?: 0
                        val maxIdx = range?.max ?: value.text.length
                        var idx = value.text.indexOf(find, startIndex = minIdx, ignoreCase = true)
                        while (idx >= 0 && idx + find.length <= maxIdx) {
                            add(idx)
                            idx = value.text.indexOf(find, startIndex = idx + find.length, ignoreCase = true)
                        }
                    }
                    val matchCount = matchOffsets.size
                    // The match at the cursor, else the next one after it, else
                    // the first (find wraps, so the position wraps too).
                    val currentMatchIndex = when {
                        matchOffsets.isEmpty() -> -1
                        else -> matchOffsets.indexOfFirst { it == value.selection.start }.takeIf { it >= 0 }
                            ?: matchOffsets.indexOfFirst { it > value.selection.start }.takeIf { it >= 0 }
                            ?: 0
                    }
                    val matchCountText = if (find.isBlank()) "" else {
                        if (matchCount == 0) "No matches" else "$matchCount match${if (matchCount == 1) "" else "es"}"
                    }
                    Surface(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    ) {
                        Column(
                            Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = find,
                                    onValueChange = { find = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    label = { Text(if (searchInSelection) "Find in selection" else "Find in file") },
                                    // E2: the current position badge, inside the field.
                                    trailingIcon = {
                                        if (matchOffsets.isNotEmpty()) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    "${currentMatchIndex + 1} of ${matchOffsets.size}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    },
                                )
                                IconButton(
                                    onClick = {
                                        searchInSelection = !searchInSelection
                                        if (searchInSelection) {
                                            selectionRangeAtSearch = if (value.selection.length > 0) value.selection else null
                                        } else {
                                            selectionRangeAtSearch = null
                                        }
                                    }
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (searchInSelection) PocketOrange.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, if (searchInSelection) PocketOrange else MaterialTheme.colorScheme.outlineVariant),
                                    ) {
                                        Text(
                                            "Sel",
                                            fontSize = 11.sp,
                                            fontWeight = if (searchInSelection) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                            color = if (searchInSelection) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            // Previous / Next are full text buttons on their own
                            // row so "Previous" never clips at 360dp.
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = ::findPrevious,
                                    enabled = find.isNotBlank(),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Previous", fontSize = 12.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = ::findNext,
                                    enabled = find.isNotBlank(),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Next", fontSize = 12.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                                if (matchCountText.isNotEmpty()) {
                                    Text(
                                        matchCountText,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = replace,
                                    onValueChange = { replace = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    label = { Text("Replace with") },
                                )
                                TextButton(onClick = ::replaceCurrent, enabled = find.isNotBlank() && !readOnly) { Text("Replace") }
                                // §9.5: the replace-all button carries the real
                                // match count ("Replace all 9"), not just "All".
                                TextButton(onClick = ::replaceAll, enabled = find.isNotBlank() && !readOnly) {
                                    Text("Replace all $matchCount", maxLines = 1, softWrap = false)
                                }
                            }
                            // E2: tappable hits list with line numbers; a tap
                            // jumps the cursor to that match.
                            if (matchOffsets.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp).verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    matchOffsets.take(100).forEachIndexed { index, offset ->
                                        val lineNumber = value.text.substring(0, offset).count { it == '\n' } + 1
                                        val lineStart = value.text.lastIndexOf('\n', offset - 1).let { if (it >= 0) it + 1 else 0 }
                                        val lineEnd = value.text.indexOf('\n', offset).let { if (it >= 0) it else value.text.length }
                                        Row(
                                            modifier = Modifier.fillMaxWidth().clickable { selectMatch(offset); subScreen = EditorSubScreen.EDITOR }.padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                "line $lineNumber",
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = if (index == currentMatchIndex) FontWeight.Bold else FontWeight.Normal,
                                                color = if (index == currentMatchIndex) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.width(56.dp),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                            Text(
                                                value.text.substring(lineStart, lineEnd).trim(),
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    if (matchOffsets.size > 100) {
                                        Text(
                                            "+${matchOffsets.size - 100} more matches — refine the query to see them.",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                EditorSubScreen.SYMBOLS -> {
                    EditorSubScreenBar("Symbols") { subScreen = EditorSubScreen.EDITOR }
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Go to line", style = MaterialTheme.typography.titleMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = lineInput,
                                onValueChange = { lineInput = it.filter(Char::isDigit).take(7) },
                                singleLine = true,
                                label = { Text("Line number") },
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Done),
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    lineInput.toIntOrNull()?.let(::goToLine)
                                    subScreen = EditorSubScreen.EDITOR
                                },
                                enabled = lineInput.toIntOrNull()?.let { it > 0 } == true,
                            ) { Text("Go") }
                        }
                        Text("Symbol actions", style = MaterialTheme.typography.titleMedium)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(
                                onClick = {
                                    subScreen = EditorSubScreen.EDITOR
                                    goToDefinition()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Go to definition", modifier = Modifier.fillMaxWidth())
                            }
                            TextButton(
                                onClick = { findReferencesForSymbol() },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Find references", modifier = Modifier.fillMaxWidth())
                            }
                            TextButton(
                                onClick = { findImplementationsForSymbol() },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Find implementations", modifier = Modifier.fillMaxWidth())
                            }
                            TextButton(
                                onClick = { showCallHierarchyForSymbol() },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Call hierarchy", modifier = Modifier.fillMaxWidth())
                            }
                        }
                        Text("Outline", style = MaterialTheme.typography.titleMedium)
                        Text(
                            symbols.size.toString() + " declarations in " + filePath,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (symbols.isEmpty()) {
                            Text(
                                "No common class/function declarations detected.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            symbols.forEach { symbol ->
                                TextButton(
                                    onClick = {
                                        goToLine(symbol.line)
                                        subScreen = EditorSubScreen.EDITOR
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(symbol.name)
                                            Text(
                                                "Line " + symbol.line,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                        ) {
                                            Text(
                                                symbol.kind.lowercase(),
                                                Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                fontSize = 10.sp,
                                                fontFamily = FontFamily.Monospace,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                EditorSubScreen.SEARCH -> {
                    EditorSubScreenBar("Search files") { subScreen = EditorSubScreen.EDITOR }
                    if (workspaceDir != null) {
                    GlobalSearchDialog(
                        workspaceDir = workspaceDir,
                        initialQuery = find,
                        onDismiss = { subScreen = EditorSubScreen.EDITOR },
                        onNavigateToMatch = { path, line ->
                            subScreen = EditorSubScreen.EDITOR
                            if (path == filePath) {
                                goToLine(line)
                            } else {
                                onNavigateToFileLine?.invoke(path, line)
                            }
                        },
                    )
                    } else {
                        Text(
                            "No workspace open.",
                            modifier = Modifier.padding(18.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                EditorSubScreen.DIAGNOSTICS -> {
                    EditorSubScreenBar("Code Diagnostics (${diagnostics.size})") { subScreen = EditorSubScreen.EDITOR }
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (diagnostics.isEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 16.dp),
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                                Text("No syntax errors or warnings detected in file.", color = MaterialTheme.colorScheme.onSurface)
                            }
                        } else {
                            diagnostics.forEach { diag ->
                                Surface(
                                    onClick = {
                                        subScreen = EditorSubScreen.EDITOR
                                        goToLine(diag.lineNumber)
                                    },
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (diag.severity == DiagnosticSeverity.ERROR) {
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            if (diag.severity == DiagnosticSeverity.ERROR) Icons.Default.Error else Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = if (diag.severity == DiagnosticSeverity.ERROR) MaterialTheme.colorScheme.error else PocketOrange,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(diag.message, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                            Text("Line ${diag.lineNumber}, Col ${diag.column} · ${diag.ruleId}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                EditorSubScreen.COMMANDS -> {
                    EditorSubScreenBar("Commands") { subScreen = EditorSubScreen.EDITOR }
                    CommandPalette(
                        workspaceFiles = workspaceFiles,
                        hasActiveEditor = true,
                        onDismiss = { subScreen = EditorSubScreen.EDITOR },
                        onFileSelected = { path -> onNavigateToFileLine?.invoke(path, 1) },
                        onActionSelected = { actionId ->
                            when (actionId) {
                                "save_file" -> {
                                    val textToSave = value.text
                                    scope.launch {
                                        saving = true
                                        if (onSave(textToSave)) savedText = textToSave
                                        saving = false
                                    }
                                }
                                "find_in_file" -> subScreen = EditorSubScreen.FIND
                                "global_search" -> subScreen = EditorSubScreen.SEARCH
                                "goto_line" -> subScreen = EditorSubScreen.SYMBOLS
                                "symbol_outline" -> subScreen = EditorSubScreen.SYMBOLS
                                "toggle_word_wrap" -> wordWrap = !wordWrap
                                "close_tab" -> onCloseTab(filePath)
                                "close_other_tabs" -> onCloseOtherTabs(filePath)
                                "close_all_tabs" -> onCloseAllTabs()
                                // QA H1: every remaining action now does something real.
                                "new_file" -> {
                                    newEntryName = ""
                                    newFileDialogOpen = true
                                }
                                "new_folder" -> {
                                    newEntryName = ""
                                    newFolderDialogOpen = true
                                }
                                "refresh_files" -> onRefreshFiles()
                                "global_search_workspace" -> subScreen = EditorSubScreen.SEARCH
                                "nav_chat" -> onPaletteNavigate("chat")
                                "nav_files" -> onPaletteNavigate("files")
                                "nav_terminal" -> onPaletteNavigate("terminal")
                                "nav_changes" -> onPaletteNavigate("changes")
                                "nav_preview" -> onPaletteNavigate("preview")
                                "run_build" -> runPaletteCommand(forTests = false)
                                "run_tests" -> runPaletteCommand(forTests = true)
                                "check_health" -> healthDialogOpen = true
                                else -> onShowToast("Action \"$actionId\" is not available.")
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorPane(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    bufferLines: List<Int?>,
    foldedText: FoldedText? = null,
    foldableRanges: List<FoldableRange> = emptyList(),
    activeFolds: Set<FoldableRange> = emptySet(),
    onToggleFold: (FoldableRange) -> Unit = {},
    vertical: androidx.compose.foundation.ScrollState,
    horizontal: androidx.compose.foundation.ScrollState,
    wordWrap: Boolean,
    readOnly: Boolean,
    bracketPair: BracketPair?,
    onSaveShortcut: () -> Unit = {},
    onSearchShortcut: () -> Unit = {},
    onPaletteShortcut: () -> Unit = {},
    onCloseShortcut: () -> Unit = {},
    onSplitShortcut: () -> Unit = {},
    onUndoShortcut: () -> Unit = {},
    onRedoShortcut: () -> Unit = {},
    onCloseAllTabsShortcut: () -> Unit = {},
    onGoToLineShortcut: () -> Unit = {},
    onProjectSearchShortcut: () -> Unit = {},
    onToggleWordWrapShortcut: () -> Unit = {},
    onToggleOutlineShortcut: () -> Unit = {},
    modifier: Modifier = Modifier,
    editorFontSizeSp: Float = 13f,
) {
    // Folding is display-only: the field still edits the full buffer text,
    // and the fold VisualTransformation maps display offsets back to buffer
    // offsets. Bracket highlighting is skipped while folded (its offsets
    // are buffer offsets, which the folded view no longer shows 1:1).
    val keywordColor = PocketOrange
    val stringColor = MaterialTheme.colorScheme.onSurfaceVariant
    val commentColor = MaterialTheme.colorScheme.onSurfaceVariant
    val numberColor = MaterialTheme.colorScheme.onSurface
    val visualTransformation = remember(foldedText, bracketPair, keywordColor, stringColor, commentColor, numberColor) {
        val syntax = CodeSyntaxVisualTransformation(
            keywordColor = keywordColor,
            stringColor = stringColor,
            commentColor = commentColor,
            numberColor = numberColor,
            bracketPair = if (foldedText == null) bracketPair else null,
        )
        val folded = foldedText ?: return@remember syntax
        object : VisualTransformation {
            override fun filter(text: AnnotatedString): TransformedText {
                val foldedResult = TransformedText(
                    AnnotatedString(folded.visibleText),
                    object : OffsetMapping {
                        override fun originalToTransformed(offset: Int) =
                            folded.originalToVisible(offset)

                        override fun transformedToOriginal(offset: Int) =
                            folded.visibleToOriginal(offset)
                    },
                )
                val styled = syntax.filter(foldedResult.text)
                return TransformedText(styled.text, foldedResult.offsetMapping)
            }
        }
    }
    // §9.3: the gutter is one tappable row per display line. A fold-start
    // line shows ▾ (expanded) or ▸ (folded); tapping it folds or unfolds
    // the whole parent block, exactly like the Fold toolbar action.
    val lineHeightDp = with(LocalDensity.current) { EDITOR_LINE_HEIGHT.toDp() }
    val foldStarts = remember(foldableRanges) { foldableRanges.associateBy { it.startLine } }
    Row(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxHeight()
                .width(48.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                .verticalScroll(vertical, enabled = false),
        ) {
            Column(Modifier.padding(top = 8.dp)) {
                bufferLines.forEach { bufferLine ->
                    val range = bufferLine?.let { foldStarts[it] }
                    Row(
                        modifier = Modifier
                            .height(lineHeightDp)
                            .fillMaxWidth()
                            .then(if (range != null) Modifier.clickable { onToggleFold(range) } else Modifier),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = when {
                                range == null -> ""
                                range in activeFolds -> "▸"
                                else -> "▾"
                            },
                            modifier = Modifier.width(12.dp),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            lineHeight = EDITOR_LINE_HEIGHT,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 1,
                        )
                        Text(
                            text = bufferLine?.toString() ?: "…",
                            modifier = Modifier.weight(1f).padding(end = 6.dp),
                            fontFamily = FontFamily.Monospace,
                            fontSize = editorFontSizeSp.sp,
                            lineHeight = EDITOR_LINE_HEIGHT,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .then(
                    if (wordWrap) Modifier.verticalScroll(vertical)
                    else Modifier.horizontalScroll(horizontal).verticalScroll(vertical),
                ),
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (wordWrap) Modifier else Modifier.widthIn(min = 720.dp))
                    .padding(start = 12.dp, top = 8.dp, end = 24.dp, bottom = 24.dp)
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown || !event.isCtrlPressed) return@onPreviewKeyEvent false
                        // Ctrl+Y is the second redo binding; the map only
                        // carries one shortcut per command (Ctrl+Shift+Z).
                        if (!event.isShiftPressed && !event.isAltPressed && event.key == Key.Y) {
                            onRedoShortcut()
                            return@onPreviewKeyEvent true
                        }
                        // Legacy alias: the shipped editor opened the palette
                        // on plain Ctrl+P too; the map only lists Ctrl+Shift+P.
                        if (!event.isShiftPressed && !event.isAltPressed && event.key == Key.P) {
                            onPaletteShortcut()
                            return@onPreviewKeyEvent true
                        }
                        val keyName = when (event.key) {
                            Key.S -> "S"
                            Key.F -> "F"
                            Key.P -> "P"
                            Key.W -> "W"
                            Key.Z -> "Z"
                            Key.G -> "G"
                            Key.O -> "O"
                            Key.H -> "H"
                            Key.Backslash -> "\\"
                            else -> return@onPreviewKeyEvent false
                        }
                        // Shortcuts resolve through KeyboardCommandMap, the
                        // single source of truth — no hardcoded key table here.
                        val commandId = KeyboardCommandMap.commandIdFor(
                            ctrlOrCmd = true,
                            shift = event.isShiftPressed,
                            alt = event.isAltPressed,
                            key = keyName,
                        ) ?: return@onPreviewKeyEvent false
                        when (commandId) {
                            "editor.save" -> { onSaveShortcut(); true }
                            "editor.findInFile", "editor.replaceInFile" -> { onSearchShortcut(); true }
                            "editor.commandPalette" -> { onPaletteShortcut(); true }
                            "editor.closeTab" -> { onCloseShortcut(); true }
                            "editor.splitEditor" -> { onSplitShortcut(); true }
                            "editor.undo" -> { onUndoShortcut(); true }
                            "editor.redo" -> { onRedoShortcut(); true }
                            "editor.closeAllTabs" -> { onCloseAllTabsShortcut(); true }
                            "editor.goToLine" -> { onGoToLineShortcut(); true }
                            "editor.findInProject" -> { onProjectSearchShortcut(); true }
                            "editor.toggleWordWrap" -> { onToggleWordWrapShortcut(); true }
                            "editor.toggleOutline" -> { onToggleOutlineShortcut(); true }
                            else -> false
                        }
                    },
                enabled = !readOnly,
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = FontFamily.Monospace,
                    fontSize = editorFontSizeSp.sp,
                    lineHeight = EDITOR_LINE_HEIGHT,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                visualTransformation = visualTransformation,
            )
        }
    }
}

/**
 * QA Medium: the editor's line height — the single source for both the
 * text styles and the Go-to-line scroll math, so they cannot drift apart.
 */
internal val EDITOR_LINE_HEIGHT = 20.sp

/**
 * QA Medium: Go-to-line scroll offset in pixels for a 1-based [targetLine].
 * The old code multiplied by a hardcoded 3 (one phone's density), landing
 * 3x too far on any other density.
 */
internal fun goToLineScrollOffset(targetLine: Int, lineHeightPx: Float): Int =
    ((targetLine - 1).coerceAtLeast(0) * lineHeightPx).toInt().coerceAtLeast(0)

/**
 * QA H1: a palette New File / New Folder name is project-root-relative.
 * Separators and `..` are rejected so a name can never escape the root.
 */
internal fun isValidNewEntryName(name: String): Boolean {
    val trimmed = name.trim()
    if (trimmed.isEmpty() || trimmed == "." || trimmed == "..") return false
    if ('/' in trimmed || '\\' in trimmed || '\u0000' in trimmed) return false
    return true
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1_024 -> "$bytes B"
    bytes < 1_048_576 -> "%.1f KB".format(bytes / 1_024.0)
    bytes < 1_073_741_824 -> "%.1f MB".format(bytes / 1_048_576.0)
    else -> "%.1f GB".format(bytes / 1_073_741_824.0)
}

/**
 * §6.10 / §9.4: "Line N, column M." plus the real checkpoint state — the
 * dirty text when there are unsaved changes, the saved checkpoint number
 * after a save that snapshotted one.
 */
private fun statusText(
    value: TextFieldValue,
    dirty: Boolean,
    bracketPair: BracketPair?,
    lastSavedCheckpointNumber: Int?,
): String {
    val cursor = value.selection.start.coerceIn(0, value.text.length)
    val beforeCursor = value.text.take(cursor)
    val line = beforeCursor.count { it == '\n' } + 1
    val column = cursor - beforeCursor.lastIndexOf('\n')
    return buildString {
        append("Line ")
        append(line)
        append(", column ")
        append(column)
        append(". ")
        when {
            dirty -> append("Unsaved changes save a checkpoint first.")
            lastSavedCheckpointNumber != null -> {
                append("Saved to checkpoint ")
                append(lastSavedCheckpointNumber)
                append(" on edit.")
            }
        }
        if (bracketPair != null) {
            append("  ·  Match line ")
            append(value.text.take(bracketPair.match).count { it == '\n' } + 1)
        }
    }
}

private fun extractEditorSymbols(text: String, filePath: String): List<EditorSymbol> {
    val semantic = SemanticCodeEngine.parseFile(filePath, text)
    if (semantic.symbols.isNotEmpty()) {
        return semantic.symbols.map {
            EditorSymbol(it.name, it.line, it.characterOffset, it.kind.name)
        }
    }
    val patterns = listOf(
        Regex("^\\s*(?:data\\s+|enum\\s+)?(?:class|interface|object)\\s+([A-Za-z_][A-Za-z0-9_]*)"),
        Regex("^\\s*(?:suspend\\s+)?fun\\s+([A-Za-z_][A-Za-z0-9_]*)"),
        Regex("^\\s*(?:def|async\\s+def)\\s+([A-Za-z_][A-Za-z0-9_]*)"),
        Regex("^\\s*(?:export\\s+)?(?:async\\s+)?function\\s+([A-Za-z_][A-Za-z0-9_]*)"),
    )
    val result = mutableListOf<EditorSymbol>()
    var offset = 0
    text.split('\n').forEachIndexed { index, line ->
        patterns.asSequence()
            .mapNotNull { it.find(line)?.groupValues?.getOrNull(1) }
            .firstOrNull()
            ?.let { result += EditorSymbol(it, index + 1, offset, "DECLARATION") }
        offset += line.length + 1
    }
    return result
}

private fun findBracketPair(text: String, cursor: Int): BracketPair? {
    val candidate = sequenceOf(cursor, cursor - 1)
        .filter { it in text.indices }
        .firstOrNull { text[it] in "()[]{}" } ?: return null
    val opening = text[candidate] in "([{"
    val current = text[candidate]
    val counterpart = when (current) {
        '(' -> ')'
        ')' -> '('
        '[' -> ']'
        ']' -> '['
        '{' -> '}'
        '}' -> '{'
        else -> return null
    }
    var depth = 0
    if (opening) {
        for (i in candidate until text.length) {
            if (text[i] == current) depth++
            if (text[i] == counterpart) {
                depth--
                if (depth == 0) return BracketPair(candidate, i)
            }
        }
    } else {
        for (i in candidate downTo 0) {
            if (text[i] == current) depth++
            if (text[i] == counterpart) {
                depth--
                if (depth == 0) return BracketPair(candidate, i)
            }
        }
    }
    return null
}

private class CodeSyntaxVisualTransformation(
    private val keywordColor: Color,
    private val stringColor: Color,
    private val commentColor: Color,
    private val numberColor: Color,
    private val bracketPair: BracketPair?,
) : VisualTransformation {
    private val keywords = setOf(
        "class", "interface", "object", "fun", "data", "enum", "sealed", "public", "private",
        "protected", "internal", "override", "suspend", "return", "if", "else", "when", "for",
        "while", "do", "try", "catch", "finally", "throw", "val", "var", "const", "let",
        "function", "async", "await", "import", "from", "export", "package", "extends", "implements",
        "new", "this", "super", "true", "false", "null", "def", "lambda",
    )

    override fun filter(text: AnnotatedString): TransformedText {
        val source = text.text
        val builder = AnnotatedString.Builder()
        var global = 0
        source.split('\n').forEachIndexed { lineIndex, line ->
            var i = 0
            while (i < line.length) {
                val absolute = global + i
                val ch = line[i]
                if (ch == '#' || (ch == '/' && i + 1 < line.length && line[i + 1] == '/')) {
                    builder.pushStyle(SpanStyle(color = commentColor))
                    builder.append(line.substring(i))
                    builder.pop()
                    break
                }
                if (ch == '"' || ch == '\'') {
                    val start = i
                    val quote = ch
                    i++
                    while (i < line.length) {
                        if (line[i] == '\\') {
                            i = (i + 2).coerceAtMost(line.length)
                        } else if (line[i] == quote) {
                            i++
                            break
                        } else {
                            i++
                        }
                    }
                    builder.pushStyle(SpanStyle(color = stringColor))
                    builder.append(line.substring(start, i))
                    builder.pop()
                    continue
                }
                if (ch.isDigit()) {
                    val start = i
                    while (i < line.length && (line[i].isDigit() || line[i] == '.' || line[i] in "abcdefABCDEFxX")) i++
                    builder.pushStyle(SpanStyle(color = numberColor))
                    builder.append(line.substring(start, i))
                    builder.pop()
                    continue
                }
                if (ch.isLetter() || ch == '_') {
                    val start = i
                    while (i < line.length && (line[i].isLetterOrDigit() || line[i] == '_')) i++
                    val word = line.substring(start, i)
                    if (word in keywords) {
                        builder.pushStyle(SpanStyle(color = keywordColor))
                    }
                    builder.append(word)
                    if (word in keywords) builder.pop()
                    continue
                }
                val bp = bracketPair
                if (bp != null && (absolute == bp.cursor || absolute == bp.match)) {
                    builder.pushStyle(
                        SpanStyle(
                            background = PocketOrange.copy(alpha = 0.28f),
                            color = Color.Unspecified,
                        ),
                    )
                    builder.append(ch)
                    builder.pop()
                } else {
                    builder.append(ch)
                }
                i++
            }
            if (lineIndex < source.count { it == '\n' }) builder.append('\n')
            global += line.length + 1
        }
        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}
