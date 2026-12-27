package com.sekaiorbit.browser.engine

import android.content.Context
import android.graphics.Bitmap
import android.view.View
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EnginePageStateTest {

    @Test
    fun defaultState_hasExpectedInitialValues() {
        val state = EnginePageState()

        assertEquals("", state.currentUrl)
        assertEquals("", state.title)
        assertEquals(0, state.progress)
        assertFalse(state.isLoading)
        assertFalse(state.canGoBack)
        assertFalse(state.canGoForward)
        assertFalse(state.isFullScreen)
        assertFalse(state.isCrashed)
        assertNull(state.loadError)
        assertFalse(state.isSecure)
    }

    @Test
    fun stateTransitions_trackPageLoadLifecycle() {
        val mutableState = MutableStateFlow(EnginePageState())
        val stateFlow: StateFlow<EnginePageState> = mutableState.asStateFlow()

        // Page start
        mutableState.update {
            it.copy(currentUrl = "https://example.com", progress = 0, isLoading = true)
        }
        assertEquals("https://example.com", stateFlow.value.currentUrl)
        assertEquals(0, stateFlow.value.progress)
        assertTrue(stateFlow.value.isLoading)

        // Progress change
        mutableState.update { it.copy(progress = 45) }
        assertEquals(45, stateFlow.value.progress)
        assertTrue(stateFlow.value.isLoading)

        // Title change
        mutableState.update { it.copy(title = "Example Domain") }
        assertEquals("Example Domain", stateFlow.value.title)

        // Navigation capability updates
        mutableState.update { it.copy(canGoBack = true, canGoForward = true) }
        assertTrue(stateFlow.value.canGoBack)
        assertTrue(stateFlow.value.canGoForward)

        // Page stop (success)
        mutableState.update { it.copy(progress = 100, isLoading = false) }
        assertEquals(100, stateFlow.value.progress)
        assertFalse(stateFlow.value.isLoading)
        assertEquals("https://example.com", stateFlow.value.currentUrl)
        assertEquals("Example Domain", stateFlow.value.title)
        assertTrue(stateFlow.value.canGoBack)
        assertTrue(stateFlow.value.canGoForward)
    }

    @Test
    fun engineAdapter_exposesPageStateFlow() {
        val fakeAdapter: EngineAdapter = object : EngineAdapter {
            override val engineVersion: String = "test"

            private val _pageState = MutableStateFlow(EnginePageState())
            override val pageState: StateFlow<EnginePageState> = _pageState.asStateFlow()

            private val _tabsState = MutableStateFlow(EngineTabsState())
            override val tabsState: StateFlow<EngineTabsState> = _tabsState.asStateFlow()
            override val tabThumbnails: StateFlow<Map<String, Bitmap>> =
                MutableStateFlow<Map<String, Bitmap>>(emptyMap()).asStateFlow()
            override val mediaState: StateFlow<EngineMediaState> =
                MutableStateFlow(EngineMediaState()).asStateFlow()
            override val capturedMedia: StateFlow<List<EngineCapturedMedia>> =
                MutableStateFlow<List<EngineCapturedMedia>>(emptyList()).asStateFlow()

            override fun clearCapturedMedia() = Unit

            override fun setBackgroundPlaybackEnabled(enabled: Boolean) = Unit

            override fun mediaPlay() = Unit

            override fun mediaPause() = Unit

            override fun mediaStop() = Unit

            override fun captureActiveTabThumbnail() = Unit

            override val activePrompt: StateFlow<EnginePromptRequest?> =
                MutableStateFlow<EnginePromptRequest?>(null).asStateFlow()
            override val androidPermissionRequest: StateFlow<AndroidPermissionRequest?> =
                MutableStateFlow<AndroidPermissionRequest?>(null).asStateFlow()
            override val filePickerRequest: StateFlow<FilePickerRequest?> =
                MutableStateFlow<FilePickerRequest?>(null).asStateFlow()
            override val downloadRequest: StateFlow<EngineDownloadRequest?> =
                MutableStateFlow<EngineDownloadRequest?>(null).asStateFlow()
            override val contextMenuRequest: StateFlow<EngineContextMenuRequest?> =
                MutableStateFlow<EngineContextMenuRequest?>(null).asStateFlow()
            override val findResult: StateFlow<EngineFindResult?> =
                MutableStateFlow<EngineFindResult?>(null).asStateFlow()
            override val readerArticle: StateFlow<EngineReaderArticle?> =
                MutableStateFlow<EngineReaderArticle?>(null).asStateFlow()
            override val installedExtensions: StateFlow<List<EngineExtension>> =
                MutableStateFlow<List<EngineExtension>>(emptyList()).asStateFlow()
            override val extensionInstallPrompt: StateFlow<EngineExtensionInstallPrompt?> =
                MutableStateFlow<EngineExtensionInstallPrompt?>(null).asStateFlow()
            override val extensionActions: StateFlow<List<EngineExtensionAction>> =
                MutableStateFlow<List<EngineExtensionAction>>(emptyList()).asStateFlow()
            override val extensionPopupTitle: StateFlow<String?> =
                MutableStateFlow<String?>(null).asStateFlow()

            override fun extractReaderArticle() = Unit

            override fun clearReaderArticle() = Unit

            override fun refreshExtensions() = Unit

            override fun installExtension(uriOrUrl: String) = Unit

            override fun setExtensionEnabled(id: String, enabled: Boolean) = Unit

            override fun setExtensionPrivateAllowed(id: String, allowed: Boolean) = Unit

            override fun uninstallExtension(id: String) = Unit

            override fun openExtensionOptions(extensionId: String) = Unit

            override fun openExtensionPopup(extensionId: String) = Unit

            override fun closeExtensionPopup() = Unit

            override fun createExtensionPopupView(context: Context): View {
                throw UnsupportedOperationException("Not needed for state test")
            }

            override fun updateAllExtensions() = Unit

            override fun translateCurrentPage(fromLang: String, toLang: String) = Unit

            override fun restoreTranslatedPage() = Unit

            override fun createView(context: Context): View {
                throw UnsupportedOperationException("Not needed for state test")
            }

            override fun loadUrl(url: String) {
                _pageState.update {
                    it.copy(currentUrl = url, progress = 10, isLoading = true)
                }
            }

            override fun newTab(url: String, isPrivate: Boolean): String = "tab-1"

            override fun selectTab(tabId: String) = Unit

            override fun closeTab(tabId: String) = Unit

            override fun goBack() {
                _pageState.update { it.copy(canGoBack = false, canGoForward = true) }
            }

            override fun goForward() {
                _pageState.update { it.copy(canGoBack = true, canGoForward = false) }
            }

            override fun reload() {
                _pageState.update { it.copy(progress = 0, isLoading = true) }
            }

            override fun stop() {
                _pageState.update { it.copy(isLoading = false) }
            }

            override fun exitFullScreen() {
                _pageState.update { it.copy(isFullScreen = false) }
            }

            override fun clearDownloadRequest() = Unit

            override fun clearContextMenuRequest() = Unit

            override fun findInPage(query: String) = Unit

            override fun findNext() = Unit

            override fun findPrevious() = Unit

            override fun clearFindInPage() = Unit

            override fun applyPrivacySettings(httpsOnly: Boolean, trackerBlocking: Boolean) = Unit

            override fun applyAdvancedSettings(
                httpsOnly: Boolean,
                trackerBlocking: Boolean,
                javaScriptEnabled: Boolean,
                desktopMode: Boolean
            ) = Unit

            override fun applyAccessibilitySettings(
                automaticFontSize: Boolean,
                fontSizePercent: Int,
                forceZoom: Boolean
            ) = Unit

            override fun applyDataSaverSettings(
                dataSaver: Boolean,
                disableImages: Boolean,
                disableAutoplay: Boolean
            ) = Unit

            override fun applySitePermissionPolicy(policy: EngineSitePermissionPolicy) = Unit

            override fun applyEnginePrivacyPolicy(policy: EnginePrivacyPolicy) = Unit

            override fun setDomainBlocklist(enabled: Boolean, blockedDomains: Set<String>) = Unit

            override fun printCurrentPage(activityContext: Context) = Unit

            override fun clearBrowsingData() = Unit

            override fun onForeground() = Unit

            override fun onBackground() = Unit

            override fun onTrimMemory() = Unit

            override fun release() = Unit
        }

        assertEquals(EnginePageState(), fakeAdapter.pageState.value)

        fakeAdapter.loadUrl("https://mozilla.org")
        assertEquals("https://mozilla.org", fakeAdapter.pageState.value.currentUrl)
        assertEquals(10, fakeAdapter.pageState.value.progress)
        assertTrue(fakeAdapter.pageState.value.isLoading)

        fakeAdapter.goBack()
        assertFalse(fakeAdapter.pageState.value.canGoBack)
        assertTrue(fakeAdapter.pageState.value.canGoForward)

        fakeAdapter.goForward()
        assertTrue(fakeAdapter.pageState.value.canGoBack)
        assertFalse(fakeAdapter.pageState.value.canGoForward)

        fakeAdapter.reload()
        assertEquals(0, fakeAdapter.pageState.value.progress)
        assertTrue(fakeAdapter.pageState.value.isLoading)

        fakeAdapter.stop()
        assertFalse(fakeAdapter.pageState.value.isLoading)
    }

    @Test
    fun readerArticle_defaultsToNull_andHoldsExtractedParagraphs() {
        val article = EngineReaderArticle(
            url = "https://example.com/post",
            title = "Sample Article",
            byline = "Jane Doe",
            siteName = "Example",
            paragraphs = listOf("First paragraph.", "Second paragraph."),
        )
        assertEquals("Sample Article", article.title)
        assertEquals(2, article.paragraphs.size)
        assertNull(EngineReaderArticle().paragraphs.firstOrNull())
    }

    @Test
    fun enginePrivacyPolicy_defaultsAndOverrides() {
        val defaultPolicy = EnginePrivacyPolicy()
        assertTrue(defaultPolicy.trackerBlocking)
        assertTrue(defaultPolicy.fingerprintingProtection)
        assertTrue(defaultPolicy.globalPrivacyControl)
        assertTrue(defaultPolicy.webrtcLeakProtection)
        assertEquals(0, defaultPolicy.dohMode)
        assertEquals("", defaultPolicy.dohUri)

        val customPolicy = EnginePrivacyPolicy(
            trackerBlocking = false,
            fingerprintingProtection = false,
            globalPrivacyControl = false,
            webrtcLeakProtection = false,
            dohMode = 3,
            dohUri = "https://dns.example/dns-query",
        )
        assertFalse(customPolicy.trackerBlocking)
        assertFalse(customPolicy.fingerprintingProtection)
        assertFalse(customPolicy.globalPrivacyControl)
        assertFalse(customPolicy.webrtcLeakProtection)
        assertEquals(3, customPolicy.dohMode)
        assertEquals("https://dns.example/dns-query", customPolicy.dohUri)
    }

    @Test
    fun classifyCapturedMedia_recognizesVideoAudioStreamAndSubtitle() {
        assertEquals(
            CapturedMediaKind.VIDEO,
            classifyCapturedMedia("https://cdn.example.com/movie.mp4?token=123", ""),
        )
        assertEquals(
            CapturedMediaKind.VIDEO,
            classifyCapturedMedia("https://cdn.example.com/stream", "video/webm; codecs=vp9"),
        )
        assertEquals(
            CapturedMediaKind.STREAM,
            classifyCapturedMedia("https://cdn.example.com/live/master.m3u8?hd=1", ""),
        )
        assertEquals(
            CapturedMediaKind.STREAM,
            classifyCapturedMedia("https://cdn.example.com/dash/manifest.mpd", "application/dash+xml"),
        )
        assertEquals(
            CapturedMediaKind.AUDIO,
            classifyCapturedMedia("https://cdn.example.com/track.mp3", "audio/mpeg"),
        )
        assertEquals(
            CapturedMediaKind.SUBTITLE,
            classifyCapturedMedia("https://cdn.example.com/subs/en.vtt", "text/vtt"),
        )
        assertNull(classifyCapturedMedia("https://cdn.example.com/index.html", "text/html"))
    }

    @Test
    fun engineExtensionAction_defaultsAndFields() {
        val browserAction = EngineExtensionAction(
            extensionId = "ublock@example.org",
            title = "uBlock Origin",
        )
        assertEquals("ublock@example.org", browserAction.extensionId)
        assertEquals("uBlock Origin", browserAction.title)
        assertNull(browserAction.badgeText)
        assertFalse(browserAction.isPageAction)

        val pageAction = EngineExtensionAction(
            extensionId = "reader-helper@example.org",
            title = "Reader Helper",
            badgeText = "3",
            isPageAction = true,
        )
        assertEquals("3", pageAction.badgeText)
        assertTrue(pageAction.isPageAction)
    }
}
