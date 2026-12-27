package com.sekaiorbit.browser.engine

import android.content.Context
import android.view.View
import kotlinx.coroutines.flow.StateFlow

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
