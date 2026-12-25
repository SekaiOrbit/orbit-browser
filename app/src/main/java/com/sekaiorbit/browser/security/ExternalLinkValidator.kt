package com.sekaiorbit.browser.security

/**
 * Validates external URIs received from other apps via VIEW intents.
 *
 * Only `http://` and `https://` URIs with a non-empty host are allowed.
 * Dangerous schemes such as `javascript:`, `file:`, `intent:`, `content:`, and `data:`
 * are rejected by returning `null`.
 */
object ExternalLinkValidator {

    /**
     * Returns the trimmed [uriString] if it is a valid `http://` or `https://` URI with a
     * non-empty host, or `null` otherwise.
     */
    fun validateExternalUri(uriString: String?): String? {
        val trimmed = uriString?.trim() ?: return null
        if (trimmed.isEmpty()) {
            return null
        }

        val lower = trimmed.lowercase()
        val schemeLength = when {
            lower.startsWith("https://") -> 8
            lower.startsWith("http://") -> 7
            else -> return null
        }

        val remainder = trimmed.substring(schemeLength)
        val authorityEnd = remainder.indexOfAny(charArrayOf('/', '?', '#'))
            .let { if (it == -1) remainder.length else it }
        val authority = remainder.substring(0, authorityEnd)

        if (authority.isEmpty() || authority.any { it.isWhitespace() }) {
            return null
        }

        val hostPort = authority.substringAfterLast('@')
        if (hostPort.isEmpty()) {
            return null
        }

        val hasValidHost = if (hostPort.startsWith("[")) {
            hostPort.indexOf(']') > 1
        } else {
            hostPort.substringBefore(':').isNotEmpty()
        }

        return if (hasValidHost) trimmed else null
    }
}
