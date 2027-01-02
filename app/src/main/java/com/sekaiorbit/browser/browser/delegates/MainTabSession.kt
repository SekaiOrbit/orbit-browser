package com.sekaiorbit.browser.browser.delegates

import com.sekaiorbit.browser.parental.ParentalGateRequest
import com.sekaiorbit.browser.parental.ParentalControls
import com.sekaiorbit.browser.R
import com.sekaiorbit.browser.browser.BrowserHosts
import com.sekaiorbit.browser.browser.MainActivity
import com.sekaiorbit.browser.mediacapture.MediaCaptureStore
import com.sekaiorbit.browser.profiles.ProfileRepository
import com.sekaiorbit.browser.profiles.ProfileWiper
import com.sekaiorbit.browser.profiles.WebProfiles
import com.sekaiorbit.browser.tabs.BrowserTab
import com.sekaiorbit.browser.tabs.TabThumbnailCache
import com.sekaiorbit.browser.ui.FaviconCache

internal fun MainActivity.isIncognitoLocked(): Boolean =
    !uiState.isIncognito && ParentalControls.isProtected(this, ParentalControls.AREA_INCOGNITO)

internal fun MainActivity.withIncognitoAccess(incognito: Boolean, action: () -> Unit) {
    if (!incognito || !isIncognitoLocked()) {
        action()
        return
    }
    if (tabManager.activeTab?.webView?.parent !== webContainer) switchToTabMode(false)
    uiState.parentalGate = ParentalGateRequest(
        title = getString(R.string.parental_incognito_title),
        message = getString(R.string.parental_incognito_message),
        positiveLabel = getString(R.string.restore_action_continue),
        onConfirm = {
            updateIncognitoState(true)
            action()
        }
    )
}

internal fun MainActivity.activateTab(index: Int): Boolean {
    val tab = tabManager.tabs.getOrNull(index) ?: return false
    withIncognitoAccess(tab.isIncognito) {
        tabManager.switchTo(tabManager.indexOf(tab.id))
        attachActiveWebView()
    }
    return true
}

internal fun MainActivity.activateTab(tabId: String): Boolean = activateTab(tabManager.indexOf(tabId))

internal fun MainActivity.discardTab(tab: BrowserTab) = discardTabs(listOf(tab))

internal fun MainActivity.discardTabs(tabs: List<BrowserTab>) {
    val releasedProfiles = LinkedHashSet<String>()
    tabs.forEach { tab ->
        val index = tabManager.indexOf(tab.id)
        if (index == -1) return@forEach
        uiState.megaOffers.remove(tab.id)
        MediaCaptureStore.removeTab(tab.id)
        TabThumbnailCache.evict(this, tab.id)
        if (!tab.isIncognito) {
            FaviconCache.evict(this, tab.url)
            releasedProfiles.add(tab.profileId)
        }
        tabManager.closeTab(index)
    }
    releasedProfiles.forEach { wipeTemporaryIfUnused(it) }
}

private fun MainActivity.wipeTemporaryIfUnused(profileId: String) {
    if (profileId == WebProfiles.DEFAULT_ID) return
    if (BrowserHosts.usesProfile(profileId)) return
    if (ProfileRepository.get(this, profileId)?.temporary != true) return
    ProfileWiper.eraseData(this, profileId, keepDownloads = false)
}
