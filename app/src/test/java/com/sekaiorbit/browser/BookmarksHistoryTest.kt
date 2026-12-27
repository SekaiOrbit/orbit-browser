package com.sekaiorbit.browser

import com.sekaiorbit.browser.bookmarks.Bookmark
import com.sekaiorbit.browser.bookmarks.BookmarkFolder
import com.sekaiorbit.browser.bookmarks.BookmarksImportExport
import com.sekaiorbit.browser.browser.BuiltInSearchEngine
import com.sekaiorbit.browser.browser.CustomSearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BookmarksHistoryTest {
    @Test
    fun netscapeBookmarkHtmlRoundTripRejectsUnsafeSchemes() {
        val folders = listOf(BookmarkFolder(id = 1L, name = "Dev"))
        val bookmarks = listOf(
            Bookmark(id = 1L, url = "https://github.com", title = "GitHub", folderId = 1L),
            Bookmark(id = 2L, url = "https://kotlinlang.org", title = "Kotlin", folderId = null)
        )
        val html = BookmarksImportExport.exportHtml(bookmarks, folders)
        val parsed = BookmarksImportExport.parseHtml(html + "\n<DT><A HREF=\"javascript:alert(1)\">Bad</A>")
        assertEquals(2, parsed.size)
        assertTrue(parsed.any { it.first == "https://github.com" && it.second == "GitHub" })
        assertTrue(parsed.any { it.first == "https://kotlinlang.org" && it.second == "Kotlin" })
    }

    @Test
    fun customAndBuiltInSearchEnginesFormatQueries() {
        val custom = CustomSearchEngine(name = "Kagi", urlTemplate = "https://kagi.com/search?q=%s")
        assertEquals("https://kagi.com/search?q=orbit", custom.buildQueryUrl("orbit"))
        assertEquals("https://duckduckgo.com/?q=orbit", BuiltInSearchEngine.DUCKDUCKGO.queryUrl("orbit"))
    }
}
