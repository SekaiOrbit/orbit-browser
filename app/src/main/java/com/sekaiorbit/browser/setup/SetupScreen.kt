package com.sekaiorbit.browser.setup

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.browser.BuiltInSearchEngine
import com.sekaiorbit.browser.browser.SearchEngineStore
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors

object SetupPrefs {
    private const val PREF_SETUP_COMPLETE = "setup_complete"

    fun isComplete(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PREF_SETUP_COMPLETE, false)

    fun markComplete(context: Context) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .putBoolean(PREF_SETUP_COMPLETE, true)
            .apply()
    }
}

@Composable
fun SetupScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val colors = LocalOrbitColors.current
    var selectedEngine by remember { mutableStateOf(SearchEngineStore.getSelectedKey(context)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(12.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Public, contentDescription = null, tint = colors.primary, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(16.dp))
            Text("Welcome to Orbit Browser", color = colors.onSurface, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "Private, fast, customizable GeckoView browser.",
                color = colors.secondaryText,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(28.dp))
            Surface(shape = RoundedCornerShape(20.dp), color = colors.cardBackground, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Choose your search engine", color = colors.onSurface, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BuiltInSearchEngine.entries.take(2).forEach { e ->
                            FilterChip(
                                selected = selectedEngine == e.key,
                                onClick = {
                                    selectedEngine = e.key
                                    SearchEngineStore.setSelectedKey(context, e.key)
                                },
                                label = { Text(e.title) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BuiltInSearchEngine.entries.drop(2).forEach { e ->
                            FilterChip(
                                selected = selectedEngine == e.key,
                                onClick = {
                                    selectedEngine = e.key
                                    SearchEngineStore.setSelectedKey(context, e.key)
                                },
                                label = { Text(e.title) }
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                SetupPrefs.markComplete(context)
                onFinished()
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text("Get Started", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
