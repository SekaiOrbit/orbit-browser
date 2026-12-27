package com.sekaiorbit.browser.customtheme

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController
import com.sekaiorbit.browser.ui.OrbitSwitch
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomThemeEditorScreen(
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOrbitColors.current
    val controller = rememberColorPickerController()

    var enabled by remember { mutableStateOf(CustomThemeStore.isEnabled(context)) }
    var palette by remember { mutableStateOf(CustomThemeStore.load(context)) }
    var targetSlot by remember { mutableIntStateOf(0) } // 0=primary, 1=background, 2=surface, 3=addressBar

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.surface, titleContentColor = colors.onSurface),
                title = { Text("Custom Theme") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.iconTint)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(shape = RoundedCornerShape(16.dp), color = colors.cardBackground, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.clickable {
                        enabled = !enabled
                        CustomThemeStore.setEnabled(context, enabled)
                        onChanged()
                    }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Use Custom Theme", color = colors.onSurface, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    OrbitSwitch(checked = enabled)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Accent", 1 to "Background", 2 to "Surface", 3 to "Address Bar").forEach { (idx, label) ->
                    val swatch = when (idx) {
                        0 -> Color(palette.primaryArgb)
                        1 -> Color(palette.backgroundArgb)
                        2 -> Color(palette.surfaceArgb)
                        else -> Color(palette.addressBarArgb)
                    }
                    FilterChip(
                        selected = targetSlot == idx,
                        onClick = { targetSlot = idx },
                        label = { Text(label, fontSize = 12.sp) },
                        leadingIcon = {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(swatch).border(1.dp, colors.divider, CircleShape))
                        }
                    )
                }
            }

            HsvColorPicker(
                modifier = Modifier.fillMaxWidth().height(230.dp),
                controller = controller,
                onColorChanged = { envelope ->
                    val argb = envelope.color.toArgb()
                    palette = when (targetSlot) {
                        0 -> palette.copy(primaryArgb = argb)
                        1 -> palette.copy(backgroundArgb = argb)
                        2 -> palette.copy(surfaceArgb = argb)
                        else -> palette.copy(addressBarArgb = argb)
                    }
                }
            )

            Button(
                onClick = {
                    CustomThemeStore.save(context, palette)
                    CustomThemeStore.setEnabled(context, true)
                    enabled = true
                    onChanged()
                    Toast.makeText(context, "Custom theme applied", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save & Apply Custom Theme")
            }
        }
    }
}
