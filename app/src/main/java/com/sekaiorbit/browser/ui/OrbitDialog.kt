package com.sekaiorbit.browser.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.sekaiorbit.browser.base.OrbitActivity
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

val OrbitDialogContentMaxHeight = 440.dp
private val OrbitDialogChromeHeight = 140.dp

@Composable
internal fun OrbitDialogStatusBarEffect() {
    val view = LocalView.current
    val context = LocalContext.current
    val systemBars = LocalSystemBars.current

    DisposableEffect(Unit) {
        val activity = context as? OrbitActivity
        activity?.trackDialogShown()
        onDispose { activity?.trackDialogDismissed() }
    }

    DisposableEffect(systemBars) {
        (view.parent as? DialogWindowProvider)?.window?.let(systemBars::applyTo)
        onDispose {}
    }
}

fun Modifier.scrollToSelection(scrollState: ScrollState, selected: Boolean): Modifier = composed {
    val coroutineScope = rememberCoroutineScope()
    var hasScrolled by remember { mutableStateOf(false) }
    if (selected) {
        onGloballyPositioned { coordinates ->
            if (!hasScrolled) {
                hasScrolled = true
                val targetY = coordinates.positionInParent().y.roundToInt().coerceAtLeast(0)
                coroutineScope.launch { scrollState.scrollTo(targetY) }
            }
        }
    } else this
}

@Composable
fun OrbitDialogFooter(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(end = 12.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.End,
        content = content
    )
}

@Composable
fun OrbitDialogButton(
    label: String,
    enabled: Boolean = true,
    color: Color = LocalOrbitColors.current.primary,
    onClick: () -> Unit
) {
    TextButton(onClick = onClick, enabled = enabled) {
        Text(
            text = label,
            color = if (enabled) color else color.copy(alpha = 0.38f),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun OrbitDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    confirmEnabled: Boolean = true,
    dismissText: String? = "Cancel",
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalOrbitColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        OrbitDialogStatusBarEffect()
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            val contentMaxHeight = (maxHeight - OrbitDialogChromeHeight).coerceIn(180.dp, OrbitDialogContentMaxHeight)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = colors.popupBackground,
                tonalElevation = 6.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = title,
                        color = colors.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 12.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = contentMaxHeight)
                            .verticalScroll(scrollState)
                            .padding(horizontal = 24.dp),
                        content = content
                    )
                    OrbitDialogFooter {
                        if (dismissText != null) {
                            OrbitDialogButton(label = dismissText, color = colors.secondaryText, onClick = onDismiss)
                        }
                        if (confirmText != null && onConfirm != null) {
                            OrbitDialogButton(
                                label = confirmText,
                                enabled = confirmEnabled,
                                color = colors.primary,
                                onClick = onConfirm
                            )
                        }
                    }
                }
            }
        }
    }
}
