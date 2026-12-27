package com.sekaiorbit.browser.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

internal data class Surfaces(
    val surface: Color,
    val background: Color,
    val addressBar: Color
)

internal data class AccentTones(
    val primary: Color,
    val popupStroke: Color,
    val base: Surfaces,
    val soft: Surfaces,
    val pureAddressBar: Color,
    val pureCard: Color,
    val strong: Surfaces
)

internal class AccentPalette(
    private val light: AccentTones,
    private val dark: AccentTones,
    val darkButton: Color
) {
    fun tones(isLight: Boolean): AccentTones = if (isLight) light else dark
}

internal const val DEFAULT_ACCENT = "default"
internal const val MATERIAL_YOU_ACCENT = "material_you"

private fun buildTintedPalette(
    lightPrimaryHex: Long,
    darkPrimaryHex: Long,
    darkButtonHex: Long
): AccentPalette {
    val lp = Color(lightPrimaryHex)
    val dp = Color(darkPrimaryHex)
    val lightTones = AccentTones(
        primary = lp,
        popupStroke = lp.copy(alpha = 0.14f),
        base = Surfaces(
            surface = lerp(Color.White, lp, 0.10f),
            background = lerp(Color.White, lp, 0.05f),
            addressBar = lerp(Color.White, lp, 0.16f)
        ),
        soft = Surfaces(
            surface = lerp(Color.White, lp, 0.06f),
            background = lerp(Color.White, lp, 0.03f),
            addressBar = lerp(Color.White, lp, 0.11f)
        ),
        pureAddressBar = lerp(Color.White, lp, 0.12f),
        pureCard = lerp(Color.White, lp, 0.05f),
        strong = Surfaces(
            surface = lerp(Color.White, lp, 0.17f),
            background = lerp(Color.White, lp, 0.10f),
            addressBar = lerp(Color.White, lp, 0.24f)
        )
    )
    val darkBase = Color(0xFF121216)
    val darkTones = AccentTones(
        primary = dp,
        popupStroke = dp.copy(alpha = 0.22f),
        base = Surfaces(
            surface = lerp(darkBase, dp, 0.11f),
            background = lerp(Color(0xFF0C0C10), dp, 0.06f),
            addressBar = lerp(darkBase, dp, 0.18f)
        ),
        soft = Surfaces(
            surface = lerp(Color(0xFF111114), dp, 0.07f),
            background = lerp(Color(0xFF0A0A0D), dp, 0.03f),
            addressBar = lerp(Color(0xFF15151A), dp, 0.12f)
        ),
        pureAddressBar = lerp(Color.Black, dp, 0.14f),
        pureCard = lerp(Color.Black, dp, 0.07f),
        strong = Surfaces(
            surface = lerp(darkBase, dp, 0.18f),
            background = lerp(darkBase, dp, 0.11f),
            addressBar = lerp(darkBase, dp, 0.25f)
        )
    )
    return AccentPalette(lightTones, darkTones, Color(darkButtonHex))
}

