package com.sekaiorbit.browser.engine

import android.content.Context
import android.view.View
import kotlinx.coroutines.flow.StateFlow

data class EngineSessionState(
    val url: String = "",
    val title: String = "",
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isSecure: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isCrashed: Boolean = false
)

interface EngineAdapter {
    val state: StateFlow<EngineSessionState>

    fun initialize(context: Context)
    fun attachView(context: Context): View
    fun detachView()
    fun loadUrl(url: String)
    fun goBack()
    fun goForward()
    fun reload()
    fun stop()
    fun setDesktopMode(enabled: Boolean)
    fun trimMemory(level: Int)
    fun release()
}
