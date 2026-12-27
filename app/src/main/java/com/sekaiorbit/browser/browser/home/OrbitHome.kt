package com.sekaiorbit.browser.browser.home

import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.browser.BuiltInSearchEngine
import com.sekaiorbit.browser.browser.SearchEngineStore
import com.sekaiorbit.browser.history.HistoryItem
import com.sekaiorbit.browser.ui.OrbitDialog
import com.sekaiorbit.browser.ui.OrbitOutlinedTextField
import com.sekaiorbit.browser.ui.rememberOrbitFavicon
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import com.sekaiorbit.browser.util.extractHost
import java.util.Calendar

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OrbitHome(
    isIncognito: Boolean,
    recentHistory: List<HistoryItem>,
    onOpenUrl: (String) -> Unit,
    onSearchQuery: (String) -> Unit,
    onFocusAddressBar: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenIncognito: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalOrbitColors.current
    var revision by remember { mutableIntStateOf(0) }
    val tiles = remember(revision) { HomeTilesStore.listTiles(context) }

    var showAddTile by remember { mutableStateOf(false) }
    var tileTitle by remember { mutableStateOf("") }
    var tileUrl by remember { mutableStateOf("") }
    var removeTarget by remember { mutableStateOf<HomeTile?>(null) }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            onSearchQuery(spoken)
        }
    }

    val engineName = remember(revision) {
        val key = SearchEngineStore.getSelectedKey(context)
        SearchEngineStore.listCustomEngines(context).firstOrNull { it.id == key }?.name
            ?: BuiltInSearchEngine.of(key)?.title
            ?: BuiltInSearchEngine.DEFAULT.title
    }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Good night"
        }
    }

    val distinctRecent = remember(recentHistory) {
        val seen = mutableSetOf<String>()
        recentHistory.filter { item ->
            val host = extractHost(item.url)
            host.isNotBlank() && seen.add(item.url)
        }.take(6)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.primary.copy(alpha = if (colors.isLight) 0.08f else 0.14f),
                        colors.background,
                        colors.background
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(12.dp))

            // Hero badge + greeting + title (matching ClintGecko HomeHero)
            Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.radialGradient(listOf(colors.primary.copy(alpha = 0.28f), Color.Transparent)),
                            CircleShape
                        )
                )
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.cardBackground)
                        .border(1.dp, colors.primary.copy(alpha = 0.25f), RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isIncognito) Icons.Filled.VisibilityOff else Icons.Filled.Public,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (!isIncognito) {
                Text(
                    text = greeting,
                    color = colors.secondaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = if (isIncognito) "Incognito" else "Orbit Browser",
                color = colors.onSurface,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                textAlign = TextAlign.Center
            )
            if (isIncognito) {
                Text(
                    text = "Tabs, cookies, and history aren't saved once you close private tabs.",
                    color = colors.secondaryText,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp, start = 12.dp, end = 12.dp)
                )
            }

            Spacer(Modifier.height(22.dp))

            // HomeSearchPill with Mic icon
            Surface(
                onClick = onFocusAddressBar,
                color = colors.addressBarColor,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, colors.divider),
                shadowElevation = if (colors.isLight) 2.dp else 0.dp,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 18.dp, end = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Search $engineName or type URL",
                        color = colors.secondaryText,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)
                    )
                    IconButton(onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        }
                        runCatching { voiceLauncher.launch(intent) }.onFailure {
                            Toast.makeText(context, "Voice search unavailable", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Voice search",
                            tint = colors.iconTint
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // 4 Quick Actions: Bookmarks, History, Downloads, Incognito
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                QuickActionTile(Icons.Filled.Bookmarks, "Bookmarks", onOpenBookmarks, Modifier.weight(1f))
                QuickActionTile(Icons.Filled.History, "History", onOpenHistory, Modifier.weight(1f))
                QuickActionTile(Icons.Filled.Download, "Downloads", onOpenDownloads, Modifier.weight(1f))
                QuickActionTile(Icons.Filled.VisibilityOff, "Incognito", onOpenIncognito, Modifier.weight(1f))
            }

            if (!isIncognito) {
                Spacer(Modifier.height(24.dp))
                SectionLabel("FAVORITES")
                if (tiles.isEmpty()) {
                    Surface(
                        onClick = { showAddTile = true },
                        color = colors.cardBackground,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
                            Text(
                                text = "Pin the sites you visit most. Tap here to add one",
                                color = colors.secondaryText,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(start = 14.dp)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        val allItems: List<HomeTile?> = tiles + null
                        allItems.chunked(4).forEach { rowItems ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                rowItems.forEach { tile ->
                                    if (tile == null) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { showAddTile = true }
                                                .padding(vertical = 6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(colors.cardBackground),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = "Add", tint = colors.primary, modifier = Modifier.size(24.dp))
                                            }
                                            Text(
                                                text = "Add",
                                                color = colors.secondaryText,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                modifier = Modifier.padding(top = 6.dp)
                                            )
                                        }
                                    } else {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .combinedClickable(
                                                    onClick = { onOpenUrl(tile.url) },
                                                    onLongClick = { removeTarget = tile }
                                                )
                                                .padding(vertical = 6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(colors.cardBackground),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val bmp = rememberOrbitFavicon(tile.url)
                                                if (bmp != null) {
                                                    Image(
                                                        bitmap = bmp.asImageBitmap(),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))
                                                    )
                                                } else {
                                                    val letter = (tile.title.firstOrNull() ?: extractHost(tile.url).firstOrNull() ?: 'O').uppercaseChar()
                                                    Text(
                                                        text = letter.toString(),
                                                        color = colors.primary,
                                                        fontSize = 20.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                            Text(
                                                text = tile.title,
                                                color = colors.onSurface,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp)
                                            )
                                        }
                                    }
                                }
                                repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                if (distinctRecent.isNotEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    SectionLabel("RECENTLY VISITED")
                    Surface(
                        color = colors.cardBackground,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            distinctRecent.forEachIndexed { index, item ->
                                val host = extractHost(item.url)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenUrl(item.url) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val bmp = rememberOrbitFavicon(item.url)
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = null,
                                                modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp))
                                            )
                                        } else {
                                            Text(
                                                text = item.title.ifBlank { host }.take(1).uppercase(),
                                                color = colors.primary,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                                        Text(
                                            text = item.title.ifBlank { host },
                                            color = colors.onSurface,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = host,
                                            color = colors.secondaryText,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (index < distinctRecent.lastIndex) {
                                    HorizontalDivider(
                                        color = colors.divider,
                                        thickness = 1.dp,
                                        modifier = Modifier.padding(start = 68.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showAddTile) {
        OrbitDialog(
            title = "Add Favorite",
            onDismiss = { showAddTile = false },
            confirmText = "Add",
            confirmEnabled = tileUrl.isNotBlank(),
            onConfirm = {
                val cleanUrl = if (tileUrl.startsWith("http://") || tileUrl.startsWith("https://")) {
                    tileUrl.trim()
                } else {
                    "https://${tileUrl.trim()}"
                }
                val updated = tiles + HomeTile(
                    title = tileTitle.trim().ifBlank { extractHost(cleanUrl) },
                    url = cleanUrl
                )
                HomeTilesStore.saveTiles(context, updated)
                tileTitle = ""
                tileUrl = ""
                showAddTile = false
                revision++
            }
        ) {
            OrbitOutlinedTextField(
                value = tileTitle,
                onValueChange = { tileTitle = it },
                label = "Title",
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            )
            OrbitOutlinedTextField(
                value = tileUrl,
                onValueChange = { tileUrl = it },
                label = "URL",
                placeholder = "https://example.com",
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            )
        }
    }

    removeTarget?.let { target ->
        OrbitDialog(
            title = "Remove Favorite",
            onDismiss = { removeTarget = null },
            confirmText = "Remove",
            onConfirm = {
                HomeTilesStore.saveTiles(context, tiles.filterNot { it.id == target.id })
                removeTarget = null
                revision++
            }
        ) {
            Text(
                text = "Remove \"${target.title}\" from Favorites?",
                color = colors.onSurface,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalOrbitColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.cardBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = colors.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = label,
            color = colors.secondaryText,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp)
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    val colors = LocalOrbitColors.current
    Text(
        text = text.uppercase(),
        color = colors.primary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp,
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 10.dp)
    )
}
