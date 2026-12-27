package com.sekaiorbit.browser.browser.cookiescontrol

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
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.ui.OrbitRadioButton
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import com.sekaiorbit.browser.util.extractHost

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookiesControlSheet(
    url: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val colors = LocalOrbitColors.current
    val host = extractHost(url).ifBlank { "default" }
    val prefKey = "site_cookie_policy_$host"
    var policy by remember { mutableStateOf(prefs.getString(prefKey, "default") ?: "default") }

    val options = listOf(
        "default" to "Use global policy",
        "allow" to "Allow all cookies for this site",
        "block_third_party" to "Block third-party cookies",
        "block_all" to "Block all cookies"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.popupBackground,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.divider) }
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.Cookie, contentDescription = null, tint = colors.primary)
                Column {
                    Text("Cookies Control", color = colors.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text(host, color = colors.secondaryText, fontSize = 12.sp)
                }
            }
            Surface(shape = RoundedCornerShape(16.dp), color = colors.cardBackground, modifier = Modifier.fillMaxWidth()) {
                Column {
                    options.forEach { (key, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                policy = key
                                prefs.edit().putString(prefKey, key).apply()
                                onDismiss()
                            }.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OrbitRadioButton(selected = policy == key, onClick = {
                                policy = key
                                prefs.edit().putString(prefKey, key).apply()
                                onDismiss()
                            })
                            Text(label, color = colors.onSurface, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
