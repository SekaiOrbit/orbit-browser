package com.sekaiorbit.browser.security

import java.net.URI
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

/**
 * Thread-safe JNI bridge to Brave's `adblock-rust` engine (`liborbit_adblock.so`).
 * Falls back gracefully when the native library is unavailable (e.g. JVM unit tests).
 */
class BraveAdblockBridge {

    private val lock = ReentrantReadWriteLock()
    private var engineHandle: Long = 0L

    val isNativeAvailable: Boolean get() = nativeLoaded

    fun rebuildEngine(rules: List<String>) {
        if (!nativeLoaded) return
        val newHandle = runCatching {
            nativeCreateEngine(rules.toTypedArray())
        }.getOrDefault(0L)
        lock.write {
            val old = engineHandle
            engineHandle = newHandle
            if (old != 0L) {
                runCatching { nativeDestroyEngine(old) }
            }
        }
    }

    fun shouldBlock(url: String, sourceUrl: String, requestType: String): Boolean {
        if (!nativeLoaded || url.isBlank()) return false
        return lock.read {
            if (engineHandle == 0L) {
                false
            } else {
                runCatching {
                    nativeCheckUrl(engineHandle, url, sourceUrl, requestType)
                }.getOrDefault(false)
            }
        }
    }

    fun getCosmeticCss(url: String): String {
        if (!nativeLoaded || url.isBlank()) return ""
        return lock.read {
            if (engineHandle == 0L) {
                ""
            } else {
                runCatching {
                    nativeCosmeticCss(engineHandle, url)
                }.getOrDefault("")
            }
        }
    }

    fun destroy() {
        if (!nativeLoaded) return
        lock.write {
            if (engineHandle != 0L) {
                runCatching { nativeDestroyEngine(engineHandle) }
                engineHandle = 0L
            }
        }
    }

    private external fun nativeCreateEngine(rules: Array<String>): Long
    private external fun nativeCheckUrl(
        handle: Long,
        url: String,
        sourceUrl: String,
        requestType: String,
    ): Boolean
    private external fun nativeCosmeticCss(handle: Long, url: String): String
    private external fun nativeDestroyEngine(handle: Long)

    companion object {
        private val SECOND_LEVEL_TLDS = setOf("co", "com", "org", "net", "gov", "edu", "ac")

        private val nativeLoaded: Boolean = runCatching {
            System.loadLibrary("orbit_adblock")
            true
        }.getOrDefault(false)

        /**
         * Returns `true` when [url] and [sourceUrl] share the same registrable site/domain
         * (e.g. `m.youtube.com` and `www.youtube.com`).
         */
        fun isSameSite(url: String, sourceUrl: String): Boolean {
            val host = extractBaseDomain(url) ?: return false
            val sourceHost = extractBaseDomain(sourceUrl) ?: return false
            return host == sourceHost
        }

        /**
         * Brave-style request filter gate:
         * - In Standard mode (`aggressive == false`), skips `main_frame` and first-party (same-site)
         *   requests so core site scripts/APIs (like YouTube) load reliably.
         * - In Aggressive mode, evaluates all subresource requests.
         */
        fun shouldEvaluateRequest(
            url: String,
            sourceUrl: String,
            requestType: String,
            aggressive: Boolean,
        ): Boolean {
            if (url.isBlank()) return false
            if (aggressive) return true
            if (requestType == "main_frame") return false
            if (sourceUrl.isBlank()) return false
            return !isSameSite(url, sourceUrl)
        }

        private fun extractBaseDomain(rawUrl: String): String? {
            if (rawUrl.isBlank()) return null
            val host = runCatching { URI(rawUrl.trim()).host }
                .getOrNull()
                ?.trim()
                ?.lowercase()
                ?.removePrefix("www.")
                ?: return null
            if (host.isBlank()) return null
            val parts = host.split('.').filter { it.isNotEmpty() }
            if (parts.size <= 2) return host
            val secondLast = parts[parts.size - 2]
            return if (secondLast in SECOND_LEVEL_TLDS && parts.size >= 3) {
                parts.takeLast(3).joinToString(".")
            } else {
                parts.takeLast(2).joinToString(".")
            }
        }
    }
}
