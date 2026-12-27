package com.sekaiorbit.browser.ui.theme

import android.app.Application
import android.content.ComponentCallbacks
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object ThemeMode {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"

    fun isSystemDark(): Boolean =
        (Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    fun isLight(mode: String): Boolean = when (mode) {
        LIGHT -> true
        DARK -> false
        else -> !isSystemDark()
    }
}

object SystemDarkState {
    private var darkMode by mutableStateOf(ThemeMode.isSystemDark())

    val isDark: Boolean get() = darkMode

    fun install(application: Application) {
        darkMode = ThemeMode.isSystemDark()
        application.registerComponentCallbacks(object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                darkMode = (newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
            }

            @Suppress("OVERRIDE_DEPRECATION")
            override fun onLowMemory() {}
        })
    }
}

@Composable
fun rememberIsLightTheme(mode: String): Boolean = when (mode) {
    ThemeMode.LIGHT -> true
    ThemeMode.DARK -> false
    else -> !SystemDarkState.isDark
}
