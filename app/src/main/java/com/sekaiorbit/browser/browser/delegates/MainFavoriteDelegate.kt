package com.sekaiorbit.browser.browser.delegates

import android.graphics.Bitmap
import com.sekaiorbit.browser.R
import com.sekaiorbit.browser.browser.MainActivity
import com.sekaiorbit.browser.browser.home.HomeEditRequest
import com.sekaiorbit.browser.browser.home.HomeSiteTile
import com.sekaiorbit.browser.browser.home.HomeTileStore
import com.sekaiorbit.browser.browser.home.isClintHomeUrl
import com.sekaiorbit.browser.browser.home.newHomeTileId
import com.sekaiorbit.browser.browser.home.readHomepageLayout
import com.sekaiorbit.browser.browser.webview.ClintGecko
import com.sekaiorbit.browser.profiles.WebProfiles
import com.sekaiorbit.browser.ui.showClintSnackbar

internal fun MainActivity.openCreateFavorite() {
    val tab = tabManager.activeTab ?: return
    val url = tab.webView.url
    if (url.isNullOrEmpty() || isClintHomeUrl(url)) return
    val title = tab.title.trim().takeIf { it.isNotEmpty() && it != url }.orEmpty()
    uiState.favoriteRequest = HomeEditRequest(null, url, title)
}

internal fun MainActivity.saveFavorite(url: String, title: String, icon: Bitmap?) {
    val profileId = uiState.activeTabId?.let { WebProfiles.profileOfTab(it) } ?: WebProfiles.DEFAULT_ID
    val tileProfile = if (readHomepageLayout(this, prefs, profileId).separateTiles) profileId else null
    val appContext = applicationContext
    val site = HomeSiteTile(newHomeTileId(), url, title, icon != null)
    ClintGecko.io.execute {
        val tiles = HomeTileStore.load(appContext, tileProfile)
        HomeTileStore.saveAsync(appContext, tiles + site, icon?.let { site.id to it }, tileProfile) {
            if (!isFinishing && !isDestroyed) showClintSnackbar(message = getString(R.string.home_favorite_added))
        }
    }
}
