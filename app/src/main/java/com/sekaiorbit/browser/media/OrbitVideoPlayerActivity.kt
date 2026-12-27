package com.sekaiorbit.browser.media

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.sekaiorbit.browser.base.OrbitActivity
import com.sekaiorbit.browser.ui.theme.OrbitComposeTheme

class OrbitVideoPlayerActivity : OrbitActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val rawUrl = intent?.getStringExtra(EXTRA_URL) ?: intent?.dataString
        if (rawUrl.isNullOrBlank()) {
            finish()
            return
        }

        val player = ExoPlayer.Builder(this).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(rawUrl)))
            prepare()
            playWhenReady = true
        }

        setContent {
            OrbitComposeTheme {
                var speed by remember { mutableFloatStateOf(1f) }
                var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }

                DisposableEffect(Unit) {
                    onDispose { player.release() }
                }

                Box(modifier = Modifier.fillMaxSize().background(Color.Black).systemBarsPadding()) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                this.player = player
                                this.resizeMode = resizeMode
                            }
                        },
                        update = { pv -> pv.resizeMode = resizeMode },
                        modifier = Modifier.fillMaxSize()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp).align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { finish() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = speed != 1f,
                                onClick = {
                                    speed = when (speed) {
                                        1f -> 1.5f
                                        1.5f -> 2f
                                        2f -> 0.5f
                                        else -> 1f
                                    }
                                    player.playbackParameters = PlaybackParameters(speed)
                                },
                                leadingIcon = { Icon(Icons.Filled.Speed, contentDescription = null) },
                                label = { Text("${speed}x") }
                            )
                            FilterChip(
                                selected = resizeMode != AspectRatioFrameLayout.RESIZE_MODE_FIT,
                                onClick = {
                                    resizeMode = when (resizeMode) {
                                        AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    }
                                },
                                leadingIcon = { Icon(Icons.Filled.AspectRatio, contentDescription = null) },
                                label = {
                                    Text(
                                        when (resizeMode) {
                                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Zoom"
                                            AspectRatioFrameLayout.RESIZE_MODE_FILL -> "Stretch"
                                            else -> "Fit"
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_URL = "video_url"
    }
}
