package com.sekaiorbit.browser.engine

import android.content.Context
import android.view.View
import kotlinx.coroutines.flow.StateFlow

/**
 * Snapshot of the active page's loading and metadata state exposed by [EngineAdapter].
 */
data class EnginePageState(
    val currentUrl: String = "",
    val title: String = "",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false
)

/**
 * Engine boundary for the browser. All code outside `engine/` talks to the
 * web engine exclusively through this interface.
 */
interface EngineAdapter {
    /** Observable state of the active page (URL, title, progress, loading status). */
    val pageState: StateFlow<EnginePageState>

    /** Creates and returns the Android View that renders the active web session. */
    fun createView(context: Context): View

    /** Loads the given URL in the active session. */
    fun loadUrl(url: String)

    /** Navigates back in session history if possible. */
    fun goBack()

    /** Navigates forward in session history if possible. */
    fun goForward()

    /** Reloads the current page. */
    fun reload()

    /** Stops the current page load. */
    fun stop()

    /** Releases session resources when the host is destroyed. */
    fun release()
}
