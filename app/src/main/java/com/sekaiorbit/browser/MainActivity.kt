package com.sekaiorbit.browser

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sekaiorbit.browser.engine.EngineAdapter
import com.sekaiorbit.browser.engine.GeckoEngineAdapter
import com.sekaiorbit.browser.ui.BrowserApp

class MainActivity : ComponentActivity() {

    private lateinit var engineAdapter: EngineAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        engineAdapter = GeckoEngineAdapter(this)

        if (savedInstanceState == null) {
            engineAdapter.loadUrl("https://en.m.wikipedia.org")
        }

        setContent {
            BrowserApp(engineAdapter = engineAdapter)
        }
    }

    override fun onDestroy() {
        if (::engineAdapter.isInitialized) {
            engineAdapter.release()
        }
        super.onDestroy()
    }
}
