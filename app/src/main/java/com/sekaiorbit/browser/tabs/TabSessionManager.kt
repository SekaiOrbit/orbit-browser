package com.sekaiorbit.browser.tabs

import android.content.ContentValues
import android.content.Context
import com.sekaiorbit.browser.engine.GeckoEngineAdapter
import com.sekaiorbit.browser.profiles.WebProfiles

data class ClosedTabRecord(
    val id: Long,
    val url: String,
    val title: String,
    val profileId: String,
    val groupName: String?,
    val groupColor: Int?,
    val closedAt: Long
)

class TabSessionManager(context: Context) {
    private val dbHelper = TabDatabase(context)

    fun saveSession(manager: TabManager) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            db.delete(TabDatabase.TABLE, null, null)
            db.delete(TabDatabase.GROUPS_TABLE, null, null)

            manager.groups.filter { !it.isIncognito }.forEachIndexed { pos, group ->
                val gv = ContentValues().apply {
                    put(TabDatabase.COL_GROUP_ID, group.id)
                    put(TabDatabase.COL_GROUP_POSITION, pos)
                    put(TabDatabase.COL_GROUP_NAME, group.name)
                    put(TabDatabase.COL_GROUP_COLOR, group.color)
                    put(TabDatabase.COL_GROUP_COLLAPSED, if (group.collapsed) 1 else 0)
                }
                db.insert(TabDatabase.GROUPS_TABLE, null, gv)
            }

