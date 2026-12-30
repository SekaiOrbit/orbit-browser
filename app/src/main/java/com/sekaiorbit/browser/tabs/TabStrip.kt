package com.sekaiorbit.browser.tabs

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors

object TabStripPrefs {
    const val PREF_SHOW_TAB_STRIP = "show_tab_strip"

    fun isEnabled(context: Context, prefs: SharedPreferences): Boolean =
        prefs.getBoolean(PREF_SHOW_TAB_STRIP, context.resources.configuration.smallestScreenWidthDp >= 600)
}

@Composable
fun OrbitTabStrip(
    tabs: List<TabPreview>,
    groups: List<TabGroup>,
    activeTabId: String?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalOrbitColors.current
    val groupColorMap = groups.associate { it.id to Color(it.color) }

    Surface(
        modifier = modifier.fillMaxWidth().height(40.dp),
        color = colors.surface
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(tabs, key = { it.id }) { tab ->
                    val isSelected = tab.id == activeTabId
                    val groupColor = tab.groupId?.let { groupColorMap[it] }
                    val chipBg = if (isSelected) colors.addressBarColor else colors.surfaceVariant
                    val borderMod = if (groupColor != null) {
                        Modifier.border(1.5.dp, groupColor, RoundedCornerShape(10.dp))
                    } else {
                        Modifier
                    }

                    Row(
                        modifier = Modifier
                            .height(36.dp)
                            .widthIn(min = if (tab.isPinned) 40.dp else 116.dp, max = 190.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(chipBg)
                            .then(borderMod)
                            .clickable { onSelectTab(tab.id) }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (groupColor != null) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(groupColor)
                            )
                            Spacer(Modifier.width(5.dp))
                        }
                        Icon(
                            imageVector = when {
                                tab.isPinned -> Icons.Filled.PushPin
                                tab.isIncognito -> Icons.Filled.VisibilityOff
                                else -> Icons.Filled.Public
                            },
                            contentDescription = null,
                            tint = if (isSelected) colors.primary else colors.secondaryText,
                            modifier = Modifier.size(14.dp)
                        )
                        if (!tab.isPinned) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tab.title.ifBlank { "New Tab" },
                                color = if (isSelected) colors.onSurface else colors.secondaryText,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = { onCloseTab(tab.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close tab",
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
            IconButton(
                onClick = onNewTab,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "New tab",
                    tint = colors.iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
