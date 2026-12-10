package com.codeair.mhe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.codeair.mhe.model.META_POLL_INTERVAL_SECONDS
import com.codeair.mhe.model.metaPollStatusLine
import com.codeair.mhe.runtime.MetaAutomationMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.codeair.mhe.ui.theme.PocketGreen
import com.codeair.mhe.ui.theme.PocketOrange
import com.codeair.mhe.runtime.MetaQuestionKind

/**
 * Meta Automation setup + control dialog. One question at a time, phone
 * readable at 360dp, prefilled so most answers are a single tap on Next.
 * Closing the dialog never stops a running worker.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetaAutomationDialog(
    viewModel: MetaAutomationViewModel,
    onOpenLoginPage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Dialog(
        onDismissRequest = onDismiss,
        // Outside taps never close it; only the Close button does. Back press still dismisses.
        properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false),
    ) {
        // Extra dim over the Dialog scrim so the background reads clearly dimmed.
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth().widthIn(max = 560.dp).heightIn(max = 560.dp),
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Meta bridge", style = MaterialTheme.typography.titleLarge)
                        // Live badge (ME-2): grey, shown whenever the
                        // bridge is live — the RUNNING phase or workers
                        // actually running — never green.
                        if (state.phase == MetaAutomationPhase.RUNNING ||
                            state.status?.socialRunning == true || state.status?.jobRunning == true
                        ) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    "Live",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Close, "Close")
                    }
                }
                // Persistent visible-tab warning (11.2): the bridge cannot
                // resume on its own after the app is killed.
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "The bridge runs in a visible tab. Keep it open while it works, it cannot resume on its own after the app is killed.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                    )
                }

                when (state.phase) {
                    MetaAutomationPhase.NOT_INSTALLED -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Installs the social + job automation harness inside the runtime, " +
                                "then asks a few setup questions. Nothing runs until you tap Start.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(16.dp))
                        BridgeControlsRow(state = state, viewModel = viewModel)
                    }

                    MetaAutomationPhase.INSTALLING -> {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text("Installing… cloning and setting up.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    MetaAutomationPhase.CONFIGURING -> {
                        val question = state.currentQuestion
                        if (question == null) {
                            Text("Setup is complete.", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            val total = state.questions.size
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "${question.section} · ${state.questionIndex + 1} of $total",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (state.questionIndex + 1).toFloat() / total.toFloat() },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(question.title, style = MaterialTheme.typography.titleMedium)
                            if (question.hint.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(question.hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(16.dp))
                            var draft by remember(question.key, state.questionIndex) {
                                mutableStateOf(state.config.valueOf(question.key))
                            }
                            when (question.kind) {
                                MetaQuestionKind.TOGGLE -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(if (draft == "true") "Yes" else "No", style = MaterialTheme.typography.bodyLarge)
                                        Switch(
                                            checked = draft == "true",
                                            onCheckedChange = { draft = it.toString() },
                                        )
                                    }
                                }
                                MetaQuestionKind.CHOICE -> {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        question.choices.forEach { choice ->
                                            FilterChip(
                                                selected = draft == choice,
                                                onClick = { draft = choice },
                                                label = { Text(choice) },
                                            )
                                        }
                                    }
                                }
                                MetaQuestionKind.NUMBER -> {
                                    OutlinedTextField(
                                        value = draft,
                                        onValueChange = { draft = it.filter { ch -> ch.isDigit() } },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                MetaQuestionKind.TEXT -> {
                                    OutlinedTextField(
                                        value = draft,
                                        onValueChange = { draft = it },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            Spacer(Modifier.height(20.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { viewModel.back() },
                                    enabled = state.questionIndex > 0,
                                ) { Text("Back", maxLines = 1, softWrap = false) }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = { viewModel.answer(draft) },
                                    enabled = !state.busy,
                                    colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                                    modifier = Modifier.weight(1f),
                                ) { Text(if (state.isLastQuestion) "Finish setup" else "Next", maxLines = 1, softWrap = false) }
                            }
                            Spacer(Modifier.height(8.dp))
                            TextButton(
                                onClick = { viewModel.acceptAllDefaults() },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Accept all defaults", maxLines = 1, softWrap = false) }
                        }
                    }

                    MetaAutomationPhase.READY -> {
                        Spacer(Modifier.height(8.dp))
                        val mode = state.config.autopilotMode
                        Text(
                            if (mode == MetaAutomationMode.JOB) "Job mode · Freelancer.com" else "Social mode · Threads, Facebook, LinkedIn",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (state.config.effectiveDryRun) "Dry run is ON. Nothing is posted." else "LIVE. Posts really go out.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (state.config.effectiveDryRun) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                        )
                        state.status?.let { status ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Workers: social ${if (status.socialRunning) "running" else "stopped"} · job ${if (status.jobRunning) "running" else "stopped"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        state.message?.let { message ->
                            Spacer(Modifier.height(8.dp))
                            Text(message, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(16.dp))
                        AuthChecksSection(
                            authChecks = state.authChecks,
                            busy = state.busy,
                            onCheckNow = { viewModel.checkAuthNow() },
                        )
                        Spacer(Modifier.height(8.dp))
                        // Go-live lead sits above the checklist (ME-11).
                        Text(
                            "Go live runs in this exact order. A failed step stops the list.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        GoLiveOrderChecklist(state.goLiveSteps)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.runGoLive() },
                            enabled = !state.busy && !state.goLiveRunning,
                            colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (state.goLiveRunning) "Going live…" else "Run go live", maxLines = 1, softWrap = false) }
                        Spacer(Modifier.height(8.dp))
                        PollStatusBlock(state)
                        Spacer(Modifier.height(16.dp))
                        BridgeControlsRow(state = state, viewModel = viewModel)
                        Spacer(Modifier.height(8.dp))
                        LoginRefreshRow(onRefresh = { viewModel.refresh() })
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(onClick = { viewModel.reconfigure() }) { Text("Change setup", maxLines = 1, softWrap = false) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(onClick = { viewModel.uninstall() }, enabled = !state.busy) { Text("Uninstall", maxLines = 1, softWrap = false) }
                            TextButton(onClick = { viewModel.reset() }, enabled = !state.busy) { Text("Reset", maxLines = 1, softWrap = false) }
                        }
                    }

                    MetaAutomationPhase.WAITING_LOGIN -> {
                        Spacer(Modifier.height(8.dp))
                        Text(state.loginHint.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                        state.message?.let { message ->
                            Spacer(Modifier.height(8.dp))
                            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { state.loginUrl?.let(onOpenLoginPage) },
                            enabled = state.loginUrl != null,
                            colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Open login page", maxLines = 1, softWrap = false) }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.continueAfterLogin() },
                            enabled = !state.busy,
                            colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("I logged in, Continue", maxLines = 1, softWrap = false) }
                    }

                    MetaAutomationPhase.RUNNING -> {
                        Spacer(Modifier.height(8.dp))
                        val mode = state.config.autopilotMode
                        Text(
                            if (mode == MetaAutomationMode.JOB) "Job worker running" else "Social worker running",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Runs in the background. Closing this window does not stop it. " +
                                "Stop from here or from the notification.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        state.status?.let { status ->
                            Spacer(Modifier.height(4.dp))
                            val pid = if (mode == MetaAutomationMode.JOB) status.jobPid else status.socialPid
                            Text(
                                "PID ${pid ?: "?"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        AuthChecksSection(
                            authChecks = state.authChecks,
                            busy = state.busy,
                            onCheckNow = { viewModel.checkAuthNow() },
                        )
                        Spacer(Modifier.height(8.dp))
                        // Go-live lead sits above the checklist (ME-11).
                        Text(
                            "Go live runs in this exact order. A failed step stops the list.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        GoLiveOrderChecklist(state.goLiveSteps)
                        Spacer(Modifier.height(8.dp))
                        PollStatusBlock(state)
                        Spacer(Modifier.height(16.dp))
                        BridgeControlsRow(state = state, viewModel = viewModel)
                        Spacer(Modifier.height(8.dp))
                        LoginRefreshRow(onRefresh = { viewModel.refresh() })
                    }

                    MetaAutomationPhase.STOPPING -> {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text("Stopping…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    MetaAutomationPhase.ERROR -> {
                        Spacer(Modifier.height(8.dp))
                        Text(state.message ?: "Something went wrong.", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.tryAgain() },
                            colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Try again", maxLines = 1, softWrap = false) }
                    }
                }
            }
        }
        }
    }
}

/**
 * Bridge controls (ME-3/4/5): one labelled row with Install / Start /
 * Stop together. The buttons that do not apply to the current phase are
 * disabled instead of hidden. Install is dark, Start is the green primary
 * CTA, Stop is filled red.
 */
