package com.sekaiorbit.browser.engine

import android.content.Context
import android.view.View
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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

    private val _pageState = MutableStateFlow(EnginePageState())
    override val pageState: StateFlow<EnginePageState> = _pageState.asStateFlow()

    init {
        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                _pageState.update {
                    it.copy(
                        currentUrl = url,
                        progress = 0,
                        isLoading = true
                    )
                }
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                _pageState.update {
                    it.copy(progress = progress.coerceIn(0, 100))
                }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                _pageState.update {
                    it.copy(
                        progress = if (success) 100 else it.progress,
                        isLoading = false
                    )
                }
            }
        }

        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                _pageState.update {
                    it.copy(title = title.orEmpty())
                }
            }
        }

        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                _pageState.update {
                    it.copy(canGoBack = canGoBack)
                }
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                _pageState.update {
                    it.copy(canGoForward = canGoForward)
                }
            }

            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: List<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                if (url != null) {
                    _pageState.update {
                        it.copy(currentUrl = url)
                    }
                }
            }
        }
    }

    private fun ensureSessionOpen() {
        if (!session.isOpen) {
            session.open(runtime)
        }
    }

    override fun createView(context: Context): View {
        ensureSessionOpen()
        val activeSession = session
        return GeckoView(context).apply {
            setSession(activeSession)
        }
    }

    override fun loadUrl(url: String) {
        ensureSessionOpen()
        session.loadUri(url)
    }

    override fun goBack() {
        session.goBack()
    }

    override fun goForward() {
        session.goForward()
    }

    override fun reload() {
        session.reload()
    }

    override fun stop() {
        session.stop()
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
