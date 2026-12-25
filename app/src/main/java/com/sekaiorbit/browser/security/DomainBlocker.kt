package com.sekaiorbit.browser.security

import java.net.URI

/**
 * Pure domain-matching helper for Website Blocker.
 * Checks exact host and parent domain suffixes (e.g. `m.example.com` matches `example.com`).
 */
object DomainBlocker {

    /**
     * Normalizes a raw user-entered domain or URL into a lowercase host string.
     */
    fun normalizeDomain(raw: String): String? {
        val trimmed = raw.trim().lowercase()
        if (trimmed.isEmpty()) return null

        val candidate = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        val host = runCatching { URI(candidate).host }.getOrNull()?.trim()?.lowercase()
        if (host.isNullOrBlank() || host.any { it.isWhitespace() } || !host.contains('.')) {
            return null
        }
        return host.removePrefix("www.")
    }

    /**
     * Returns `true` if [url] belongs to any domain in [blockedDomains].
     */
    fun isUrlBlocked(url: String?, blockedDomains: Set<String>): Boolean {
        if (url.isNullOrBlank() || blockedDomains.isEmpty()) return false
        val host = runCatching { URI(url.trim()).host }.getOrNull()?.lowercase() ?: return false
        if (host.isBlank()) return false

        var current: String? = host
        while (current != null) {
            if (current in blockedDomains) return true
            val dot = current.indexOf('.')
            current = if (dot >= 0 && dot + 1 < current.length) {
                current.substring(dot + 1)
            } else {
                null
            }
        }
        return false
    }

    /**
     * Parses a standard `hosts` file format (`0.0.0.0 example.com` or `127.0.0.1 example.com`).
     */
    fun parseHostsContent(content: String): Set<String> {
        val result = HashSet<String>(4096)
        content.lineSequence().forEach { rawLine ->
            val line = rawLine.substringBefore('#').trim()
            if (line.isEmpty()) return@forEach
            val parts = line.split(Regex("\\s+"))
            val domain = when {
                parts.size >= 2 && (parts[0] == "0.0.0.0" || parts[0] == "127.0.0.1") -> parts[1]
                parts.size == 1 -> parts[0]
                else -> return@forEach
            }.lowercase()

            if (domain != "localhost" &&
                domain != "localhost.localdomain" &&
                domain != "broadcasthost" &&
                domain != "local" &&
                domain.contains('.')
            ) {
                result.add(domain)
            }
        }
        return result
    }
}
