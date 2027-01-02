package com.codeair.mhe.browser

import android.content.Context
import android.webkit.WebView
import android.widget.Toast
import com.codeair.mhe.data.WebVault

/**
 * App-side vault actions on a live window. The agent is never in this
 * path: probing returns booleans only, filling happens after the user
 * taps and after agent control is paused, and no value is ever logged.
 */
object VaultAutofill {

    /**
     * Probe the page for a login/signup form and publish at most one
     * prompt. Exact-domain vault hit wins, then signup generation, then
     * saving a login the user already typed.
     */
    fun probe(context: Context, windowId: String, webView: WebView, pageUrl: String?) {
        val domain = vaultDomainForUrl(pageUrl)
        if (domain != null) BrowserWindowManager.noteProbeDomain(windowId, domain)
        if (domain == null) {
            if (BrowserWindowManager.vaultPrompt.value?.windowId == windowId) {
                BrowserWindowManager.clearVaultPrompt()
            }
            return
        }
        webView.evaluateJavascript(buildFormProbeScript()) { result ->
            val form = parseFormProbe(result) ?: return@evaluateJavascript
            if (!form.hasPassword) {
                if (BrowserWindowManager.vaultPrompt.value?.windowId == windowId) {
                    BrowserWindowManager.clearVaultPrompt()
                }
                return@evaluateJavascript
            }
            val vault = WebVault(context)
            val kind = when {
                vault.hasEntryForDomain(domain) -> VaultPromptKind.FILL
                form.hasNewPassword -> VaultPromptKind.SIGNUP
                form.passwordFilled -> VaultPromptKind.SAVE
                else -> null
            }
            if (kind == null) {
                if (BrowserWindowManager.vaultPrompt.value?.windowId == windowId) {
                    BrowserWindowManager.clearVaultPrompt()
                }
            } else {
                BrowserWindowManager.setVaultPrompt(VaultPrompt(windowId, domain, kind))
            }
        }
    }

    /**
     * Run the prompt the user accepted. [pauseAgent] must take control
     * away from the agent before any password enters the page, so a
     * CDP-attached agent is never driving while a filled field exists.
     */
    fun accept(
        context: Context,
        prompt: VaultPrompt,
        pauseAgent: () -> Unit,
    ) {
        val webView = BrowserWindowManager.peekWebView(prompt.windowId)
        if (webView == null) {
            toast(context, "Open the browser first")
            return
        }
        // Re-check the live page domain at fill time, not probe time: a
        // redirect between probe and tap must not receive the password.
        if (vaultDomainForUrl(webView.url) != prompt.domain) {
            BrowserWindowManager.clearVaultPrompt()
            toast(context, "Page changed. Not filled.")
            return
        }
        val vault = WebVault(context)
        when (prompt.kind) {
            VaultPromptKind.FILL -> {
                val credential = vault.credentialsForDomain(prompt.domain).firstOrNull()
                if (credential == null) {
                    BrowserWindowManager.clearVaultPrompt()
                    toast(context, "No saved login for ${prompt.domain}")
                    return
                }
                pauseAgent()
                webView.evaluateJavascript(
                    buildAutofillScript(credential.username, credential.password),
                ) { result ->
                    val filled = unquoteJsResult(result)?.contains("\"filled\":true") == true
                    toast(
                        context,
                        if (filled) "Filled for ${prompt.domain}. You sign in."
                        else "No login form found",
                    )
                    if (filled) BrowserWindowManager.dismissVaultPrompt()
                }
            }
            VaultPromptKind.SIGNUP -> {
                webView.evaluateJavascript(buildReadUsernameScript()) { result ->
                    val username = parseReadUsername(result).trim()
                    if (username.isBlank()) {
                        toast(context, "Enter your email first")
                        return@evaluateJavascript
                    }
                    // Generate and save only now, after the user's yes.
                    val password = generateVaultPassword()
                    pauseAgent()
                    webView.evaluateJavascript(buildGenerateFillScript(password)) { fillResult ->
                        val filled =
                            unquoteJsResult(fillResult)?.contains("\"filled\":true") == true
                        if (filled) {
                            val saved = vault.save(prompt.domain, username, password)
                            BrowserWindowManager.dismissVaultPrompt()
                            toast(
                                context,
                                if (saved) "Password saved for ${prompt.domain}"
                                else "Filled, but saving failed",
                            )
                        } else {
                            toast(context, "No signup form found")
                        }
                    }
                }
            }
            VaultPromptKind.SAVE -> {
                pauseAgent()
                webView.evaluateJavascript(buildReadCredentialsScript()) { result ->
                    val credentials = parseReadCredentials(result)
                    if (credentials == null) {
                        toast(context, "Nothing to save yet")
                        return@evaluateJavascript
                    }
                    val saved = vault.save(prompt.domain, credentials.first, credentials.second)
                    if (saved) BrowserWindowManager.dismissVaultPrompt()
                    toast(
                        context,
                        if (saved) "Login saved for ${prompt.domain}" else "Saving failed",
                    )
                }
            }
        }
    }

    fun skip() = BrowserWindowManager.dismissVaultPrompt()

    private fun toast(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
