package com.sekaiorbit.browser.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineTabsStateTest {

    @Test
    fun engineTab_defaultsToEmptyPageState() {
        val tab = EngineTab(id = "tab-1")

        assertEquals("tab-1", tab.id)
        assertEquals(EnginePageState(), tab.state)
    }

    @Test
    fun engineTabsState_defaultsToEmptyWithNullActiveTab() {
        val tabsState = EngineTabsState()

        assertTrue(tabsState.tabs.isEmpty())
        assertNull(tabsState.activeTabId)
        assertNull(tabsState.activeTab)
    }

    @Test
    fun activeTab_returnsMatchingTabOrNullWhenMissing() {
        val tab1 = EngineTab(id = "tab-1", state = EnginePageState(currentUrl = "https://example.com"))
        val tab2 = EngineTab(id = "tab-2", state = EnginePageState(currentUrl = "https://mozilla.org"))

        val withSecondActive = EngineTabsState(
            tabs = listOf(tab1, tab2),
            activeTabId = "tab-2"
        )
        assertEquals(tab2, withSecondActive.activeTab)

        val withUnknownId = EngineTabsState(
            tabs = listOf(tab1, tab2),
            activeTabId = "missing"
        )
        assertNull(withUnknownId.activeTab)
    }
}
