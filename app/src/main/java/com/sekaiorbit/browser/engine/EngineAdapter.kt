package com.sekaiorbit.browser.engine

import android.content.Context
import android.view.View

/**
 * Engine boundary for the browser. All code outside `engine/` talks to the
 * web engine exclusively through this interface.
 */
interface EngineAdapter {
    /** Creates and returns the Android View that renders the active web session. */
    fun createView(context: Context): View

    /** Loads the given URL in the active session. */
    fun loadUrl(url: String)

    /** Releases session resources when the host is destroyed. */
    fun release()
}
