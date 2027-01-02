package com.sekaiorbit.browser.app

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.browser.webview.ClintGecko
import com.sekaiorbit.browser.crash.CrashHandler
import com.sekaiorbit.browser.media.MediaPlaybackController
import com.sekaiorbit.browser.util.LocaleHelper
import com.sekaiorbit.browser.ui.theme.SystemDarkState
import com.sekaiorbit.browser.util.ignoreErrors
import com.sekaiorbit.browser.util.loadMeasurementSystemPreference
import java.lang.ref.WeakReference
import com.sekaiorbit.browser.settings.datasaver.DataSaverMode
import com.sekaiorbit.browser.ui.theme.AppearancePrefs
import com.sekaiorbit.browser.util.get
import android.os.Process
import com.sekaiorbit.browser.downloads.ClintDownloadManager
import com.sekaiorbit.browser.privacy.PrivacyGuard
import com.sekaiorbit.browser.widget.DownloadsWidgetUpdater
import com.sekaiorbit.browser.widget.SearchWidgetUpdater

class ClintApplication : Application() {

    private var _currentActivity: WeakReference<Activity>? = null
    private var mainProcess = true
    val currentActivity: Activity? get() = _currentActivity?.get()

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(base))
    }

    override fun onCreate() {
        super.onCreate()
        mainProcess = isMainProcess()
        if (!mainProcess) return
        CrashHandler.install(this)
        applyNightMode()
        SystemDarkState.install(this)
        loadMeasurementSystemPreference(this)
        DataSaverMode.register(this)
        PrivacyGuard.install(this)
        SearchWidgetUpdater.install(this)
        DownloadsWidgetUpdater.install(this)
        MediaPlaybackController.init(this)
        ClintDownloadManager.init(this)
        if (isForegroundLaunch() && PreferenceManager.getDefaultSharedPreferences(this).getBoolean("setup_complete", false)) {
            ignoreErrors { ClintGecko.init(this) }
        }
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {
                MediaPlaybackController.onActivityStarted()
            }
            override fun onActivityResumed(activity: Activity) {
                _currentActivity = WeakReference(activity)
            }
            override fun onActivityPaused(activity: Activity) {
                if (_currentActivity?.get() === activity) _currentActivity = null
            }
            override fun onActivityStopped(activity: Activity) {
                MediaPlaybackController.onActivityStopped(activity.isChangingConfigurations)
            }
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {
                if (_currentActivity?.get() === activity) _currentActivity = null
            }
        })
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (mainProcess) ClintGecko.trimMemory(level)
    }

    private fun isForegroundLaunch(): Boolean = runCatching {
        ActivityManager.RunningAppProcessInfo().also { ActivityManager.getMyMemoryState(it) }.importance ==
            ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }.getOrDefault(false)

    private fun isMainProcess(): Boolean {
        val name = if (Build.VERSION.SDK_INT >= 28) {
            Application.getProcessName()
        } else {
            val pid = Process.myPid()
            (getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)
                ?.runningAppProcesses
                ?.firstOrNull { it.pid == pid }
                ?.processName
        }
        return name == null || name == packageName
    }

    fun applyNightMode() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val theme = prefs[AppearancePrefs.THEME]
        AppCompatDelegate.setDefaultNightMode(
            when (theme) {
                "dark" -> AppCompatDelegate.MODE_NIGHT_YES
                "light" -> AppCompatDelegate.MODE_NIGHT_NO
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
    }
}
