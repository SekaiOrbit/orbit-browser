package com.sekaiorbit.browser.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.sekaiorbit.browser.data.ColorPalette

val SURFACE_INTENSITIES = listOf("Minimal", "Soft", "Balanced", "Rich", "Deep")

val ORBIT_50_ACCENTS: List<Pair<String, Color>> = listOf(
    "Orbit Blue" to Color(0xFF315DA8),
    "Cobalt" to Color(0xFF28559A),
    "Indigo" to Color(0xFF44569B),
    "Royal Blue" to Color(0xFF375CA9),
    "Cerulean" to Color(0xFF1F658B),
    "Sky Slate" to Color(0xFF2E6482),
    "Azure" to Color(0xFF2A629A),
    "Sapphire" to Color(0xFF2D538E),
    "Steel Blue" to Color(0xFF435F7A),
    "Periwinkle" to Color(0xFF515B92),
    "Deep Teal" to Color(0xFF006874),
    "Lagoon" to Color(0xFF116870),
    "Ocean" to Color(0xFF1B667D),
    "Cyan Slate" to Color(0xFF246778),
    "Seafoam" to Color(0xFF2A6B62),
    "Jade" to Color(0xFF1F6B54),
    "Emerald" to Color(0xFF226B3F),
    "Forest" to Color(0xFF2D6A3B),
    "Pine" to Color(0xFF326646),
    "Sage" to Color(0xFF4A664B),
    "Moss" to Color(0xFF51653C),
    "Olive" to Color(0xFF5D6333),
    "Fern" to Color(0xFF3F6842),
    "Mint Slate" to Color(0xFF39695B),
    "Amber" to Color(0xFF7D5700),
    "Ochre" to Color(0xFF855415),
    "Bronze" to Color(0xFF7F5329),
    "Copper" to Color(0xFF8A4E2E),
    "Terracotta" to Color(0xFF934B36),
    "Rust" to Color(0xFF8F472E),
    "Sunset" to Color(0xFF8F4E00),
    "Sandstone" to Color(0xFF77593A),
    "Warm Gold" to Color(0xFF745B1F),
    "Espresso" to Color(0xFF6B5344),
    "Crimson" to Color(0xFF9A3F45),
    "Ruby" to Color(0xFF983E52),
    "Garnet" to Color(0xFF8C3D4B),
    "Brick" to Color(0xFF8E433E),
    "Rose" to Color(0xFF984061),
    "Blush" to Color(0xFF8F4A65),
    "Berry" to Color(0xFF863F6F),
    "Burgundy" to Color(0xFF7E3A54),
    "Plum" to Color(0xFF754779),
    "Orchid" to Color(0xFF744B82),
    "Violet" to Color(0xFF6750A4),
    "Amethyst" to Color(0xFF6C4F8D),
    "Lavender" to Color(0xFF5F5691),
    "Mauve" to Color(0xFF6D5473),
    "Slate" to Color(0xFF4E5B6B),
    "Graphite" to Color(0xFF535862),
)

private fun intensityFraction(intensity: Int): Float = when (intensity.coerceIn(0, 4)) {
    0 -> 0.01f
    1 -> 0.03f
    2 -> 0.06f
    3 -> 0.10f
    else -> 0.16f
}

private fun buildAccentColorScheme(
    accent: Color,
    darkTheme: Boolean,
    intensity: Int,
): ColorScheme {
    val tint = intensityFraction(intensity)
    return if (darkTheme) {
        val primary = lerp(accent, Color.White, 0.56f)
        val onPrimary = if (primary.luminance() > 0.45f) Color(0xFF141820) else Color.White
        val primaryContainer = lerp(accent, Color(0xFF14161D), 0.42f)
        val onPrimaryContainer = lerp(accent, Color.White, 0.80f)
        val secondary = lerp(primary, Color(0xFFC4C6D0), 0.45f)
        val baseSurface = lerp(Color(0xFF111318), accent, tint)
        val surfaceContainerLow = lerp(Color(0xFF171920), accent, tint * 1.1f)
        val surfaceContainer = lerp(Color(0xFF1C1E26), accent, tint * 1.25f)
        val surfaceContainerHigh = lerp(Color(0xFF252730), accent, tint * 1.4f)
        val surfaceContainerHighest = lerp(Color(0xFF2F323C), accent, tint * 1.55f)
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = Color(0xFF242834),
            secondaryContainer = lerp(Color(0xFF393E4D), accent, tint * 1.5f),
            onSecondaryContainer = Color(0xFFE0E2EC),
            background = baseSurface,
            onBackground = Color(0xFFE4E2E9),
            surface = baseSurface,
            onSurface = Color(0xFFE4E2E9),
            surfaceVariant = surfaceContainerHigh,
            onSurfaceVariant = Color(0xFFC5C6D0),
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceContainerHighest,
            outline = Color(0xFF8E9099),
            outlineVariant = Color(0xFF44474F),
        )
    } else {
        val primary = if (accent.luminance() > 0.45f) lerp(accent, Color.Black, 0.25f) else accent
        val onPrimary = if (primary.luminance() > 0.45f) Color(0xFF141820) else Color.White
        val primaryContainer = lerp(accent, Color.White, 0.78f)
        val onPrimaryContainer = lerp(accent, Color.Black, 0.65f)
        val secondary = lerp(primary, Color(0xFF565E71), 0.45f)
        val baseSurface = lerp(Color(0xFFFCFCFF), accent, tint * 0.55f)
        val surfaceContainerLow = lerp(Color(0xFFF5F6FB), accent, tint * 0.75f)
        val surfaceContainer = lerp(Color(0xFFEEEFF6), accent, tint * 0.95f)
        val surfaceContainerHigh = lerp(Color(0xFFE7E9F2), accent, tint * 1.15f)
        val surfaceContainerHighest = lerp(Color(0xFFE0E2EC), accent, tint * 1.35f)
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = lerp(Color(0xFFDCE2F9), accent, tint * 1.5f),
            onSecondaryContainer = Color(0xFF141B2C),
            background = baseSurface,
            onBackground = Color(0xFF1A1B21),
            surface = baseSurface,
            onSurface = Color(0xFF1A1B21),
            surfaceVariant = surfaceContainerHigh,
            onSurfaceVariant = Color(0xFF45464F),
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceContainerHighest,
            outline = Color(0xFF757780),
            outlineVariant = Color(0xFFC5C6D0),
        )
    }
}

