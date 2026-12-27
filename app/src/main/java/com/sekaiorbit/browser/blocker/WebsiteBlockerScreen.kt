package com.sekaiorbit.browser.blocker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.ui.OrbitOutlinedTextField
import com.sekaiorbit.browser.ui.OrbitSwitch
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebsiteBlockerScreen(
    manager: WebsiteBlockerManager,
    onDismiss: () -> Unit
) {
    val colors = LocalOrbitColors.current
    val mode by manager.mode.collectAsState()
    val blockedCount by manager.blockedCount.collectAsState()
    val recentBlocked by manager.recentBlocked.collectAsState()
    var revision by remember { mutableIntStateOf(0) }
    var domainInput by remember { mutableStateOf("") }
    val customDomains = remember(revision) { manager.listCustomBlocked() }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.onSurface
                ),
                title = { Text("Website Blocker") },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = colors.cardBackground, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = colors.primary)
                            Column {
                                Text("Protection Level", color = colors.onSurface, fontWeight = FontWeight.SemiBold)
                                Text("$blockedCount requests blocked this session", color = colors.secondaryText, fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BlockerMode.entries.forEach { entry ->
                                FilterChip(
                                    selected = mode == entry,
                                    onClick = { manager.setMode(entry) },
                                    label = { Text(entry.label) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Filter Categories", color = colors.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            items(BlockerCategory.entries) { cat ->
                val enabled = remember(revision) { manager.isCategoryEnabled(cat) }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardBackground,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        manager.setCategoryEnabled(cat, !enabled)
                        revision++
                    }
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.label, color = colors.onSurface, fontWeight = FontWeight.Medium)
                            Text(cat.description, color = colors.secondaryText, fontSize = 12.sp)
                        }
                        OrbitSwitch(checked = enabled)
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrbitOutlinedTextField(
                        value = domainInput,
                        onValueChange = { domainInput = it },
                        label = "Block domain",
                        placeholder = "example.com",
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = domainInput.isNotBlank(),
                        onClick = {
                            manager.addCustomBlocked(domainInput)
                            domainInput = ""
                            revision++
                        }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add", tint = colors.primary)
                    }
                }
            }

            if (customDomains.isNotEmpty()) {
                item {
                    Text("Custom Blocked Domains", color = colors.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                items(customDomains, key = { "custom_$it" }) { domain ->
                    Surface(shape = RoundedCornerShape(12.dp), color = colors.cardBackground, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(domain, color = colors.onSurface, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                manager.removeCustomBlocked(domain)
                                revision++
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = colors.secondaryText)
                            }
                        }
                    }
                }
            }

            if (recentBlocked.isNotEmpty()) {
                item {
                    Text("Recently Blocked", color = colors.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                items(recentBlocked, key = { "${it.timestamp}_${it.url}" }) { ev ->
                    Surface(shape = RoundedCornerShape(12.dp), color = colors.cardBackground, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(ev.host, color = colors.onSurface, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                            Text(ev.url, color = colors.secondaryText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
