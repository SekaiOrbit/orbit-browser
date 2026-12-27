package com.sekaiorbit.browser.grabber

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.downloads.OrbitDownloadManager
import com.sekaiorbit.browser.ui.OrbitCheckbox
import com.sekaiorbit.browser.ui.OrbitOutlinedTextField
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrabberScreen(
    initialUrl: String,
    downloadManager: OrbitDownloadManager,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOrbitColors.current
    val scope = rememberCoroutineScope()

    var targetUrl by remember { mutableStateOf(initialUrl.ifBlank { "https://example.com" }) }
    var depth by remember { mutableIntStateOf(1) }
    var isScanning by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<GrabbedResource>>(emptyList()) }
    var selectedCategory by remember { mutableStateOf(GrabberCategory.ALL) }
    var selectedUrls by remember { mutableStateOf<Set<String>>(emptySet()) }

    val visibleResults = remember(results, selectedCategory) {
        if (selectedCategory == GrabberCategory.ALL) results
        else results.filter { it.category == selectedCategory }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.onSurface
                ),
                title = { Text("Web Grabber") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.iconTint)
                    }
                },
                actions = {
                    if (selectedUrls.isNotEmpty()) {
                        IconButton(onClick = {
                            selectedUrls.forEach { url -> downloadManager.enqueue(url = url) }
                            Toast.makeText(context, "Queued ${selectedUrls.size} downloads", Toast.LENGTH_SHORT).show()
                            selectedUrls = emptySet()
                        }) {
                            Icon(Icons.Filled.Download, contentDescription = "Download selected", tint = colors.primary)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 14.dp)) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OrbitOutlinedTextField(
                    value = targetUrl,
                    onValueChange = { targetUrl = it },
                    label = "Page URL",
                    modifier = Modifier.weight(1f)
                )
                Button(
                    enabled = !isScanning && targetUrl.startsWith("http"),
                    onClick = {
                        scope.launch {
                            isScanning = true
                            results = GrabberRepository.crawl(targetUrl.trim(), maxDepth = depth)
                            selectedUrls = emptySet()
                            isScanning = false
                        }
                    }
                ) {
                    Text(if (isScanning) "Scanning" else "Scan")
                }
            }
            if (isScanning) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.primary)
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(GrabberCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            if (visibleResults.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Scan a page to discover downloadable files and links", color = colors.secondaryText, fontSize = 14.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleResults, key = { it.url }) { item ->
                        val checked = item.url in selectedUrls
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.cardBackground,
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedUrls = if (checked) selectedUrls - item.url else selectedUrls + item.url
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OrbitCheckbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedUrls = if (isChecked) selectedUrls + item.url else selectedUrls - item.url
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        color = colors.onSurface,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.category.label} • ${item.url}",
                                        color = colors.secondaryText,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
