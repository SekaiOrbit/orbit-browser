package com.sekaiorbit.browser.browser

import com.sekaiorbit.browser.browser.delegates.addBackgroundPlaybackScript
import com.sekaiorbit.browser.browser.webview.ClintGecko
import com.sekaiorbit.browser.extensions.ClintExtensions
import com.sekaiorbit.browser.media.MediaPlaybackSettings
import com.sekaiorbit.browser.settings.datasaver.DataSaverSiteException
import com.sekaiorbit.browser.shortcuts.ShortcutOverrides
import java.lang.ref.WeakReference

internal object ShortcutRuntime {

    private var owner: WeakReference<MainActivity>? = null
    private var applied: ShortcutOverrides? = null
    private var appliedSite: String? = null

    fun activate(activity: MainActivity, overrides: ShortcutOverrides?, site: String?) {
        owner = WeakReference(activity)
        if (overrides == applied && site == appliedSite) return
        val previous = applied
        applied = overrides
        appliedSite = site
        val context = activity.applicationContext
        if (previous?.textZoom != overrides?.textZoom) {
            ClintGecko.fontSizeOverride = overrides?.textZoom
            ClintGecko.applyFontSize(context)
        }
        if (previous?.backgroundPlayback != overrides?.backgroundPlayback) {
            MediaPlaybackSettings.override = overrides?.backgroundPlayback
            activity.addBackgroundPlaybackScript()
        }
        DataSaverSiteException.setOverrideSite(site?.takeIf { overrides?.dataSaverOff == true })
        ClintExtensions.setShortcutDisabled(overrides?.disabledExtensions.orEmpty())
    }

    fun release(activity: MainActivity) {
        if (owner?.get() !== activity) return
        activate(activity, null, null)
        owner = null
    }
}
