package com.sekaiorbit.browser.bookmarks

object BookmarksImportExport {
    private val anchorRegex = Regex("""<A\s+[^>]*HREF="([^"]+)"[^>]*>(.*?)</A>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    fun exportHtml(bookmarks: List<Bookmark>, folders: List<BookmarkFolder>): String {
        val sb = StringBuilder()
        sb.appendLine("<!DOCTYPE NETSCAPE-Bookmark-file-1>")
        sb.appendLine("<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">")
        sb.appendLine("<TITLE>Bookmarks</TITLE>")
        sb.appendLine("<H1>Bookmarks</H1>")
        sb.appendLine("<DL><p>")

        val rootBookmarks = bookmarks.filter { it.folderId == null }
        rootBookmarks.forEach { b ->
            sb.appendLine("    <DT><A HREF=\"${escapeHtml(b.url)}\">${escapeHtml(b.title.ifBlank { b.url })}</A>")
        }

        folders.forEach { folder ->
            sb.appendLine("    <DT><H3>${escapeHtml(folder.name)}</H3>")
            sb.appendLine("    <DL><p>")
            bookmarks.filter { it.folderId == folder.id }.forEach { b ->
                sb.appendLine("        <DT><A HREF=\"${escapeHtml(b.url)}\">${escapeHtml(b.title.ifBlank { b.url })}</A>")
            }
            sb.appendLine("    </DL><p>")
        }

        sb.appendLine("</DL><p>")
        return sb.toString()
    }

    fun parseHtml(html: String): List<Pair<String, String>> {
        val results = mutableListOf<Pair<String, String>>()
        anchorRegex.findAll(html).forEach { match ->
            val url = match.groupValues[1].trim()
            if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
                val title = match.groupValues[2].replace(Regex("<[^>]+>"), "").trim().ifBlank { url }
                results += url to title
            }
        }
        return results
    }

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
