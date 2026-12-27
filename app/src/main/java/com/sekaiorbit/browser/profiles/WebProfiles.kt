package com.sekaiorbit.browser.profiles

import java.util.concurrent.ConcurrentHashMap

object WebProfiles {
    const val DEFAULT_ID = "default"

    private val tabProfileMap = ConcurrentHashMap<String, String>()

    fun registerTab(tabId: String, profileId: String) {
        tabProfileMap[tabId] = profileId.ifBlank { DEFAULT_ID }
    }

    fun unregisterTab(tabId: String) {
        tabProfileMap.remove(tabId)
    }

    fun profileForTab(tabId: String): String = tabProfileMap[tabId] ?: DEFAULT_ID

    fun geckoContextId(profileId: String, isIncognito: Boolean): String {
        val base = profileId.ifBlank { DEFAULT_ID }
        return if (isIncognito) "incognito_$base" else "profile_$base"
    }
}
