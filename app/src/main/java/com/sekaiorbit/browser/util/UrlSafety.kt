package com.sekaiorbit.browser.util

import java.net.URI
import java.util.Locale

/**
 * Single gate for URLs coming from untrusted sources: external intents, web content,
 * bookmark/history entries, restored tabs and address-bar input.
 */
object UrlSafety {
    private val BLOCKED_SCHEMES = listOf("javascript:", "file:", "intent:", "data:", "content:")

    fun isAllowedHttpUrl(raw: String?): Boolean = sanitizeLink(raw) != null

    fun sanitizeLink(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        val lower = trimmed.lowercase(Locale.ROOT)
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return null
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            val host = uri.host
            if ((scheme == "http" || scheme == "https") && !host.isNullOrEmpty()) trimmed else null
        } catch (_: Exception) {
            null
        }
    }

    fun hasBlockedScheme(raw: String): Boolean {
        val lower = raw.trim().lowercase(Locale.ROOT)
        return BLOCKED_SCHEMES.any { lower.startsWith(it) }
    }

    fun isMozillaAddonUrl(raw: String?): Boolean {
        val safe = sanitizeLink(raw) ?: return false
        return try {
            val uri = URI(safe)
            val host = uri.host?.lowercase(Locale.ROOT) ?: return false
            uri.scheme.equals("https", ignoreCase = true) &&
                (host == "addons.mozilla.org" || host.endsWith(".addons.mozilla.org"))
        } catch (_: Exception) {
            false
        }
    }
}
