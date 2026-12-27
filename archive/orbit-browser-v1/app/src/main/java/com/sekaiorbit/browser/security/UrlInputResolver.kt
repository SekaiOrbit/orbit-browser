package com.sekaiorbit.browser.security

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Resolves raw address bar input into a safe navigatable URL or search query URL.
 */
object UrlInputResolver {

    private const val DEFAULT_HOME_URL = "https://duckduckgo.com"
    private const val DEFAULT_SEARCH_BASE_URL = "https://duckduckgo.com/?q="
    private val BLOCKED_SCHEMES = listOf("javascript:", "file:", "intent:", "content:")
    private val TRACKING_PARAMS = setOf(
        "fbclid", "gclid", "dclid", "msclkid", "mc_eid", "igshid", "si", "oly_enc_id",
        "oly_anon_id", "_hsenc", "_hsmi", "vero_id", "wickedid", "yclid"
    )

    /**
     * Strips common tracking query parameters (such as `utm_*`, `fbclid`, `gclid`) from [url].
     */
    fun stripTrackingParams(url: String): String {
        val trimmed = url.trim()
        val qIndex = trimmed.indexOf('?')
        if (qIndex < 0) return trimmed

        val hashIndex = trimmed.indexOf('#', startIndex = qIndex)
        val base = trimmed.substring(0, qIndex)
        val query = if (hashIndex >= 0) trimmed.substring(qIndex + 1, hashIndex) else trimmed.substring(qIndex + 1)
        val fragment = if (hashIndex >= 0) trimmed.substring(hashIndex) else ""

        val kept = query.split('&').filter { part ->
            if (part.isEmpty()) return@filter false
            val key = part.substringBefore('=').lowercase()
            !key.startsWith("utm_") && key !in TRACKING_PARAMS
        }

        return if (kept.isEmpty()) {
            "$base$fragment"
        } else {
            "$base?${kept.joinToString("&")}$fragment"
        }
    }

    /**
     * Resolves [input] into an `http://` or `https://` URL using [searchBaseUrl] for search queries.
     *
     * Blank input resolves to the base URL derived from [searchBaseUrl]. Dangerous schemes
     * (`javascript:`, `file:`, `intent:`, `content:`) are never returned raw and are instead
     * treated as search queries.
     */
    fun resolve(
        input: String,
        searchBaseUrl: String = DEFAULT_SEARCH_BASE_URL
    ): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return searchBaseUrl.substringBefore("?").ifEmpty { DEFAULT_HOME_URL }
        }

        val lower = trimmed.lowercase()
        if (BLOCKED_SCHEMES.any { lower.startsWith(it) }) {
            return searchUrl(trimmed, searchBaseUrl)
        }

        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return trimmed
        }

        val hasWhitespace = trimmed.any { it.isWhitespace() }
        if (!hasWhitespace && (trimmed.contains('.') || lower.startsWith("localhost"))) {
            return "https://$trimmed"
        }

        return searchUrl(trimmed, searchBaseUrl)
    }

    private fun searchUrl(query: String, searchBaseUrl: String): String {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        return "$searchBaseUrl$encoded"
    }
}
