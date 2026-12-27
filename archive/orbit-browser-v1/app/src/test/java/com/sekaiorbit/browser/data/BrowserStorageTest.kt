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
        assertEquals(emptyList<CustomSearchEngine>(), defaults.customSearchEngines)
        assertNull(defaults.selectedCustomSearchId)
        assertFalse(defaults.showTabStrip)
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

    @Test
    fun bookmarkFoldersAndMoveToFolderWorkCorrectly() {
        val folder = BookmarkFolder(id = "folder-1", name = "Reading", createdAtMs = 1000L)
        assertEquals("folder-1", folder.id)
        assertEquals("Reading", folder.name)
        assertEquals(1000L, folder.createdAtMs)

        val bookmarks = listOf(
            BookmarkItem(url = "https://example.com", title = "Example", createdAt = 100L),
            BookmarkItem(url = "https://orbit.dev", title = "Orbit", createdAt = 200L),
        )
        assertNull(bookmarks[0].folderId)

        val moved = BrowserStorage.moveBookmarkToFolderInList(
            bookmarks,
            "https://example.com",
            folder.id
        )
        assertEquals(folder.id, moved[0].folderId)
        assertNull(moved[1].folderId)

        val cleared = BrowserStorage.clearBookmarkFolderInList(moved, folder.id)
        assertNull(cleared[0].folderId)
        assertNull(cleared[1].folderId)
    }

    @Test
    fun exportAndImportBookmarksHtmlFiltersUnsafeSchemes() {
        val folder = BookmarkFolder(id = "f1", name = "Tech & News", createdAtMs = 5_000L)
        val bookmarks = listOf(
            BookmarkItem(url = "https://example.com", title = "Example", createdAt = 1_000L),
            BookmarkItem(
                url = "https://orbit.dev/docs?a=1&b=2",
                title = "Orbit <Docs>",
                createdAt = 2_000L,
                folderId = "f1"
            ),
        )

        val exported = BrowserStorage.exportBookmarksToHtml(bookmarks, listOf(folder))
        assertTrue(exported.contains("<!DOCTYPE NETSCAPE-Bookmark-file-1>"))
        assertTrue(exported.contains("""<H3 ADD_DATE="5">Tech &amp; News</H3>"""))
        assertTrue(exported.contains("""<A HREF="https://orbit.dev/docs?a=1&amp;b=2" ADD_DATE="2">Orbit &lt;Docs&gt;</A>"""))

        val maliciousHtml = """
            <!DOCTYPE NETSCAPE-Bookmark-file-1>
            <DL><p>
                <DT><A HREF="https://safe.example.org">Safe Site</A>
                <DT><A HREF="http://legacy.example.org">Legacy HTTP</A>
                <DT><A HREF="javascript:alert(1)">XSS</A>
                <DT><A HREF="JAVASCRIPT:void(0)">XSS Upper</A>
                <DT><A HREF="file:///etc/passwd">Local File</A>
                <DT><A HREF="intent://scan/#Intent;end">Intent</A>
                <DT><A HREF="data:text/html,<script>alert(1)</script>">Data</A>
            </DL><p>
        """.trimIndent()

        val parsed = BrowserStorage.parseBookmarksHtml(maliciousHtml, timestamp = 9_999L)
        assertEquals(2, parsed.size)
        assertEquals("https://safe.example.org", parsed[0].url)
        assertEquals("Safe Site", parsed[0].title)
        assertEquals("http://legacy.example.org", parsed[1].url)
        assertEquals("Legacy HTTP", parsed[1].title)

        val (merged, importedCount) = BrowserStorage.mergeImportedBookmarks(
            existing = listOf(BookmarkItem("https://safe.example.org", "Existing", 1L)),
            html = maliciousHtml,
            timestamp = 9_999L
        )
        assertEquals(1, importedCount)
        assertEquals(2, merged.size)
    }

    @Test
    fun customSearchEngineStoresTemplateAndSelection() {
        val engine = CustomSearchEngine(
            id = "custom-1",
            name = "Kagi",
            queryUrlTemplate = "https://kagi.com/search?q=%s"
        )
        val settings = BrowserSettings(
            customSearchEngines = listOf(engine),
            selectedCustomSearchId = engine.id,
            showTabStrip = true,
        )
        assertEquals(1, settings.customSearchEngines.size)
        assertEquals("https://kagi.com/search?q=%s", settings.customSearchEngines.first().queryUrlTemplate)
        assertEquals("custom-1", settings.selectedCustomSearchId)
        assertTrue(settings.showTabStrip)
    }

    @Test
    fun siteCookiePolicyNormalizesHostsAndUpdatesMap() {
        assertEquals("Default", SiteCookiePolicy.DEFAULT.label)
        assertEquals("Allow", SiteCookiePolicy.ALLOW.label)
        assertEquals("Block", SiteCookiePolicy.BLOCK.label)
        assertEquals("Session only", SiteCookiePolicy.SESSION_ONLY.label)

        assertEquals("example.com", BrowserStorage.normalizeSiteHost("  https://Example.COM:8443/path?x=1  "))

        val afterAllow = BrowserStorage.updateSiteCookiePoliciesMap(
            emptyMap(),
            "Example.COM",
            SiteCookiePolicy.ALLOW
        )
        assertEquals(mapOf("example.com" to SiteCookiePolicy.ALLOW), afterAllow)

        val afterSession = BrowserStorage.updateSiteCookiePoliciesMap(
            afterAllow,
            "https://example.com/login",
            SiteCookiePolicy.SESSION_ONLY
        )
        assertEquals(mapOf("example.com" to SiteCookiePolicy.SESSION_ONLY), afterSession)

        val afterDefault = BrowserStorage.updateSiteCookiePoliciesMap(
            afterSession,
            "example.com",
            SiteCookiePolicy.DEFAULT
        )
        assertTrue(afterDefault.isEmpty())
    }
}
