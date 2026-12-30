package com.sekaiorbit.browser

import android.content.Context
import android.view.View
import com.sekaiorbit.browser.engine.AndroidPermissionRequest
import com.sekaiorbit.browser.engine.EngineAdapter
import com.sekaiorbit.browser.engine.EngineDownloadRequest
import com.sekaiorbit.browser.engine.EnginePromptRequest
import com.sekaiorbit.browser.engine.EngineSessionState
import com.sekaiorbit.browser.engine.FilePickerRequest
import com.sekaiorbit.browser.tabs.BrowserTab
import com.sekaiorbit.browser.tabs.TabRestoreHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class RecordingEngineAdapter : EngineAdapter {
    private val _state = MutableStateFlow(EngineSessionState())
    override val state: StateFlow<EngineSessionState> = _state
    override val activePrompt: StateFlow<EnginePromptRequest?> = MutableStateFlow(null)
    override val androidPermissionRequest: StateFlow<AndroidPermissionRequest?> = MutableStateFlow(null)
    override val filePickerRequest: StateFlow<FilePickerRequest?> = MutableStateFlow(null)
    override val downloadRequest: StateFlow<EngineDownloadRequest?> = MutableStateFlow(null)
    val loadedUrls = mutableListOf<String>()

    override fun initialize(context: Context) = Unit
    override fun attachView(context: Context): View = throw UnsupportedOperationException()
    override fun detachView() = Unit
    override fun loadUrl(url: String) {
        loadedUrls += url
        _state.value = _state.value.copy(url = url)
    }
    override fun goBack() = Unit
    override fun goForward() = Unit
    override fun reload() = Unit
    override fun stop() = Unit
    override fun setDesktopMode(enabled: Boolean) = Unit
    override fun setMuted(muted: Boolean) = Unit
    override fun findInPage(query: String, forward: Boolean) = Unit
    override fun clearFindMatches() = Unit
    override fun dismissDownloadRequest() = Unit
    override fun clearData() = Unit
    override fun trimMemory(level: Int) = Unit
    override fun release() = Unit
}

class TabRestoreHelperTest {
    @Test
    fun activeRestoredTabLoadsItsPendingUrlExactlyOnce() {
        val engine = RecordingEngineAdapter()
        val tab = BrowserTab(url = "https://example.com", pendingUrl = "https://example.com", engine = engine)

        val first = TabRestoreHelper.consumePendingUrl(tab)
        assertEquals("https://example.com", first)
        engine.loadUrl(requireNotNull(first))
        assertNull(tab.pendingUrl)
        assertEquals("https://example.com", tab.restorableUrl)
        assertNull(TabRestoreHelper.consumePendingUrl(tab))
        assertEquals(listOf("https://example.com"), engine.loadedUrls)
    }

    @Test
    fun emptyOrBlankPendingUrlsAreNotLoaded() {
        val engine = RecordingEngineAdapter()
        val blank = BrowserTab(pendingUrl = "   ", engine = engine)
        val home = BrowserTab(pendingUrl = "about:blank", engine = engine)
        val none = BrowserTab(engine = engine)

        assertNull(TabRestoreHelper.consumePendingUrl(blank))
        assertNull(TabRestoreHelper.consumePendingUrl(home))
        assertNull(TabRestoreHelper.consumePendingUrl(none))
        assertTrue(engine.loadedUrls.isEmpty())
    }
}
