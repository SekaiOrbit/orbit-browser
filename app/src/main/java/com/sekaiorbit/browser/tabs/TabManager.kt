package com.sekaiorbit.browser.tabs

import com.sekaiorbit.browser.profiles.WebProfiles
import com.sekaiorbit.browser.util.extractHost
import java.text.Collator

enum class TabSortMode { LAST_USED, SITE, TITLE }

class TabManager {
    val tabs = mutableListOf<BrowserTab>()
    val groups = mutableListOf<TabGroup>()
    var activeIndex = 0
    var framelessShortcutIds: Set<String> = emptySet()
    var activeProfileId: String = WebProfiles.DEFAULT_ID

    val activeTab: BrowserTab? get() = tabs.getOrNull(activeIndex)
    val count: Int get() = tabs.size

    fun indexOf(tabId: String): Int = tabs.indexOfFirst { it.id == tabId }

    fun find(tabId: String?): BrowserTab? = tabId?.let { id -> tabs.firstOrNull { it.id == id } }

    fun touchActive() {
        activeTab?.lastActiveAt = System.currentTimeMillis()
    }

    fun add(tab: BrowserTab): Int {
        touchActive()
        tabs.add(tab)
        normalizeGroups(tab.id)
        return activeIndex
    }

    fun addInBackground(tab: BrowserTab): Int {
        tabs.add(tab)
        normalizeGroups()
        return tabs.indexOf(tab)
    }

    fun closeTab(index: Int) {
        if (index !in tabs.indices) return
        val tab = tabs[index]
        val activeTabId = activeTab?.id
        val wasActive = tab.id == activeTabId
        if (tab.isIncognito) {
            tab.engine.clearData()
        }
        tab.engine.release()
        WebProfiles.unregisterTab(tab.id)
        tabs.removeAt(index)

        if (!wasActive) {
            activeIndex = activeTabId?.let { indexOf(it) }?.coerceAtLeast(0) ?: 0
        } else {
            val groupId = tab.groupId
            val sibling = if (groupId == null) null else {
                tabs.getOrNull(index)?.takeIf { it.groupId == groupId && !isGhostTab(it) }
                    ?: tabs.getOrNull(index - 1)?.takeIf { it.groupId == groupId && !isGhostTab(it) }
            }
            activeIndex = when {
                sibling != null -> tabs.indexOf(sibling)
                activeIndex >= tabs.size -> (tabs.size - 1).coerceAtLeast(0)
                else -> activeIndex
            }
        }
        pruneEmptyGroups()
    }

    fun switchTo(index: Int) {
        if (index !in tabs.indices) return
        touchActive()
        activeIndex = index
        touchActive()
    }

    fun effectiveShortcutId(tab: BrowserTab): String? {
        if (tab.shortcutId != null) return tab.shortcutId
        var openerId = tab.openerTabId
        val visited = mutableSetOf<String>()
        while (openerId != null && visited.add(openerId)) {
            val opener = find(openerId) ?: return null
            if (opener.shortcutId != null) return opener.shortcutId
            openerId = opener.openerTabId
        }
        return null
    }

    fun isGhostTab(tab: BrowserTab): Boolean {
        val shortcutId = effectiveShortcutId(tab) ?: return false
        return shortcutId in framelessShortcutIds
    }

    fun isRegularTab(tab: BrowserTab): Boolean = !tab.isRefreshLinkTab && !isGhostTab(tab)

    fun lastActiveTabIndexIn(profileId: String): Int {
        var best = -1
        tabs.forEachIndexed { index, tab ->
            if (!tab.isIncognito && tab.profileId == profileId && effectiveShortcutId(tab) == null && !tab.isRefreshLinkTab) {
                if (best == -1 || tab.lastActiveAt > tabs[best].lastActiveAt) best = index
            }
        }
        return best
    }

    fun previews(): List<TabPreview> = tabs.filter { !isGhostTab(it) }.map {
        TabPreview(
            id = it.id,
            title = it.title.ifBlank { "New Tab" },
            url = if (it.url == "about:blank") "" else it.url,
            isIncognito = it.isIncognito,
            profileId = it.profileId,
            audioState = it.engine.audioState,
            groupId = it.groupId,
            isPinned = it.isPinned
        )
    }

