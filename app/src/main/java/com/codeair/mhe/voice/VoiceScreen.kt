package com.codeair.mhe.voice

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.ui.theme.PocketOrange
import kotlinx.coroutines.delay

/** The six built-in commands, exactly as the design lists them. */
private val voiceCommands = listOf(
    VoiceScreenCommand.RUN_TESTS to
        ("\"Run the tests\"" to "Starts the project test command"),
    VoiceScreenCommand.SHOW_STATUS to
        ("\"Show status\"" to "Reads the current run status out loud"),
    VoiceScreenCommand.STOP_RUN to
        ("\"Stop the run\"" to "Stops the active agent or terminal job"),
    VoiceScreenCommand.SAVE_CHECKPOINT to
        ("\"Save a checkpoint\"" to "Saves project state right now"),
    VoiceScreenCommand.OPEN_GITHUB to
        ("\"Open GitHub\"" to "Opens GitHub Studio"),
    VoiceScreenCommand.READ_LAST_ANSWER to
        ("\"Read the last answer\"" to "Speaks the latest agent reply"),
)

/** Real run state the Voice screens read; nothing here is invented. */
data class VoiceRunState(
    val agentTitle: String,
    val isRunning: Boolean,
    /** 1-based current step, null when the run has no step list. */
    val stepIndex: Int? = null,
    val stepTotal: Int? = null,
    val stepName: String? = null,
    val taskStartedAtMillis: Long? = null,
    val errorCount: Int = 0,
    /** Current task goal, falling back to the project name. */
    val runName: String = "",
    val lastAgentReply: String? = null,
)

/**
 * Voice commands list + Show Status, as the design shows them. Entry
 * screen: Voice Commands (the six built-in commands). Sub-screen: Show
 * Status (already ShowStatusScreen; back returns to Voice Commands).
 *
 * The six built-in commands are always the list: there is no custom-command store,
 * so an empty custom list never shows as an empty screen.
 *
 * Actions return a one-line status shown under the list; [onOpenGitHub]
 * returns true when it actually navigated away.
 */
