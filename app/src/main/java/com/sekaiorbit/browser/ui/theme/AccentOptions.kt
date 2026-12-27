package com.sekaiorbit.browser.ui.theme

data class AccentOption(
    val key: String,
    val title: String,
    val description: String
)

val ACCENT_OPTIONS: List<AccentOption> = listOf(
    AccentOption("material_you", "Material You", "Dynamic colors from wallpaper"),
    AccentOption("purple", "Purple", "Balanced violet accent"),
    AccentOption("deep_purple", "Deep Purple", "Rich royal violet"),
    AccentOption("royal_purple", "Royal Purple", "Vibrant imperial purple"),
    AccentOption("amethyst", "Amethyst", "Warm gemstone purple"),
    AccentOption("lavender", "Lavender", "Soft pastel violet"),
    AccentOption("plum", "Plum", "Muted berry purple"),
    AccentOption("violet", "Violet", "Electric indigo-violet"),
    AccentOption("default", "Neutral", "Clean monochrome"),
    AccentOption("charcoal", "Charcoal", "Warm dark slate"),
    AccentOption("slate", "Slate", "Cool blue-grey"),
    AccentOption("graphite", "Graphite", "Crisp metallic grey"),
    AccentOption("obsidian", "Obsidian", "Deep volcanic grey"),
    AccentOption("onyx", "Onyx", "High-contrast monochrome"),
    AccentOption("titanium", "Titanium", "Brushed silver-grey"),
    AccentOption("indigo", "Indigo", "Deep twilight blue"),
    AccentOption("blue", "Blue", "Classic cobalt blue"),
    AccentOption("midnight", "Midnight", "Dark oceanic blue"),
    AccentOption("cyan", "Cyan", "Bright aqua cyan"),
    AccentOption("sky", "Sky", "Airy cerulean blue"),
    AccentOption("teal", "Teal", "Calm sea-green teal"),
    AccentOption("azure", "Azure", "Vivid sky-cobalt"),
    AccentOption("yellow", "Yellow", "Warm sunlit yellow"),
    AccentOption("lemon", "Lemon", "Crisp citrus yellow"),
    AccentOption("gold", "Gold", "Rich metallic gold"),
    AccentOption("amber", "Amber", "Warm honey amber"),
    AccentOption("sand", "Sand", "Soft desert beige"),
    AccentOption("sepia", "Sepia", "Warm paper brown"),
    AccentOption("mustard", "Mustard", "Earthy golden ochre"),
    AccentOption("red", "Red", "Bold crimson red"),
    AccentOption("crimson", "Crimson", "Deep ruby crimson"),
    AccentOption("ruby", "Ruby", "Jewel-toned red"),
    AccentOption("pink", "Pink", "Soft rose pink"),
    AccentOption("coral", "Coral", "Warm salmon coral"),
    AccentOption("burgundy", "Burgundy", "Deep wine red"),
    AccentOption("scarlet", "Scarlet", "Bright vermilion red"),
    AccentOption("orange", "Orange", "Vibrant tangerine"),
    AccentOption("deep_orange", "Deep Orange", "Fiery burnt orange"),
    AccentOption("tangerine", "Tangerine", "Bright citrus orange"),
    AccentOption("apricot", "Apricot", "Soft warm peach-orange"),
    AccentOption("copper", "Copper", "Burnished bronze"),
    AccentOption("peach", "Peach", "Gentle pastel coral"),
    AccentOption("terracotta", "Terracotta", "Warm clay red-orange"),
    AccentOption("green", "Green", "Fresh leaf green"),
    AccentOption("emerald", "Emerald", "Vivid jewel green"),
    AccentOption("mint", "Mint", "Cool pastel mint"),
    AccentOption("forest", "Forest", "Deep woodland green"),
    AccentOption("sage", "Sage", "Muted botanical green"),
    AccentOption("lime", "Lime", "Energetic chartreuse"),
    AccentOption("olive", "Olive", "Earthy moss green")
)

fun accentTitle(accent: String): String =
    ACCENT_OPTIONS.firstOrNull { it.key == accent }?.title ?: "Neutral"
