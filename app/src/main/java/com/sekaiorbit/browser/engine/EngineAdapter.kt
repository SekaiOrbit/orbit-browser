package com.sekaiorbit.browser.engine

import android.content.Context
import android.view.View
import com.sekaiorbit.browser.blocker.WebsiteBlockerManager
import com.sekaiorbit.browser.browser.reader.ReaderArticle
import com.sekaiorbit.browser.extensions.OrbitExtension
import com.sekaiorbit.browser.mediacapture.CapturedMediaItem
import com.sekaiorbit.browser.privacy.PrivacyConfig
import kotlinx.coroutines.flow.StateFlow

data class ContextHit(
    val linkUrl: String = "",
    val imageUrl: String = "",
    val title: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

enum class TabAudioState {
    NONE,
    PLAYING,
    MUTED
}

data class EngineSessionState(
    val url: String = "",
    val title: String = "",
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isSecure: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isCrashed: Boolean = false,
    val loadFailed: Boolean = false,
    val audioState: TabAudioState = TabAudioState.NONE,
    val isIncognito: Boolean = false,
    val profileId: String = "default"
)

interface EngineAdapter {
    val state: StateFlow<EngineSessionState>
    val currentUrl: String get() = state.value.url
    val audioState: TabAudioState get() = state.value.audioState

    fun initialize(context: Context)
    fun attachView(context: Context): View
    fun detachView()
    fun loadUrl(url: String)
    fun goBack()
    fun goForward()
    fun reload()
    fun stop()
    fun setDesktopMode(enabled: Boolean)
    fun setMuted(muted: Boolean)
    fun findInPage(query: String, forward: Boolean = true)
    fun clearFindMatches()
    fun clearData()
    fun trimMemory(level: Int)
    fun release()
}

interface EngineRuntimeController {
    val capturedMedia: StateFlow<List<CapturedMediaItem>>
    val contextHit: StateFlow<ContextHit?>
    val readerArticle: StateFlow<ReaderArticle?>
    fun clearCapturedMedia()
    fun dismissContextHit()
    fun requestReaderExtraction()
    fun clearReaderArticle()
    fun pushBlockerConfig(manager: WebsiteBlockerManager)
    fun applyPrivacyConfig(context: Context, config: PrivacyConfig)
    fun listExtensions(context: Context, onResult: (List<OrbitExtension>) -> Unit)
    fun installExtension(context: Context, url: String, onResult: (Boolean) -> Unit)
    fun setExtensionEnabled(context: Context, id: String, enabled: Boolean, onDone: () -> Unit)
    fun uninstallExtension(context: Context, id: String, onDone: () -> Unit)
}
