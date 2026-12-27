package com.sekaiorbit.browser.engine

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.print.PrintAttributes
import android.print.PrintManager
import android.view.View
import android.webkit.URLUtil
import com.sekaiorbit.browser.data.OrbitLogger
import com.sekaiorbit.browser.security.DomainBlocker
import com.sekaiorbit.browser.security.ExternalLinkValidator
import com.sekaiorbit.browser.security.OutgoingLinkDecision
import java.io.File
import java.lang.ref.WeakReference
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.GeckoViewPrintDocumentAdapter
import org.mozilla.geckoview.MediaSession
import org.mozilla.geckoview.StorageController
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController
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
        val isPrivate: Boolean = false,
        var state: EnginePageState = EnginePageState(isPrivate = isPrivate),
        var savedSessionState: GeckoSession.SessionState? = null,
        var readerPort: WebExtension.Port? = null
    )

    private val appContext: Context = context.applicationContext
    private val runtime: GeckoRuntime = getOrCreateRuntime(appContext)
    private val tabs = mutableListOf<TabRecord>()
    private var activeTabId: String? = null
    private var attachedView: WeakReference<GeckoView>? = null
    private var currentTrackerBlocking: Boolean = false
    private var currentJavaScriptEnabled: Boolean = true
    private var currentDesktopMode: Boolean = false
    @Volatile
    private var domainBlockerEnabled: Boolean = false
    @Volatile
    private var blockedDomains: Set<String> = emptySet()

    override val engineVersion: String = org.mozilla.geckoview.BuildConfig.MOZ_APP_VERSION

    private val _pageState = MutableStateFlow(EnginePageState())
    override val pageState: StateFlow<EnginePageState> = _pageState.asStateFlow()

    private val _tabsState = MutableStateFlow(EngineTabsState())
    override val tabsState: StateFlow<EngineTabsState> = _tabsState.asStateFlow()

    private val _tabThumbnails = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    override val tabThumbnails: StateFlow<Map<String, Bitmap>> = _tabThumbnails.asStateFlow()

    private val _mediaState = MutableStateFlow(EngineMediaState())
    override val mediaState: StateFlow<EngineMediaState> = _mediaState.asStateFlow()

    private val _capturedMedia = MutableStateFlow<List<EngineCapturedMedia>>(emptyList())
    override val capturedMedia: StateFlow<List<EngineCapturedMedia>> = _capturedMedia.asStateFlow()

    override fun clearCapturedMedia() {
        _capturedMedia.value = emptyList()
    }

    private var activeGeckoMediaSession: MediaSession? = null
    @Volatile
    private var backgroundPlaybackEnabled: Boolean = true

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

    private val _findResult = MutableStateFlow<EngineFindResult?>(null)
    override val findResult: StateFlow<EngineFindResult?> = _findResult.asStateFlow()

    private val _readerArticle = MutableStateFlow<EngineReaderArticle?>(null)
    override val readerArticle: StateFlow<EngineReaderArticle?> = _readerArticle.asStateFlow()

    private val _installedExtensions = MutableStateFlow<List<EngineExtension>>(emptyList())
    override val installedExtensions: StateFlow<List<EngineExtension>> =
        _installedExtensions.asStateFlow()

    private val _extensionInstallPrompt = MutableStateFlow<EngineExtensionInstallPrompt?>(null)
    override val extensionInstallPrompt: StateFlow<EngineExtensionInstallPrompt?> =
        _extensionInstallPrompt.asStateFlow()

    private val _extensionActions = MutableStateFlow<List<EngineExtensionAction>>(emptyList())
    override val extensionActions: StateFlow<List<EngineExtensionAction>> =
        _extensionActions.asStateFlow()

    private val _extensionPopupTitle = MutableStateFlow<String?>(null)
    override val extensionPopupTitle: StateFlow<String?> = _extensionPopupTitle.asStateFlow()

    private val loadedExtensions = mutableMapOf<String, WebExtension>()
    private val browserActions = mutableMapOf<String, WebExtension.Action>()
    private val extensionActionStates = mutableMapOf<String, EngineExtensionAction>()
    private var popupSession: GeckoSession? = null
    private var popupView: WeakReference<GeckoView>? = null
    private var readerExtension: WebExtension? = null
    private var saverPort: WebExtension.Port? = null
    @Volatile
    private var currentDisableImages: Boolean = false
    @Volatile
    private var currentDisableAutoplay: Boolean = false
    @Volatile
    private var currentSitePolicy: EngineSitePermissionPolicy = EngineSitePermissionPolicy()
    @Volatile
    private var currentWebrtcProtection: Boolean = true

    init {
        val initialTab = createTabRecord()
        tabs.add(initialTab)
        activeTabId = initialTab.id
        updateSessionActiveStates()
        syncStates()
        runtime.webExtensionController.promptDelegate =
            object : WebExtensionController.PromptDelegate {
                override fun onInstallPromptRequest(
                    extension: WebExtension,
                    permissions: Array<out String>,
                    origins: Array<out String>,
                    dataCollectionPermissions: Array<out String>,
                ): GeckoResult<WebExtension.PermissionPromptResponse> {
                    val result = GeckoResult<WebExtension.PermissionPromptResponse>()
                    _extensionInstallPrompt.value = EngineExtensionInstallPrompt(
                        id = extension.id,
                        name = extension.metaData?.name ?: extension.id,
                        permissions = permissions.toList(),
                        origins = origins.toList(),
                        onConfirm = { allowPrivate ->
                            _extensionInstallPrompt.value = null
                            result.complete(
                                WebExtension.PermissionPromptResponse(
                                    true,
                                    allowPrivate,
                                    false,
                                ),
                            )
                        },
                        onCancel = {
                            _extensionInstallPrompt.value = null
                            result.complete(
                                WebExtension.PermissionPromptResponse(
                                    false,
                                    false,
                                    false,
                                ),
                            )
                        },
                    )
                    return result
                }
            }
        runtime.webExtensionController
            .ensureBuiltIn("resource://android/assets/reader/", "reader@orbit.browser")
            .accept(
                { ext ->
                    if (ext != null) {
                        OrbitLogger.i("Engine", "Built-in extension loaded")
                        readerExtension = ext
                        tabs.forEach { attachReaderDelegate(it, ext) }
                        ext.setMessageDelegate(
                            object : WebExtension.MessageDelegate {
                                override fun onConnect(port: WebExtension.Port) {
                                    OrbitLogger.i("WebReq", "orbitSaver port connected")
                                    saverPort = port
                                    port.setDelegate(
                                        object : WebExtension.PortDelegate {
                                            override fun onPortMessage(
                                                message: Any,
                                                port: WebExtension.Port,
                                            ) {
                                                val obj = message as? JSONObject ?: return
                                                if (obj.optString("action") != "mediaCaptured") return
                                                val url = obj.optString("url").trim()
                                                if (url.isEmpty()) return
                                                val mimeType = obj.optString("mimeType").trim()
                                                val kind = classifyCapturedMedia(url, mimeType) ?: return
                                                val pageUrl = obj.optString("pageUrl").ifBlank {
                                                    _pageState.value.currentUrl
                                                }
                                                val title = obj.optString("title").ifBlank {
                                                    _pageState.value.title
                                                }
                                                val item = EngineCapturedMedia(
                                                    url = url,
                                                    pageUrl = pageUrl,
                                                    title = title,
                                                    mimeType = mimeType,
                                                    kind = kind,
                                                )
                                                _capturedMedia.update { current ->
                                                    val deduplicated = current.filterNot { it.url == url }
                                                    (listOf(item) + deduplicated).take(100)
                                                }
                                            }

                                            override fun onDisconnect(port: WebExtension.Port) {
                                                OrbitLogger.w("WebReq", "orbitSaver port disconnected")
                                                if (saverPort == port) {
                                                    saverPort = null
                                                }
                                            }
                                        },
                                    )
                                    port.postMessage(JSONObject().put("disableImages", currentDisableImages))
                                }
                            },
                            "orbitSaver",
                        )
                    } else {
                        OrbitLogger.e("Engine", "ensureBuiltIn reader@orbit.browser returned null")
                    }
                },
                { err ->
                    OrbitLogger.e("Engine", "Failed to load built-in extension", err)
                },
            )
        refreshExtensions()
    }

    private fun createTabRecord(isPrivate: Boolean = false): TabRecord {
        val tabId = UUID.randomUUID().toString()
        val sessionSettings = GeckoSessionSettings.Builder()
            .usePrivateMode(isPrivate)
            .build()
        val session = GeckoSession(sessionSettings).apply {
            applySessionSettings(this)
        }

        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                OrbitLogger.i("Nav", "PageStart: $url")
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
                OrbitLogger.i("Nav", "PageStop (success=$success)")
                updateTabState(tabId) {
                    it.copy(
                        progress = if (success) 100 else it.progress,
                        isLoading = false
                    )
                }
            }

            override fun onSecurityChange(
                session: GeckoSession,
                securityInfo: GeckoSession.ProgressDelegate.SecurityInformation
            ) {
                updateTabState(tabId) {
                    it.copy(isSecure = securityInfo.isSecure)
                }
            }

            override fun onSessionStateChange(
                session: GeckoSession,
                sessionState: GeckoSession.SessionState
            ) {
                tabs.firstOrNull { it.id == tabId }?.savedSessionState = sessionState
            }
        }

        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                updateTabState(tabId) {
                    it.copy(title = title.orEmpty())
                }
            }

            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                try {
                    val url = response.uri
                    if (url.isBlank() ||
                        (!url.startsWith("http://", ignoreCase = true) &&
                            !url.startsWith("https://", ignoreCase = true))
                    ) {
                        return
                    }
                    val mimeType = response.headers.entries
                        .firstOrNull { it.key.equals("content-type", ignoreCase = true) }?.value
                    val contentDisposition = response.headers.entries
                        .firstOrNull { it.key.equals("content-disposition", ignoreCase = true) }?.value
                    val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                    val isXpi = mimeType?.contains("application/x-xpinstall", ignoreCase = true) == true ||
                        url.substringBefore('?').endsWith(".xpi", ignoreCase = true) ||
                        fileName.endsWith(".xpi", ignoreCase = true)
                    if (isXpi) {
                        installExtension(url)
                    } else {
                        _downloadRequest.value = EngineDownloadRequest(
                            url = url,
                            fileName = fileName,
                            mimeType = mimeType
                        )
                    }
                } finally {
                    runCatching { response.body?.close() }
                }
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
                        if (domainBlockerEnabled && DomainBlocker.isUrlBlocked(request.uri, blockedDomains)) {
                            OrbitLogger.block("SiteBlocker", "main_frame | ${request.uri}")
                            updateTabState(tabId) {
                                it.copy(
                                    loadError = "Blocked by Website Blocker: ${Uri.parse(request.uri).host ?: request.uri}",
                                    isLoading = false,
                                )
                            }
                            return GeckoResult.fromValue(AllowOrDeny.DENY)
                        }
                        if (request.target == GeckoSession.NavigationDelegate.TARGET_WINDOW_NEW) {
                            val parentPrivate = tabs.firstOrNull { it.id == tabId }?.isPrivate == true
                            newTab(request.uri, isPrivate = parentPrivate)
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
                val formatted = formatLoadError(uri, error)
                OrbitLogger.e("Nav", "LoadError ($uri): $formatted [code=${error.code}, cat=${error.category}]")
                updateTabState(tabId) {
                    it.copy(
                        loadError = formatted,
                        isLoading = false
                    )
                }
                return null
            }
        }

        session.permissionDelegate = createPermissionDelegate()
        session.promptDelegate = createPromptDelegate()

        session.mediaSessionDelegate = object : MediaSession.Delegate {
            override fun onActivated(session: GeckoSession, mediaSession: MediaSession) {
                activeGeckoMediaSession = mediaSession
                val title = tabs.firstOrNull { it.id == tabId }?.state?.title.orEmpty()
                _mediaState.value = _mediaState.value.copy(
                    isActive = true,
                    title = _mediaState.value.title.ifBlank { title },
                )
            }

            override fun onDeactivated(session: GeckoSession, mediaSession: MediaSession) {
                if (activeGeckoMediaSession == mediaSession) {
                    activeGeckoMediaSession = null
                }
                _mediaState.value = EngineMediaState()
            }

            override fun onMetadata(
                session: GeckoSession,
                mediaSession: MediaSession,
                meta: MediaSession.Metadata,
            ) {
                activeGeckoMediaSession = mediaSession
                _mediaState.value = _mediaState.value.copy(
                    isActive = true,
                    title = meta.title.orEmpty().ifBlank {
                        tabs.firstOrNull { it.id == tabId }?.state?.title.orEmpty()
                    },
                    artist = meta.artist.orEmpty(),
                )
            }

            override fun onPlay(session: GeckoSession, mediaSession: MediaSession) {
                activeGeckoMediaSession = mediaSession
                val fallbackTitle = tabs.firstOrNull { it.id == tabId }?.state?.title.orEmpty()
                _mediaState.value = _mediaState.value.copy(
                    isActive = true,
                    isPlaying = true,
                    title = _mediaState.value.title.ifBlank { fallbackTitle },
                )
            }

            override fun onPause(session: GeckoSession, mediaSession: MediaSession) {
                _mediaState.value = _mediaState.value.copy(isPlaying = false)
            }

            override fun onStop(session: GeckoSession, mediaSession: MediaSession) {
                _mediaState.value = _mediaState.value.copy(isPlaying = false, isActive = false)
            }
        }

        val record = TabRecord(id = tabId, session = session, isPrivate = isPrivate)
        readerExtension?.let { attachReaderDelegate(record, it) }
        return record
    }

    private fun attachReaderDelegate(record: TabRecord, extension: WebExtension) {
        val portDelegate = object : WebExtension.PortDelegate {
            override fun onPortMessage(message: Any, port: WebExtension.Port) {
                val obj = message as? JSONObject ?: return
                val paragraphsArray = obj.optJSONArray("paragraphs")
                val paragraphs = buildList {
                    if (paragraphsArray != null) {
                        for (i in 0 until paragraphsArray.length()) {
                            val text = paragraphsArray.optString(i).trim()
                            if (text.isNotEmpty()) add(text)
                        }
                    }
                }
                _readerArticle.value = EngineReaderArticle(
                    url = obj.optString("url", record.state.currentUrl),
                    title = obj.optString("title", record.state.title),
                    byline = obj.optString("byline", ""),
                    siteName = obj.optString("siteName", ""),
                    paragraphs = paragraphs,
                )
            }

            override fun onDisconnect(port: WebExtension.Port) {
                if (record.readerPort == port) {
                    record.readerPort = null
                }
            }
        }
        record.session.webExtensionController.setMessageDelegate(
            extension,
            object : WebExtension.MessageDelegate {
                override fun onConnect(port: WebExtension.Port) {
                    record.readerPort = port
                    port.setDelegate(portDelegate)
                }
            },
            "orbitReader",
        )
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
                val policy = currentSitePolicy
                val immediateDecision = when (perm.permission) {
                    GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE,
                    GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE -> {
                        if (currentDisableAutoplay || !policy.allowSound) {
                            GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                        } else {
                            GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                        }
                    }
                    GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION -> when (policy.locationMode) {
                        "BLOCKED" -> GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                        "ALLOWED" -> GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                        else -> null
                    }
                    GeckoSession.PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION -> when (policy.notificationsMode) {
                        "BLOCKED" -> GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                        "ALLOWED" -> GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                        else -> null
                    }
                    GeckoSession.PermissionDelegate.PERMISSION_MEDIA_KEY_SYSTEM_ACCESS -> {
                        if (policy.allowProtectedContent) {
                            GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                        } else {
                            GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                        }
                    }
                    GeckoSession.PermissionDelegate.PERMISSION_PERSISTENT_STORAGE -> {
                        if (policy.allowOnDeviceSiteData) {
                            GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                        } else {
                            GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                        }
                    }
                    else -> null
                }
                if (immediateDecision != null) {
                    return GeckoResult.fromValue(immediateDecision)
                }
                val result = GeckoResult<Int>()
                val permissionLabel = when (perm.permission) {
                    GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION -> "Location"
                    GeckoSession.PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION -> "Notifications"
                    GeckoSession.PermissionDelegate.PERMISSION_MEDIA_KEY_SYSTEM_ACCESS -> "Protected Media"
                    GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE -> "Autoplay audio"
                    GeckoSession.PermissionDelegate.PERMISSION_PERSISTENT_STORAGE -> "Persistent storage"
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

            override fun onMediaPermissionRequest(
                session: GeckoSession,
                uri: String,
                video: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
                audio: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
                callback: GeckoSession.PermissionDelegate.MediaCallback
            ) {
                val hasVideo = !video.isNullOrEmpty()
                val hasAudio = !audio.isNullOrEmpty()
                val policy = currentSitePolicy
                val videoBlocked = hasVideo && policy.cameraMode == "BLOCKED"
                val audioBlocked = hasAudio && policy.microphoneMode == "BLOCKED"
                if (videoBlocked || audioBlocked) {
                    callback.reject()
                    return
                }
                val videoAllowed = !hasVideo || policy.cameraMode == "ALLOWED"
                val audioAllowed = !hasAudio || policy.microphoneMode == "ALLOWED"
                if (videoAllowed && audioAllowed) {
                    callback.grant(video?.firstOrNull(), audio?.firstOrNull())
                    return
                }
                val label = when {
                    hasVideo && hasAudio -> "Camera & Microphone"
                    hasVideo -> "Camera"
                    hasAudio -> "Microphone"
                    else -> "Media"
                }
                enqueuePrompt(
                    EnginePromptRequest.ContentPermission(
                        origin = uri,
                        permissionName = label,
                        onAllow = {
                            callback.grant(video?.firstOrNull(), audio?.firstOrNull())
                            advancePrompt()
                        },
                        onDeny = {
                            callback.reject()
                            advancePrompt()
                        }
                    )
                )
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
            tabs = tabs.map { EngineTab(id = it.id, state = it.state, isPrivate = it.isPrivate) },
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

    override fun newTab(url: String, isPrivate: Boolean): String {
        val record = createTabRecord(isPrivate = isPrivate)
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

        _tabThumbnails.value = _tabThumbnails.value - tabId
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
            attachActiveSessionToView()
            updateTabState(record.id) { it.copy(isCrashed = false, loadError = null) }
            val savedState = record.savedSessionState
            if (savedState != null) {
                record.session.restoreState(savedState)
            } else if (urlToReload.isNotBlank()) {
                record.session.loadUri(urlToReload)
            }
        } else {
            record.session.reload()
        }
    }

    private fun formatLoadError(uri: String?, error: WebRequestError): String {
        val target = uri ?: "this page"
        return when (error.code) {
            WebRequestError.ERROR_OFFLINE ->
                "You appear to be offline. Check your connection and try again."
            WebRequestError.ERROR_UNKNOWN_HOST ->
                "Couldn't find the server for $target."
            WebRequestError.ERROR_CONNECTION_REFUSED ->
                "The server refused the connection to $target."
            WebRequestError.ERROR_NET_TIMEOUT ->
                "The connection to $target timed out."
            WebRequestError.ERROR_HTTPS_ONLY ->
                "HTTPS-Only Mode blocked an insecure connection to $target."
            WebRequestError.ERROR_SECURITY_BAD_CERT ->
                "The security certificate for $target is not trusted."
            WebRequestError.ERROR_SAFEBROWSING_MALWARE_URI,
            WebRequestError.ERROR_SAFEBROWSING_PHISHING_URI,
            WebRequestError.ERROR_SAFEBROWSING_UNWANTED_URI,
            WebRequestError.ERROR_SAFEBROWSING_HARMFUL_URI ->
                "Blocked $target for your safety (Safe Browsing warning)."
            else ->
                "Unable to load $target (error ${error.code})."
        }
    }

    override fun stop() {
        activeTabRecord()?.session?.stop()
    }

    override fun exitFullScreen() {
        activeTabRecord()?.session?.exitFullScreen()
    }

    override fun captureActiveTabThumbnail() {
        val tabId = activeTabId ?: return
        val view = attachedView?.get() ?: return
        view.capturePixels().accept(
            { bmp ->
                if (bmp != null && bmp.width > 0 && bmp.height > 0) {
                    val targetW = 360
                    val targetH = (targetW.toFloat() * bmp.height / bmp.width).toInt().coerceIn(200, 640)
                    val scaled = Bitmap.createScaledBitmap(bmp, targetW, targetH, true)
                    _tabThumbnails.value = _tabThumbnails.value + (tabId to scaled)
                }
            },
            { /* ignore when compositor is not ready */ },
        )
    }

    override fun extractReaderArticle() {
        val tab = activeTabRecord() ?: return
        val port = tab.readerPort
        if (port != null) {
            port.postMessage(JSONObject().put("action", "extract"))
        } else {
            _readerArticle.value = EngineReaderArticle(
                url = tab.state.currentUrl,
                title = tab.state.title.ifBlank { tab.state.currentUrl },
                paragraphs = emptyList(),
            )
        }
    }

    override fun clearReaderArticle() {
        _readerArticle.value = null
    }

    override fun applyDataSaverSettings(
        dataSaver: Boolean,
        disableImages: Boolean,
        disableAutoplay: Boolean,
    ) {
        currentDisableImages = dataSaver || disableImages
        currentDisableAutoplay = dataSaver || disableAutoplay
        saverPort?.postMessage(JSONObject().put("disableImages", currentDisableImages))
    }

    override fun applySitePermissionPolicy(policy: EngineSitePermissionPolicy) {
        currentSitePolicy = policy
    }

    override fun applyEnginePrivacyPolicy(policy: EnginePrivacyPolicy) {
        currentTrackerBlocking = policy.trackerBlocking
        currentWebrtcProtection = policy.webrtcLeakProtection
        tabs.forEach { applySessionSettings(it.session) }

        runCatching {
            val etpLevel = if (policy.trackerBlocking) {
                ContentBlocking.EtpLevel.STRICT
            } else {
                ContentBlocking.EtpLevel.NONE
            }
            runtime.settings.contentBlocking.setEnhancedTrackingProtectionLevel(etpLevel)
            val antiTracking = if (policy.fingerprintingProtection) {
                ContentBlocking.AntiTracking.DEFAULT or
                    ContentBlocking.AntiTracking.STP or
                    ContentBlocking.AntiTracking.FINGERPRINTING
            } else {
                ContentBlocking.AntiTracking.DEFAULT or
                    ContentBlocking.AntiTracking.STP
            }
            runtime.settings.contentBlocking.setAntiTracking(antiTracking)
        }

        runCatching {
            runtime.settings::class.java.methods
                .firstOrNull { it.name == "setGlobalPrivacyControlEnabled" || it.name == "setGlobalPrivacyControl" }
                ?.invoke(runtime.settings, policy.globalPrivacyControl)
        }

        runCatching {
            val trrMode = when (policy.dohMode) {
                2 -> GeckoRuntimeSettings.TRR_MODE_FIRST
                3 -> GeckoRuntimeSettings.TRR_MODE_ONLY
                else -> GeckoRuntimeSettings.TRR_MODE_OFF
            }
            runtime.settings::class.java.methods
                .firstOrNull { it.name == "setTrustedRecursiveResolverMode" }
                ?.invoke(runtime.settings, trrMode)
            runtime.settings.trustedRecursiveResolverUri = policy.dohUri
        }

        OrbitLogger.i(
            "Privacy",
            "Applied engine privacy policy: trackerBlocking=${policy.trackerBlocking}, " +
                "fingerprinting=${policy.fingerprintingProtection}, " +
                "gpc=${policy.globalPrivacyControl}, " +
                "webrtc=$currentWebrtcProtection, " +
                "dohMode=${policy.dohMode}"
        )
    }

    private val extensionActionDelegate = object : WebExtension.ActionDelegate {
        override fun onBrowserAction(
            extension: WebExtension,
            session: GeckoSession?,
            action: WebExtension.Action,
        ) {
            if (extension.id == "reader@orbit.browser") return
            browserActions[extension.id] = action
            extensionActionStates[extension.id] = EngineExtensionAction(
                extensionId = extension.id,
                title = action.title?.takeIf { it.isNotBlank() }
                    ?: extension.metaData?.name
                    ?: extension.id,
                badgeText = action.badgeText?.takeIf { it.isNotBlank() },
                isPageAction = false,
            )
            _extensionActions.value = extensionActionStates.values.toList()
        }

        override fun onPageAction(
            extension: WebExtension,
            session: GeckoSession?,
            action: WebExtension.Action,
        ) {
            if (extension.id == "reader@orbit.browser") return
            if (extension.id in browserActions &&
                extensionActionStates[extension.id]?.isPageAction == false
            ) {
                return
            }
            browserActions[extension.id] = action
            extensionActionStates[extension.id] = EngineExtensionAction(
                extensionId = extension.id,
                title = action.title?.takeIf { it.isNotBlank() }
                    ?: extension.metaData?.name
                    ?: extension.id,
                badgeText = action.badgeText?.takeIf { it.isNotBlank() },
                isPageAction = true,
            )
            _extensionActions.value = extensionActionStates.values.toList()
        }

        override fun onTogglePopup(
            extension: WebExtension,
            action: WebExtension.Action,
        ): GeckoResult<GeckoSession> {
            closeExtensionPopup()
            val session = GeckoSession().apply {
                applySessionSettings(this)
                contentDelegate = object : GeckoSession.ContentDelegate {
                    override fun onCloseRequest(session: GeckoSession) {
                        closeExtensionPopup()
                    }
                }
            }
            ensureSessionOpen(session)
            popupSession = session
            popupView?.get()?.setSession(session)
            _extensionPopupTitle.value = action.title?.takeIf { it.isNotBlank() }
                ?: extension.metaData?.name
                ?: extension.id
            return GeckoResult.fromValue(session)
        }
    }

    override fun refreshExtensions() {
        runtime.webExtensionController.list().accept(
            { list ->
                val items = list.orEmpty().filter { it.id != "reader@orbit.browser" }
                loadedExtensions.clear()
                items.forEach { ext ->
                    loadedExtensions[ext.id] = ext
                    ext.setActionDelegate(extensionActionDelegate)
                }
                browserActions.keys.retainAll(loadedExtensions.keys)
                extensionActionStates.keys.retainAll(loadedExtensions.keys)
                _extensionActions.value = extensionActionStates.values.toList()
                _installedExtensions.value = items.map { ext ->
                    val meta = ext.metaData
                    EngineExtension(
                        id = ext.id,
                        name = meta?.name ?: ext.id,
                        version = meta?.version ?: "",
                        description = meta?.description ?: "",
                        enabled = meta?.enabled ?: true,
                        allowedInPrivateBrowsing = meta?.allowedInPrivateBrowsing ?: false,
                        optionsPageUrl = meta?.optionsPageUrl,
                    )
                }
            },
            { /* ignore list errors */ },
        )
    }

    override fun installExtension(uriOrUrl: String) {
        val targetUri = if (uriOrUrl.startsWith("content://", ignoreCase = true)) {
            runCatching {
                val parsed = Uri.parse(uriOrUrl)
                val tempFile = File(appContext.cacheDir, "orbit-ext-${System.currentTimeMillis()}.xpi")
                appContext.contentResolver.openInputStream(parsed)?.use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output) }
                }
                Uri.fromFile(tempFile).toString()
            }.getOrNull() ?: return
        } else {
            uriOrUrl
        }
        runtime.webExtensionController.install(targetUri).accept(
            { refreshExtensions() },
            { /* user cancelled or install failed */ },
        )
    }

    override fun setExtensionEnabled(id: String, enabled: Boolean) {
        val ext = loadedExtensions[id] ?: return
        val result = if (enabled) {
            runtime.webExtensionController.enable(ext, WebExtensionController.EnableSource.USER)
        } else {
            runtime.webExtensionController.disable(ext, WebExtensionController.EnableSource.USER)
        }
        result.accept({ refreshExtensions() }, { refreshExtensions() })
    }

    override fun setExtensionPrivateAllowed(id: String, allowed: Boolean) {
        val ext = loadedExtensions[id] ?: return
        runtime.webExtensionController.setAllowedInPrivateBrowsing(ext, allowed)
            .accept({ refreshExtensions() }, { refreshExtensions() })
    }

    override fun uninstallExtension(id: String) {
        val ext = loadedExtensions[id] ?: return
        runtime.webExtensionController.uninstall(ext)
            .accept({ refreshExtensions() }, { refreshExtensions() })
    }

    override fun openExtensionOptions(extensionId: String) {
        val url = loadedExtensions[extensionId]?.metaData?.optionsPageUrl ?: return
        newTab(url)
    }

    override fun openExtensionPopup(extensionId: String) {
        val action = browserActions[extensionId]
        if (action != null) {
            action.click()
        } else {
            openExtensionOptions(extensionId)
        }
    }

    override fun closeExtensionPopup() {
        popupSession?.let { session ->
            if (session.isOpen) {
                session.close()
            }
        }
        popupSession = null
        _extensionPopupTitle.value = null
    }

    override fun createExtensionPopupView(context: Context): View {
        val view = GeckoView(context)
        popupView = WeakReference(view)
        popupSession?.let { session ->
            ensureSessionOpen(session)
            view.setSession(session)
        }
        return view
    }

    override fun updateAllExtensions() {
        loadedExtensions.values.toList().forEach { ext ->
            runtime.webExtensionController.update(ext)
                .accept({ refreshExtensions() }, { /* ignore update errors */ })
        }
    }

    override fun translateCurrentPage(fromLang: String, toLang: String) {
        val session = activeTabRecord()?.session ?: return
        session.sessionTranslation?.translate(fromLang, toLang, null)
    }

    override fun restoreTranslatedPage() {
        val session = activeTabRecord()?.session ?: return
        session.sessionTranslation?.restoreOriginalPage()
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

    override fun findInPage(query: String) {
        val session = activeTabRecord()?.session ?: return
        if (query.isEmpty()) {
            session.finder.clear()
            _findResult.value = null
            return
        }
        session.finder.find(query, 0).accept(
            { result ->
                _findResult.value = if (result != null) {
                    EngineFindResult(
                        current = result.current,
                        total = result.total,
                        found = result.found
                    )
                } else {
                    null
                }
            },
            { _findResult.value = EngineFindResult(current = 0, total = 0, found = false) }
        )
    }

    override fun findNext() {
        val session = activeTabRecord()?.session ?: return
        session.finder.find(null, GeckoSession.FINDER_FIND_FORWARD).accept(
            { result ->
                if (result != null) {
                    _findResult.value = EngineFindResult(
                        current = result.current,
                        total = result.total,
                        found = result.found
                    )
                }
            },
            {}
        )
    }

    override fun findPrevious() {
        val session = activeTabRecord()?.session ?: return
        session.finder.find(null, GeckoSession.FINDER_FIND_BACKWARDS).accept(
            { result ->
                if (result != null) {
                    _findResult.value = EngineFindResult(
                        current = result.current,
                        total = result.total,
                        found = result.found
                    )
                }
            },
            {}
        )
    }

    override fun clearFindInPage() {
        activeTabRecord()?.session?.finder?.clear()
        _findResult.value = null
    }

    override fun applyAccessibilitySettings(
        automaticFontSize: Boolean,
        fontSizePercent: Int,
        forceZoom: Boolean,
    ) {
        runtime.settings.automaticFontSizeAdjustment = automaticFontSize
        if (!automaticFontSize) {
            runtime.settings.fontSizeFactor = (fontSizePercent.coerceIn(50, 200) / 100f)
        }
        runtime.settings.forceUserScalableEnabled = forceZoom
    }

    private fun applySessionSettings(session: GeckoSession) {
        session.settings.useTrackingProtection = currentTrackerBlocking
        session.settings.allowJavascript = currentJavaScriptEnabled
        session.settings.userAgentMode = if (currentDesktopMode) {
            GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
        } else {
            GeckoSessionSettings.USER_AGENT_MODE_MOBILE
        }
        session.settings.viewportMode = if (currentDesktopMode) {
            GeckoSessionSettings.VIEWPORT_MODE_DESKTOP
        } else {
            GeckoSessionSettings.VIEWPORT_MODE_MOBILE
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

    override fun setDomainBlocklist(enabled: Boolean, blockedDomains: Set<String>) {
        this.domainBlockerEnabled = enabled
        this.blockedDomains = blockedDomains
    }

    override fun printCurrentPage(activityContext: Context) {
        val active = activeTabRecord() ?: return
        val title = active.state.title.ifBlank { "Orbit Browser Page" }
        active.session.saveAsPdf().accept(
            { pdfInputStream ->
                if (pdfInputStream != null) {
                    val printManager = activityContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    val adapter = GeckoViewPrintDocumentAdapter(pdfInputStream, activityContext, null)
                    printManager?.print(
                        title,
                        adapter,
                        PrintAttributes.Builder().build()
                    )
                }
            },
            { /* Ignore PDF errors gracefully */ }
        )
    }

    override fun clearBrowsingData() {
        runtime.storageController.clearData(StorageController.ClearFlags.ALL)
    }

    override fun setBackgroundPlaybackEnabled(enabled: Boolean) {
        backgroundPlaybackEnabled = enabled
    }

    override fun mediaPlay() {
        activeGeckoMediaSession?.play()
    }

    override fun mediaPause() {
        activeGeckoMediaSession?.pause()
    }

    override fun mediaStop() {
        activeGeckoMediaSession?.stop()
        _mediaState.value = EngineMediaState()
    }

    override fun onForeground() {
        activeTabRecord()?.session?.setActive(true)
    }

    override fun onBackground() {
        tabs.forEach { record ->
            val keepMediaAlive = backgroundPlaybackEnabled &&
                record.id == activeTabId &&
                (_mediaState.value.isPlaying || _mediaState.value.isActive)
            if (!keepMediaAlive) {
                record.session.setActive(false)
            }
        }
    }

    override fun onTrimMemory() {
        runtime.storageController.clearData(StorageController.ClearFlags.IMAGE_CACHE)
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
        closeExtensionPopup()
        popupView = null
        promptQueue.clear()
        _activePrompt.value = null
        _androidPermissionRequest.value = null
        _filePickerRequest.value = null
        _downloadRequest.value = null
        _contextMenuRequest.value = null
        _readerArticle.value = null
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
                        .extensionsWebAPIEnabled(true)
                        .build()
                    GeckoRuntime.create(appContext, runtimeSettings).also { sharedRuntime = it }
                }
            }
        }
    }
}

