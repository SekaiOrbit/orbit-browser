package com.sekaiorbit.browser.security

/**
 * Policy decision for an outgoing navigation request from the engine.
 */
enum class OutgoingLinkDecision {
    ALLOW_IN_ENGINE,
    BLOCK,
    ASK_EXTERNAL_APP,
}

/**
 * Validates external URIs received from other apps via VIEW intents, and classifies outgoing
 * navigation requests from the engine.
 *
 * Only `http://` and `https://` URIs with a non-empty host are allowed for incoming VIEW intents.
 * Dangerous schemes such as `javascript:`, `file:`, `intent:`, `content:`, and `data:`
 * are rejected by returning `null`.
 */
object ExternalLinkValidator {

    private val ENGINE_SCHEMES = listOf("http://", "https://")
    private val BLOCKED_OUTGOING_SCHEMES = listOf(
        "javascript:",
        "file:",
        "content:",
        "data:",
        "blob:",
        "filesystem:",
        "view-source:",
        "jar:",
        "resource:",
        "moz-extension:",
        "about:",
    )

    private fun stripControlChars(s: String): String = s.filter { it > ' ' }

    /**
     * Classifies an outgoing URI [uriString] from the engine.
     *
     * - `http://`, `https://`, and `about:blank` are allowed in-engine.
     * - `javascript:`, `file:`, `content:`, `data:`, `blob:`, `filesystem:`, `view-source:`,
     *   `jar:`, `resource:`, `moz-extension:`, other `about:` URIs, and null/blank URIs are blocked.
     * - Any other scheme (e.g. `intent:`, `mailto:`, `tel:`) prompts for an external app only
     *   when [hasUserGesture] is `true`, and is blocked otherwise.
     */
    fun classifyOutgoingUri(uriString: String?, hasUserGesture: Boolean): OutgoingLinkDecision {
        val trimmed = uriString?.trim()
        if (trimmed.isNullOrEmpty()) {
            return OutgoingLinkDecision.BLOCK
        }

        val normalized = stripControlChars(trimmed).lowercase()
        if (normalized == "about:blank" || ENGINE_SCHEMES.any { normalized.startsWith(it) }) {
            return OutgoingLinkDecision.ALLOW_IN_ENGINE
        }
        if (BLOCKED_OUTGOING_SCHEMES.any { normalized.startsWith(it) }) {
            return OutgoingLinkDecision.BLOCK
        }

        return if (hasUserGesture) {
            OutgoingLinkDecision.ASK_EXTERNAL_APP
        } else {
            OutgoingLinkDecision.BLOCK
        }
    }

    /**
     * Returns the trimmed [uriString] if it is a valid `http://` or `https://` URI with a
     * non-empty host, or `null` otherwise.
     */
    fun validateExternalUri(uriString: String?): String? {
        val trimmed = uriString?.trim() ?: return null
        if (trimmed.isEmpty() || trimmed.any { it == '\r' || it == '\n' || it == '\t' }) {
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

        if (authority.isEmpty() ||
            authority.any { it.isWhitespace() } ||
            authority.contains('\\') ||
            authority.contains('@')
        ) {
            return null
        }

        val hasValidHost = if (authority.startsWith("[")) {
            authority.indexOf(']') > 1
        } else {
            authority.substringBefore(':').isNotEmpty()
        }

        return if (hasValidHost) trimmed else null
    }
}
