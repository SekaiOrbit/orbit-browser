package com.sekaiorbit.browser.browser

import android.content.Context
import androidx.preference.PreferenceManager
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.UUID

data class CustomSearchEngine(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val urlTemplate: String,
    val suggestUrl: String = ""
) {
    fun buildQueryUrl(rawQuery: String): String {
        val encoded = URLEncoder.encode(rawQuery, "UTF-8")
        return when {
            urlTemplate.contains("%s") -> urlTemplate.replace("%s", encoded)
            urlTemplate.contains("{searchTerms}") -> urlTemplate.replace("{searchTerms}", encoded)
            else -> urlTemplate + encoded
        }
    }
}

object SearchEngineStore {
    const val PREF_DEFAULT_ENGINE = "default_search_engine"
    private const val PREF_CUSTOM_ENGINES = "custom_search_engines_json"

    fun getSelectedKey(context: Context): String =
        PreferenceManager.getDefaultSharedPreferences(context)
            .getString(PREF_DEFAULT_ENGINE, BuiltInSearchEngine.DEFAULT.key)
            ?: BuiltInSearchEngine.DEFAULT.key

    fun setSelectedKey(context: Context, key: String) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .putString(PREF_DEFAULT_ENGINE, key)
            .apply()
    }

    fun listCustomEngines(context: Context): List<CustomSearchEngine> {
        val raw = PreferenceManager.getDefaultSharedPreferences(context)
            .getString(PREF_CUSTOM_ENGINES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val name = obj.optString("name").trim()
                val tpl = obj.optString("urlTemplate").trim()
                if (name.isEmpty() || tpl.isEmpty()) null
                else CustomSearchEngine(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    name = name,
                    urlTemplate = tpl,
                    suggestUrl = obj.optString("suggestUrl", "")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomEngines(context: Context, engines: List<CustomSearchEngine>) {
        val arr = JSONArray()
        engines.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("name", e.name)
                    put("urlTemplate", e.urlTemplate)
                    put("suggestUrl", e.suggestUrl)
                }
            )
        }
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .putString(PREF_CUSTOM_ENGINES, arr.toString())
            .apply()
    }

    fun buildSearchUrl(context: Context, query: String): String {
        val key = getSelectedKey(context)
        val custom = listCustomEngines(context).firstOrNull { it.id == key }
        if (custom != null) return custom.buildQueryUrl(query)
        val builtIn = BuiltInSearchEngine.of(key) ?: BuiltInSearchEngine.DEFAULT
        return builtIn.queryUrl(query)
    }
}
