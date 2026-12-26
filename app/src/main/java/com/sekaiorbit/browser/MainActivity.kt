package com.sekaiorbit.browser

import android.app.KeyguardManager
import android.app.PictureInPictureParams
import android.content.ClipboardManager
import android.content.ComponentCallbacks2
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.sekaiorbit.browser.data.AdmDownloadManager
import com.sekaiorbit.browser.data.BackupRepository
import com.sekaiorbit.browser.data.BrowserStorage
import com.sekaiorbit.browser.data.DohProvider
import com.sekaiorbit.browser.data.DownloadRepository
import com.sekaiorbit.browser.data.OrbitLogger
import com.sekaiorbit.browser.data.WebsiteBlockerRepository
import com.sekaiorbit.browser.engine.AndroidPermissionRequest
import com.sekaiorbit.browser.engine.EngineAdapter
import com.sekaiorbit.browser.engine.EnginePrivacyPolicy
import com.sekaiorbit.browser.engine.EngineSitePermissionPolicy
import com.sekaiorbit.browser.engine.FilePickerRequest
import com.sekaiorbit.browser.engine.GeckoEngineAdapter
import com.sekaiorbit.browser.media.MediaPlaybackService
import com.sekaiorbit.browser.security.ExternalLinkValidator
import com.sekaiorbit.browser.ui.BrowserApp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var engineAdapter: EngineAdapter
    private lateinit var downloadRepository: DownloadRepository
    private lateinit var admDownloadManager: AdmDownloadManager
    private lateinit var browserStorage: BrowserStorage
    private lateinit var websiteBlockerRepository: WebsiteBlockerRepository
    private lateinit var backupRepository: BackupRepository
    private var pendingPermissionRequest: AndroidPermissionRequest? = null
    private var pendingFilePickerRequest: FilePickerRequest? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val request = pendingPermissionRequest
        pendingPermissionRequest = null
        request?.onResult(grants.values.all { it })
    }

    private val singleFileLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val request = pendingFilePickerRequest
        pendingFilePickerRequest = null
        if (uri != null) {
            request?.onFilesSelected(listOf(uri))
        } else {
            request?.onCancel()
        }
    }

    private val multipleFilesLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        val request = pendingFilePickerRequest
        pendingFilePickerRequest = null
        if (uris.isNotEmpty()) {
            request?.onFilesSelected(uris)
        } else {
            request?.onCancel()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        OrbitLogger.startLogcatCapture()
        engineAdapter = GeckoEngineAdapter(this)
        downloadRepository = DownloadRepository(this)
        admDownloadManager = AdmDownloadManager(this)
        browserStorage = BrowserStorage(this)
        websiteBlockerRepository = WebsiteBlockerRepository(this)
        backupRepository = BackupRepository(this, browserStorage, websiteBlockerRepository)
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            backupRepository.runAutoBackupIfDue()
        }

        val initialSettings = browserStorage.settings.value
        engineAdapter.applyAdvancedSettings(
            httpsOnly = initialSettings.httpsOnly,
            trackerBlocking = initialSettings.trackerBlocking,
            javaScriptEnabled = initialSettings.javaScriptEnabled,
            desktopMode = initialSettings.desktopMode,
        )
        engineAdapter.applyAccessibilitySettings(
            automaticFontSize = initialSettings.automaticFontSize,
            fontSizePercent = initialSettings.fontSizePercent,
            forceZoom = initialSettings.forceZoom,
        )
        engineAdapter.applyDataSaverSettings(
            dataSaver = initialSettings.dataSaver,
            disableImages = initialSettings.disableImages,
            disableAutoplay = initialSettings.disableAutoplay,
        )
        engineAdapter.setBackgroundPlaybackEnabled(initialSettings.backgroundPlayback)
        engineAdapter.applySitePermissionPolicy(
            EngineSitePermissionPolicy(
                locationMode = initialSettings.permLocation.name,
                cameraMode = initialSettings.permCamera.name,
                microphoneMode = initialSettings.permMicrophone.name,
                notificationsMode = initialSettings.permNotifications.name,
                allowSound = initialSettings.allowSound,
                allowProtectedContent = initialSettings.allowProtectedContent,
                allowOnDeviceSiteData = initialSettings.allowOnDeviceSiteData,
                allowPopupsAndRedirects = initialSettings.allowPopupsAndRedirects,
            ),
        )
        engineAdapter.applyEnginePrivacyPolicy(
            EnginePrivacyPolicy(
                trackerBlocking = initialSettings.trackerBlocking,
                fingerprintingProtection = initialSettings.fingerprintingProtection,
                globalPrivacyControl = initialSettings.globalPrivacyControl,
                webrtcLeakProtection = initialSettings.webrtcLeakProtection,
                dohMode = if (initialSettings.dohProvider == DohProvider.OFF) 0 else 2,
                dohUri = if (initialSettings.dohProvider == DohProvider.CUSTOM) {
                    initialSettings.dohCustomUrl
                } else {
                    initialSettings.dohProvider.url
                },
            ),
        )

        val initialBlocker = websiteBlockerRepository.state.value
        engineAdapter.setDomainBlocklist(
            enabled = initialBlocker.enabled,
            blockedDomains = initialBlocker.activeBlockedDomains,
        )

        observeEngineRequests()

        if (savedInstanceState == null) {
            val externalUrl = extractSafeExternalUrl(intent)
            engineAdapter.loadUrl(externalUrl ?: initialSettings.homePageUrl)
        }

        MediaPlaybackService.onPlayAction = { engineAdapter.mediaPlay() }
        MediaPlaybackService.onPauseAction = { engineAdapter.mediaPause() }
        MediaPlaybackService.onStopAction = { engineAdapter.mediaStop() }
        lifecycleScope.launch {
            engineAdapter.mediaState.collect { media ->
                val bgEnabled = browserStorage.settings.value.backgroundPlayback
                if (media.isActive && bgEnabled) {
                    MediaPlaybackService.sync(
                        context = this@MainActivity,
                        title = media.title.ifBlank { engineAdapter.pageState.value.title },
                        artist = media.artist,
                        isPlaying = media.isPlaying,
                    )
                } else {
                    MediaPlaybackService.stop(this@MainActivity)
                }
            }
        }

        setContent {
            BrowserApp(
                engineAdapter = engineAdapter,
                downloadRepository = downloadRepository,
                admDownloadManager = admDownloadManager,
                browserStorage = browserStorage,
                websiteBlockerRepository = websiteBlockerRepository,
                backupRepository = backupRepository,
                onEnterPip = { enterPipIfSupported() },
                onRequestAppUnlock = { onSuccess, onError ->
                    authenticateAppLock(onSuccess = onSuccess, onError = onError)
                },
            )
        }
    }

    private fun enterPipIfSupported() {
        runCatching {
            enterPictureInPictureMode(PictureInPictureParams.Builder().build())
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val settings = browserStorage.settings.value
        val shouldAutoPip = settings.autoPip &&
            (engineAdapter.pageState.value.isFullScreen || engineAdapter.mediaState.value.isPlaying)
        if (shouldAutoPip) {
            enterPipIfSupported()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val safeUrl = extractSafeExternalUrl(intent)
        if (safeUrl != null) {
            engineAdapter.newTab(safeUrl)
        }
    }

    override fun onStart() {
        super.onStart()
        if (::engineAdapter.isInitialized) {
            engineAdapter.onForeground()
        }
    }

    override fun onStop() {
        if (::browserStorage.isInitialized && browserStorage.settings.value.autoClearClipboard) {
            runCatching {
                getSystemService(ClipboardManager::class.java)?.clearPrimaryClip()
            }
        }
        if (::engineAdapter.isInitialized) {
            engineAdapter.onBackground()
        }
        super.onStop()
    }

    private fun authenticateAppLock(
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val keyguardManager = getSystemService(KeyguardManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val biometricManager = getSystemService(BiometricManager::class.java)
            val canAuth = biometricManager?.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
            if (canAuth != BiometricManager.BIOMETRIC_SUCCESS && keyguardManager?.isDeviceSecure != true) {
                onSuccess()
                return
            }
        } else if (keyguardManager?.isDeviceSecure != true) {
            onSuccess()
            return
        }

        runCatching {
            val builder = BiometricPrompt.Builder(this)
                .setTitle("Unlock Orbit Browser")
                .setSubtitle("Verify your identity to continue")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                )
            } else {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            }

            builder.build().authenticate(
                CancellationSignal(),
                mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        onError(errString.toString())
                    }
                },
            )
        }.onFailure { error ->
            onError(error.message ?: "Biometric authentication unavailable")
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (::engineAdapter.isInitialized && level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            engineAdapter.onTrimMemory()
        }
    }

    override fun onDestroy() {
        if (isFinishing && ::browserStorage.isInitialized && browserStorage.settings.value.clearDataOnExit) {
            if (::engineAdapter.isInitialized) {
                engineAdapter.clearBrowsingData()
            }
            browserStorage.clearHistory()
        }
        if (::engineAdapter.isInitialized) {
            engineAdapter.release()
        }
        if (::admDownloadManager.isInitialized) {
            admDownloadManager.release()
        }
        super.onDestroy()
    }

    private fun observeEngineRequests() {
        lifecycleScope.launch {
            engineAdapter.androidPermissionRequest.collect { request ->
                if (request != null && request !== pendingPermissionRequest) {
                    pendingPermissionRequest = request
                    permissionLauncher.launch(request.permissions.toTypedArray())
                }
            }
        }

        lifecycleScope.launch {
            engineAdapter.filePickerRequest.collect { request ->
                if (request != null && request !== pendingFilePickerRequest) {
                    pendingFilePickerRequest = request
                    val mimeTypes = request.mimeTypes.ifEmpty { listOf("*/*") }.toTypedArray()
                    if (request.allowMultiple) {
                        multipleFilesLauncher.launch(mimeTypes)
                    } else {
                        singleFileLauncher.launch(mimeTypes)
                    }
                }
            }
        }
    }

    private fun extractSafeExternalUrl(intent: Intent?): String? {
        if (intent == null || (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) {
            return null
        }
        if (intent.action != Intent.ACTION_VIEW) {
            return null
        }
        return ExternalLinkValidator.validateExternalUri(intent.dataString)
    }
}
