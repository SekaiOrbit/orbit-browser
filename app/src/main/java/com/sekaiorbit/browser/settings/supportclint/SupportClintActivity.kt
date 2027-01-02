package com.sekaiorbit.browser.settings.supportclint

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import com.sekaiorbit.browser.R
import com.sekaiorbit.browser.base.ClintActivity
import com.sekaiorbit.browser.ui.DocumentViewer
import com.sekaiorbit.browser.ui.OverlayHostActivity
import com.sekaiorbit.browser.ui.theme.ClintComposeTheme

class SupportClintActivity : ClintActivity(), OverlayHostActivity {

    override var overlayContent by mutableStateOf<(@Composable () -> Unit)?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            ClintComposeTheme {
                Box {
                    SupportClintScreen(
                        onBack = { finish() },
                        onViewSupportersClick = {
                            DocumentViewer.show(
                                this@SupportClintActivity,
                                getString(R.string.document_viewer_supporters_title),
                                DocumentViewer.SUPPORTERS_URL
                            )
                        }
                    )
                    overlayContent?.invoke()
                }
            }
        }
    }
}
