package com.codeair.mhe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * The published Conzyx privacy policy (the URL registered in Play
 * Console). Verified live: the page is the Conzyx Privacy Policy,
 * effective October 3, 2026, published by Codeair Software Solutions.
 *
 * No data-deletion URL exists anywhere in the repo (PRIVACY.md and the
 * published policy both say account deletion happens inside the app),
 * so no deletion link is shown here — none is invented.
 */
const val CONZYX_PRIVACY_POLICY_URL = "https://telegra.ph/Conzyx-Privacy-Policy-10-23"

const val PRIVACY_POLICY_MARKDOWN = """# Conzyx Privacy Policy

**Effective date:** October 3, 2026

Conzyx is a local-first Android development workspace for building and managing software projects from an Android device. This policy explains what information the app handles, where it is stored, and when information leaves the device.

## Information handled by the app

Conzyx may handle information you choose to provide or generate while using the app, including:

- AI-provider API keys, authentication details, model selections, and connection settings
- Prompts, AI responses, conversation history, and agent task context
- Project files, source code, imported ZIP files, Git/GitHub repository data, documents, images, audio, and other attachments you explicitly provide
- Terminal commands, command output, working-directory information, file changes, diffs, checkpoints, and diagnostic information
- Build and runtime information needed to operate the local development environment, such as Android version, processor architecture, memory, storage, and installed runtime/agent versions
- Information required to download, install, update, and verify runtime components and app updates

## Local storage

Projects, conversations, attachments, imported repositories, editor content, terminal history, checkpoints, runtime files, and diagnostics are stored in the app's private storage on your device unless you explicitly use a feature that sends information elsewhere.

AI-provider API keys and MCP server secrets are protected using Android Keystore-backed encryption before they are persisted. OAuth tokens used by integrated command-line tools (GitHub, Antigravity) are stored in the app's private on-device Linux environment.

Conzyx does not include advertising SDKs and does not operate a first-party user account system. It does include Firebase Crashlytics for crash reporting, described below.

## Code, projects, and AI requests

The app provides features including local project management, Git/GitHub import, ZIP import, an integrated terminal, file editing, search and replace, code navigation, AI coding agents, diffs/checkpoints, web preview, and Android build/install workflows.

When you use an AI feature, content required to perform the requested task may be transmitted to the AI provider you configured. Depending on the task, this can include prompts, conversation context, relevant source code, file paths, file contents, tool results, and attachments.

Conzyx does not send project contents to its developer as part of ordinary local project use. Information can leave the device when you explicitly use an external service such as an AI provider, Git/GitHub operation, repository import, runtime/package download, update check, web resource, or another network-backed feature.

## Network services and downloads

The app may connect to external services to:

- Communicate with the AI provider selected by you
- Access Git/GitHub repositories and repository metadata when you request repository operations
- Download Linux/runtime components, development toolchains, package dependencies, and agent assets required by the selected configuration
- Check for Conzyx app updates and retrieve release metadata
- Send crash and diagnostic reports to Firebase Crashlytics
- Load web previews or other network resources when you explicitly use those features

Crash reports may include stack traces, device information (such as Android version and device model), and file paths from the app's private storage. Crash reporting is always on; there is no in-app opt-out.

Those services may receive standard network information such as your IP address, request time, requested resource, and user-agent information. The third-party service's own privacy policy and terms govern information it receives.

Conzyx does not sell personal information.

## Permissions

The app may request permissions or Android capabilities needed for the features you choose:

- **Internet and network state:** Communicate with selected AI providers, Git/GitHub, runtime/package sources, update services, and web resources.
- **Notifications:** Report user-started setup, builds, agent tasks, downloads, and other foreground/background work.
- **Foreground service and wake lock:** Keep a user-started task active long enough to complete and prevent interruption while work is actively running.
- **Document picker access:** Import only files and folders you explicitly select through Android's system picker.
- **Camera/microphone or media access:** Only when a feature explicitly requires user-selected media or device input and Android grants the corresponding permission.
- **Install packages:** Submit an Android APK built from your selected project to Android's system installer. Android requires user confirmation; Conzyx cannot silently install an app.

Notification permission and battery-optimization exemption may be requested in context and can be declined. Some background features may be less reliable without them.

## Retention and deletion

Local projects, conversations, terminal history, editor data, attachments, checkpoints, runtime files, and diagnostics remain on the device until you delete the relevant data, clear it from the app, or uninstall Conzyx. Uninstalling the app removes its private local data according to Android behavior.

Information already transmitted to an AI provider, Git/GitHub, package/runtime host, or another third-party service is governed by that service's retention and deletion policies. Contact the relevant provider directly for requests concerning information held by that provider.

## Security

Conzyx uses app-private Android storage, Android Keystore-backed credential encryption, HTTPS where supported by external services, and checksum verification for supported runtime downloads. Local Linux commands and project code execute with the capabilities granted to the app/runtime environment. No system can guarantee complete security; only run code and install dependencies you trust.

## Children

Conzyx is a developer tool and is not directed to children under 13. The app does not knowingly collect personal information from children.

## Changes to this policy

This policy may be updated as Conzyx changes. Material changes will be reflected by updating the effective date and publishing the revised policy at this public repository location.

## Contact

For privacy questions or requests, open an issue in the Conzyx repository:
https://github.com/sunmughan/Conzyx/issues
"""

