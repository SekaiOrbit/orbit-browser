package com.sekaiorbit.browser.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.sekaiorbit.browser.engine.EngineAdapter
import com.sekaiorbit.browser.ui.theme.OrbitTheme

/**
 * Root Compose UI for Orbit Browser.
 * M0 displays the connected engine view as a blank surface; M1 adds navigation and tabs.
 */
@Composable
fun BrowserApp(engineAdapter: EngineAdapter) {
    OrbitTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context -> engineAdapter.createView(context) },
            )
        }
    }
}
