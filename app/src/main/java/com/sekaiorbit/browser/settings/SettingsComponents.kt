package com.sekaiorbit.browser.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.ui.OrbitDialog
import com.sekaiorbit.browser.ui.OrbitRadioButton
import com.sekaiorbit.browser.ui.OrbitSwitch
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors

@Composable
internal fun SettingsSectionTitle(label: String) {
    val colors = LocalOrbitColors.current
    Text(
        text = label,
        color = colors.primary,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 6.dp)
    )
}

@Composable
internal fun GroupedSettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val colors = LocalOrbitColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

@Composable
internal fun SettingsRowDivider() {
    val colors = LocalOrbitColors.current
    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(start = 64.dp))
}

@Composable
internal fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    summary: String = "",
    enabled: Boolean = true,
    showChevron: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalOrbitColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
            Text(title, color = colors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (summary.isNotEmpty()) {
                Text(
                    summary,
                    color = colors.secondaryText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (showChevron) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.secondaryText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun SettingsToggleRow(
    icon: ImageVector? = null,
    title: String,
    summary: String = "",
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalOrbitColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = if (icon != null) 14.dp else 0.dp, end = 12.dp)
        ) {
            Text(title, color = colors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (summary.isNotEmpty()) {
                Text(
                    summary,
                    color = colors.secondaryText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        OrbitSwitch(checked = checked, enabled = enabled)
    }
}

@Composable
internal fun <T> SettingsChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalOrbitColors.current
    OrbitDialog(title = title, onDismiss = onDismiss, dismissText = "Cancel") {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            options.forEach { (value, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onSelect(value)
                            onDismiss()
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OrbitRadioButton(selected = value == selected, onClick = {
                        onSelect(value)
                        onDismiss()
                    })
                    Text(label, color = colors.onSurface, fontSize = 15.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
internal fun DarkReaderHexCard(
    onCopyHex: (String) -> Unit
) {
    val colors = LocalOrbitColors.current
    val items = listOf(
        "Background" to colors.background,
        "Text" to colors.onSurface,
        "Scrollbar" to colors.primary,
        "Selection" to colors.primary
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "If you want the web itself to match your theme, enter the following HEX colors in the Dark Reader extension. Tap a color to copy it.",
            color = colors.secondaryText,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
        )
        GroupedSettingsCard {
            items.forEachIndexed { idx, (label, color) ->
                if (idx > 0) SettingsRowDivider()
                val hex = String.format("#%06X", 0xFFFFFF and color.toArgb())
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCopyHex(hex) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(color)
                    )
                    Text(label, color = colors.onSurface, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 14.dp))
                    Text(hex, color = colors.secondaryText, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                    IconButton(onClick = { onCopyHex(hex) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy $hex", tint = colors.secondaryText, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