@Composable
private fun BridgeControlsRow(
    state: MetaAutomationUiState,
    viewModel: MetaAutomationViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Bridge controls", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { viewModel.install() },
                enabled = state.phase == MetaAutomationPhase.NOT_INSTALLED && !state.busy,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2A2A), contentColor = Color.White),
                modifier = Modifier.weight(1f),
            ) { Text("Install", maxLines = 1, softWrap = false) }
            Button(
                onClick = { viewModel.start() },
                enabled = state.phase == MetaAutomationPhase.READY && !state.busy,
                colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                modifier = Modifier.weight(1f),
            ) { Text("Start", maxLines = 1, softWrap = false) }
            Button(
                onClick = { viewModel.stop() },
                enabled = state.phase == MetaAutomationPhase.RUNNING && !state.busy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White),
                modifier = Modifier.weight(1f),
            ) { Text("Stop", maxLines = 1, softWrap = false) }
        }
    }
}

/**
 * Login refresh (ME-8): the same labelled row in READY and RUNNING, with
 * a dark Refresh button.
 */
@Composable
private fun LoginRefreshRow(onRefresh: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text("Login refresh", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "Refresh if a check fails, then poll again",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Button(
            onClick = onRefresh,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2A2A), contentColor = Color.White),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        ) { Text("Refresh", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
    }
}

