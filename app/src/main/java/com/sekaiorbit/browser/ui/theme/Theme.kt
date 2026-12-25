package com.sekaiorbit.browser.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.sekaiorbit.browser.data.ColorPalette

private val LightColors = lightColorScheme(
    primary = Color(0xFF475D92),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E2FF),
    onPrimaryContainer = Color(0xFF001945),
    secondary = Color(0xFF575E71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE2F9),
    onSecondaryContainer = Color(0xFF141B2C),
    surface = Color(0xFFFAF8FF),
    onSurface = Color(0xFF1A1B21),
    onSurfaceVariant = Color(0xFF45464F),
    surfaceContainer = Color(0xFFEEEDF4),
    surfaceContainerHigh = Color(0xFFE8E7EF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB0C6FF),
    onPrimary = Color(0xFF152E60),
    primaryContainer = Color(0xFF2F4578),
    onPrimaryContainer = Color(0xFFD9E2FF),
    secondary = Color(0xFFC0C6DC),
    onSecondary = Color(0xFF2A3042),
    secondaryContainer = Color(0xFF404659),
    onSecondaryContainer = Color(0xFFDCE2F9),
    surface = Color(0xFF121318),
    onSurface = Color(0xFFE3E2E9),
    onSurfaceVariant = Color(0xFFC5C6D0),
    surfaceContainer = Color(0xFF1E1F25),
    surfaceContainerHigh = Color(0xFF282A30),
)

private fun paletteColors(palette: ColorPalette, darkTheme: Boolean) = when (palette) {
    ColorPalette.DEFAULT -> if (darkTheme) DarkColors else LightColors
    ColorPalette.OCEAN -> if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFF7AD5DF),
            onPrimary = Color(0xFF00363C),
            primaryContainer = Color(0xFF004F57),
            onPrimaryContainer = Color(0xFF9DF0FA),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF006873),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFF9DF0FA),
            onPrimaryContainer = Color(0xFF001F24),
        )
    }
    ColorPalette.FOREST -> if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFF8CD89E),
            onPrimary = Color(0xFF003919),
            primaryContainer = Color(0xFF08522B),
            onPrimaryContainer = Color(0xFFA7F5B9),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF226B3F),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFA7F5B9),
            onPrimaryContainer = Color(0xFF00210D),
        )
    }
    ColorPalette.SUNSET -> if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFFFFB77C),
            onPrimary = Color(0xFF4D2700),
            primaryContainer = Color(0xFF6D3900),
            onPrimaryContainer = Color(0xFFFFDCC2),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF8F4E00),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFDCC2),
            onPrimaryContainer = Color(0xFF2E1500),
        )
    }
    ColorPalette.ROSE -> if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFFFFB0C8),
            onPrimary = Color(0xFF5E1133),
            primaryContainer = Color(0xFF7B294A),
            onPrimaryContainer = Color(0xFFFFD9E2),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF984061),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFD9E2),
            onPrimaryContainer = Color(0xFF3E001D),
        )
    }
}

@Composable
fun OrbitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    amoledDark: Boolean = false,
    colorPalette: ColorPalette = ColorPalette.DEFAULT,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseScheme = when {
        colorPalette != ColorPalette.DEFAULT -> paletteColors(colorPalette, darkTheme)
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> paletteColors(ColorPalette.DEFAULT, darkTheme)
    }
    val colorScheme = if (darkTheme && amoledDark) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainer = Color(0xFF0A0A0A),
            surfaceContainerHigh = Color(0xFF141414),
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