internal val ACCENT_PALETTES: Map<String, AccentPalette> = mapOf(
    "default" to AccentPalette(
        light = AccentTones(
            primary = Color(0xFF1A1A1A),
            popupStroke = Color(0x1A000000),
            base = Surfaces(Color(0xFFFFFFFF), Color(0xFFFAFAFA), Color(0xFFF0F0F0)),
            soft = Surfaces(Color(0xFFFBFBFB), Color(0xFFF6F6F6), Color(0xFFEAEAEA)),
            pureAddressBar = Color(0xFFE2E2E2),
            pureCard = Color(0xFFF0F0F0),
            strong = Surfaces(Color(0xFFF5F5F5), Color(0xFFEEEEEE), Color(0xFFE0E0E0))
        ),
        dark = AccentTones(
            primary = Color(0xFFE0E0E0),
            popupStroke = Color(0x33FFFFFF),
            base = Surfaces(Color(0xFF1E1E1E), Color(0xFF121212), Color(0xFF2C2C2C)),
            soft = Surfaces(Color(0xFF161616), Color(0xFF141414), Color(0xFF262626)),
            pureAddressBar = Color(0xFF1C1C1C),
            pureCard = Color(0xFF111111),
            strong = Surfaces(Color(0xFF2A2A2A), Color(0xFF1A1A1A), Color(0xFF383838))
        ),
        darkButton = Color(0xFF505050)
    ),
    "purple" to buildTintedPalette(0xFF7053B5, 0xFF9B7EDB, 0xFF5040A0),
    "deep_purple" to buildTintedPalette(0xFF5B3DB0, 0xFF8A6FD9, 0xFF4A2FA0),
    "royal_purple" to buildTintedPalette(0xFF6B1FC7, 0xFFA374E8, 0xFF5C24B0),
    "amethyst" to buildTintedPalette(0xFF8735C4, 0xFFA85FE0, 0xFF7B3FB0),
    "lavender" to buildTintedPalette(0xFF9B72C4, 0xFFC8A2E0, 0xFF8E6FB5),
    "plum" to buildTintedPalette(0xFF80406E, 0xFFC078AA, 0xFF743B64),
    "violet" to buildTintedPalette(0xFF673AB7, 0xFFB388FF, 0xFF5C35A6),
    "charcoal" to buildTintedPalette(0xFF424242, 0xFFBDBDBD, 0xFF525252),
    "slate" to buildTintedPalette(0xFF4A5D6E, 0xFF90A4AE, 0xFF4A5D6E),
    "graphite" to buildTintedPalette(0xFF545B64, 0xFFA8B0BA, 0xFF4B525B),
    "obsidian" to buildTintedPalette(0xFF2E3238, 0xFF8E96A0, 0xFF3A3F47),
    "onyx" to buildTintedPalette(0xFF222226, 0xFFD0D0D6, 0xFF3A3A40),
    "titanium" to buildTintedPalette(0xFF636B73, 0xFFB0B8C0, 0xFF5A626A),
    "indigo" to buildTintedPalette(0xFF3949AB, 0xFF7986CB, 0xFF3949AB),
    "blue" to buildTintedPalette(0xFF1E64D8, 0xFF64A4FF, 0xFF2356B8),
    "midnight" to buildTintedPalette(0xFF1A3A6E, 0xFF5C8CE0, 0xFF1F4278),
    "cyan" to buildTintedPalette(0xFF00838F, 0xFF4DD0E1, 0xFF007682),
    "sky" to buildTintedPalette(0xFF0288D1, 0xFF4FC3F7, 0xFF0277BD),
    "teal" to buildTintedPalette(0xFF1E8C86, 0xFF5EC6C0, 0xFF2A7A76),
    "azure" to buildTintedPalette(0xFF1D6FBE, 0xFF5AA8F0, 0xFF235FA8),
    "yellow" to buildTintedPalette(0xFFB58900, 0xFFFFD54F, 0xFF9E7700),
    "lemon" to buildTintedPalette(0xFF9E9D24, 0xFFE6EE9C, 0xFF827717),
    "gold" to buildTintedPalette(0xFFB08415, 0xFFEBC351, 0xFF997010),
    "amber" to buildTintedPalette(0xFFD97706, 0xFFFBBF24, 0xFFB45309),
    "sand" to buildTintedPalette(0xFF9C8156, 0xFFD8BE94, 0xFF846D47),
    "sepia" to buildTintedPalette(0xFF795548, 0xFFBCAAA4, 0xFF6D4C41),
    "mustard" to buildTintedPalette(0xFF9E7B12, 0xFFE0B83E, 0xFF87680C),
    "red" to buildTintedPalette(0xFFD32F2F, 0xFFEF5350, 0xFFB71C1C),
    "crimson" to buildTintedPalette(0xFFB71C1C, 0xFFE57373, 0xFF9B1616),
    "ruby" to buildTintedPalette(0xFFC2185B, 0xFFF06292, 0xFFAD1457),
    "pink" to buildTintedPalette(0xFFB5527F, 0xFFE091B0, 0xFFA0507A),
    "coral" to buildTintedPalette(0xFFE05A47, 0xFFFF8A75, 0xFFC74B39),
    "burgundy" to buildTintedPalette(0xFF7B1E32, 0xFFC96478, 0xFF69182A),
    "scarlet" to buildTintedPalette(0xFFD83B2D, 0xFFFF7062, 0xFFB92D21),
    "orange" to buildTintedPalette(0xFFE65100, 0xFFFF9800, 0xFFCC4700),
    "deep_orange" to buildTintedPalette(0xFFD84315, 0xFFFF7043, 0xFFBF360C),
    "tangerine" to buildTintedPalette(0xFFEF6C00, 0xFFFFA726, 0xFFD45B00),
    "apricot" to buildTintedPalette(0xFFD47A3E, 0xFFFFB07A, 0xFFB5642E),
    "copper" to buildTintedPalette(0xFFA85C32, 0xFFD98E64, 0xFF8E4B26),
    "peach" to buildTintedPalette(0xFFD47260, 0xFFFFAB91, 0xFFB85D4C),
    "terracotta" to buildTintedPalette(0xFFB8523A, 0xFFE88670, 0xFF9D422C),
    "green" to buildTintedPalette(0xFF2E7D32, 0xFF66BB6A, 0xFF256A29),
    "emerald" to buildTintedPalette(0xFF0D8A5A, 0xFF4CD49A, 0xFF0A734B),
    "mint" to buildTintedPalette(0xFF2E9B78, 0xFF72D9B8, 0xFF248264),
    "forest" to buildTintedPalette(0xFF1B5E20, 0xFF559E59, 0xFF154D1A),
    "sage" to buildTintedPalette(0xFF557A5B, 0xFF94B89A, 0xFF47664C),
    "lime" to buildTintedPalette(0xFF689F38, 0xFFAED581, 0xFF558B2F),
    "olive" to buildTintedPalette(0xFF6A7422, 0xFFB0BC5E, 0xFF58601A)
)
