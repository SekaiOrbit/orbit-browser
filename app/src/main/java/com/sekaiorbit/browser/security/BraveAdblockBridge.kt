package com.sekaiorbit.browser.security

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
    private external fun nativeDestroyEngine(handle: Long)

    companion object {
        private val nativeLoaded: Boolean = runCatching {
            System.loadLibrary("orbit_adblock")
            true
        }.getOrDefault(false)
    }
}
