package com.sekaiorbit.browser

import android.content.Context
import android.view.View
import com.sekaiorbit.browser.engine.AndroidPermissionRequest
import com.sekaiorbit.browser.engine.EngineAdapter
import com.sekaiorbit.browser.engine.EngineDownloadRequest
import com.sekaiorbit.browser.engine.EnginePromptRequest
import com.sekaiorbit.browser.engine.EngineSessionState
import com.sekaiorbit.browser.engine.FilePickerRequest
import com.sekaiorbit.browser.tabs.BrowserTab
import com.sekaiorbit.browser.tabs.InactiveTabsPolicy
import com.sekaiorbit.browser.tabs.TabBarPlacement
import com.sekaiorbit.browser.tabs.TabGroupColor
import com.sekaiorbit.browser.tabs.TabManager
import com.sekaiorbit.browser.tabs.TabSortMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeEngineAdapter(initialUrl: String = "") : EngineAdapter {
    override val state: StateFlow<EngineSessionState> = MutableStateFlow(EngineSessionState(url = initialUrl))
    override val activePrompt: StateFlow<EnginePromptRequest?> = MutableStateFlow(null)
    override val androidPermissionRequest: StateFlow<AndroidPermissionRequest?> = MutableStateFlow(null)
    override val filePickerRequest: StateFlow<FilePickerRequest?> = MutableStateFlow(null)
    override val downloadRequest: StateFlow<EngineDownloadRequest?> = MutableStateFlow(null)
    var released = false
    var cleared = false

    override fun initialize(context: Context) = Unit
    override fun attachView(context: Context): View = throw UnsupportedOperationException()
    override fun detachView() = Unit
    override fun loadUrl(url: String) = Unit
    override fun goBack() = Unit
    override fun goForward() = Unit
    override fun reload() = Unit
    override fun stop() = Unit
    override fun setDesktopMode(enabled: Boolean) = Unit
    override fun setMuted(muted: Boolean) = Unit
    override fun findInPage(query: String, forward: Boolean) = Unit
    override fun clearFindMatches() = Unit
    override fun dismissDownloadRequest() = Unit
    override fun clearData() { cleared = true }
    override fun trimMemory(level: Int) = Unit
    override fun release() { released = true }
}

class TabManagerTest {
    @Test
    fun tabsGroupsAndPinningBehaveCorrectly() {
        val manager = TabManager()
        val t1 = BrowserTab(id = "t1", title = "YouTube", url = "https://youtube.com", engine = FakeEngineAdapter("https://youtube.com"))
        val t2 = BrowserTab(id = "t2", title = "GitHub", url = "https://github.com", engine = FakeEngineAdapter("https://github.com"))
        val t3 = BrowserTab(id = "t3", title = "Android", url = "https://developer.android.com", engine = FakeEngineAdapter("https://developer.android.com"))

        manager.add(t1)
        manager.add(t2)
        manager.add(t3)
        assertEquals(3, manager.count)
        assertEquals("t3", manager.activeTab?.id)

        val group = manager.createGroup(listOf("t1", "t3"), name = "Dev")
        assertNotNull(group)
        assertEquals(listOf("t1", "t3", "t2"), manager.tabs.map { it.id })

        manager.togglePinTab("t2")
        assertTrue(t2.isPinned)
        assertEquals("t2", manager.tabs.first().id)

        manager.closeGroup(group!!.id)
        assertEquals(1, manager.count)
        assertTrue(manager.groups.isEmpty())
    }

    @Test
    fun incognitoCloseClearsDataAndInactivePolicyComputesThresholds() {
        val manager = TabManager()
        val eng = FakeEngineAdapter("https://example.com")
        val incog = BrowserTab(id = "inc", isIncognito = true, engine = eng)
        manager.add(incog)
        manager.closeTab(0)
        assertTrue(eng.cleared)
        assertTrue(eng.released)

        assertEquals(Long.MAX_VALUE, InactiveTabsPolicy.thresholdMillis(InactiveTabsPolicy.NEVER))
        assertEquals(86_400_000L, InactiveTabsPolicy.thresholdMillis(InactiveTabsPolicy.AFTER_1_DAY))
        assertEquals(TabBarPlacement.FOLLOW, TabBarPlacement.normalize("unknown"))
        assertFalse(TabGroupColor.entries.isEmpty())
        manager.sortTabs(TabSortMode.LAST_USED)
    }
}