/**
 * Auth checks (11.3): one real row per platform. A row shows Pass only
 * when a check actually ran and the session was valid; a failed check
 * shows Fail honestly, and a never-checked platform says so.
 */
@Composable
private fun AuthChecksSection(
    authChecks: List<MetaAuthCheck>,
    busy: Boolean,
    onCheckNow: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Auth checks", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = onCheckNow, enabled = !busy) {
                Text("Check now", maxLines = 1, softWrap = false)
            }
        }
        listOf("facebook" to "Facebook login", "linkedin" to "LinkedIn login").forEach { (platform, label) ->
            val check = authChecks.firstOrNull { it.platform == platform }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (check == null) {
                            "Not checked yet"
                        } else if (System.currentTimeMillis() - check.checkedAtMillis < 60_000L) {
                            // Checked within the last minute (ME-9).
                            "Checked just now, session " + if (check.passed) "valid" else "invalid"
                        } else {
                            "Checked " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(check.checkedAtMillis)) +
                                ", session " + if (check.passed) "valid" else "invalid"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    // Pass badge (ME-10): grey like the design, never green.
                    color = if (check != null && !check.passed) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        when {
                            check == null -> "—"
                            check.passed -> "Pass"
                            else -> "Fail"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            check == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            check.passed -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.error
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * The design's 5-step Go live order, driven by the view model's real
 * step states — never by the dialog phase alone. A failed step stops
 * the run (see MetaAutomationViewModel.runGoLive).
 */
@Composable
private fun GoLiveOrderChecklist(steps: List<MetaGoLiveStep>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Go live order", style = MaterialTheme.typography.titleMedium)
        steps.forEachIndexed { index, step ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    // Numbered badges (ME-13): grey for pending and done
                    // alike — never green circles. Only a failed step
                    // keeps its error colour.
                    color = if (step.state == MetaGoLiveStepState.FAILED) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(24.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when (step.state) {
                            MetaGoLiveStepState.FAILED -> Icon(
                                Icons.Default.Close,
                                contentDescription = "Failed",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.error,
                            )
                            MetaGoLiveStepState.RUNNING -> CircularProgressIndicator(
                                Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                            )
                            else -> Text(
                                "${index + 1}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        step.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (step.state == MetaGoLiveStepState.PENDING) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        step.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // Trailing check for done steps (ME-13).
                if (step.state == MetaGoLiveStepState.DONE) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Done",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * The polling status line, from the view model's real values: the 30s
 * interval, the seconds since the last successful poll, and the poll
 * error count. Recomposes on every poll, so the seconds-ago figure is
 * never older than one poll interval. Labelled row with a green dot
 * (ME-6), as in the design.
 */
@Composable
private fun PollStatusBlock(state: MetaAutomationUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(8.dp).background(PocketGreen, shape = CircleShape),
        )
        Column(Modifier.weight(1f)) {
            Text("Polling status", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                metaPollStatusLine(
                    intervalSeconds = META_POLL_INTERVAL_SECONDS,
                    lastPollMillis = state.lastPollMillis,
                    pollErrorCount = state.pollErrorCount,
                    nowMillis = System.currentTimeMillis(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
