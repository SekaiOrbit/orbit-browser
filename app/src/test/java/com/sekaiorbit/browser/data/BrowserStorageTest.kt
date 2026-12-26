package com.sekaiorbit.browser.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserStorageTest {

    @Test
    fun browserSettingsDefaultsAreExpected() {
        val defaults = BrowserSettings()
        assertTrue(defaults.httpsOnly)
        assertFalse(defaults.trackerBlocking)
        assertTrue(defaults.javaScriptEnabled)
        assertFalse(defaults.desktopMode)
        assertEquals(ThemeMode.SYSTEM, defaults.themeMode)
        assertEquals(ColorPalette.DEFAULT, defaults.colorPalette)
        assertEquals(0, defaults.accentColorIndex)
        assertEquals(2, defaults.surfaceIntensity)
        assertFalse(defaults.useCustomTheme)
        assertEquals(0xFF315DA8L, defaults.customLightPrimaryHex)
        assertEquals(0xFFF8F9FFL, defaults.customLightSurfaceHex)
        assertEquals(0xFFADC6FFL, defaults.customDarkPrimaryHex)
        assertEquals(0xFF11131AL, defaults.customDarkSurfaceHex)
        assertEquals("default", defaults.selectedAppIconId)
        assertFalse(defaults.amoledDark)
        assertTrue(defaults.dynamicColor)
        assertFalse(defaults.toolbarAtBottom)
        assertFalse(defaults.compactToolbar)
        assertEquals(SearchEngine.DUCKDUCKGO, defaults.searchEngine)
        assertEquals("about:blank", BrowserSettings.DEFAULT_HOME_PAGE)
        assertEquals(BrowserSettings.DEFAULT_HOME_PAGE, defaults.homePageUrl)
        assertNull(defaults.homepageImagePath)
        assertFalse(defaults.homepageFullBrightness)
        assertTrue(defaults.showHomeShortcuts)
        assertTrue(defaults.showHomeQuickActions)
        assertTrue(defaults.showHomeGreeting)
        assertTrue(defaults.stripTrackingParams)
        assertFalse(defaults.blockScreenshots)
        assertFalse(defaults.clearDataOnExit)
        assertTrue(defaults.automaticFontSize)
        assertEquals(100, defaults.fontSizePercent)
        assertFalse(defaults.forceZoom)
        assertFalse(defaults.quickDownload)
        assertFalse(defaults.downloadWifiOnly)
        assertFalse(defaults.keepScreenOnDownloads)
        assertTrue(defaults.autoUpdateExtensions)
        assertTrue(defaults.wifiOnlyExtensionUpdates)
        assertEquals(DohProvider.OFF, defaults.dohProvider)
        assertEquals("", defaults.dohCustomUrl)
        assertTrue(defaults.globalPrivacyControl)
        assertTrue(defaults.fingerprintingProtection)
        assertTrue(defaults.webrtcLeakProtection)
        assertFalse(defaults.appLockEnabled)
        assertTrue(defaults.incognitoKeyboard)
        assertFalse(defaults.autoClearClipboard)
    }

    @Test
    fun dohProviderPresetsAreValid() {
        assertEquals("Off", DohProvider.OFF.label)
        assertEquals("", DohProvider.OFF.url)
        assertEquals("Cloudflare", DohProvider.CLOUDFLARE.label)
        assertEquals("https://cloudflare-dns.com/dns-query", DohProvider.CLOUDFLARE.url)
        assertEquals("Google", DohProvider.GOOGLE.label)
        assertEquals("https://dns.google/dns-query", DohProvider.GOOGLE.url)
        assertEquals("Quad9", DohProvider.QUAD9.label)
        assertEquals("https://dns.quad9.net/dns-query", DohProvider.QUAD9.url)
        assertEquals("Custom", DohProvider.CUSTOM.label)
        assertEquals("", DohProvider.CUSTOM.url)
    }

    @Test
    fun searchEngineTemplatesAreValid() {
        assertEquals("DuckDuckGo", SearchEngine.DUCKDUCKGO.label)
        assertEquals("https://duckduckgo.com/?q=", SearchEngine.DUCKDUCKGO.searchUrlTemplate)
        assertEquals("Startpage", SearchEngine.STARTPAGE.label)
        assertEquals("https://www.startpage.com/sp/search?query=", SearchEngine.STARTPAGE.searchUrlTemplate)
        assertEquals("Brave", SearchEngine.BRAVE.label)
        assertEquals("https://search.brave.com/search?q=", SearchEngine.BRAVE.searchUrlTemplate)
        assertEquals("Google", SearchEngine.GOOGLE.label)
        assertEquals("https://www.google.com/search?q=", SearchEngine.GOOGLE.searchUrlTemplate)
    }

    @Test
    fun toggleBookmarkInListAddsRemovesAndIgnoresBlank() {
        val initial = emptyList<BookmarkItem>()

        val afterBlank = BrowserStorage.toggleBookmarkInList(initial, "   ", "Blank", 100L)
        assertEquals(emptyList<BookmarkItem>(), afterBlank)

        val afterAdd = BrowserStorage.toggleBookmarkInList(
            afterBlank,
            "https://example.com",
            "Example",
            200L
        )
        assertEquals(
            listOf(BookmarkItem("https://example.com", "Example", 200L)),
            afterAdd
        )

        val afterSecondAdd = BrowserStorage.toggleBookmarkInList(
            afterAdd,
            "https://orbit.dev",
            "",
            300L
        )
        assertEquals(2, afterSecondAdd.size)
        assertEquals("https://orbit.dev", afterSecondAdd.first().url)
        assertEquals("https://orbit.dev", afterSecondAdd.first().title)

        val afterRemove = BrowserStorage.toggleBookmarkInList(
            afterSecondAdd,
            "https://example.com",
            "Example",
            400L
        )
        assertEquals(
            listOf(BookmarkItem("https://orbit.dev", "https://orbit.dev", 300L)),
            afterRemove
        )
    }

    @Test
    fun addOrUpdateHistoryFiltersBlankAndAboutBlank() {
        val initial = listOf(HistoryItem("https://example.com", "Example", 100L))

        assertEquals(initial, BrowserStorage.addOrUpdateHistory(initial, "", "Empty", 200L))
        assertEquals(initial, BrowserStorage.addOrUpdateHistory(initial, "   ", "Spaces", 200L))
        assertEquals(initial, BrowserStorage.addOrUpdateHistory(initial, "about:blank", "Blank", 200L))
        assertEquals(initial, BrowserStorage.addOrUpdateHistory(initial, "ABOUT:BLANK", "Blank", 200L))
    }

    @Test
    fun addOrUpdateHistoryDeduplicatesConsecutiveVisits() {
        val first = BrowserStorage.addOrUpdateHistory(
            emptyList(),
            "https://example.com",
            "Loading...",
            100L
        )
        val updated = BrowserStorage.addOrUpdateHistory(
            first,
            "https://example.com",
            "Example Home",
            200L
        )
        assertEquals(1, updated.size)
        assertEquals(HistoryItem("https://example.com", "Example Home", 200L), updated.first())

        val secondSite = BrowserStorage.addOrUpdateHistory(
            updated,
            "https://duckduckgo.com",
            "DuckDuckGo",
            300L
        )
        assertEquals(2, secondSite.size)
        assertEquals("https://duckduckgo.com", secondSite[0].url)
        assertEquals("https://example.com", secondSite[1].url)
    }

    @Test
    fun addOrUpdateHistoryCapsAt200Items() {
        var history = emptyList<HistoryItem>()
        for (i in 1..250) {
            history = BrowserStorage.addOrUpdateHistory(
                history,
                "https://example.com/$i",
                "Page $i",
                i.toLong()
            )
        }

        assertEquals(200, history.size)
        assertEquals("https://example.com/250", history.first().url)
        assertEquals("https://example.com/51", history.last().url)
    }
}
