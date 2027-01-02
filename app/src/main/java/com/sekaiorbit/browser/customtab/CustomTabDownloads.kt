package com.sekaiorbit.browser.customtab

import android.Manifest
import android.os.Build
import android.webkit.JavascriptInterface
import android.widget.Toast
import com.sekaiorbit.browser.R
import com.sekaiorbit.browser.browser.delegates.blobDownloadScript
import com.sekaiorbit.browser.browser.delegates.handsOffToExternalDownloadManager
import com.sekaiorbit.browser.browser.delegates.mountLinkDownloadDialog
import com.sekaiorbit.browser.browser.delegates.showDownloadAddedSnackbar
import com.sekaiorbit.browser.browser.delegates.showDownloadDialogForBlob
import com.sekaiorbit.browser.browser.delegates.showDownloadStartedSnackbar
import com.sekaiorbit.browser.browser.delegates.showTorrentDownload
import com.sekaiorbit.browser.browser.webview.ClintDownloadListener
import com.sekaiorbit.browser.browser.webview.ClintGecko
import com.sekaiorbit.browser.browser.webview.ClintWebView
import com.sekaiorbit.browser.downloads.ClintDownloadManager
import com.sekaiorbit.browser.downloads.DownloadBlobStore
import com.sekaiorbit.browser.downloads.DownloadFilenameResolver
import com.sekaiorbit.browser.downloads.DownloadRequestSubmission
import com.sekaiorbit.browser.downloads.torrent.TorrentLinks
import com.sekaiorbit.browser.downloads.torrent.TorrentOrigin
import com.sekaiorbit.browser.profiles.WebProfiles

private class CustomTabBlobBridge(private val activity: CustomTabActivity) {

    @JavascriptInterface
    fun receiveBlob(base64: String, filename: String, mimeType: String) {
        ClintGecko.io.execute {
            val blob = DownloadBlobStore.fromBase64(activity.applicationContext, base64)
            activity.runOnUiThread {
                when {
                    blob == null -> Toast.makeText(activity, R.string.download_response_failed, Toast.LENGTH_SHORT).show()
                    activity.isFinishing || activity.isDestroyed ->
                        ClintDownloadManager.enqueueBlob(activity.applicationContext, blob, filename, mimeType)
                    else -> activity.showDownloadDialogForBlob(blob, filename, mimeType)
                }
            }
        }
    }

    @JavascriptInterface
    fun onError(error: String) {
        activity.runOnUiThread {
            Toast.makeText(activity, R.string.download_response_failed, Toast.LENGTH_SHORT).show()
        }
    }
}

internal fun CustomTabActivity.bindDownloads(view: ClintWebView) {
    view.addJavascriptInterface(CustomTabBlobBridge(this), "BlobDownloadBridge")
    view.downloadListener = ClintDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
        val mime = mimeType.orEmpty()
        val filename = DownloadFilenameResolver.resolve(url, contentDisposition, mime)
        if (url.startsWith("blob:")) {
            view.evaluateJavascript(blobDownloadScript(url, filename, mime), null)
            return@ClintDownloadListener
        }
        val referer = view.url.orEmpty()
        WebProfiles.cookieForAsync(view, url) { cookies ->
            requestDownload(url, filename, userAgent, referer, cookies)
        }
    }
}

private fun CustomTabActivity.requestDownload(
    url: String,
    filename: String,
    userAgent: String,
    referer: String,
    cookies: String,
    saveTorrentFile: Boolean = false
) {
    if (isFinishing || isDestroyed) return
    if (!saveTorrentFile && TorrentLinks.isTorrentFile(filename) && TorrentLinks.opensInClint(this)) {
        showTorrentDownload(TorrentOrigin.Link(url, userAgent, referer, cookies)) {
            requestDownload(url, filename, userAgent, referer, cookies, saveTorrentFile = true)
        }
        return
    }
    if (handsOffToExternalDownloadManager(url, filename, userAgent, referer, cookies)) return
    mountLinkDownloadDialog(url, filename, userAgent, referer, cookies, forceQuick = false) { submission, dismiss, _ ->
        enqueueWithStorageAccess {
            dismiss()
            enqueueDownload(url, userAgent, referer, cookies, submission)
        }
    }
}

private fun CustomTabActivity.enqueueWithStorageAccess(start: () -> Unit) {
    if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P || isSystemPermissionGranted(Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
        start()
        return
    }
    requestSystemPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) { granted -> if (granted) start() }
}

private fun CustomTabActivity.enqueueDownload(
    url: String,
    userAgent: String,
    referer: String,
    cookies: String,
    submission: DownloadRequestSubmission
) {
    ClintDownloadManager.enqueue(
        this, url, submission.filename, userAgent, referer, cookies,
        submission.retryEnabled, submission.unmeteredOnly, submission.splitParts, submission.multithreadingParts,
        submission.speedLimitBytesPerSec, submission.locationMode, submission.customLocationUri,
        if (submission.startPaused) 0L else submission.scheduledStartAtMillis,
        submission.categorizeEnabled, referer, submission.startPaused
    )
    if (submission.startPaused) showDownloadAddedSnackbar(submission.filename)
    else showDownloadStartedSnackbar(submission.filename, submission.locationMode, submission.customLocationUri)
}
