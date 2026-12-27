package com.sekaiorbit.browser.browser.siteinfo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.ui.OrbitSwitch
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import com.sekaiorbit.browser.util.extractHost

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteInfoSheet(
    url: String,
    isSecure: Boolean,
    isSiteAllowlisted: Boolean,
    onToggleSiteBlocker: () -> Unit,
    onClearSiteData: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalOrbitColors.current
    val host = extractHost(url).ifBlank { url }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.popupBackground,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.divider) }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = if (isSecure) Icons.Filled.Lock else Icons.Filled.LockOpen,
                    contentDescription = null,
                    tint = if (isSecure) colors.primary else colors.colorError
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(host, color = colors.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (isSecure) "Connection is secure (HTTPS)" else "Connection is not secure",
                        color = if (isSecure) colors.secondaryText else colors.colorError,
                        fontSize = 12.sp
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.cardBackground,
                modifier = Modifier.fillMaxWidth().clickable { onToggleSiteBlocker() }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = colors.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Website Blocker", color = colors.onSurface, fontWeight = FontWeight.Medium)
                        Text(
                            if (isSiteAllowlisted) "Paused for this site" else "Active on this site",
                            color = colors.secondaryText,
                            fontSize = 12.sp
                        )
                    }
                    OrbitSwitch(checked = !isSiteAllowlisted)
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.cardBackground,
                modifier = Modifier.fillMaxWidth().clickable { onClearSiteData(); onDismiss() }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = colors.colorError)
                    Column {
                        Text("Clear cookies & site data", color = colors.onSurface, fontWeight = FontWeight.Medium)
                        Text("Clears storage for this session profile", color = colors.secondaryText, fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}
