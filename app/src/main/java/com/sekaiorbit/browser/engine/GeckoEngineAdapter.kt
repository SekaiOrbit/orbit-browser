package com.sekaiorbit.browser.engine

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.View
import android.webkit.URLUtil
import com.sekaiorbit.browser.security.ExternalLinkValidator
import com.sekaiorbit.browser.security.OutgoingLinkDecision
import java.lang.ref.WeakReference
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.StorageController
import org.mozilla.geckoview.WebRequestError
import org.mozilla.geckoview.WebResponse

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

    private val appContext: Context = context.applicationContext
    private val runtime: GeckoRuntime = getOrCreateRuntime(appContext)
    private val tabs = mutableListOf<TabRecord>()
    private var activeTabId: String? = null
    private var attachedView: WeakReference<GeckoView>? = null
    private var currentTrackerBlocking: Boolean = true
    private var currentJavaScriptEnabled: Boolean = true
    private var currentDesktopMode: Boolean = false

    override val engineVersion: String = org.mozilla.geckoview.BuildConfig.MOZ_APP_VERSION

    private val _pageState = MutableStateFlow(EnginePageState())
    override val pageState: StateFlow<EnginePageState> = _pageState.asStateFlow()

    private val _tabsState = MutableStateFlow(EngineTabsState())
    override val tabsState: StateFlow<EngineTabsState> = _tabsState.asStateFlow()

    private val _activePrompt = MutableStateFlow<EnginePromptRequest?>(null)
    override val activePrompt: StateFlow<EnginePromptRequest?> = _activePrompt.asStateFlow()
    private val promptQueue = ArrayDeque<EnginePromptRequest>()

    private val _androidPermissionRequest = MutableStateFlow<AndroidPermissionRequest?>(null)
    override val androidPermissionRequest: StateFlow<AndroidPermissionRequest?> =
        _androidPermissionRequest.asStateFlow()

    private val _filePickerRequest = MutableStateFlow<FilePickerRequest?>(null)
    override val filePickerRequest: StateFlow<FilePickerRequest?> = _filePickerRequest.asStateFlow()

    private val _downloadRequest = MutableStateFlow<EngineDownloadRequest?>(null)
    override val downloadRequest: StateFlow<EngineDownloadRequest?> = _downloadRequest.asStateFlow()

    private val _contextMenuRequest = MutableStateFlow<EngineContextMenuRequest?>(null)
    override val contextMenuRequest: StateFlow<EngineContextMenuRequest?> =
        _contextMenuRequest.asStateFlow()

    init {
        val initialTab = createTabRecord()
        tabs.add(initialTab)
        activeTabId = initialTab.id
        updateSessionActiveStates()
        syncStates()
    }

    private fun createTabRecord(): TabRecord {
        val tabId = UUID.randomUUID().toString()
        val session = GeckoSession().apply {
            applySessionSettings(this)
        }

        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                updateTabState(tabId) {
                    it.copy(
                        currentUrl = url,
                        progress = 0,
                        isLoading = true,
                        isCrashed = false,
                        loadError = null
                    )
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

            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                val url = response.uri
                if (url.isBlank() ||
                    (!url.startsWith("http://", ignoreCase = true) &&
                        !url.startsWith("https://", ignoreCase = true))
                ) {
                    return
                }
                val mimeType = response.headers["Content-Type"]
                val contentDisposition = response.headers["Content-Disposition"]
                val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                _downloadRequest.value = EngineDownloadRequest(
                    url = url,
                    fileName = fileName,
                    mimeType = mimeType
                )
            }

            override fun onContextMenu(
                session: GeckoSession,
                screenX: Int,
                screenY: Int,
                element: GeckoSession.ContentDelegate.ContextElement
            ) {
                if (element.linkUri != null || element.srcUri != null) {
                    _contextMenuRequest.value = EngineContextMenuRequest(
                        linkUrl = element.linkUri,
                        imageUrl = element.srcUri,
                        title = (element.title ?: element.linkText ?: element.altText).orEmpty()
                    )
                }
            }

            override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) {
                updateTabState(tabId) {
                    it.copy(isFullScreen = fullScreen)
                }
            }

            override fun onCloseRequest(session: GeckoSession) {
                closeTab(tabId)
            }

            override fun onCrash(session: GeckoSession) {
                updateTabState(tabId) {
                    it.copy(isCrashed = true, isLoading = false)
                }
            }

            override fun onKill(session: GeckoSession) {
                updateTabState(tabId) {
                    it.copy(isCrashed = true, isLoading = false)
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

            override fun onLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): GeckoResult<AllowOrDeny> {
                return when (ExternalLinkValidator.classifyOutgoingUri(request.uri, request.hasUserGesture)) {
                    OutgoingLinkDecision.ALLOW_IN_ENGINE -> {
                        if (request.target == GeckoSession.NavigationDelegate.TARGET_WINDOW_NEW) {
                            newTab(request.uri)
                            GeckoResult.fromValue(AllowOrDeny.DENY)
                        } else {
                            GeckoResult.fromValue(AllowOrDeny.ALLOW)
                        }
                    }

                    OutgoingLinkDecision.BLOCK -> {
                        GeckoResult.fromValue(AllowOrDeny.DENY)
                    }

                    OutgoingLinkDecision.ASK_EXTERNAL_APP -> {
                        enqueuePrompt(
                            EnginePromptRequest.Confirm(
                                title = "Open external app?",
                                message = request.uri,
                                onConfirm = {
                                    advancePrompt()
                                    launchExternalUri(request.uri)
                                },
                                onCancel = {
                                    advancePrompt()
                                }
                            )
                        )
                        GeckoResult.fromValue(AllowOrDeny.DENY)
                    }
                }
            }

            override fun onLoadError(
                session: GeckoSession,
                uri: String?,
                error: WebRequestError
            ): GeckoResult<String>? {
                updateTabState(tabId) {
                    it.copy(
                        loadError = "Unable to load ${uri ?: "page"} (code ${error.code})",
                        isLoading = false
                    )
                }
                return null
            }
        }

        session.permissionDelegate = createPermissionDelegate()
        session.promptDelegate = createPromptDelegate()

        return TabRecord(id = tabId, session = session)
    }

    private fun createPermissionDelegate(): GeckoSession.PermissionDelegate {
        return object : GeckoSession.PermissionDelegate {
            override fun onAndroidPermissionsRequest(
                session: GeckoSession,
                permissions: Array<out String>?,
                callback: GeckoSession.PermissionDelegate.Callback
            ) {
                val requested = permissions?.toList().orEmpty()
                if (requested.isEmpty()) {
                    callback.reject()
                    return
                }
                _androidPermissionRequest.value = AndroidPermissionRequest(
                    permissions = requested,
                    onResult = { granted ->
                        if (granted) callback.grant() else callback.reject()
                        _androidPermissionRequest.value = null
                    }
                )
            }

            override fun onContentPermissionRequest(
                session: GeckoSession,
                perm: GeckoSession.PermissionDelegate.ContentPermission
            ): GeckoResult<Int> {
                val result = GeckoResult<Int>()
                val permissionLabel = when (perm.permission) {
                    GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION -> "Location"
                    GeckoSession.PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION -> "Notifications"
                    GeckoSession.PermissionDelegate.PERMISSION_MEDIA_KEY_SYSTEM_ACCESS -> "Protected Media"
                    else -> "Permission"
                }
                enqueuePrompt(
                    EnginePromptRequest.ContentPermission(
                        origin = perm.uri.orEmpty(),
                        permissionName = permissionLabel,
                        onAllow = {
                            advancePrompt()
                            result.complete(GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW)
                        },
                        onDeny = {
                            advancePrompt()
                            result.complete(GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY)
                        }
                    )
                )
                return result
            }
        }
    }

    private fun createPromptDelegate(): GeckoSession.PromptDelegate {
        return object : GeckoSession.PromptDelegate {
            override fun onAlertPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.AlertPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                enqueuePrompt(
                    EnginePromptRequest.Alert(
                        title = prompt.title.orEmpty(),
                        message = prompt.message.orEmpty(),
                        onDismiss = {
                            advancePrompt()
                            result.complete(prompt.dismiss())
                        }
                    )
                )
                return result
            }

            override fun onButtonPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.ButtonPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                enqueuePrompt(
                    EnginePromptRequest.Confirm(
                        title = prompt.title.orEmpty(),
                        message = prompt.message.orEmpty(),
                        onConfirm = {
                            advancePrompt()
                            result.complete(
                                prompt.confirm(GeckoSession.PromptDelegate.ButtonPrompt.Type.POSITIVE)
                            )
                        },
                        onCancel = {
                            advancePrompt()
                            result.complete(prompt.dismiss())
                        }
                    )
                )
                return result
            }

            override fun onTextPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.TextPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                enqueuePrompt(
                    EnginePromptRequest.TextInput(
                        title = prompt.title.orEmpty(),
                        message = prompt.message.orEmpty(),
                        defaultValue = prompt.defaultValue.orEmpty(),
                        onSubmit = { text ->
                            advancePrompt()
                            result.complete(prompt.confirm(text))
                        },
                        onCancel = {
                            advancePrompt()
                            result.complete(prompt.dismiss())
                        }
                    )
                )
                return result
            }

            override fun onFilePrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.FilePrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                _filePickerRequest.value = FilePickerRequest(
                    mimeTypes = prompt.mimeTypes?.toList().orEmpty(),
                    allowMultiple = prompt.type == GeckoSession.PromptDelegate.FilePrompt.Type.MULTIPLE,
                    onFilesSelected = { uris ->
                        _filePickerRequest.value = null
                        if (uris.isEmpty()) {
                            result.complete(prompt.dismiss())
                        } else {
                            result.complete(prompt.confirm(appContext, uris.toTypedArray()))
                        }
                    },
                    onCancel = {
                        _filePickerRequest.value = null
                        result.complete(prompt.dismiss())
                    }
                )
                return result
            }
        }
    }

    private fun enqueuePrompt(request: EnginePromptRequest) {
        promptQueue.addLast(request)
        if (_activePrompt.value == null) {
            _activePrompt.value = promptQueue.removeFirstOrNull()
        }
    }

    private fun advancePrompt() {
        _activePrompt.value = promptQueue.removeFirstOrNull()
    }

    private fun updateSessionActiveStates() {
        tabs.forEach { it.session.setActive(it.id == activeTabId) }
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
        updateSessionActiveStates()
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
        updateSessionActiveStates()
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
            updateSessionActiveStates()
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
        val record = activeTabRecord() ?: return
        if (record.state.isCrashed) {
            val urlToReload = record.state.currentUrl
            ensureSessionOpen(record.session)
            updateTabState(record.id) { it.copy(isCrashed = false, loadError = null) }
            if (urlToReload.isNotBlank()) {
                record.session.loadUri(urlToReload)
            }
        } else {
            record.session.reload()
        }
    }

    override fun stop() {
        activeTabRecord()?.session?.stop()
    }

    override fun exitFullScreen() {
        activeTabRecord()?.session?.exitFullScreen()
    }

    private fun launchExternalUri(uri: String) {
        val isIntentUri = uri.startsWith("intent:", ignoreCase = true)
        val intent = if (isIntentUri) {
            runCatching {
                Intent.parseUri(uri, Intent.URI_INTENT_SCHEME).apply {
                    selector = null
                    removeFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                }
            }.getOrNull() ?: return
        } else {
            Intent(Intent.ACTION_VIEW, Uri.parse(uri))
        }

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            intent.addFlags(Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER)
        }

        try {
            appContext.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            if (isIntentUri) {
                val fallback = ExternalLinkValidator.validateExternalUri(
                    intent.getStringExtra("browser_fallback_url")
                )
                if (fallback != null) {
                    loadUrl(fallback)
                }
            }
        } catch (_: Exception) {
            // Ignore unlaunchable external intents
        }
    }

    override fun clearDownloadRequest() {
        _downloadRequest.value = null
    }

    override fun clearContextMenuRequest() {
        _contextMenuRequest.value = null
    }

    private fun applySessionSettings(session: GeckoSession) {
        session.settings.useTrackingProtection = currentTrackerBlocking
        session.settings.allowJavascript = currentJavaScriptEnabled
        session.settings.userAgentMode = if (currentDesktopMode) {
            GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
        } else {
            GeckoSessionSettings.USER_AGENT_MODE_MOBILE
        }
    }

    override fun applyPrivacySettings(httpsOnly: Boolean, trackerBlocking: Boolean) {
        applyAdvancedSettings(
            httpsOnly = httpsOnly,
            trackerBlocking = trackerBlocking,
            javaScriptEnabled = currentJavaScriptEnabled,
            desktopMode = currentDesktopMode
        )
    }

    override fun applyAdvancedSettings(
        httpsOnly: Boolean,
        trackerBlocking: Boolean,
        javaScriptEnabled: Boolean,
        desktopMode: Boolean
    ) {
        currentTrackerBlocking = trackerBlocking
        currentJavaScriptEnabled = javaScriptEnabled
        currentDesktopMode = desktopMode
        runtime.settings.allowInsecureConnections = if (httpsOnly) {
            GeckoRuntimeSettings.HTTPS_ONLY
        } else {
            GeckoRuntimeSettings.ALLOW_ALL
        }
        tabs.forEach { applySessionSettings(it.session) }
    }

    override fun clearBrowsingData() {
        runtime.storageController.clearData(StorageController.ClearFlags.ALL)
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
        promptQueue.clear()
        _activePrompt.value = null
        _androidPermissionRequest.value = null
        _filePickerRequest.value = null
        _downloadRequest.value = null
        _contextMenuRequest.value = null
        syncStates()
    }

    companion object {
        @Volatile
        private var sharedRuntime: GeckoRuntime? = null

        private fun getOrCreateRuntime(appContext: Context): GeckoRuntime {
            return sharedRuntime ?: synchronized(this) {
                sharedRuntime ?: run {
                    val contentBlockingSettings = ContentBlocking.Settings.Builder()
                        .antiTracking(ContentBlocking.AntiTracking.DEFAULT or ContentBlocking.AntiTracking.STP)
                        .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS)
                        .enhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.STRICT)
                        .safeBrowsing(ContentBlocking.SafeBrowsing.DEFAULT)
                        .build()
                    val runtimeSettings = GeckoRuntimeSettings.Builder()
                        .contentBlocking(contentBlockingSettings)
                        .build()
                    GeckoRuntime.create(appContext, runtimeSettings).also { sharedRuntime = it }
                }
            }
        }
    }
}