            val activeId = manager.activeTab?.id
            manager.tabs.filter { !it.isIncognito && manager.isRegularTab(it) }.forEachIndexed { pos, tab ->
                val tv = ContentValues().apply {
                    put(TabDatabase.COL_POSITION, pos)
                    put(TabDatabase.COL_URL, tab.restorableUrl.orEmpty())
                    put(TabDatabase.COL_TITLE, tab.title)
                    put(TabDatabase.COL_ACTIVE, if (tab.id == activeId) 1 else 0)
                    put(TabDatabase.COL_TAB_ID, tab.id)
                    put(TabDatabase.COL_SHORTCUT_ID, tab.shortcutId)
                    put(TabDatabase.COL_LAST_ACTIVE, tab.lastActiveAt)
                    put(TabDatabase.COL_PROFILE_ID, tab.profileId)
                    put(TabDatabase.COL_GROUP_ID, tab.groupId)
                    put(TabDatabase.COL_PINNED, if (tab.isPinned) 1 else 0)
                }
                db.insert(TabDatabase.TABLE, null, tv)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun restoreSession(manager: TabManager): Int {
        val db = dbHelper.readableDatabase
        val restoredGroups = mutableListOf<TabGroup>()
        db.query(TabDatabase.GROUPS_TABLE, null, null, null, null, null, "${TabDatabase.COL_GROUP_POSITION} ASC").use { c ->
            val idIdx = c.getColumnIndexOrThrow(TabDatabase.COL_GROUP_ID)
            val nameIdx = c.getColumnIndexOrThrow(TabDatabase.COL_GROUP_NAME)
            val colorIdx = c.getColumnIndexOrThrow(TabDatabase.COL_GROUP_COLOR)
            val colIdx = c.getColumnIndexOrThrow(TabDatabase.COL_GROUP_COLLAPSED)
            while (c.moveToNext()) {
                restoredGroups += TabGroup(
                    id = c.getString(idIdx),
                    name = c.getString(nameIdx),
                    color = c.getInt(colorIdx),
                    isIncognito = false,
                    collapsed = c.getInt(colIdx) == 1
                )
            }
        }

        val restoredTabs = mutableListOf<BrowserTab>()
        var restoredActiveIndex = 0
        db.query(TabDatabase.TABLE, null, null, null, null, null, "${TabDatabase.COL_POSITION} ASC").use { c ->
            val urlIdx = c.getColumnIndexOrThrow(TabDatabase.COL_URL)
            val titleIdx = c.getColumnIndexOrThrow(TabDatabase.COL_TITLE)
            val actIdx = c.getColumnIndexOrThrow(TabDatabase.COL_ACTIVE)
            val tabIdIdx = c.getColumnIndexOrThrow(TabDatabase.COL_TAB_ID)
            val lastIdx = c.getColumnIndexOrThrow(TabDatabase.COL_LAST_ACTIVE)
            val profIdx = c.getColumnIndexOrThrow(TabDatabase.COL_PROFILE_ID)
            val grpIdx = c.getColumnIndexOrThrow(TabDatabase.COL_GROUP_ID)
            val pinIdx = c.getColumnIndexOrThrow(TabDatabase.COL_PINNED)
            while (c.moveToNext()) {
                val url = c.getString(urlIdx)
                val profileId = c.getString(profIdx) ?: WebProfiles.DEFAULT_ID
                val tabId = c.getString(tabIdIdx) ?: java.util.UUID.randomUUID().toString()
                val tab = BrowserTab(
                    id = tabId,
                    title = c.getString(titleIdx).ifBlank { "New Tab" },
                    url = url,
                    pendingUrl = url.takeIf { it.isNotBlank() },
                    profileId = profileId,
                    groupId = c.getString(grpIdx),
                    isPinned = c.getInt(pinIdx) == 1,
                    engine = GeckoEngineAdapter(isIncognito = false, profileId = profileId)
                ).apply {
                    lastActiveAt = c.getLong(lastIdx)
                }
                if (c.getInt(actIdx) == 1) {
                    restoredActiveIndex = restoredTabs.size
                }
                restoredTabs += tab
            }
        }

        if (restoredTabs.isEmpty()) return 0
        manager.groups.clear()
        manager.groups.addAll(restoredGroups)
        manager.tabs.clear()
        manager.tabs.addAll(restoredTabs)
        manager.activeIndex = restoredActiveIndex.coerceIn(0, restoredTabs.lastIndex)
        return restoredTabs.size
    }

    fun recordClosedTab(tab: BrowserTab, group: TabGroup?) {
        if (tab.isIncognito) return
        val url = tab.restorableUrl ?: return
        val cv = ContentValues().apply {
            put(TabDatabase.COL_URL, url)
            put(TabDatabase.COL_TITLE, tab.title)
            put(TabDatabase.COL_PROFILE_ID, tab.profileId)
            put(TabDatabase.COL_CLOSED_GROUP_NAME, group?.name)
            if (group != null) put(TabDatabase.COL_CLOSED_GROUP_COLOR, group.color)
            put(TabDatabase.COL_CLOSED_AT, System.currentTimeMillis())
        }
        val db = dbHelper.writableDatabase
        db.insert(TabDatabase.CLOSED_TABLE, null, cv)
        db.execSQL(
            "DELETE FROM ${TabDatabase.CLOSED_TABLE} WHERE ${TabDatabase.COL_ID} NOT IN " +
                "(SELECT ${TabDatabase.COL_ID} FROM ${TabDatabase.CLOSED_TABLE} ORDER BY ${TabDatabase.COL_CLOSED_AT} DESC LIMIT 40)"
        )
    }

    fun listClosedTabs(): List<ClosedTabRecord> {
        val result = mutableListOf<ClosedTabRecord>()
        dbHelper.readableDatabase.query(
            TabDatabase.CLOSED_TABLE,
            null,
            null,
            null,
            null,
            null,
            "${TabDatabase.COL_CLOSED_AT} DESC"
        ).use { c ->
            val idIdx = c.getColumnIndexOrThrow(TabDatabase.COL_ID)
            val urlIdx = c.getColumnIndexOrThrow(TabDatabase.COL_URL)
            val titleIdx = c.getColumnIndexOrThrow(TabDatabase.COL_TITLE)
            val profIdx = c.getColumnIndexOrThrow(TabDatabase.COL_PROFILE_ID)
            val gNameIdx = c.getColumnIndexOrThrow(TabDatabase.COL_CLOSED_GROUP_NAME)
            val gColorIdx = c.getColumnIndexOrThrow(TabDatabase.COL_CLOSED_GROUP_COLOR)
            val atIdx = c.getColumnIndexOrThrow(TabDatabase.COL_CLOSED_AT)
            while (c.moveToNext()) {
                result += ClosedTabRecord(
                    id = c.getLong(idIdx),
                    url = c.getString(urlIdx),
                    title = c.getString(titleIdx).ifBlank { c.getString(urlIdx) },
                    profileId = c.getString(profIdx),
                    groupName = c.getString(gNameIdx),
                    groupColor = if (c.isNull(gColorIdx)) null else c.getInt(gColorIdx),
                    closedAt = c.getLong(atIdx)
                )
            }
        }
        return result
    }

    fun deleteClosedTab(id: Long) {
        dbHelper.writableDatabase.delete(TabDatabase.CLOSED_TABLE, "${TabDatabase.COL_ID} = ?", arrayOf(id.toString()))
    }

    fun clearClosedTabs() {
        dbHelper.writableDatabase.delete(TabDatabase.CLOSED_TABLE, null, null)
    }
}
