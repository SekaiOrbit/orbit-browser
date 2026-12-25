package com.sekaiorbit.browser.data

import android.content.Context
import com.sekaiorbit.browser.security.DomainBlocker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

enum class BlockerCategory(
    val title: String,
    val description: String,
    val hostsUrl: String,
) {
    MALWARE(
        title = "Malware & Adware",
        description = "Blocks known malware and adware hosts",
        hostsUrl = "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts",
    ),
    GAMBLING(
        title = "Gambling",
        description = "Blocks online gambling and betting sites",
        hostsUrl = "https://raw.githubusercontent.com/StevenBlack/hosts/master/alternates/gambling-only/hosts",
    ),
    ADULT(
        title = "Pornography",
        description = "Blocks adult content sites",
        hostsUrl = "https://raw.githubusercontent.com/StevenBlack/hosts/master/alternates/porn-only/hosts",
    ),
    SOCIAL(
        title = "Social",
        description = "Blocks popular social media sites",
        hostsUrl = "https://raw.githubusercontent.com/StevenBlack/hosts/master/alternates/social-only/hosts",
    ),
    SCAM(
        title = "Fake News & Scam",
        description = "Blocks known misinformation and scam hosts",
        hostsUrl = "https://raw.githubusercontent.com/StevenBlack/hosts/master/alternates/fakenews-only/hosts",
    ),
}

data class BlockerCategoryState(
    val category: BlockerCategory,
    val enabled: Boolean = false,
    val downloadedCount: Int = 0,
    val isDownloading: Boolean = false,
)

data class WebsiteBlockerState(
    val enabled: Boolean = false,
    val categories: List<BlockerCategoryState> = BlockerCategory.entries.map { BlockerCategoryState(it) },
    val customDomains: Set<String> = emptySet(),
    val activeBlockedDomains: Set<String> = emptySet(),
) {
    val activeCategoryCount: Int
        get() = categories.count { it.enabled && it.downloadedCount > 0 }
}

/**
 * Manages category host-lists (MIT-licensed StevenBlack lists) and user-added domains
 * for [WebsiteBlockerScreen] and `EngineAdapter.setDomainBlocklist`.
 */
class WebsiteBlockerRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val listsDir = File(appContext.filesDir, "blocker_lists").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<WebsiteBlockerState> = _state.asStateFlow()

    fun setMasterEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MASTER_ENABLED, enabled).apply()
        _state.update { it.copy(enabled = enabled) }
    }

    fun toggleCategory(category: BlockerCategory, enabled: Boolean) {
        val file = categoryFile(category)
        if (enabled && !file.exists()) {
            downloadCategory(category, autoEnable = true)
            return
        }
        prefs.edit().putBoolean(categoryKey(category), enabled).apply()
        rebuildActiveDomains(categoryOverride = category to enabled)
    }

    fun downloadCategory(category: BlockerCategory, autoEnable: Boolean = true) {
        _state.update { current ->
            current.copy(
                categories = current.categories.map {
                    if (it.category == category) it.copy(isDownloading = true) else it
                }
            )
        }

        scope.launch {
            val domains = runCatching {
                val conn = (URL(category.hostsUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 20_000
                }
                conn.inputStream.bufferedReader().use { reader ->
                    DomainBlocker.parseHostsContent(reader.readText())
                }
            }.getOrNull()

            if (domains != null && domains.isNotEmpty()) {
                runCatching {
                    categoryFile(category).writeText(domains.joinToString("\n"))
                }
                if (autoEnable) {
                    prefs.edit().putBoolean(categoryKey(category), true).apply()
                }
                rebuildActiveDomains(
                    categoryOverride = if (autoEnable) category to true else null,
                    downloadingDone = category,
                )
            } else {
                _state.update { current ->
                    current.copy(
                        categories = current.categories.map {
                            if (it.category == category) it.copy(isDownloading = false) else it
                        }
                    )
                }
            }
        }
    }

    fun addCustomDomain(rawDomain: String): Boolean {
        val normalized = DomainBlocker.normalizeDomain(rawDomain) ?: return false
        val updated = _state.value.customDomains + normalized
        saveCustomDomains(updated)
        rebuildActiveDomains(customOverride = updated)
        return true
    }

    fun removeCustomDomain(domain: String) {
        val updated = _state.value.customDomains - domain
        saveCustomDomains(updated)
        rebuildActiveDomains(customOverride = updated)
    }

    private fun rebuildActiveDomains(
        categoryOverride: Pair<BlockerCategory, Boolean>? = null,
        customOverride: Set<String>? = null,
        downloadingDone: BlockerCategory? = null,
    ) {
        val current = _state.value
        val custom = customOverride ?: current.customDomains
        val activeSet = HashSet<String>(custom)

        val updatedCategories = current.categories.map { catState ->
            val enabled = if (categoryOverride?.first == catState.category) {
                categoryOverride.second
            } else {
                prefs.getBoolean(categoryKey(catState.category), catState.enabled)
            }
            val file = categoryFile(catState.category)
            val lines = if (file.exists()) {
                runCatching { file.readLines().filter { it.isNotBlank() } }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            if (enabled) {
                activeSet.addAll(lines)
            }
            catState.copy(
                enabled = enabled,
                downloadedCount = lines.size,
                isDownloading = if (downloadingDone == catState.category) false else catState.isDownloading,
            )
        }

        _state.update {
            it.copy(
                categories = updatedCategories,
                customDomains = custom,
                activeBlockedDomains = activeSet,
            )
        }
    }

    private fun loadInitialState(): WebsiteBlockerState {
        val masterEnabled = prefs.getBoolean(KEY_MASTER_ENABLED, false)
        val custom = loadCustomDomains()
        val activeSet = HashSet<String>(custom)
        val categoryStates = BlockerCategory.entries.map { cat ->
            val enabled = prefs.getBoolean(categoryKey(cat), false)
            val file = categoryFile(cat)
            val lines = if (file.exists()) {
                runCatching { file.readLines().filter { it.isNotBlank() } }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            if (enabled) {
                activeSet.addAll(lines)
            }
            BlockerCategoryState(
                category = cat,
                enabled = enabled,
                downloadedCount = lines.size,
            )
        }
        return WebsiteBlockerState(
            enabled = masterEnabled,
            categories = categoryStates,
            customDomains = custom,
            activeBlockedDomains = activeSet,
        )
    }

    private fun loadCustomDomains(): Set<String> {
        val raw = prefs.getString(KEY_CUSTOM_DOMAINS, null) ?: return emptySet()
        return runCatching {
            val array = JSONArray(raw)
            buildSet(array.length()) {
                for (i in 0 until array.length()) {
                    val item = array.optString(i, "")
                    if (item.isNotBlank()) add(item)
                }
            }
        }.getOrDefault(emptySet())
    }

    private fun saveCustomDomains(domains: Set<String>) {
        val array = JSONArray()
        domains.sorted().forEach { array.put(it) }
        prefs.edit().putString(KEY_CUSTOM_DOMAINS, array.toString()).apply()
    }

    private fun categoryFile(category: BlockerCategory): File {
        return File(listsDir, "${category.name.lowercase()}.txt")
    }

    private fun categoryKey(category: BlockerCategory): String = "cat_${category.name.lowercase()}"

    companion object {
        private const val PREFS_NAME = "orbit_website_blocker"
        private const val KEY_MASTER_ENABLED = "master_enabled"
        private const val KEY_CUSTOM_DOMAINS = "custom_domains"
    }
}
