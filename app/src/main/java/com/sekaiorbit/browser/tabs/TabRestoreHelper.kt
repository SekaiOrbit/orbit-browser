package com.sekaiorbit.browser.tabs

/**
 * Resolves the URL a restored tab still needs to load.
 *
 * TabSessionManager restores tabs with [BrowserTab.pendingUrl] instead of opening
 * a Gecko session immediately. Only the active tab is attached to a view, so its
 * pending URL must be consumed on Activity creation (for example after rotation);
 * background tabs consume theirs when selected.
 */
object TabRestoreHelper {
    fun pendingUrlFor(tab: BrowserTab): String? {
        val url = tab.pendingUrl?.trim().orEmpty()
        return url.takeIf { it.isNotEmpty() && it != "about:blank" }
    }

    fun consumePendingUrl(tab: BrowserTab): String? {
        val url = pendingUrlFor(tab) ?: return null
        tab.pendingUrl = null
        return url
    }
}
