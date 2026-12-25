package com.sekaiorbit.browser.engine

import android.content.Context
import android.view.View
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnginePageStateTest {

    @Test
    fun defaultState_hasExpectedInitialValues() {
        val state = EnginePageState()

        assertEquals("", state.currentUrl)
        assertEquals("", state.title)
        assertEquals(0, state.progress)
        assertFalse(state.isLoading)
    }

    @Test
    fun stateTransitions_trackPageLoadLifecycle() {
        val mutableState = MutableStateFlow(EnginePageState())
        val stateFlow: StateFlow<EnginePageState> = mutableState.asStateFlow()

        // Page start
        mutableState.update {
            it.copy(currentUrl = "https://example.com", progress = 0, isLoading = true)
        }
        assertEquals("https://example.com", stateFlow.value.currentUrl)
        assertEquals(0, stateFlow.value.progress)
        assertTrue(stateFlow.value.isLoading)

        // Progress change
        mutableState.update { it.copy(progress = 45) }
        assertEquals(45, stateFlow.value.progress)
        assertTrue(stateFlow.value.isLoading)

        // Title change
        mutableState.update { it.copy(title = "Example Domain") }
        assertEquals("Example Domain", stateFlow.value.title)

        // Page stop (success)
        mutableState.update { it.copy(progress = 100, isLoading = false) }
        assertEquals(100, stateFlow.value.progress)
        assertFalse(stateFlow.value.isLoading)
        assertEquals("https://example.com", stateFlow.value.currentUrl)
        assertEquals("Example Domain", stateFlow.value.title)
    }

    @Test
    fun engineAdapter_exposesPageStateFlow() {
        val fakeAdapter: EngineAdapter = object : EngineAdapter {
            private val _pageState = MutableStateFlow(EnginePageState())
            override val pageState: StateFlow<EnginePageState> = _pageState.asStateFlow()

            override fun createView(context: Context): View {
                throw UnsupportedOperationException("Not needed for state test")
            }

            override fun loadUrl(url: String) {
                _pageState.update {
                    it.copy(currentUrl = url, progress = 10, isLoading = true)
                }
            }

            override fun release() = Unit
        }

        assertEquals(EnginePageState(), fakeAdapter.pageState.value)

        fakeAdapter.loadUrl("https://mozilla.org")
        assertEquals("https://mozilla.org", fakeAdapter.pageState.value.currentUrl)
        assertEquals(10, fakeAdapter.pageState.value.progress)
        assertTrue(fakeAdapter.pageState.value.isLoading)
    }
}
