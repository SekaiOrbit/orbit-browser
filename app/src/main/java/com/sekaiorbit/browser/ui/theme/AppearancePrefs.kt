package com.sekaiorbit.browser.ui.theme

import com.sekaiorbit.browser.util.EnumPref
import com.sekaiorbit.browser.util.StringPref

object AppearancePrefs {
    val THEME = StringPref("app_theme", ThemeMode.SYSTEM)
    val ACCENT = StringPref("accent_color", "material_you")
    val INTENSITY = EnumPref(
        key = "surface_intensity",
        default = SurfaceIntensity.SOFT_TINT,
        entries = SurfaceIntensity.entries,
        keySelector = SurfaceIntensity::key
    )
}
