package com.sekaiorbit.browser.data

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

enum class AdblockMode(val label: String, val description: String) {
    OFF("Off", "No ad or tracker filtering"),
    STANDARD("Standard", "Blocks third-party ads and trackers"),
    AGGRESSIVE("Aggressive", "Blocks all ads, trackers, and annoyances"),
}

enum class AdblockFilterList(
    val id: String,
    val title: String,
    val description: String,
    val sourceUrl: String,
    val fallbackUrl: String? = null,
    val defaultEnabled: Boolean,
) {
    EASYLIST(
        id = "easylist",
        title = "EasyList",
        description = "Primary ad-blocking filter list",
        sourceUrl = "https://easylist.to/easylist/easylist.txt",
        fallbackUrl = "https://easylist-downloads.adblockplus.org/easylist.txt",
        defaultEnabled = true,
    ),
    EASYPRIVACY(
        id = "easyprivacy",
        title = "EasyPrivacy",
        description = "Blocks analytics, telemetry, and tracking scripts",
        sourceUrl = "https://easylist.to/easylist/easyprivacy.txt",
        fallbackUrl = "https://easylist-downloads.adblockplus.org/easyprivacy.txt",
        defaultEnabled = true,
    ),
    PETER_LOWE(
        id = "peter_lowe",
        title = "Peter Lowe's List",
        description = "Compact list of ad and tracking servers",
        sourceUrl = "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=adblockplus&showintro=0&mimetype=plaintext",
        fallbackUrl = "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=adblockplus&showintro=0",
        defaultEnabled = true,
    ),
    FANBOY_ANNOYANCE(
        id = "fanboy_annoyance",
        title = "Fanboy's Annoyance List",
        description = "Blocks cookie banners, popups, and social widgets",
        sourceUrl = "https://secure.fanboy.co.nz/fanboy-annoyance.txt",
        fallbackUrl = "https://easylist-downloads.adblockplus.org/fanboy-annoyance.txt",
        defaultEnabled = false,
    ),
}

data class AdblockState(
    val mode: AdblockMode = AdblockMode.STANDARD,
    val enabledLists: Set<AdblockFilterList> = AdblockFilterList.entries
        .filter { it.defaultEnabled }
        .toSet(),
    val downloadedLists: Set<AdblockFilterList> = emptySet(),
    val downloadingLists: Set<AdblockFilterList> = emptySet(),
    val customRules: List<String> = emptyList(),
    val blockedCount: Long = 0L,
    val activeRulesCount: Int = AdblockRepository.BUILTIN_STARTER_RULES.size,
    val cosmeticFiltering: Boolean = true,
    val lastError: String? = null,
)

/**
 * Manages Brave `adblock-rust` filter lists, custom ABP rules, and blocked-request stats.
 */
class AdblockRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val listsDir = File(appContext.filesDir, "adblock_lists").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<AdblockState> = _state.asStateFlow()

    private val _compiledRules = MutableStateFlow(collectActiveRules(_state.value))
    val compiledRules: StateFlow<List<String>> = _compiledRules.asStateFlow()

    fun setMode(mode: AdblockMode) {
        _state.update { it.copy(mode = mode) }
        persistState()
        refreshCompiledRules()
    }

    fun setCosmeticFiltering(enabled: Boolean) {
        _state.update { it.copy(cosmeticFiltering = enabled) }
        persistState()
    }

    fun toggleFilterList(list: AdblockFilterList, enabled: Boolean) {
        _state.update { current ->
            val next = if (enabled) current.enabledLists + list else current.enabledLists - list
            current.copy(enabledLists = next)
        }
        persistState()
        refreshCompiledRules()
        if (enabled && list !in _state.value.downloadedLists) {
            downloadFilterList(list)
        }
    }

    fun downloadFilterList(list: AdblockFilterList) {
        if (list in _state.value.downloadingLists) return
        _state.update {
            it.copy(
                downloadingLists = it.downloadingLists + list,
                lastError = null,
            )
        }
        scope.launch {
            var errorMsg: String? = null
            val urlsToTry = listOfNotNull(list.sourceUrl, list.fallbackUrl)
            var saved = false
            OrbitLogger.i("FilterList", "Downloading ${list.title}...")
            for (url in urlsToTry) {
                OrbitLogger.i("FilterList", "Trying $url")
                val attempt = runCatching { fetchFilterRules(url) }
                val rules = attempt.getOrNull()
                if (rules != null && rules.isNotEmpty()) {
                    val targetFile = File(listsDir, "${list.id}.txt")
                    val tempFile = File(listsDir, "${list.id}.txt.tmp")
                    tempFile.writeText(rules.joinToString("\n"))
                    if (!tempFile.renameTo(targetFile)) {
                        targetFile.writeText(tempFile.readText())
                        tempFile.delete()
                    }
                    OrbitLogger.i("FilterList", "Saved ${rules.size} rules for ${list.title}")
                    saved = true
                    break
                } else {
                    val ex = attempt.exceptionOrNull()
                    errorMsg = ex?.message ?: "Empty filter list"
                    OrbitLogger.e("FilterList", "Failed $url", ex)
                }
            }
            _state.update {
                it.copy(
                    downloadingLists = it.downloadingLists - list,
                    downloadedLists = scanDownloadedLists(),
                    lastError = if (saved) null else "Failed to download ${list.title}: ${errorMsg ?: "Network error"}",
                )
            }
            refreshCompiledRules()
        }
    }

    private fun fetchFilterRules(initialUrl: String): List<String> {
        var currentUrl = initialUrl
        repeat(4) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 20_000
                readTimeout = 45_000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android 14; Mobile) OrbitBrowser/1.0")
                setRequestProperty("Accept", "text/plain, */*")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val next = conn.getHeaderField("Location")
                    if (!next.isNullOrBlank()) {
                        currentUrl = URL(URL(currentUrl), next).toString()
                        return@repeat
                    }
                }
                if (code !in 200..299) {
                    throw IllegalStateException("HTTP $code")
                }
                return conn.inputStream.bufferedReader().useLines { lines ->
                    lines.map { it.trim() }
                        .filter { isValidFilterRule(it) }
                        .take(MAX_RULES_PER_LIST)
                        .toList()
                }
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Too many redirects")
    }

    fun addCustomRule(rawRule: String): Boolean {
        val rule = rawRule.trim()
        if (!isValidFilterRule(rule)) return false
        _state.update { current ->
            if (rule in current.customRules) current else current.copy(customRules = current.customRules + rule)
        }
        persistState()
        refreshCompiledRules()
        return true
    }

    fun removeCustomRule(rule: String) {
        _state.update { current ->
            current.copy(customRules = current.customRules - rule)
        }
        persistState()
        refreshCompiledRules()
    }

    fun incrementBlockedCount() {
        _state.update { current ->
            val next = current.blockedCount + 1L
            if (next % 10L == 0L) {
                prefs.edit().putLong(KEY_BLOCKED_COUNT, next).apply()
            }
            current.copy(blockedCount = next)
        }
    }

    private fun refreshCompiledRules() {
        val rules = collectActiveRules(_state.value)
        _compiledRules.value = rules
        _state.update { it.copy(activeRulesCount = rules.size) }
        OrbitLogger.i("FilterList", "Compiled ${rules.size} active rules (mode=${_state.value.mode})")
    }

    private fun collectActiveRules(current: AdblockState): List<String> {
        if (current.mode == AdblockMode.OFF) return emptyList()
        val combined = LinkedHashSet<String>(BUILTIN_STARTER_RULES.size + 1024)
        combined.addAll(BUILTIN_STARTER_RULES)
        for (list in current.enabledLists) {
            val file = File(listsDir, "${list.id}.txt")
            if (file.exists()) {
                runCatching {
                    file.forEachLine { line ->
                        val trimmed = line.trim()
                        if (isValidFilterRule(trimmed)) {
                            combined.add(trimmed)
                        }
                    }
                }
            }
        }
        combined.addAll(current.customRules)
        return combined.toList()
    }

    private fun scanDownloadedLists(): Set<AdblockFilterList> {
        return AdblockFilterList.entries
            .filter { File(listsDir, "${it.id}.txt").exists() }
            .toSet()
    }

    private fun loadInitialState(): AdblockState {
        val mode = runCatching {
            AdblockMode.valueOf(prefs.getString(KEY_MODE, AdblockMode.STANDARD.name)!!)
        }.getOrDefault(AdblockMode.STANDARD)
        val enabledRaw = prefs.getStringSet(KEY_ENABLED_LISTS, null)
        val enabled = if (enabledRaw != null) {
            enabledRaw.mapNotNull { id -> AdblockFilterList.entries.firstOrNull { it.id == id } }.toSet()
        } else {
            AdblockFilterList.entries.filter { it.defaultEnabled }.toSet()
        }
        val custom = runCatching {
            val arr = JSONArray(prefs.getString(KEY_CUSTOM_RULES, "[]") ?: "[]")
            buildList {
                for (i in 0 until arr.length()) {
                    val r = arr.optString(i).trim()
                    if (isValidFilterRule(r)) add(r)
                }
            }
        }.getOrDefault(emptyList())
        val blockedCount = prefs.getLong(KEY_BLOCKED_COUNT, 0L)
        val cosmeticFiltering = prefs.getBoolean(KEY_COSMETIC_FILTERING, true)
        return AdblockState(
            mode = mode,
            enabledLists = enabled,
            downloadedLists = scanDownloadedLists(),
            customRules = custom,
            blockedCount = blockedCount,
            cosmeticFiltering = cosmeticFiltering,
        )
    }

    private fun persistState() {
        val s = _state.value
        prefs.edit()
            .putString(KEY_MODE, s.mode.name)
            .putStringSet(KEY_ENABLED_LISTS, s.enabledLists.map { it.id }.toSet())
            .putString(KEY_CUSTOM_RULES, JSONArray(s.customRules).toString())
            .putLong(KEY_BLOCKED_COUNT, s.blockedCount)
            .putBoolean(KEY_COSMETIC_FILTERING, s.cosmeticFiltering)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "orbit_adblock_prefs"
        private const val KEY_MODE = "mode"
        private const val KEY_ENABLED_LISTS = "enabled_lists"
        private const val KEY_CUSTOM_RULES = "custom_rules"
        private const val KEY_BLOCKED_COUNT = "blocked_count"
        private const val KEY_COSMETIC_FILTERING = "cosmetic_filtering"
        private const val MAX_RULES_PER_LIST = 120_000

        fun isValidFilterRule(line: String): Boolean {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return false
            if (trimmed.startsWith("!") || trimmed.startsWith("[Adblock")) return false
            return true
        }

        val BUILTIN_STARTER_RULES = listOf(
            "||doubleclick.net^",
            "||googlesyndication.com^",
            "||googleadservices.com^",
            "||adservice.google.com^",
            "||pagead2.googlesyndication.com^",
            "||google-analytics.com^",
            "||googletagmanager.com^",
            "||connect.facebook.net^",
            "||pixel.facebook.com^",
            "||ads.yahoo.com^",
            "||adnxs.com^",
            "||criteo.com^",
            "||outbrain.com^",
            "||taboola.com^",
            "||scorecardresearch.com^",
            "||quantserve.com^",
            "||moatads.com^",
            "||amazon-adsystem.com^",
            "||adsrvr.org^",
            "||pubmatic.com^",
            "||rubiconproject.com^",
            "||openx.net^",
            "||hotjar.com^",
            "||mixpanel.com^",
            "||segment.io^",
            "||sentry.io^",
        )
    }
}
