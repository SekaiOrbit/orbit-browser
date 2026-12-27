package com.sekaiorbit.browser.blocker

import android.content.Context
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.util.extractHost
import com.sekaiorbit.browser.util.registeredDomain
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

enum class BlockerMode(val key: String, val label: String) {
    OFF("off", "Off"),
    STANDARD("standard", "Standard"),
    STRICT("strict", "Strict")
}

data class BlockedEvent(
    val host: String,
    val url: String,
    val timestamp: Long = System.currentTimeMillis()
)

class WebsiteBlockerManager(context: Context) {
    private val prefs = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
    private val blockedHosts = ConcurrentHashMap.newKeySet<String>().apply {
        addAll(defaultAdAndTrackerHosts)
        addAll(prefs.getStringSet(PREF_CUSTOM_BLOCKED, emptySet()).orEmpty())
    }
    private val allowlistedHosts = ConcurrentHashMap.newKeySet<String>().apply {
        addAll(prefs.getStringSet(PREF_ALLOWLISTED, emptySet()).orEmpty())
    }

    private val _mode = MutableStateFlow(loadMode())
    val mode: StateFlow<BlockerMode> = _mode.asStateFlow()

    private val _blockedCount = MutableStateFlow(0)
    val blockedCount: StateFlow<Int> = _blockedCount.asStateFlow()

    private val _recentBlocked = MutableStateFlow<List<BlockedEvent>>(emptyList())
    val recentBlocked: StateFlow<List<BlockedEvent>> = _recentBlocked.asStateFlow()

    private fun loadMode(): BlockerMode {
        val raw = prefs.getString(PREF_BLOCKER_MODE, BlockerMode.STANDARD.key)
        return BlockerMode.entries.firstOrNull { it.key == raw } ?: BlockerMode.STANDARD
    }

    fun setMode(next: BlockerMode) {
        prefs.edit().putString(PREF_BLOCKER_MODE, next.key).apply()
        _mode.value = next
    }

    fun listCustomBlocked(): List<String> =
        prefs.getStringSet(PREF_CUSTOM_BLOCKED, emptySet()).orEmpty().sorted()

    fun listAllowlisted(): List<String> =
        allowlistedHosts.toList().sorted()

    fun snapshotBlockedHosts(): List<String> = blockedHosts.toList()

    fun recordBlockedFromEngine(host: String, url: String) {
        _blockedCount.update { it + 1 }
        _recentBlocked.update { list ->
            (listOf(BlockedEvent(host, url)) + list).take(60)
        }
    }

    fun addCustomBlocked(domain: String) {
        val host = extractHost(domain)
        if (host.isBlank()) return
        val next = listCustomBlocked().toMutableSet().apply { add(host) }
        prefs.edit().putStringSet(PREF_CUSTOM_BLOCKED, next).apply()
        blockedHosts.add(host)
    }

    fun removeCustomBlocked(domain: String) {
        val host = extractHost(domain)
        val next = listCustomBlocked().toMutableSet().apply { remove(host) }
        prefs.edit().putStringSet(PREF_CUSTOM_BLOCKED, next).apply()
        if (host !in defaultAdAndTrackerHosts) {
            blockedHosts.remove(host)
        }
    }

    fun toggleAllowlist(hostOrUrl: String): Boolean {
        val host = extractHost(hostOrUrl)
        if (host.isBlank()) return false
        val added = if (allowlistedHosts.contains(host)) {
            allowlistedHosts.remove(host)
            false
        } else {
            allowlistedHosts.add(host)
            true
        }
        prefs.edit().putStringSet(PREF_ALLOWLISTED, allowlistedHosts.toSet()).apply()
        return added
    }

    fun shouldBlock(requestUrl: String, pageUrl: String = ""): Boolean {
        val currentMode = _mode.value
        if (currentMode == BlockerMode.OFF) return false
        val reqHost = extractHost(requestUrl)
        if (reqHost.isBlank()) return false
        val pageHost = extractHost(pageUrl)
        if (pageHost.isNotBlank() && allowlistedHosts.contains(pageHost)) return false

        val isFirstParty = pageHost.isNotBlank() && registeredDomain(reqHost) == registeredDomain(pageHost)
        if (currentMode == BlockerMode.STANDARD && isFirstParty) return false

        val matched = matchesDomainSet(reqHost, blockedHosts)
        if (matched) {
            _blockedCount.update { it + 1 }
            _recentBlocked.update { list ->
                (listOf(BlockedEvent(reqHost, requestUrl)) + list).take(60)
            }
        }
        return matched
    }

    companion object {
        private const val PREF_BLOCKER_MODE = "website_blocker_mode"
        private const val PREF_CUSTOM_BLOCKED = "website_blocker_custom_hosts"
        private const val PREF_ALLOWLISTED = "website_blocker_allowlist"

        fun matchesDomainSet(host: String, domains: Set<String>): Boolean {
            var current = host
            while (current.isNotEmpty()) {
                if (domains.contains(current)) return true
                val dot = current.indexOf('.')
                if (dot < 0) break
                current = current.substring(dot + 1)
            }
            return false
        }

        private val defaultAdAndTrackerHosts = setOf(
            "doubleclick.net",
            "googleadservices.com",
            "googlesyndication.com",
            "google-analytics.com",
            "googletagmanager.com",
            "adservice.google.com",
            "ads.youtube.com",
            "scorecardresearch.com",
            "taboola.com",
            "outbrain.com",
            "criteo.com",
            "pubmatic.com",
            "rubiconproject.com",
            "openx.net",
            "adnxs.com",
            "facebook.net"
        )
    }
}
