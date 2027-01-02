package com.codeair.mhe.browser

import android.content.Context
import android.view.ViewGroup
import android.webkit.WebView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class VaultPromptKind { FILL, SIGNUP, SAVE }

data class VaultPrompt(
    val windowId: String,
    val domain: String,
    val kind: VaultPromptKind,
)

/**
 * Retained browser windows: one real WebView per window, kept alive while
 * the user is in Chat so the inline card shows the actual live page (the
 * same WebView reparented, not a screenshot) and the agent's CDP target
 * survives tab switches. PreviewTab owns tab metadata; this registry owns
 * the WebViews and mirrors the metadata for the chat card.
 *
 * Windows are created lazily on first browser use, never at app start,
 * and no permission is involved. If the Activity instance changes, old
 * WebViews (bound to the dead Activity) are destroyed and recreated from
 * tab URLs on next use.
 */
object BrowserWindowManager {
    data class WindowInfo(
        val id: String,
        val url: String,
        val title: String,
        val isActive: Boolean,
    )

    private val webViews = mutableMapOf<String, WebView>()
    private val lastLoadedUrls = mutableMapOf<String, String>()
    private var ownerContext: Context? = null

    private val _windows = MutableStateFlow<List<WindowInfo>>(emptyList())
    val windows: StateFlow<List<WindowInfo>> = _windows.asStateFlow()

    private val _vaultPrompt = MutableStateFlow<VaultPrompt?>(null)
    val vaultPrompt: StateFlow<VaultPrompt?> = _vaultPrompt.asStateFlow()

    private val dismissedPrompts = mutableSetOf<String>()
    private val lastProbeDomains = mutableMapOf<String, String>()

    @Synchronized
    fun webViewFor(windowId: String, context: Context, configure: (WebView) -> Unit): WebView {
        if (ownerContext != null && ownerContext !== context) destroyAllLocked()
        ownerContext = context
        val existing = webViews[windowId]
        if (existing != null) {
            detachFromParent(existing)
            return existing
        }
        val created = WebView(context)
        configure(created)
        webViews[windowId] = created
        return created
    }

    @Synchronized
    fun peekWebView(windowId: String): WebView? = webViews[windowId]

    fun prepareForEmbed(webView: WebView) = detachFromParent(webView)

    private fun detachFromParent(webView: WebView) {
        (webView.parent as? ViewGroup)?.removeView(webView)
    }

    @Synchronized
    fun syncInfos(infos: List<WindowInfo>) {
        _windows.value = infos
    }

    fun activeUrl(): String? =
        _windows.value.firstOrNull { it.isActive }?.url?.takeIf { it.isNotBlank() }

    /** Window the agent is attached to: exact URL first, then same host. */
    fun attachedWindow(tabUrl: String?): WindowInfo? {
        if (tabUrl.isNullOrBlank()) return _windows.value.firstOrNull { it.isActive }
        _windows.value.firstOrNull { it.url == tabUrl }?.let { return it }
        val host = browserDomainOf(tabUrl)
        if (host.isBlank()) return null
        return _windows.value.lastOrNull { browserDomainOf(it.url) == host }
    }

    @Synchronized
    fun lastLoadedUrl(windowId: String): String? = lastLoadedUrls[windowId]

    @Synchronized
    fun markLoaded(windowId: String, url: String) {
        lastLoadedUrls[windowId] = url
    }

    @Synchronized
    fun closeWindow(windowId: String) {
        webViews.remove(windowId)?.let { webView ->
            detachFromParent(webView)
            runCatching {
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.clearHistory()
                webView.destroy()
            }
        }
        lastLoadedUrls.remove(windowId)
        _windows.value = _windows.value.filterNot { it.id == windowId }
        if (_vaultPrompt.value?.windowId == windowId) _vaultPrompt.value = null
    }

    /** Take Over / Stop: halt any in-flight load in every window. */
    @Synchronized
    fun stopAllLoading() {
        webViews.values.forEach { runCatching { it.stopLoading() } }
    }

    @Synchronized
    fun setVaultPrompt(prompt: VaultPrompt?) {
        if (prompt != null && dismissedPrompts.contains(promptKey(prompt))) return
        _vaultPrompt.value = prompt
    }

    @Synchronized
    fun dismissVaultPrompt() {
        _vaultPrompt.value?.let { dismissedPrompts.add(promptKey(it)) }
        _vaultPrompt.value = null
    }

    @Synchronized
    fun clearVaultPrompt() {
        _vaultPrompt.value = null
    }

    /** Leaving a domain re-arms its vault prompt for the next visit. */
    @Synchronized
    fun noteProbeDomain(windowId: String, domain: String) {
        if (lastProbeDomains[windowId] != domain) {
            dismissedPrompts.removeAll { it.startsWith("$windowId|") }
            lastProbeDomains[windowId] = domain
        }
    }

    private fun promptKey(prompt: VaultPrompt): String =
        "${prompt.windowId}|${prompt.domain}|${prompt.kind}"

    private fun destroyAllLocked() {
        webViews.values.forEach { webView ->
            detachFromParent(webView)
            runCatching {
                webView.stopLoading()
                webView.destroy()
            }
        }
        webViews.clear()
        lastLoadedUrls.clear()
        _vaultPrompt.value = null
    }
}
