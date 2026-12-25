package com.sekaiorbit.browser.engine

import android.content.Context
import android.view.View
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

/**
 * GeckoView implementation of [EngineAdapter].
 * This package is the only place allowed to import `org.mozilla.geckoview.*`.
 */
class GeckoEngineAdapter(context: Context) : EngineAdapter {

    private val runtime: GeckoRuntime = getOrCreateRuntime(context.applicationContext)
    private val session: GeckoSession = GeckoSession()

    override fun createView(context: Context): View {
        val activeSession = session
        if (!activeSession.isOpen) {
            activeSession.open(runtime)
        }
        return GeckoView(context).apply {
            setSession(activeSession)
        }
    }

    override fun loadUrl(url: String) {
        session.loadUri(url)
    }

    override fun release() {
        if (session.isOpen) {
            session.close()
        }
    }

    companion object {
        @Volatile
        private var sharedRuntime: GeckoRuntime? = null

        private fun getOrCreateRuntime(appContext: Context): GeckoRuntime {
            return sharedRuntime ?: synchronized(this) {
                sharedRuntime ?: GeckoRuntime.create(appContext).also { sharedRuntime = it }
            }
        }
    }
}
