package com.sekaiorbit.browser.customtheme

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.preference.PreferenceManager
import org.json.JSONObject

data class CustomPalette(
    val primaryArgb: Int = 0xFF5A8DEE.toInt(),
    val backgroundArgb: Int = 0xFF12141A.toInt(),
    val surfaceArgb: Int = 0xFF1C202A.toInt(),
    val addressBarArgb: Int = 0xFF252A36.toInt()
)

object CustomThemeStore {
    const val PREF_CUSTOM_ENABLED = "custom_theme_enabled"
    const val PREF_CUSTOM_REVISION = "custom_theme_revision"
    private const val PREF_CUSTOM_JSON = "custom_theme_palette_json"

    fun isEnabled(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PREF_CUSTOM_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val rev = prefs.getLong(PREF_CUSTOM_REVISION, 0L) + 1L
        prefs.edit()
            .putBoolean(PREF_CUSTOM_ENABLED, enabled)
            .putLong(PREF_CUSTOM_REVISION, rev)
            .apply()
    }

    fun load(context: Context): CustomPalette {
        val raw = PreferenceManager.getDefaultSharedPreferences(context).getString(PREF_CUSTOM_JSON, null)
            ?: return CustomPalette()
        return runCatching {
            val o = JSONObject(raw)
            CustomPalette(
                primaryArgb = o.optInt("primary", Color(0xFF5A8DEE).toArgb()),
                backgroundArgb = o.optInt("background", Color(0xFF12141A).toArgb()),
                surfaceArgb = o.optInt("surface", Color(0xFF1C202A).toArgb()),
                addressBarArgb = o.optInt("addressBar", Color(0xFF252A36).toArgb())
            )
        }.getOrDefault(CustomPalette())
    }

    fun save(context: Context, palette: CustomPalette) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val rev = prefs.getLong(PREF_CUSTOM_REVISION, 0L) + 1L
        val obj = JSONObject().apply {
            put("primary", palette.primaryArgb)
            put("background", palette.backgroundArgb)
            put("surface", palette.surfaceArgb)
            put("addressBar", palette.addressBarArgb)
        }
        prefs.edit()
            .putString(PREF_CUSTOM_JSON, obj.toString())
            .putLong(PREF_CUSTOM_REVISION, rev)
            .apply()
    }
}
