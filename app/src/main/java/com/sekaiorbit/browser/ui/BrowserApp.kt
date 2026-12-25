package com.sekaiorbit.browser.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.sekaiorbit.browser.engine.EngineAdapter
import com.sekaiorbit.browser.ui.theme.OrbitTheme

/**
 * Root Compose UI for Orbit Browser.
 * M1a displays the active web page with system bar insets and a loading progress indicator.
 */
@Composable
fun BrowserApp(engineAdapter: EngineAdapter) {
    val pageState by engineAdapter.pageState.collectAsState()

    OrbitTheme {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (pageState.isLoading) {
                    LinearProgressIndicator(
                        progress = { (pageState.progress / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    factory = { context -> engineAdapter.createView(context) },
                )
            }
        }
    }
}
