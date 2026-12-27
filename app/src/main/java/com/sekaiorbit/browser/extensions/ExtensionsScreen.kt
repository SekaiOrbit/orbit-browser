package com.sekaiorbit.browser.extensions

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.ui.OrbitDialog
import com.sekaiorbit.browser.ui.OrbitOutlinedTextField
import com.sekaiorbit.browser.ui.OrbitSwitch
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionsScreen(
    extensions: List<OrbitExtension>,
    onInstallFromUrl: (String) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onOpenOptions: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onOpenAmoStore: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOrbitColors.current
    var showInstallDialog by remember { mutableStateOf(false) }
    var xpiUrlInput by remember { mutableStateOf("") }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.onSurface
                ),
                title = { Text("Extensions") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.iconTint)
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceVariant,
                        modifier = Modifier.padding(end = 10.dp),
                        onClick = onOpenAmoStore
                    ) {
                        Text(
                            "Browse AMO",
                            color = colors.onSurface,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showInstallDialog = true },
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Install XPI")
            }
        }
    ) { innerPadding ->
        if (extensions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Extension, contentDescription = null, tint = colors.secondaryText, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("No extensions installed", color = colors.secondaryText, fontSize = 15.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("Tap Browse AMO or + to install signed .xpi add-ons", color = colors.secondaryText, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(extensions, key = { it.id }) { ext ->
                    Surface(shape = RoundedCornerShape(14.dp), color = colors.cardBackground, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Extension, contentDescription = null, tint = colors.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ext.name, color = colors.onSurface, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("v${ext.version}", color = colors.secondaryText, fontSize = 12.sp)
                            }
                            if (!ext.optionsPageUrl.isNullOrBlank()) {
                                IconButton(onClick = { onOpenOptions(ext.optionsPageUrl) }) {
                                    Icon(Icons.Filled.Settings, contentDescription = "Options", tint = colors.iconTint)
                                }
                            }
                            OrbitSwitch(
                                checked = ext.enabled,
                                onCheckedChange = { onToggleEnabled(ext.id, it) }
                            )
                            if (!ext.isBuiltIn) {
                                IconButton(onClick = { onUninstall(ext.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = colors.secondaryText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInstallDialog) {
        OrbitDialog(
            title = "Install Signed Extension (.xpi)",
            onDismiss = { showInstallDialog = false },
            confirmText = "Install",
            confirmEnabled = xpiUrlInput.startsWith("https://", ignoreCase = true),
            onConfirm = {
                onInstallFromUrl(xpiUrlInput.trim())
                Toast.makeText(context, "Installing extension...", Toast.LENGTH_SHORT).show()
                xpiUrlInput = ""
                showInstallDialog = false
            }
        ) {
            OrbitOutlinedTextField(
                value = xpiUrlInput,
                onValueChange = { xpiUrlInput = it },
                label = "AMO XPI URL",
                placeholder = "https://addons.mozilla.org/...",
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            )
        }
    }
}
