package com.sekaiorbit.browser.engine

import android.content.Context
import android.net.Uri
import android.view.View
import com.sekaiorbit.browser.blocker.WebsiteBlockerManager
import com.sekaiorbit.browser.browser.reader.ReaderArticle
import com.sekaiorbit.browser.extensions.OrbitExtension
import com.sekaiorbit.browser.mediacapture.CapturedMediaItem
import com.sekaiorbit.browser.privacy.PrivacyConfig
import kotlinx.coroutines.flow.StateFlow

data class ContextHit(
    val linkUrl: String = "",
    val imageUrl: String = "",
    val title: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

enum class TabAudioState {
    NONE,
    PLAYING,
    MUTED
}

data class EngineSessionState(
    val url: String = "",
    val title: String = "",
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isSecure: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isCrashed: Boolean = false,
    val loadFailed: Boolean = false,
    val audioState: TabAudioState = TabAudioState.NONE,
    val isIncognito: Boolean = false,
    val profileId: String = "default"
)

sealed interface EnginePromptRequest {
    data class Alert(
        val title: String,
        val message: String,
        val onDismiss: () -> Unit
    ) : EnginePromptRequest

    data class Confirm(
        val title: String,
        val message: String,
        val onConfirm: () -> Unit,
        val onCancel: () -> Unit
    ) : EnginePromptRequest

    data class TextInput(
        val title: String,
        val message: String,
        val defaultValue: String,
        val onSubmit: (String) -> Unit,
        val onCancel: () -> Unit
    ) : EnginePromptRequest

    data class ContentPermission(
        val origin: String,
        val permissionName: String,
        val onAllow: () -> Unit,
        val onDeny: () -> Unit
    ) : EnginePromptRequest
}

data class AndroidPermissionRequest(
    val permissions: List<String>,
    val onResult: (Boolean) -> Unit
)

data class FilePickerRequest(
    val mimeTypes: List<String>,
    val allowMultiple: Boolean,
    val onFilesSelected: (List<Uri>) -> Unit,
    val onCancel: () -> Unit
)

data class EngineDownloadRequest(
    val url: String,
    val fileName: String,
    val mimeType: String?
)

data class EngineExtensionInstallPrompt(
    val id: String,
    val name: String,
    val permissions: List<String>,
    val origins: List<String>,
    val onConfirm: (allowPrivate: Boolean) -> Unit,
    val onCancel: () -> Unit
)

interface EngineAdapter {
    val state: StateFlow<EngineSessionState>
    val activePrompt: StateFlow<EnginePromptRequest?>
    val androidPermissionRequest: StateFlow<AndroidPermissionRequest?>
    val filePickerRequest: StateFlow<FilePickerRequest?>
    val downloadRequest: StateFlow<EngineDownloadRequest?>
    val currentUrl: String get() = state.value.url
    val audioState: TabAudioState get() = state.value.audioState

    fun initialize(context: Context)
    fun attachView(context: Context): View
    fun detachView()
    fun loadUrl(url: String)
    fun goBack()
    fun goForward()
    fun reload()
    fun stop()
    fun setDesktopMode(enabled: Boolean)
    fun setMuted(muted: Boolean)
    fun findInPage(query: String, forward: Boolean = true)
    fun clearFindMatches()
    fun dismissDownloadRequest()
    fun clearData()
    fun trimMemory(level: Int)
    fun release()
}

interface EngineRuntimeController {
    val capturedMedia: StateFlow<List<CapturedMediaItem>>
    val contextHit: StateFlow<ContextHit?>
    val readerArticle: StateFlow<ReaderArticle?>
    val extensionInstallPrompt: StateFlow<EngineExtensionInstallPrompt?>
    fun clearCapturedMedia()
    fun dismissContextHit()
    fun requestReaderExtraction()
    fun clearReaderArticle()
    fun pushBlockerConfig(manager: WebsiteBlockerManager)
    fun applyPrivacyConfig(context: Context, config: PrivacyConfig)
    fun clearDataByFlags(cookies: Boolean, cache: Boolean)
    fun listExtensions(context: Context, onResult: (List<OrbitExtension>) -> Unit)
    fun installExtension(context: Context, url: String, onResult: (Boolean) -> Unit)
    fun setExtensionEnabled(context: Context, id: String, enabled: Boolean, onDone: () -> Unit)
    fun uninstallExtension(context: Context, id: String, onDone: () -> Unit)
}
