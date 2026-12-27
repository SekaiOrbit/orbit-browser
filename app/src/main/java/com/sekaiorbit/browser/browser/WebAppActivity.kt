package com.sekaiorbit.browser.browser

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.sekaiorbit.browser.base.OrbitActivity
import com.sekaiorbit.browser.engine.GeckoEngineAdapter
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import com.sekaiorbit.browser.ui.theme.OrbitComposeTheme

class WebAppActivity : OrbitActivity() {
    private val engine by lazy { GeckoEngineAdapter() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val raw = intent?.dataString
        val scheme = raw?.let { Uri.parse(it).scheme?.lowercase() }
        if (raw == null || (scheme != "http" && scheme != "https")) {
            finish()
            return
        }
        engine.initialize(this)
        engine.loadUrl(raw)

        setContent {
            OrbitComposeTheme {
                val colors = LocalOrbitColors.current
                val state by engine.state.collectAsState()
                BackHandler(enabled = state.canGoBack) { engine.goBack() }

                Box(modifier = Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
                    AndroidView(factory = { ctx -> engine.attachView(ctx) }, modifier = Modifier.fillMaxSize())
                    if (state.isLoading) {
                        LinearProgressIndicator(
                            progress = { state.progress.coerceIn(0, 100) / 100f },
                            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                            color = colors.primary
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) engine.release()
        super.onDestroy()
    }
}
