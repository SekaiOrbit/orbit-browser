package com.sekaiorbit.browser.ui.theme

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.base.OrbitActivity
import com.sekaiorbit.browser.customtheme.CustomThemeStore
import com.sekaiorbit.browser.ui.LocalSystemBars
import com.sekaiorbit.browser.ui.SystemBars
import com.sekaiorbit.browser.util.get

data class OrbitColors(
    val background: Color,
    val onSurface: Color,
    val secondaryText: Color,
    val cardBackground: Color,
    val buttonBackground: Color,
    val surfaceVariant: Color,
    val popupBackground: Color,
    val primary: Color,
    val iconTint: Color,
    val divider: Color,
    val popupText: Color,
    val surface: Color,
    val buttonIconTint: Color,
    val popupStroke: Color,
    val popupCheck: Color,
    val onPrimary: Color,
    val colorError: Color,
    val colorErrorContainer: Color,
    val colorOnErrorContainer: Color,
    val buttonTextColor: Color,
    val addressBarColor: Color,
    val isLight: Boolean
)

val LocalOrbitColors = compositionLocalOf<OrbitColors> {
    error("OrbitComposeTheme not applied")
}

private fun OrbitResolvedTheme.toOrbitColors() = OrbitColors(
    background = background,
    onSurface = onSurface,
    secondaryText = secondaryText,
    cardBackground = cardBackground,
    buttonBackground = buttonBackground,
    surfaceVariant = surfaceVariant,
    popupBackground = popupBackground,
    primary = primary,
    iconTint = iconTint,
    divider = divider,
    popupText = popupText,
    surface = surface,
    buttonIconTint = buttonIconTint,
    popupStroke = popupStroke,
    popupCheck = popupCheck,
    onPrimary = onPrimary,
    colorError = error,
    colorErrorContainer = errorContainer,
    colorOnErrorContainer = onErrorContainer,
    buttonTextColor = buttonTextColor,
    addressBarColor = addressBar,
    isLight = isLight
)

fun resolveOrbitColors(
    context: Context,
    isLight: Boolean,
    accent: String,
    intensity: SurfaceIntensity
): OrbitColors {
    val mode = if (isLight) ThemeMode.LIGHT else ThemeMode.DARK
    val base = resolveOrbitTheme(context, mode, accent, intensity).toOrbitColors()
    if (!CustomThemeStore.isEnabled(context)) return base
    val palette = CustomThemeStore.load(context)
    return base.copy(
        primary = Color(palette.primaryArgb),
        background = Color(palette.backgroundArgb),
        surface = Color(palette.surfaceArgb),
        cardBackground = Color(palette.surfaceArgb),
        addressBarColor = Color(palette.addressBarArgb)
    )
}

@Composable
fun rememberAppTheme(): String {
    val context = LocalContext.current
    return remember(context) {
        PreferenceManager.getDefaultSharedPreferences(context)[AppearancePrefs.THEME]
    }
}

@Composable
fun OrbitComposeTheme(
    theme: String = rememberAppTheme(),
    revision: Int = 0,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val currentTheme = remember(revision) {
        PreferenceManager.getDefaultSharedPreferences(context)[AppearancePrefs.THEME]
    }
    val isLightTheme = rememberIsLightTheme(currentTheme.ifBlank { theme })
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val accent = remember(revision) { prefs[AppearancePrefs.ACCENT] }
    val intensity = remember(revision) { prefs[AppearancePrefs.INTENSITY] }
    val customRev = remember(revision) { prefs.getLong(CustomThemeStore.PREF_CUSTOM_REVISION, 0L) }

    val orbitColors = remember(isLightTheme, accent, intensity, revision, customRev) {
        resolveOrbitColors(context, isLightTheme, accent, intensity)
    }

    val base = if (orbitColors.isLight) lightColorScheme() else darkColorScheme()
    val colorScheme = base.copy(
        primary = orbitColors.primary,
        onPrimary = orbitColors.onPrimary,
        background = orbitColors.background,
        onBackground = orbitColors.onSurface,
        surface = orbitColors.cardBackground,
        onSurface = orbitColors.onSurface,
        surfaceVariant = orbitColors.surfaceVariant,
        onSurfaceVariant = orbitColors.secondaryText,
        error = orbitColors.colorError,
        errorContainer = orbitColors.colorErrorContainer,
        onErrorContainer = orbitColors.colorOnErrorContainer
    )

    val systemBars = (context as? OrbitActivity)?.systemBars ?: remember(context) { SystemBars.read(context) }

    CompositionLocalProvider(LocalOrbitColors provides orbitColors, LocalSystemBars provides systemBars) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
