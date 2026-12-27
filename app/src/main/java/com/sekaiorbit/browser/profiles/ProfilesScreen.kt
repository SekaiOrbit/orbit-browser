package com.sekaiorbit.browser.profiles

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.tabs.TabGroupColor
import com.sekaiorbit.browser.ui.OrbitDialog
import com.sekaiorbit.browser.ui.OrbitOutlinedTextField
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilesScreen(
    onProfileSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOrbitColors.current
    val db = remember { ProfileDatabase(context) }
    var revision by remember { mutableIntStateOf(0) }
    var activeId by remember { mutableStateOf(ActiveProfile.get(context)) }
    val profiles = remember(revision) { db.listProfiles() }

    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.onSurface
                ),
                title = { Text("Profiles") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.iconTint)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            ) {
                Icon(Icons.Filled.Add, contentDescription = "New profile")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(profiles, key = { it.id }) { profile ->
                val selected = profile.id == activeId
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardBackground,
                    modifier = Modifier.fillMaxWidth().clickable {
                        ActiveProfile.set(context, profile.id)
                        activeId = profile.id
                        onProfileSelected(profile.id)
                        onDismiss()
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(profile.colorArgb)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = profile.name.take(1).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, color = colors.onSurface, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                            Text(
                                if (profile.isDefault) "Default profile" else "Isolated cookies & storage",
                                color = colors.secondaryText,
                                fontSize = 12.sp
                            )
                        }
                        if (selected) {
                            Icon(Icons.Filled.Check, contentDescription = "Active", tint = colors.primary)
                        }
                        if (!profile.isDefault) {
                            IconButton(onClick = {
                                db.deleteProfile(profile.id)
                                if (activeId == profile.id) {
                                    ActiveProfile.set(context, WebProfiles.DEFAULT_ID)
                                    activeId = WebProfiles.DEFAULT_ID
                                }
                                revision++
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = colors.secondaryText)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        OrbitDialog(
            title = "Create Profile",
            onDismiss = { showCreate = false },
            confirmText = "Create",
            confirmEnabled = newName.isNotBlank(),
            onConfirm = {
                val color = TabGroupColor.next(profiles.map { it.colorArgb })
                db.upsertProfile(
                    BrowserProfile(
                        id = "p_" + UUID.randomUUID().toString().take(8),
                        name = newName.trim(),
                        colorArgb = color,
                        isDefault = false
                    )
                )
                newName = ""
                showCreate = false
                revision++
            }
        ) {
            OrbitOutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = "Profile name",
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            )
        }
    }
}