    fun createGroup(tabIds: List<String>, name: String? = null, color: Int? = null): TabGroup? {
        val matching = tabIds.mapNotNull { find(it) }.filter { !it.isPinned && isRegularTab(it) }
        if (matching.isEmpty()) return null
        val isIncognito = matching.first().isIncognito
        val usedColors = groups.filter { it.isIncognito == isIncognito }.map { it.color }
        val resolvedColor = color ?: TabGroupColor.next(usedColors)
        val resolvedName = (name?.trim()?.takeIf { it.isNotEmpty() }
            ?: suggestGroupName(matching.mapNotNull { it.restorableUrl }))
            .take(TAB_GROUP_NAME_MAX_LENGTH)
        val group = TabGroup(
            name = resolvedName,
            color = resolvedColor,
            isIncognito = isIncognito
        )
        groups.add(group)
        matching.forEach { it.groupId = group.id }
        normalizeGroups()
        return group
    }

    fun renameGroup(groupId: String, name: String) {
        val idx = groups.indexOfFirst { it.id == groupId }
        if (idx >= 0) {
            groups[idx] = groups[idx].copy(name = name.trim().take(TAB_GROUP_NAME_MAX_LENGTH))
        }
    }

    fun recolorGroup(groupId: String, color: Int) {
        val idx = groups.indexOfFirst { it.id == groupId }
        if (idx >= 0) {
            groups[idx] = groups[idx].copy(color = color)
        }
    }

    fun toggleGroupCollapsed(groupId: String) {
        val idx = groups.indexOfFirst { it.id == groupId }
        if (idx >= 0) {
            groups[idx] = groups[idx].copy(collapsed = !groups[idx].collapsed)
        }
    }

    fun addTabToGroup(tabId: String, groupId: String) {
        val tab = find(tabId) ?: return
        if (groups.none { it.id == groupId }) return
        tab.isPinned = false
        tab.groupId = groupId
        normalizeGroups()
    }

    fun ungroupTab(tabId: String) {
        val tab = find(tabId) ?: return
        tab.groupId = null
        normalizeGroups()
        pruneEmptyGroups()
    }

    fun closeGroup(groupId: String) {
        val indices = tabs.indices.filter { tabs[it].groupId == groupId }.sortedDescending()
        indices.forEach { closeTab(it) }
        groups.removeAll { it.id == groupId }
    }

    fun togglePinTab(tabId: String) {
        val tab = find(tabId) ?: return
        tab.isPinned = !tab.isPinned
        if (tab.isPinned) {
            tab.groupId = null
        }
        normalizeGroups()
        pruneEmptyGroups()
    }

    fun sortTabs(mode: TabSortMode) {
        val currentId = activeTab?.id
        val collator = Collator.getInstance()
        val comparator = Comparator<BrowserTab> { a, b ->
            if (a.isPinned != b.isPinned) return@Comparator if (a.isPinned) -1 else 1
            when (mode) {
                TabSortMode.LAST_USED -> b.lastActiveAt.compareTo(a.lastActiveAt)
                TabSortMode.SITE -> collator.compare(
                    extractHost(a.restorableUrl.orEmpty()),
                    extractHost(b.restorableUrl.orEmpty())
                )
                TabSortMode.TITLE -> collator.compare(a.title, b.title)
            }
        }
        tabs.sortWith(comparator)
        normalizeGroups(currentId)
    }

    fun pruneInactiveTabs(thresholdMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        if (thresholdMillis == Long.MAX_VALUE) return 0
        val currentId = activeTab?.id
        val toClose = tabs.indices.filter { i ->
            val t = tabs[i]
            !t.isPinned &&
                t.id != currentId &&
                isRegularTab(t) &&
                (nowMillis - t.lastActiveAt) >= thresholdMillis
        }.sortedDescending()
        toClose.forEach { closeTab(it) }
        return toClose.size
    }

    fun normalizeGroups(selectTabId: String? = null) {
        val targetId = selectTabId ?: activeTab?.id
        val pinned = tabs.filter { it.isPinned }
        val unpinned = tabs.filter { !it.isPinned }

        val groupedOrder = mutableListOf<BrowserTab>()
        val seenGroups = mutableSetOf<String>()
        for (tab in unpinned) {
            val gid = tab.groupId
            if (gid == null) {
                groupedOrder += tab
            } else if (seenGroups.add(gid)) {
                groupedOrder += unpinned.filter { it.groupId == gid }
            }
        }

        tabs.clear()
        tabs.addAll(pinned)
        tabs.addAll(groupedOrder)

        activeIndex = targetId?.let { indexOf(it) }?.takeIf { it >= 0 } ?: 0
    }

    private fun pruneEmptyGroups() {
        val usedGroupIds = tabs.mapNotNull { it.groupId }.toSet()
        groups.removeAll { it.id !in usedGroupIds }
    }
}
