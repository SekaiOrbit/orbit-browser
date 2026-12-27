package com.sekaiorbit.browser.appicon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.preference.PreferenceManager

enum class AppIconOption(val key: String, val label: String, val aliasClass: String) {
    DEFAULT("default", "Default", "com.sekaiorbit.browser.LauncherDefault"),
    OCEAN("ocean", "Ocean", "com.sekaiorbit.browser.LauncherOcean"),
    FOREST("forest", "Forest", "com.sekaiorbit.browser.LauncherForest"),
    SUNSET("sunset", "Sunset", "com.sekaiorbit.browser.LauncherSunset"),
    ROSE("rose", "Rose", "com.sekaiorbit.browser.LauncherRose"),
    AMETHYST("amethyst", "Amethyst", "com.sekaiorbit.browser.LauncherAmethyst"),
    CYAN("cyan", "Cyan", "com.sekaiorbit.browser.LauncherCyan"),
    DOOM("doom", "Dark", "com.sekaiorbit.browser.LauncherDoom"),
    MONOCHROME("monochrome", "Monochrome", "com.sekaiorbit.browser.LauncherMonochrome");

    companion object {
        private const val PREF_ICON = "selected_app_icon"

        fun current(context: Context): AppIconOption {
            val raw = PreferenceManager.getDefaultSharedPreferences(context).getString(PREF_ICON, DEFAULT.key)
            return entries.firstOrNull { it.key == raw } ?: DEFAULT
        }

        fun apply(context: Context, option: AppIconOption) {
            PreferenceManager.getDefaultSharedPreferences(context).edit().putString(PREF_ICON, option.key).apply()
            val pm = context.packageManager
            entries.forEach { entry ->
                val state = if (entry == option) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                runCatching {
                    pm.setComponentEnabledSetting(
                        ComponentName(context.packageName, entry.aliasClass),
                        state,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        }
    }
}
