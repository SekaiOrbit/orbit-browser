package com.sekaiorbit.browser.security

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Resolves raw address bar input into a safe navigatable URL or search query URL.
 */
object UrlInputResolver {

    private const val HOME_URL = "https://duckduckgo.com"
    private const val SEARCH_PREFIX = "https://duckduckgo.com/?q="
    private val BLOCKED_SCHEMES = listOf("javascript:", "file:", "intent:", "content:")

    /**
     * Resolves [input] into an `http://` or `https://` URL.
     *
     * Blank input resolves to the default home URL. Dangerous schemes (`javascript:`, `file:`,
     * `intent:`, `content:`) are never returned raw and are instead treated as search queries.
     */
    fun resolve(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return HOME_URL
        }

        val lower = trimmed.lowercase()
        if (BLOCKED_SCHEMES.any { lower.startsWith(it) }) {
            return searchUrl(trimmed)
        }

        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return trimmed
        }

        val hasWhitespace = trimmed.any { it.isWhitespace() }
        if (!hasWhitespace && (trimmed.contains('.') || lower.startsWith("localhost"))) {
            return "https://$trimmed"
        }

        return searchUrl(trimmed)
    }

    private fun searchUrl(query: String): String {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        return "$SEARCH_PREFIX$encoded"
    }
}
