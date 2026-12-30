package com.sekaiorbit.browser.engine

import android.content.Context
import android.view.View
import android.webkit.URLUtil
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.blocker.WebsiteBlockerManager
import com.sekaiorbit.browser.browser.reader.ReaderArticle
import com.sekaiorbit.browser.extensions.OrbitExtension
import com.sekaiorbit.browser.mediacapture.CapturedMediaItem
import com.sekaiorbit.browser.mediacapture.MediaCaptureKind
import com.sekaiorbit.browser.privacy.DohProvider
import com.sekaiorbit.browser.privacy.PrivacyConfig
import com.sekaiorbit.browser.privacy.PrivacyPrefs
import com.sekaiorbit.browser.profiles.WebProfiles
import com.sekaiorbit.browser.util.UrlSafety
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.MediaSession
import org.mozilla.geckoview.StorageController
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController
import org.mozilla.geckoview.WebResponse

class GeckoEngineAdapter(
    private val isIncognito: Boolean = false,
    private val profileId: String = WebProfiles.DEFAULT_ID
) : EngineAdapter {
    private val _state = MutableStateFlow(
        EngineSessionState(
            isIncognito = isIncognito,
            profileId = profileId
        )
    )
    override val state: StateFlow<EngineSessionState> = _state.asStateFlow()

    private val promptQueue = ArrayDeque<EnginePromptRequest>()
    private val _activePrompt = MutableStateFlow<EnginePromptRequest?>(null)
    override val activePrompt: StateFlow<EnginePromptRequest?> = _activePrompt.asStateFlow()

    private val _androidPermissionRequest = MutableStateFlow<AndroidPermissionRequest?>(null)
    override val androidPermissionRequest: StateFlow<AndroidPermissionRequest?> = _androidPermissionRequest.asStateFlow()

    private val _filePickerRequest = MutableStateFlow<FilePickerRequest?>(null)
    override val filePickerRequest: StateFlow<FilePickerRequest?> = _filePickerRequest.asStateFlow()

    private val _downloadRequest = MutableStateFlow<EngineDownloadRequest?>(null)
    override val downloadRequest: StateFlow<EngineDownloadRequest?> = _downloadRequest.asStateFlow()

    private var appContext: Context? = null
    private var session: GeckoSession? = null
    private var view: GeckoView? = null
    private var mediaSession: MediaSession? = null
    private var isMuted = false

    override fun initialize(context: Context) {
        appContext = context.applicationContext
        ensureRuntime(context)
        if (session == null) {
            val runtime = requireNotNull(sharedRuntime)
            val contextId = WebProfiles.geckoContextId(profileId, isIncognito)
            val settings = GeckoSessionSettings.Builder()
                .usePrivateMode(isIncognito)
                .contextId(contextId)
                .build()
            val newSession = GeckoSession(settings)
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
        val target = if (url == "about:blank") url else UrlSafety.sanitizeLink(url) ?: return
        session?.loadUri(target)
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

    override fun setMuted(muted: Boolean) {
        isMuted = muted
        mediaSession?.muteAudio(muted)
        _state.update { current ->
            val nextAudio = when {
                current.audioState == TabAudioState.NONE -> TabAudioState.NONE
                muted -> TabAudioState.MUTED
                else -> TabAudioState.PLAYING
            }
            current.copy(audioState = nextAudio)
        }
    }

    override fun findInPage(query: String, forward: Boolean) {
        val flags = if (forward) 0 else GeckoSession.FINDER_FIND_BACKWARDS
        session?.finder?.find(query, flags)
    }

    override fun clearFindMatches() {
        session?.finder?.clear()
    }

    override fun dismissDownloadRequest() {
        _downloadRequest.value = null
    }

    override fun clearData() {
        val runtime = sharedRuntime ?: return
        val contextId = WebProfiles.geckoContextId(profileId, isIncognito)
        runtime.storageController.clearDataForSessionContext(contextId)
        if (isIncognito) {
            runtime.storageController.clearData(StorageController.ClearFlags.ALL_CACHES)
        }
    }

    override fun trimMemory(level: Int) = Unit

    override fun release() {
        promptQueue.clear()
        _activePrompt.value = null
        _androidPermissionRequest.value = null
        _filePickerRequest.value = null
        _downloadRequest.value = null
        detachView()
        session?.close()
        session = null
        mediaSession = null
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
                _state.update {
                    it.copy(isLoading = true, progress = 10, url = url, isCrashed = false, loadFailed = false)
                }
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                _state.update { it.copy(progress = progress) }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                _state.update {
                    it.copy(isLoading = false, progress = if (success) 100 else 0, loadFailed = !success)
                }
            }
        }

        geckoSession.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                _state.update { it.copy(title = title.orEmpty()) }
            }

            override fun onCrash(session: GeckoSession) {
                _state.update { it.copy(isCrashed = true, isLoading = false) }
                sharedRuntime?.let { runtime ->
                    runCatching { session.open(runtime) }
                }
            }

            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                try {
                    val safeUrl = UrlSafety.sanitizeLink(response.uri) ?: return
                    val mimeType = response.headers.entries
                        .firstOrNull { it.key.equals("content-type", ignoreCase = true) }?.value
                    val contentDisposition = response.headers.entries
                        .firstOrNull { it.key.equals("content-disposition", ignoreCase = true) }?.value
                    val fileName = URLUtil.guessFileName(safeUrl, contentDisposition, mimeType)
                    val isXpi = mimeType?.contains("application/x-xpinstall", ignoreCase = true) == true ||
                        safeUrl.substringBefore('?').endsWith(".xpi", ignoreCase = true) ||
                        fileName.endsWith(".xpi", ignoreCase = true)
                    if (isXpi && UrlSafety.isMozillaAddonUrl(safeUrl)) {
                        appContext?.let { installExtension(it, safeUrl) {} }
                    } else {
                        _downloadRequest.value = EngineDownloadRequest(
                            url = safeUrl,
                            fileName = fileName,
                            mimeType = mimeType
                        )
                    }
                } finally {
                    runCatching { response.body?.close() }
                }
            }
        }

        geckoSession.mediaSessionDelegate = object : MediaSession.Delegate {
            override fun onActivated(session: GeckoSession, mediaSession: MediaSession) {
                this@GeckoEngineAdapter.mediaSession = mediaSession
                if (isMuted) mediaSession.muteAudio(true)
            }

            override fun onPlay(session: GeckoSession, mediaSession: MediaSession) {
                this@GeckoEngineAdapter.mediaSession = mediaSession
                _state.update {
                    it.copy(audioState = if (isMuted) TabAudioState.MUTED else TabAudioState.PLAYING)
                }
            }

            override fun onPause(session: GeckoSession, mediaSession: MediaSession) {
                _state.update { it.copy(audioState = TabAudioState.NONE) }
            }

            override fun onStop(session: GeckoSession, mediaSession: MediaSession) {
                _state.update { it.copy(audioState = TabAudioState.NONE) }
            }

            override fun onDeactivated(session: GeckoSession, mediaSession: MediaSession) {
                if (this@GeckoEngineAdapter.mediaSession === mediaSession) {
                    this@GeckoEngineAdapter.mediaSession = null
                }
                _state.update { it.copy(audioState = TabAudioState.NONE) }
            }
        }

        geckoSession.permissionDelegate = createPermissionDelegate()
        geckoSession.promptDelegate = createPromptDelegate()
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
                if (perm.permission == GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE) {
                    return GeckoResult.fromValue(GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW)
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
                val ctx = appContext
                if (ctx == null) {
                    result.complete(prompt.dismiss())
                    return result
                }
                _filePickerRequest.value = FilePickerRequest(
                    mimeTypes = prompt.mimeTypes?.toList().orEmpty(),
                    allowMultiple = prompt.type == GeckoSession.PromptDelegate.FilePrompt.Type.MULTIPLE,
                    onFilesSelected = { uris ->
                        _filePickerRequest.value = null
                        if (uris.isEmpty()) {
                            result.complete(prompt.dismiss())
                        } else {
                            result.complete(prompt.confirm(ctx, uris.toTypedArray()))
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

    companion object : EngineRuntimeController {
        @Volatile
        private var sharedRuntime: GeckoRuntime? = null

        @Volatile
        private var corePort: WebExtension.Port? = null

        @Volatile
        private var activeBlockerManager: WebsiteBlockerManager? = null

        private val _capturedMedia = MutableStateFlow<List<CapturedMediaItem>>(emptyList())
        override val capturedMedia: StateFlow<List<CapturedMediaItem>> = _capturedMedia.asStateFlow()

        private val _contextHit = MutableStateFlow<ContextHit?>(null)
        override val contextHit: StateFlow<ContextHit?> = _contextHit.asStateFlow()

        private val _readerArticle = MutableStateFlow<ReaderArticle?>(null)
        override val readerArticle: StateFlow<ReaderArticle?> = _readerArticle.asStateFlow()

        private val _extensionInstallPrompt = MutableStateFlow<EngineExtensionInstallPrompt?>(null)
        override val extensionInstallPrompt: StateFlow<EngineExtensionInstallPrompt?> = _extensionInstallPrompt.asStateFlow()

        override fun clearCapturedMedia() {
            _capturedMedia.value = emptyList()
        }

        override fun dismissContextHit() {
            _contextHit.value = null
        }

        override fun requestReaderExtraction() {
            val port = corePort ?: return
            runCatching { port.postMessage(JSONObject().put("type", "extractReader")) }
        }

        override fun clearReaderArticle() {
            _readerArticle.value = null
        }

        override fun pushBlockerConfig(manager: WebsiteBlockerManager) {
            activeBlockerManager = manager
            val port = corePort ?: return
            val payload = JSONObject().apply {
                put("type", "blockerConfig")
                put("mode", manager.mode.value.key)
                put("blockedHosts", JSONArray(manager.snapshotBlockedHosts()))
                put("allowlistedHosts", JSONArray(manager.listAllowlisted()))
            }
            runCatching { port.postMessage(payload) }
        }

        fun ensureRuntime(context: Context): GeckoRuntime {
            sharedRuntime?.let { return it }
            synchronized(this) {
                sharedRuntime?.let { return it }
                val config = PrivacyPrefs.read(context.applicationContext)
                val prefs = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
                val settings = GeckoRuntimeSettings.Builder()
                    .javaScriptEnabled(prefs.getBoolean("javascript_enabled", true))
                    .aboutConfigEnabled(false)
                    .build()
                return GeckoRuntime.create(context.applicationContext, settings).also { rt ->
                    sharedRuntime = rt
                    applyPrivacyConfig(context.applicationContext, config)
                    rt.webExtensionController.promptDelegate = object : WebExtensionController.PromptDelegate {
                        override fun onInstallPromptRequest(
                            extension: WebExtension,
                            permissions: Array<out String>,
                            origins: Array<out String>,
                            dataCollectionPermissions: Array<out String>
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
                                        WebExtension.PermissionPromptResponse(true, allowPrivate, false)
                                    )
                                },
                                onCancel = {
                                    _extensionInstallPrompt.value = null
                                    result.complete(
                                        WebExtension.PermissionPromptResponse(false, false, false)
                                    )
                                }
                            )
                            return result
                        }
                    }
                    installCoreExtension(rt)
                }
            }
        }

        private fun installCoreExtension(rt: GeckoRuntime) {
            rt.webExtensionController
                .ensureBuiltIn("resource://android/assets/orbit-ext/", "orbit@orbit.browser")
                .accept { ext ->
                    ext?.setMessageDelegate(
                        object : WebExtension.MessageDelegate {
                            override fun onConnect(port: WebExtension.Port) {
                                corePort = port
                                port.setDelegate(object : WebExtension.PortDelegate {
                                    override fun onPortMessage(message: Any, port: WebExtension.Port) {
                                        val obj = message as? JSONObject ?: return
                                        when (obj.optString("type")) {
                                            "blockedRequest" -> {
                                                activeBlockerManager?.recordBlockedFromEngine(
                                                    obj.optString("host"),
                                                    obj.optString("url")
                                                )
                                            }
                                            "mediaDetected" -> {
                                                val url = UrlSafety.sanitizeLink(obj.optString("url")) ?: return
                                                val kind = runCatching {
                                                    MediaCaptureKind.valueOf(obj.optString("kind", "VIDEO"))
                                                }.getOrDefault(MediaCaptureKind.VIDEO)
                                                val item = CapturedMediaItem(
                                                    url = url,
                                                    title = obj.optString("title", url),
                                                    kind = kind
                                                )
                                                _capturedMedia.update { list ->
                                                    if (list.any { it.url == url }) list else listOf(item) + list
                                                }
                                            }
                                            "contextHit" -> {
                                                val link = UrlSafety.sanitizeLink(obj.optString("linkUrl")).orEmpty()
                                                val img = UrlSafety.sanitizeLink(obj.optString("imageUrl")).orEmpty()
                                                if (link.isNotEmpty() || img.isNotEmpty()) {
                                                    _contextHit.value = ContextHit(
                                                        linkUrl = link,
                                                        imageUrl = img,
                                                        title = obj.optString("title")
                                                    )
                                                }
                                            }
                                            "readerExtracted" -> {
                                                _readerArticle.value = ReaderArticle(
                                                    title = obj.optString("title"),
                                                    url = obj.optString("url"),
                                                    content = obj.optString("content")
                                                )
                                            }
                                        }
                                    }
                                })
                                activeBlockerManager?.let { pushBlockerConfig(it) }
                            }
                        },
                        "orbitCore"
                    )
                }
        }

        override fun applyPrivacyConfig(context: Context, config: PrivacyConfig) {
            val rt = sharedRuntime ?: return
            val s = rt.settings
            val prefs = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
            runCatching {
                s.javaScriptEnabled = prefs.getBoolean("javascript_enabled", true)
            }
            runCatching {
                val httpsOnly = prefs.getBoolean("https_only", true)
                s.allowInsecureConnections = if (httpsOnly) {
                    GeckoRuntimeSettings.HTTPS_ONLY
                } else {
                    GeckoRuntimeSettings.ALLOW_ALL
                }
            }
            runCatching {
                val etpLevel = when (prefs.getString("etp_level", "standard")) {
                    "off" -> ContentBlocking.EtpLevel.NONE
                    "strict" -> ContentBlocking.EtpLevel.STRICT
                    else -> ContentBlocking.EtpLevel.DEFAULT
                }
                s.contentBlocking.setEnhancedTrackingProtectionLevel(etpLevel)
                val antiTracking = if (config.fingerprintingProtection) {
                    ContentBlocking.AntiTracking.DEFAULT or
                        ContentBlocking.AntiTracking.STP or
                        ContentBlocking.AntiTracking.FINGERPRINTING
                } else {
                    ContentBlocking.AntiTracking.DEFAULT or ContentBlocking.AntiTracking.STP
                }
                s.contentBlocking.setAntiTracking(antiTracking)
            }
            runCatching {
                s::class.java.methods
                    .firstOrNull { it.name == "setGlobalPrivacyControlEnabled" || it.name == "setGlobalPrivacyControl" }
                    ?.invoke(s, config.globalPrivacyControl)
            }
            runCatching {
                val trrMethod = s.javaClass.getMethod("setTrustedRecursiveResolverMode", Int::class.javaPrimitiveType)
                trrMethod.invoke(s, config.dohProvider.trrMode)
            }
            val dohUri = when (config.dohProvider) {
                DohProvider.CUSTOM -> config.customDohUri.trim()
                else -> config.dohProvider.uri
            }
            if (dohUri.isNotEmpty()) {
                runCatching { s.trustedRecursiveResolverUri = dohUri }
            }
        }

        override fun clearDataByFlags(cookies: Boolean, cache: Boolean) {
            val rt = sharedRuntime ?: return
            var flags = 0L
            if (cookies) flags = flags or StorageController.ClearFlags.COOKIES or StorageController.ClearFlags.SITE_DATA
            if (cache) flags = flags or StorageController.ClearFlags.ALL_CACHES
            if (flags != 0L) {
                rt.storageController.clearData(flags)
            }
        }

        override fun listExtensions(context: Context, onResult: (List<OrbitExtension>) -> Unit) {
            val rt = ensureRuntime(context)
            rt.webExtensionController.list().accept(
                { list ->
                    val mapped = (list ?: emptyList()).map { ext ->
                        OrbitExtension(
                            id = ext.id,
                            name = ext.metaData.name ?: ext.id,
                            version = ext.metaData.version ?: "1.0",
                            enabled = ext.metaData.enabled,
                            optionsPageUrl = ext.metaData.optionsPageUrl,
                            isBuiltIn = ext.isBuiltIn
                        )
                    }
                    onResult(mapped)
                },
                { onResult(emptyList()) }
            )
        }

        override fun installExtension(context: Context, url: String, onResult: (Boolean) -> Unit) {
            if (!UrlSafety.isMozillaAddonUrl(url)) {
                onResult(false)
                return
            }
            val rt = ensureRuntime(context)
            rt.webExtensionController.install(url).accept(
                { onResult(true) },
                { onResult(false) }
            )
        }

        override fun setExtensionEnabled(context: Context, id: String, enabled: Boolean, onDone: () -> Unit) {
            val rt = ensureRuntime(context)
            rt.webExtensionController.list().accept(
                { list ->
                    val target = list?.firstOrNull { it.id == id }
                    if (target == null) {
                        onDone()
                    } else {
                        val op = if (enabled) {
                            rt.webExtensionController.enable(target, WebExtensionController.EnableSource.USER)
                        } else {
                            rt.webExtensionController.disable(target, WebExtensionController.EnableSource.USER)
                        }
                        op.accept({ onDone() }, { onDone() })
                    }
                },
                { onDone() }
            )
        }

        override fun uninstallExtension(context: Context, id: String, onDone: () -> Unit) {
            val rt = ensureRuntime(context)
            rt.webExtensionController.list().accept(
                { list ->
                    val target = list?.firstOrNull { it.id == id }
                    if (target == null) {
                        onDone()
                    } else {
                        rt.webExtensionController.uninstall(target).accept({ onDone() }, { onDone() })
                    }
                },
                { onDone() }
            )
        }
    }
}