private fun buildCustomColorScheme(
    primaryHex: Long,
    surfaceHex: Long,
    darkTheme: Boolean,
): ColorScheme {
    val primary = Color(primaryHex)
    val surface = Color(surfaceHex)
    return if (darkTheme) {
        val onPrimary = if (primary.luminance() > 0.45f) Color(0xFF141820) else Color.White
        val primaryContainer = lerp(primary, surface, 0.55f)
        val onPrimaryContainer = lerp(primary, Color.White, 0.75f)
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = lerp(primary, Color(0xFFC4C6D0), 0.4f),
            background = surface,
            onBackground = Color(0xFFE4E2E9),
            surface = surface,
            onSurface = Color(0xFFE4E2E9),
            surfaceVariant = lerp(surface, Color.White, 0.10f),
            onSurfaceVariant = Color(0xFFC5C6D0),
            surfaceContainerLow = lerp(surface, Color.White, 0.04f),
            surfaceContainer = lerp(surface, Color.White, 0.07f),
            surfaceContainerHigh = lerp(surface, Color.White, 0.11f),
            surfaceContainerHighest = lerp(surface, Color.White, 0.15f),
        )
    } else {
        val onPrimary = if (primary.luminance() > 0.45f) Color(0xFF141820) else Color.White
        val primaryContainer = lerp(primary, Color.White, 0.78f)
        val onPrimaryContainer = lerp(primary, Color.Black, 0.65f)
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = lerp(primary, Color(0xFF565E71), 0.4f),
            background = surface,
            onBackground = Color(0xFF1A1B21),
            surface = surface,
            onSurface = Color(0xFF1A1B21),
            surfaceVariant = lerp(surface, Color.Black, 0.06f),
            onSurfaceVariant = Color(0xFF45464F),
            surfaceContainerLow = lerp(surface, Color.Black, 0.025f),
            surfaceContainer = lerp(surface, Color.Black, 0.045f),
            surfaceContainerHigh = lerp(surface, Color.Black, 0.07f),
            surfaceContainerHighest = lerp(surface, Color.Black, 0.095f),
        )
    }
}

private fun paletteAccentColor(palette: ColorPalette): Color = when (palette) {
    ColorPalette.DEFAULT -> ORBIT_50_ACCENTS[0].second
    ColorPalette.OCEAN -> Color(0xFF006874)
    ColorPalette.FOREST -> Color(0xFF226B3F)
    ColorPalette.SUNSET -> Color(0xFF8F4E00)
    ColorPalette.ROSE -> Color(0xFF984061)
}

@Composable
fun OrbitBrowserTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    amoledDark: Boolean = false,
    colorPalette: ColorPalette = ColorPalette.DEFAULT,
    accentColorIndex: Int = 0,
    surfaceIntensity: Int = 2,
    useCustomTheme: Boolean = false,
    customLightPrimaryHex: Long = 0xFF315DA8L,
    customLightSurfaceHex: Long = 0xFFF8F9FFL,
    customDarkPrimaryHex: Long = 0xFFADC6FFL,
    customDarkSurfaceHex: Long = 0xFF11131AL,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val safeAccentIndex = accentColorIndex.coerceIn(0, ORBIT_50_ACCENTS.lastIndex)
    val safeIntensity = surfaceIntensity.coerceIn(0, 4)

    val baseScheme = when {
        useCustomTheme -> buildCustomColorScheme(
            primaryHex = if (darkTheme) customDarkPrimaryHex else customLightPrimaryHex,
            surfaceHex = if (darkTheme) customDarkSurfaceHex else customLightSurfaceHex,
            darkTheme = darkTheme,
        )
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            colorPalette == ColorPalette.DEFAULT && safeAccentIndex == 0 -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        colorPalette != ColorPalette.DEFAULT && safeAccentIndex == 0 -> {
            buildAccentColorScheme(
                accent = paletteAccentColor(colorPalette),
                darkTheme = darkTheme,
                intensity = safeIntensity,
            )
        }
        else -> {
            buildAccentColorScheme(
                accent = ORBIT_50_ACCENTS[safeAccentIndex].second,
                darkTheme = darkTheme,
                intensity = safeIntensity,
            )
        }
    }

    val colorScheme = if (darkTheme && amoledDark) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLow = Color(0xFF050505),
            surfaceContainer = Color(0xFF0A0A0A),
            surfaceContainerHigh = Color(0xFF141414),
            surfaceContainerHighest = Color(0xFF1E1E1E),
        )
    } else {
        baseScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
