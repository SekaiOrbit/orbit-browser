package com.sekaiorbit.browser.browser

import java.net.URLEncoder

enum class BuiltInSearchEngine(
    val key: String,
    val title: String,
    val description: String,
    val homeUrl: String,
    private val queryPrefix: String
) {
    DUCKDUCKGO("duckduckgo", "DuckDuckGo", "Private search by default", "https://duckduckgo.com", "https://duckduckgo.com/?q="),
    BRAVE("brave", "Brave Search", "Independent search index", "https://search.brave.com", "https://search.brave.com/search?q="),
    ECOSIA("ecosia", "Ecosia", "Search that plants trees", "https://www.ecosia.org", "https://www.ecosia.org/search?q="),
    GOOGLE("google", "Google", "Google web search", "https://www.google.com", "https://www.google.com/search?q=");

    fun queryUrl(rawQuery: String): String = queryPrefix + URLEncoder.encode(rawQuery, "UTF-8")

    companion object {
        val DEFAULT: BuiltInSearchEngine get() = DUCKDUCKGO

        fun of(key: String?): BuiltInSearchEngine? = entries.firstOrNull { it.key == key }
    }
}
