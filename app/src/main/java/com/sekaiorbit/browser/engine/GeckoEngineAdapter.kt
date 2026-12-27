package com.sekaiorbit.browser.engine

import android.content.Context
import android.view.View
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView

class GeckoEngineAdapter : EngineAdapter {
    private val _state = MutableStateFlow(EngineSessionState())
    override val state: StateFlow<EngineSessionState> = _state.asStateFlow()

    private var session: GeckoSession? = null
    private var view: GeckoView? = null

    override fun initialize(context: Context) {
        ensureRuntime(context)
        if (session == null) {
            val runtime = requireNotNull(sharedRuntime)
            val newSession = GeckoSession(GeckoSessionSettings.Builder().build())
            attachDelegates(newSession)
            newSession.open(runtime)
            session = newSession
        }
    }

    override fun attachView(context: Context): View {
        initialize(context)
        val geckoView = view ?: GeckoView(context).also { view = it }
        val activeSession = requireNotNull(session)
        if (geckoView.session !== activeSession) {
            geckoView.setSession(activeSession)
        }
        return geckoView
    }

    override fun detachView() {
        view?.releaseSession()
        view = null
    }

    override fun loadUrl(url: String) {
        session?.loadUri(url)
    }

    override fun goBack() {
        session?.goBack()
    }

    override fun goForward() {
        session?.goForward()
    }

    override fun reload() {
        session?.reload()
    }

    override fun stop() {
        session?.stop()
    }

    override fun setDesktopMode(enabled: Boolean) {
        session?.settings?.userAgentMode = if (enabled) {
            GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
        } else {
            GeckoSessionSettings.USER_AGENT_MODE_MOBILE
        }
        _state.update { it.copy(isDesktopMode = enabled) }
        session?.reload()
    }

    override fun trimMemory(level: Int) {
        // GeckoRuntime handles memory pressure internally when registered; hook reserved for future listeners.
    }

    override fun release() {
        detachView()
        session?.close()
        session = null
    }

    private fun attachDelegates(geckoSession: GeckoSession) {
        geckoSession.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                val safeUrl = url.orEmpty()
                _state.update {
                    it.copy(
                        url = safeUrl,
                        isSecure = safeUrl.startsWith("https://", ignoreCase = true)
                    )
                }
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                _state.update { it.copy(canGoBack = canGoBack) }
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                _state.update { it.copy(canGoForward = canGoForward) }
            }
        }

        geckoSession.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                _state.update { it.copy(isLoading = true, progress = 10, url = url, isCrashed = false) }
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                _state.update { it.copy(progress = progress) }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                _state.update { it.copy(isLoading = false, progress = if (success) 100 else 0) }
            }
        }

        geckoSession.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                _state.update { it.copy(title = title.orEmpty()) }
            }

            override fun onCrash(session: GeckoSession) {
                _state.update { it.copy(isCrashed = true, isLoading = false) }
            }
        }
    }

    companion object {
        @Volatile
        private var sharedRuntime: GeckoRuntime? = null

        fun ensureRuntime(context: Context): GeckoRuntime {
            sharedRuntime?.let { return it }
            synchronized(this) {
                sharedRuntime?.let { return it }
                val settings = GeckoRuntimeSettings.Builder()
                    .javaScriptEnabled(true)
                    .aboutConfigEnabled(false)
                    .build()
                return GeckoRuntime.create(context.applicationContext, settings).also {
                    sharedRuntime = it
                }
            }
        }
    }
}
