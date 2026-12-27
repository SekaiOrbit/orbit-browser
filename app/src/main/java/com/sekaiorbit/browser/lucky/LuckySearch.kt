package com.sekaiorbit.browser.lucky

import java.net.URLEncoder

object LuckySearch {
    fun buildLuckyUrl(query: String): String {
        val clean = query.trim().removePrefix("!").trim()
        return "https://duckduckgo.com/?q=${URLEncoder.encode("! $clean", "UTF-8")}"
    }
}
