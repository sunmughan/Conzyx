package com.codeair.mhe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.codeair.mhe.browser.AgentBrowserAttachState
import com.codeair.mhe.browser.BrowserControlMode
import com.codeair.mhe.browser.BrowserControlState
import com.codeair.mhe.browser.BrowserWindowManager
import com.codeair.mhe.browser.VaultAutofill
import com.codeair.mhe.browser.VaultPromptKind
import com.codeair.mhe.browser.browserDomainOf
import com.codeair.mhe.ui.theme.PocketOrange
import kotlinx.coroutines.delay

/**
 * Chat-inline live browser card. The preview is the retained WebView
 * itself, scaled down, so agent clicks and typing show in real time.
 * Buttons stay 1-2 words; explanation sits in its own line.
 */
@Composable
fun LiveBrowserCard(
    attach: AgentBrowserAttachState?,
    control: BrowserControlState?,
    onTakeOver: () -> Unit,
    onStop: () -> Unit,
    onResume: () -> Unit,
    onOpenFullBrowser: () -> Unit,
) {
    val context = LocalContext.current
    val mode = control?.mode ?: BrowserControlMode.AGENT
    val tabUrl = attach?.tabUrl?.ifBlank { null } ?: control?.tabUrl.orEmpty()
    val tabTitle = attach?.tabTitle?.ifBlank { null } ?: control?.tabTitle.orEmpty()
    val domain = browserDomainOf(tabUrl).ifBlank { "Browser" }
    val windows by BrowserWindowManager.windows.collectAsState()
    val vaultPrompt by BrowserWindowManager.vaultPrompt.collectAsState()
    val window = BrowserWindowManager.attachedWindow(tabUrl)
    val webView = window?.let { BrowserWindowManager.peekWebView(it.id) }
    // Recompose when the window list changes even if the id is stable.
    val windowCount = windows.size

    // Keep the vault prompt honest while the agent drives a login page.
    LaunchedEffect(window?.id, mode) {
        while (true) {
            val currentWindow = BrowserWindowManager.attachedWindow(tabUrl)
            val currentView = currentWindow?.let { BrowserWindowManager.peekWebView(it.id) }
            if (currentWindow != null && currentView != null) {
                VaultAutofill.probe(context, currentWindow.id, currentView, currentView.url)
            }
            delay(3_000L)
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Default.Language,
                    contentDescription = null,
                    tint = PocketOrange,
                    modifier = Modifier.size(20.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        domain,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (tabTitle.isNotBlank() && tabTitle != domain) {
                        Text(
                            tabTitle,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                val (label, color) = when (mode) {
                    BrowserControlMode.AGENT -> "LIVE" to Color(0xFF1B8C4A)
                    BrowserControlMode.USER -> "PAUSED" to PocketOrange
                    BrowserControlMode.STOPPED -> "STOPPED" to MaterialTheme.colorScheme.error
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(color.copy(alpha = 0.14f))
                        .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Box(Modifier.size(7.dp).background(color, CircleShape))
                    Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
                }
            }

            if (webView != null && window != null) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White),
                ) {
                    val layoutWidth = 400.dp
                    val layoutHeight = 700.dp
                    val scale = (maxWidth / layoutWidth).coerceAtMost(1f)
                    val previewHeight = (layoutHeight * scale).coerceAtMost(220.dp)
                    Box(Modifier.fillMaxWidth().height(previewHeight)) {
                      key(window.id) {
                        AndroidView(
                            factory = {
                                BrowserWindowManager.prepareForEmbed(webView)
                                webView
                            },
                            modifier = Modifier
                                .requiredSize(layoutWidth, layoutHeight)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    transformOrigin = TransformOrigin(0f, 0f)
                                },
                        )
                      }
                        // While the agent drives, preview taps open the full
                        // browser instead of fighting the agent for the page.
                        if (mode == BrowserControlMode.AGENT) {
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .clickable { onOpenFullBrowser() },
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Preview opens in full browser",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                when (mode) {
                    BrowserControlMode.AGENT -> "Agent is driving this window."
                    BrowserControlMode.USER -> "You have control. Agent is paused."
                    BrowserControlMode.STOPPED -> "Agent stopped. Resume to allow attach."
                } + if (windowCount > 1) " $windowCount windows open." else "",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val prompt = vaultPrompt?.takeIf { window != null && it.windowId == window.id }
            if (prompt != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        when (prompt.kind) {
                            VaultPromptKind.FILL -> "Saved login for ${prompt.domain}"
                            VaultPromptKind.SIGNUP -> "Generate password for ${prompt.domain}?"
                            VaultPromptKind.SAVE -> "Save login for ${prompt.domain}?"
                        },
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { VaultAutofill.accept(context, prompt, pauseAgent = { if (attach != null) onTakeOver() }) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PocketOrange,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(
                            when (prompt.kind) {
                                VaultPromptKind.FILL -> "Fill"
                                VaultPromptKind.SIGNUP -> "Generate"
                                VaultPromptKind.SAVE -> "Save"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    TextButton(onClick = { VaultAutofill.skip() }) {
                        Text("Skip", fontSize = 12.sp)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (mode) {
                    BrowserControlMode.AGENT -> {
                        Button(
                            onClick = onTakeOver,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PocketOrange,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.weight(1f),
                        ) { Text("Take Over", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        OutlinedButton(onClick = onStop, modifier = Modifier.weight(1f)) {
                            Text("Stop", fontSize = 12.sp)
                        }
                    }
                    BrowserControlMode.USER -> {
                        Button(
                            onClick = onResume,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PocketOrange,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.weight(1f),
                        ) { Text("Resume", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        OutlinedButton(onClick = onStop, modifier = Modifier.weight(1f)) {
                            Text("Stop", fontSize = 12.sp)
                        }
                    }
                    BrowserControlMode.STOPPED -> {
                        Button(
                            onClick = onResume,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PocketOrange,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.weight(1f),
                        ) { Text("Resume", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                OutlinedButton(onClick = onOpenFullBrowser, modifier = Modifier.weight(1f)) {
                    Text("Full Browser", fontSize = 12.sp)
                }
            }
        }
    }
}
