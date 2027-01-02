package com.sekaiorbit.browser.browser

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.graphics.ColorUtils
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.customtheme.resolveThemeChrome
import com.sekaiorbit.browser.media.MediaPlaybackService
import com.sekaiorbit.browser.shortcuts.ShortcutIconRenderer
import com.sekaiorbit.browser.shortcuts.ShortcutStore
import com.sekaiorbit.browser.shortcuts.WebAppShortcut
import com.sekaiorbit.browser.ui.theme.AppearancePrefs
import com.sekaiorbit.browser.util.get

class WebAppActivity : MainActivity() {

    private var shortcutId: String? = null

    override val webAppShortcutId: String? get() = shortcutId

    override val isWebApp: Boolean get() = true

    override fun onCreate(savedInstanceState: Bundle?) {
        shortcutId = shortcutIdOf(intent)
        super.onCreate(savedInstanceState)
    }

    override fun onResume() {
        super.onResume()
        if (isFinishing) return
        val shortcut = shortcutId?.let { ShortcutStore.get(this, it) }
        if (shortcut?.opensAsApp != true) {
            finishAndRemoveTask()
            return
        }
        applyTaskDescription(shortcut)
    }

    override fun tabIntent(tabId: String): Intent =
        launchIntent(this, shortcutId.orEmpty()).putExtra(MediaPlaybackService.EXTRA_TAB_ID, tabId)

    @Suppress("DEPRECATION")
    private fun applyTaskDescription(shortcut: WebAppShortcut) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val chrome = resolveThemeChrome(this, prefs[AppearancePrefs.THEME], prefs[AppearancePrefs.ACCENT], prefs[AppearancePrefs.INTENSITY])
        val color = ColorUtils.setAlphaComponent(shortcut.themeColor ?: chrome.statusBar, 255)
        setTaskDescription(ActivityManager.TaskDescription(shortcut.name, ShortcutIconRenderer.render(this, shortcut).bitmap, color))
    }

    companion object {
        private const val SCHEME = "clint-webapp"

        fun launchIntent(context: Context, shortcutId: String): Intent =
            Intent(Intent.ACTION_VIEW, Uri.Builder().scheme(SCHEME).authority(shortcutId).build())
                .setClass(context, WebAppActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NEW_DOCUMENT)

        private fun shortcutIdOf(intent: Intent?): String? =
            intent?.data?.takeIf { it.scheme == SCHEME }?.authority
    }
}