private val STREAM_EXTENSIONS = listOf(".m3u8", ".mpd")
private val SUBTITLE_EXTENSIONS = listOf(".vtt", ".srt", ".ass")
private val VIDEO_EXTENSIONS = listOf(".mp4", ".webm", ".mkv", ".m4v", ".mov")
private val AUDIO_EXTENSIONS = listOf(".mp3", ".m4a", ".aac", ".ogg", ".opus", ".flac")

/**
 * Classifies a captured URL and optional MIME type into a [CapturedMediaKind],
 * or returns `null` if the resource is not a recognized media, stream, or subtitle.
 */
fun classifyCapturedMedia(url: String, mimeType: String = ""): CapturedMediaKind? {
    val cleanUrl = url.substringBefore('?').substringBefore('#').trim().lowercase()
    val mime = mimeType.substringBefore(';').trim().lowercase()
    if (cleanUrl.isEmpty() && mime.isEmpty()) return null

    if (STREAM_EXTENSIONS.any { cleanUrl.endsWith(it) } ||
        mime.contains("mpegurl") ||
        mime.contains("dash+xml")
    ) {
        return CapturedMediaKind.STREAM
    }
    if (SUBTITLE_EXTENSIONS.any { cleanUrl.endsWith(it) } || mime == "text/vtt") {
        return CapturedMediaKind.SUBTITLE
    }
    if (VIDEO_EXTENSIONS.any { cleanUrl.endsWith(it) } || mime.startsWith("video/")) {
        return CapturedMediaKind.VIDEO
    }
    if (AUDIO_EXTENSIONS.any { cleanUrl.endsWith(it) } || mime.startsWith("audio/")) {
        return CapturedMediaKind.AUDIO
    }
    return null
}
