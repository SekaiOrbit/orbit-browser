package com.sekaiorbit.browser.browser.delegates

import android.net.Uri
import com.sekaiorbit.browser.R
import com.sekaiorbit.browser.browser.MainActivity
import com.sekaiorbit.browser.browser.dialogs.SavePageRequest
import com.sekaiorbit.browser.browser.webview.ClintWebView
import com.sekaiorbit.browser.downloads.DownloadFileHelper
import com.sekaiorbit.browser.downloads.ResponseDownloads
import com.sekaiorbit.browser.ui.showClintSnackbar
import java.io.InputStream

internal fun MainActivity.openSavePage() {
    val webView = tabManager.activeTab?.webView ?: return
    uiState.savePageRequest = SavePageRequest(
        onPdf = { savePageAsPdf(webView) },
        onWebPage = { savePageAsWebPage(webView) }
    )
}

private fun MainActivity.savePageAsPdf(webView: ClintWebView) {
    val filename = savePageFilename(webView, "pdf")
    showClintSnackbar(getString(R.string.download_page_preparing))
    webView.savePdf { finishSavePage(it, filename, "application/pdf") }
}

private fun MainActivity.savePageAsWebPage(webView: ClintWebView) {
    val filename = savePageFilename(webView, "html")
    showClintSnackbar(getString(R.string.download_page_preparing))
    webView.querySnapshot { html ->
        finishSavePage(html?.takeIf { it.isNotEmpty() }?.byteInputStream(), filename, "text/html")
    }
}

private fun MainActivity.finishSavePage(stream: InputStream?, filename: String, mime: String) {
    when {
        stream == null -> showClintSnackbar(getString(R.string.download_page_failed))
        else -> ResponseDownloads.saveStream(this, stream, filename, mime)
    }
}

private fun savePageFilename(webView: ClintWebView, extension: String): String {
    val title = webView.title?.trim().orEmpty().ifEmpty { Uri.parse(webView.url.orEmpty()).host.orEmpty() }
    val name = DownloadFileHelper.sanitizeFileName(title.replace('/', '-').replace('\\', '-'))
    return "${name.take(100)}.$extension"
}
