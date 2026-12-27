package com.sekaiorbit.browser.shortcuts

import android.content.Context
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager

object ShortcutsManager {
    fun listPinnedShortcuts(context: Context): List<ShortcutInfo> {
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return emptyList()
        return runCatching { sm.pinnedShortcuts }.getOrDefault(emptyList())
    }
}