@Composable
fun VoiceScreen(
    runState: VoiceRunState,
    onRunTests: () -> String,
    onStopRun: () -> String,
    onSaveCheckpoint: () -> String,
    onOpenGitHub: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    var showStatus by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    // TextToSpeech for "Show status" and "Read the last answer".
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val engine = TextToSpeech(context) { result ->
            ttsReady = result == TextToSpeech.SUCCESS
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
        }
    }
    fun speak(text: String) {
        if (ttsReady) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voice-status")
        else Toast.makeText(context, "Speech output is not ready yet", Toast.LENGTH_SHORT).show()
    }

    fun dispatch(command: VoiceScreenCommand) {
        when (command) {
            VoiceScreenCommand.RUN_TESTS -> statusMessage = onRunTests()
            VoiceScreenCommand.SHOW_STATUS -> showStatus = true
            VoiceScreenCommand.STOP_RUN -> statusMessage = onStopRun()
            VoiceScreenCommand.SAVE_CHECKPOINT -> statusMessage = onSaveCheckpoint()
            VoiceScreenCommand.OPEN_GITHUB -> {
                if (!onOpenGitHub()) statusMessage = "No project open — open a project first."
            }
            VoiceScreenCommand.READ_LAST_ANSWER -> {
                val reply = runState.lastAgentReply?.trim().orEmpty()
                if (reply.isBlank()) statusMessage = "No agent reply yet."
                else speak(reply)
            }
        }
    }

    if (showStatus) {
        ShowStatusScreen(
            runState = runState,
            onSpeakStatus = { speak(it) },
            onStopSpeaking = { tts?.stop() },
            onDispatch = ::dispatch,
            onBack = { showStatus = false },
            modifier = modifier,
        )
    } else {
        Column(
            modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Orange mic action (the top bar lives in PocketDevApp, outside
            // this file): opens Show Status, which starts listening.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(
                    onClick = { showStatus = true },
                    modifier = Modifier.background(PocketOrange, CircleShape).size(40.dp),
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Listen", tint = Color.Black)
                }
            }
            Text(
                "Voice commands",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "Say the wake phrase, then one of these. Commands work in chat, terminal and agent runs.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            voiceCommands.forEach { (command, phraseAndDescription) ->
                val (phrase, description) = phraseAndDescription
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().clickable { dispatch(command) },
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(phrase, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, softWrap = false)
                        Text(description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                    }
                }
            }
            statusMessage?.let {
                Text(it, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The Show Status sub-screen: listening state, spoken status, run card. Back returns to Voice Commands. */
@Composable
private fun ShowStatusScreen(
    runState: VoiceRunState,
    onSpeakStatus: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onDispatch: (VoiceScreenCommand) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var listening by remember { mutableStateOf(false) }
    // Elapsed time ticks once a second while this screen is open.
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            nowMillis = System.currentTimeMillis()
        }
    }
    val listeningAvailable = remember {
        SpeechRecognizer.isRecognitionAvailable(context)
    }
    fun spokenStatus(): String = buildSpokenStatus(
        RunStatusInput(
            agentTitle = runState.agentTitle,
            isRunning = runState.isRunning,
            stepIndex = runState.stepIndex,
            stepTotal = runState.stepTotal,
            stepName = runState.stepName,
            elapsedMillis = runState.taskStartedAtMillis?.let { (nowMillis - it).coerceAtLeast(0L) },
            errorCount = runState.errorCount,
        ),
    )

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        listening = false
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                when (val command = VoiceCommandParser.parseScreenCommand(spoken)) {
                    VoiceScreenCommand.SHOW_STATUS -> onSpeakStatus(spokenStatus())
                    null -> Toast.makeText(context, "Not a voice command: \"$spoken\"", Toast.LENGTH_SHORT).show()
                    else -> onDispatch(command)
                }
            }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            listening = true
            launchRecognizer(context, speechLauncher)
        } else {
            Toast.makeText(context, "Microphone permission is required for voice input", Toast.LENGTH_SHORT).show()
        }
    }
    fun startListening() {
        if (!listeningAvailable) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            listening = true
            launchRecognizer(context, speechLauncher)
        }
    }
    // ShowStatus opens in the listening state: start listening on entry.
    LaunchedEffect(Unit) { startListening() }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
            Text("‹ Back to commands", maxLines = 1, softWrap = false)
        }
        // Waveform avatar, as the design shows it.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(32.dp))
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Show status", fontWeight = FontWeight.Bold, fontSize = 20.sp, maxLines = 1, softWrap = false)
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Text(
                    "Voice",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Text(
            when {
                !listeningAvailable -> "Listening is unavailable on this device — tap a command instead."
                listening -> "Listening..."
                else -> "Not listening."
            },
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
        )
        if (listeningAvailable) {
            Button(
                onClick = { startListening() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PocketOrange,
                    contentColor = Color(0xFF241107),
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Mic, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Listen", maxLines = 1, softWrap = false)
            }
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().clickable {
                onSpeakStatus(spokenStatus())
            },
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("\"Show status\"", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, softWrap = false)
                Text("Conzyx will say", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                Text("\"${spokenStatus()}\"", fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Run", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                    Text(
                        runState.runName.ifBlank { "No run" },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (runState.isRunning) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF79009),
                    ) {
                        Text("Live", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
        Button(
            onClick = {
                // Stops our TTS and the listening state. The system
                // recognizer activity, once open, is dismissed by the user.
                listening = false
                onStopSpeaking()
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Text("Stop listening", maxLines = 1, softWrap = false)
        }
    }
}

private fun launchRecognizer(
    context: android.content.Context,
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>,
) {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Conzyx…")
    }
    try {
        launcher.launch(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Voice recognition not supported on this device", Toast.LENGTH_SHORT).show()
    }
}
