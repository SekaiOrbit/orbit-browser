package com.sekaiorbit.browser.settings

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.preference.PreferenceManager
import com.sekaiorbit.browser.BuildConfig
import com.sekaiorbit.browser.app.OrbitApplication
import com.sekaiorbit.browser.browser.BuiltInSearchEngine
import com.sekaiorbit.browser.browser.SearchEngineStore
import com.sekaiorbit.browser.privacy.DohProvider
import com.sekaiorbit.browser.privacy.PrivacyPrefs
import com.sekaiorbit.browser.tabs.TabStripPrefs
import com.sekaiorbit.browser.ui.OrbitOutlinedTextField
import com.sekaiorbit.browser.ui.OrbitSwitch
import com.sekaiorbit.browser.ui.theme.ACCENT_OPTIONS
import com.sekaiorbit.browser.ui.theme.AppearancePrefs
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import com.sekaiorbit.browser.ui.theme.SurfaceIntensity
import com.sekaiorbit.browser.ui.theme.ThemeMode
import com.sekaiorbit.browser.ui.theme.resolveOrbitColors
import com.sekaiorbit.browser.util.get
import com.sekaiorbit.browser.util.set

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onOpenBlocker: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenBackup: () -> Unit,
    onPrivacyChanged: () -> Unit,
    onAppearanceChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val colors = LocalOrbitColors.current

    var revision by remember { mutableIntStateOf(0) }
    var themeMode by remember { mutableStateOf(prefs[AppearancePrefs.THEME]) }
    var accentKey by remember { mutableStateOf(prefs[AppearancePrefs.ACCENT]) }
    var surfaceIntensity by remember { mutableStateOf(prefs[AppearancePrefs.INTENSITY]) }
    var showTabStrip by remember { mutableStateOf(TabStripPrefs.isEnabled(context, prefs)) }
    var selectedEngine by remember { mutableStateOf(SearchEngineStore.getSelectedKey(context)) }
    var privacy by remember { mutableStateOf(PrivacyPrefs.read(context)) }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.onSurface
                ),
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.iconTint)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionCard(title = "Appearance & Theme", icon = Icons.Filled.Palette) {
                    Text("Theme Mode", color = colors.secondaryText, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.SYSTEM to "System",
                            ThemeMode.LIGHT to "Light",
                            ThemeMode.DARK to "Dark"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = themeMode == key,
                                onClick = {
                                    themeMode = key
                                    prefs[AppearancePrefs.THEME] = key
                                    (context.applicationContext as? OrbitApplication)?.applyNightMode()
                                    onAppearanceChanged()
                                    revision++
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Accent Color (50 palettes)", color = colors.secondaryText, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(ACCENT_OPTIONS, key = { it.key }) { opt ->
                            val preview = resolveOrbitColors(context, colors.isLight, opt.key, surfaceIntensity)
                            val selected = accentKey == opt.key
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(preview.primary)
                                    .border(if (selected) 2.5.dp else 1.dp, if (selected) colors.onSurface else colors.divider, CircleShape)
                                    .clickable {
                                        accentKey = opt.key
                                        prefs[AppearancePrefs.ACCENT] = opt.key
                                        onAppearanceChanged()
                                        revision++
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = preview.onPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Surface Intensity", color = colors.secondaryText, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SurfaceIntensity.entries) { entry ->
                            FilterChip(
                                selected = surfaceIntensity == entry,
                                onClick = {
                                    surfaceIntensity = entry
                                    prefs[AppearancePrefs.INTENSITY] = entry
                                    onAppearanceChanged()
                                    revision++
                                },
                                label = { Text(entry.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    ToggleRow("Show Tab Strip", showTabStrip) { next ->
                        showTabStrip = next
                        prefs.edit().putBoolean(TabStripPrefs.PREF_SHOW_TAB_STRIP, next).apply()
                        onAppearanceChanged()
                    }
                }
            }

            item {
                SectionCard(title = "Search Engine", icon = Icons.Filled.Search) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BuiltInSearchEngine.entries) { engine ->
                            FilterChip(
                                selected = selectedEngine == engine.key,
                                onClick = {
                                    selectedEngine = engine.key
                                    SearchEngineStore.setSelectedKey(context, engine.key)
                                },
                                label = { Text(engine.title) }
                            )
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Privacy & Security", icon = Icons.Filled.Lock) {
                    Text("DNS over HTTPS (DoH)", color = colors.secondaryText, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DohProvider.entries) { provider ->
                            FilterChip(
                                selected = privacy.dohProvider == provider,
                                onClick = {
                                    privacy = privacy.copy(dohProvider = provider)
                                    PrivacyPrefs.save(context, privacy)
                                    onPrivacyChanged()
                                },
                                label = { Text(provider.label) }
                            )
                        }
                    }
                    if (privacy.dohProvider == DohProvider.CUSTOM) {
                        Spacer(Modifier.height(8.dp))
                        OrbitOutlinedTextField(
                            value = privacy.customDohUri,
                            onValueChange = { uri ->
                                privacy = privacy.copy(customDohUri = uri)
                                PrivacyPrefs.save(context, privacy)
                                onPrivacyChanged()
                            },
                            label = "Custom DoH URL",
                            placeholder = "https://dns.example/dns-query",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    ToggleRow("Global Privacy Control (GPC)", privacy.globalPrivacyControl) { next ->
                        privacy = privacy.copy(globalPrivacyControl = next)
                        PrivacyPrefs.save(context, privacy)
                        onPrivacyChanged()
                    }
                    ToggleRow("Fingerprinting Protection", privacy.fingerprintingProtection) { next ->
                        privacy = privacy.copy(fingerprintingProtection = next)
                        PrivacyPrefs.save(context, privacy)
                        onPrivacyChanged()
                    }
                    ToggleRow("WebRTC Leak Protection", privacy.webrtcLeakProtection) { next ->
                        privacy = privacy.copy(webrtcLeakProtection = next)
                        PrivacyPrefs.save(context, privacy)
                        onPrivacyChanged()
                    }
                    ToggleRow("App Lock (Biometric / PIN)", privacy.appLockEnabled) { next ->
                        privacy = privacy.copy(appLockEnabled = next)
                        PrivacyPrefs.save(context, privacy)
                    }
                    ToggleRow("Incognito Keyboard", privacy.incognitoKeyboard) { next ->
                        privacy = privacy.copy(incognitoKeyboard = next)
                        PrivacyPrefs.save(context, privacy)
                    }
                }
            }

            item {
                SectionCard(title = "Tools & Management", icon = Icons.Filled.Shield) {
                    ActionRow("Website Blocker", Icons.Filled.Shield, onOpenBlocker)
                    HorizontalDivider(color = colors.divider)
                    ActionRow("Extensions", Icons.Filled.Extension, onOpenExtensions)
                    HorizontalDivider(color = colors.divider)
                    ActionRow("Encrypted Backup & Restore", Icons.Filled.Backup, onOpenBackup)
                }
            }

            item {
                Surface(shape = RoundedCornerShape(16.dp), color = colors.cardBackground, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Orbit Browser v${BuildConfig.VERSION_NAME}", color = colors.onSurface, fontWeight = FontWeight.SemiBold)
                        Text("Flavor: ${BuildConfig.FLAVOR} • GeckoView Engine", color = colors.secondaryText, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    val colors = LocalOrbitColors.current
    Surface(shape = RoundedCornerShape(16.dp), color = colors.cardBackground, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                Text(title, color = colors.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalOrbitColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = colors.onSurface, fontSize = 14.sp, modifier = Modifier.weight(1f))
        OrbitSwitch(checked = checked)
    }
}

@Composable
private fun ActionRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val colors = LocalOrbitColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.iconTint, modifier = Modifier.size(20.dp))
        Text(label, color = colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