const val TERMS_OF_USE_MARKDOWN = """# Conzyx Terms of Use

**Effective date:** December 10, 2026

## What Conzyx is

Conzyx is a local-first Android development workspace. You use it to build and manage your own software projects from your device.

## Your code stays yours

Projects, files, prompts and checkpoints you create in Conzyx belong to you. Conzyx does not claim ownership of your work.

## What you agree to

- Use Conzyx only for work you have the right to do: your own projects, or projects you are authorised to change.
- Do not use Conzyx to break into systems, accounts or devices you do not own or are not authorised to test.
- Only run code and install dependencies you trust. Commands and agent runs act on your device with the permissions you grant.

## AI providers and other services

When you connect an AI provider, GitHub, or another external service, that service's own terms govern what it does with the content you send it. Conzyx does not control those services.

## No warranty

Conzyx is provided as-is, without warranty of any kind. Agent runs, terminal commands and builds can change or delete files in your projects; checkpoints exist so you can roll back, and you are responsible for keeping your own backups of work that matters.

## Changes

These terms may change as Conzyx changes. Material changes will be reflected by updating the effective date above.
"""

@Composable
private fun PrivacyShortLine(title: String, body: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(text = body, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PrivacyChevronRow(title: String, subtitle: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            subtitle?.let {
                Text(text = it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showTerms: Boolean = false,
) {
    BackHandler(onBack = onBack)
    // "Terms of use" row (SE-22) opens the terms inside this screen; the
    // back button still leaves the screen entirely.
    var showTermsScreen by rememberSaveable { mutableStateOf(false) }
    // Back from the in-screen terms returns to the privacy lines first.
    BackHandler(enabled = showTermsScreen) { showTermsScreen = false }
    val termsShown = showTerms || showTermsScreen

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (termsShown) "Terms of use" else "Privacy Policy",
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { padding ->
        val scrollState = rememberScrollState()
        val uriHandler = LocalUriHandler.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            // The design's short lines (10.35), above the full text.
            Text(
                text = if (termsShown) "The short version of the Conzyx terms."
                else "How Conzyx handles your data, in short lines.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (termsShown) {
                PrivacyShortLine(
                    title = "Your code",
                    body = "Your projects, files and checkpoints belong to you.",
                )
                PrivacyShortLine(
                    title = "Use it lawfully",
                    body = "Only work on projects you own or are authorised to change.",
                )
                PrivacyShortLine(
                    title = "No warranty",
                    body = "Conzyx is provided as-is; keep your own backups of work that matters.",
                )
            } else {
                PrivacyShortLine(
                    title = "Your code",
                    body = "Project files are used only to run the tasks you start.",
                )
                PrivacyShortLine(
                    title = "Secrets",
                    body = "MCP keys and tokens are encrypted and never shown in output.",
                )
                PrivacyShortLine(
                    title = "Checkpoints",
                    body = "Stored for your projects, deleted when the project is deleted.",
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (!termsShown) {
                // Full policy + Terms rows (SE-22), after the three short
                // lines: the full policy opens the published page, Terms
                // opens the terms inside this screen.
                PrivacyChevronRow(
                    title = "Full policy",
                    subtitle = "Opens the complete policy page",
                    onClick = { uriHandler.openUri(CONZYX_PRIVACY_POLICY_URL) },
                )
                PrivacyChevronRow(
                    title = "Terms of use",
                    subtitle = null,
                    onClick = { showTermsScreen = true },
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            if (!termsShown) {
                // Real links, above the static text: the published policy
                // opens in the browser. Account deletion is in-app (see the
                // policy's Retention section); there is no deletion URL.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Published policy:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = { uriHandler.openUri(CONZYX_PRIVACY_POLICY_URL) }) {
                        Text(text = "telegra.ph/Conzyx-Privacy-Policy-10-23")
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
            MarkdownText(
                markdown = if (termsShown) TERMS_OF_USE_MARKDOWN.trimIndent() else PRIVACY_POLICY_MARKDOWN.trimIndent(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
