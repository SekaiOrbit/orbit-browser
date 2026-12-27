package com.sekaiorbit.browser.customtab

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.sekaiorbit.browser.base.OrbitActivity
import com.sekaiorbit.browser.browser.MainActivity
import com.sekaiorbit.browser.engine.GeckoEngineAdapter
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import com.sekaiorbit.browser.ui.theme.OrbitComposeTheme
import com.sekaiorbit.browser.util.extractHost

class CustomTabActivity : OrbitActivity() {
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
                Column(
                    modifier = Modifier.fillMaxSize().background(colors.background).systemBarsPadding()
                ) {
                    Surface(color = colors.surface, tonalElevation = 2.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { finish() }) {
                                Icon(Icons.Filled.Close, contentDescription = "Close", tint = colors.iconTint)
                            }
                            Icon(
                                if (state.isSecure) Icons.Filled.Lock else Icons.Filled.Public,
                                contentDescription = null,
                                tint = if (state.isSecure) colors.primary else colors.secondaryText,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.title.ifBlank { extractHost(state.url) },
                                    color = colors.onSurface,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = extractHost(state.url),
                                    color = colors.secondaryText,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = {
                                startActivity(Intent(this@CustomTabActivity, MainActivity::class.java).apply {
                                    action = Intent.ACTION_VIEW
                                    data = Uri.parse(state.url.ifBlank { raw })
                                })
                                finish()
                            }) {
                                Icon(Icons.Filled.OpenInBrowser, contentDescription = "Open in Orbit", tint = colors.iconTint)
                            }
                        }
                    }
                    if (state.isLoading) {
                        LinearProgressIndicator(
                            progress = { state.progress.coerceIn(0, 100) / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.primary
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AndroidView(factory = { ctx -> engine.attachView(ctx) }, modifier = Modifier.fillMaxSize())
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
