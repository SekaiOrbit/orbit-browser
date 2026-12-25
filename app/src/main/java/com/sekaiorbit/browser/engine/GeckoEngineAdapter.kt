package com.sekaiorbit.browser.engine

import android.content.Context
import android.view.View
import java.lang.ref.WeakReference
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

/**
 * GeckoView implementation of [EngineAdapter].
 * This package is the only place allowed to import `org.mozilla.geckoview.*`.
 */
class GeckoEngineAdapter(context: Context) : EngineAdapter {

    private class TabRecord(
        val id: String,
        val session: GeckoSession,
        var state: EnginePageState = EnginePageState()
    )

    private val runtime: GeckoRuntime = getOrCreateRuntime(context.applicationContext)
    private val tabs = mutableListOf<TabRecord>()
    private var activeTabId: String? = null
    private var attachedView: WeakReference<GeckoView>? = null

    private val _pageState = MutableStateFlow(EnginePageState())
    override val pageState: StateFlow<EnginePageState> = _pageState.asStateFlow()

    private val _tabsState = MutableStateFlow(EngineTabsState())
    override val tabsState: StateFlow<EngineTabsState> = _tabsState.asStateFlow()

    init {
        val initialTab = createTabRecord()
        tabs.add(initialTab)
        activeTabId = initialTab.id
        syncStates()
    }

    private fun createTabRecord(): TabRecord {
        val tabId = UUID.randomUUID().toString()
        val session = GeckoSession()

        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                updateTabState(tabId) {
                    it.copy(currentUrl = url, progress = 0, isLoading = true)
                }
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                updateTabState(tabId) {
                    it.copy(progress = progress.coerceIn(0, 100))
                }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                updateTabState(tabId) {
                    it.copy(
                        progress = if (success) 100 else it.progress,
                        isLoading = false
                    )
                }
            }
        }

        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                updateTabState(tabId) {
                    it.copy(title = title.orEmpty())
                }
            }
        }

        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                updateTabState(tabId) {
                    it.copy(canGoBack = canGoBack)
                }
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                updateTabState(tabId) {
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
                    updateTabState(tabId) {
                        it.copy(currentUrl = url)
                    }
                }
            }
        }

        return TabRecord(id = tabId, session = session)
    }

    private fun updateTabState(tabId: String, transform: (EnginePageState) -> EnginePageState) {
        val record = tabs.firstOrNull { it.id == tabId } ?: return
        record.state = transform(record.state)
        syncStates()
    }

    private fun syncStates() {
        val activeRecord = activeTabRecord()
        _tabsState.value = EngineTabsState(
            tabs = tabs.map { EngineTab(id = it.id, state = it.state) },
            activeTabId = activeTabId
        )
        _pageState.value = activeRecord?.state ?: EnginePageState()
    }

    private fun activeTabRecord(): TabRecord? {
        return tabs.firstOrNull { it.id == activeTabId }
    }

    private fun ensureSessionOpen(session: GeckoSession) {
        if (!session.isOpen) {
            session.open(runtime)
        }
    }

    private fun attachActiveSessionToView() {
        val view = attachedView?.get() ?: return
        val activeSession = activeTabRecord()?.session ?: return
        ensureSessionOpen(activeSession)
        view.setSession(activeSession)
    }

    override fun createView(context: Context): View {
        val view = GeckoView(context)
        attachedView = WeakReference(view)
        attachActiveSessionToView()
        return view
    }

    override fun loadUrl(url: String) {
        val activeSession = activeTabRecord()?.session ?: return
        ensureSessionOpen(activeSession)
        activeSession.loadUri(url)
    }

    override fun newTab(url: String): String {
        val record = createTabRecord()
        tabs.add(record)
        activeTabId = record.id
        syncStates()
        ensureSessionOpen(record.session)
        record.session.loadUri(url)
        attachActiveSessionToView()
        return record.id
    }

    override fun selectTab(tabId: String) {
        if (activeTabId == tabId || tabs.none { it.id == tabId }) {
            return
        }
        activeTabId = tabId
        syncStates()
        attachActiveSessionToView()
    }

    override fun closeTab(tabId: String) {
        val index = tabs.indexOfFirst { it.id == tabId }
        if (index < 0) return

        val removed = tabs.removeAt(index)
        if (removed.session.isOpen) {
            removed.session.close()
        }

        if (tabs.isEmpty()) {
            newTab()
            return
        }

        if (activeTabId == tabId) {
            val nextIndex = index.coerceAtMost(tabs.lastIndex)
            activeTabId = tabs[nextIndex].id
            syncStates()
            attachActiveSessionToView()
        } else {
            syncStates()
        }
    }

    override fun goBack() {
        activeTabRecord()?.session?.goBack()
    }

    override fun goForward() {
        activeTabRecord()?.session?.goForward()
    }

    override fun reload() {
        activeTabRecord()?.session?.reload()
    }

    override fun stop() {
        activeTabRecord()?.session?.stop()
    }

    override fun release() {
        tabs.forEach { record ->
            if (record.session.isOpen) {
                record.session.close()
            }
        }
        tabs.clear()
        activeTabId = null
        attachedView = null
        syncStates()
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
