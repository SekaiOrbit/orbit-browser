package com.sekaiorbit.browser.app

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Process
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.crash.CrashHandler
import com.sekaiorbit.browser.ui.theme.AppearancePrefs
import com.sekaiorbit.browser.ui.theme.SystemDarkState
import com.sekaiorbit.browser.ui.theme.ThemeMode
import com.sekaiorbit.browser.util.get
import com.sekaiorbit.browser.util.loadMeasurementSystemPreference

class OrbitApplication : Application() {
    private var mainProcess = true

    override fun onCreate() {
        super.onCreate()
        mainProcess = isMainProcess()
        if (!mainProcess) return
        CrashHandler.install(this)
        applyNightMode()
        SystemDarkState.install(this)
        loadMeasurementSystemPreference(this)
    }

    fun applyNightMode() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val theme = prefs[AppearancePrefs.THEME]
        AppCompatDelegate.setDefaultNightMode(
            when (theme) {
                ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
                ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
    }

    private fun isMainProcess(): Boolean {
        val name = if (Build.VERSION.SDK_INT >= 28) {
            getProcessName()
        } else {
            val pid = Process.myPid()
            (getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)
                ?.runningAppProcesses
                ?.firstOrNull { it.pid == pid }
                ?.processName
        }
        return name == null || name == packageName
    }
}
