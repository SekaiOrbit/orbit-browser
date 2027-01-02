package com.sekaiorbit.browser.browser.delegates

import android.net.Uri
import android.widget.Toast
import com.sekaiorbit.browser.R
import com.sekaiorbit.browser.base.ClintActivity
import com.sekaiorbit.browser.browser.MainActivity
import com.sekaiorbit.browser.downloads.torrent.TorrentLinks
import com.sekaiorbit.browser.downloads.torrent.TorrentOrigin
import com.sekaiorbit.browser.downloads.torrent.showTorrentDialog
import com.sekaiorbit.browser.settings.downloads.DownloadSettingsKeys
import com.sekaiorbit.browser.ui.SnackbarHostActivity

internal fun <T> T.showTorrentDownload(
    origin: TorrentOrigin,
    onSaveFile: (() -> Unit)? = null
) where T : ClintActivity, T : DownloadFolderPickerHost, T : SnackbarHostActivity {
    showTorrentDialog(origin, onSaveFile = onSaveFile) { name, startPaused ->
        if (startPaused) showDownloadAddedSnackbar(name)
        else showDownloadStartedSnackbar(name, DownloadSettingsKeys.MODE_DEFAULT, null)
    }
}

internal fun <T> T.openMagnet(link: String) where T : ClintActivity, T : DownloadFolderPickerHost, T : SnackbarHostActivity {
    val magnet = TorrentLinks.findMagnet(link)
    if (magnet == null) {
        Toast.makeText(this, R.string.torrent_error_invalid_magnet, Toast.LENGTH_SHORT).show()
        return
    }
    showTorrentDownload(TorrentOrigin.Magnet(magnet))
}

internal fun MainActivity.opensAsMagnet(url: String): Boolean {
    if (!TorrentLinks.isMagnet(url)) return false
    if (TorrentLinks.opensInClint(this)) openMagnet(url) else openMagnetInOtherApp(url)
    return true
}

private fun MainActivity.openMagnetInOtherApp(link: String) {
    val webView = tabManager.activeTab?.webView ?: return
    webView.webViewClient?.handleCustomScheme(webView, Uri.parse(link.trim()))
}
