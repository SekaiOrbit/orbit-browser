package com.sekaiorbit.browser.browser.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.ui.OrbitDialog
import com.sekaiorbit.browser.ui.OrbitOutlinedTextField
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors
import com.sekaiorbit.browser.util.extractHost

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OrbitHome(
    isIncognito: Boolean,
    onOpenUrl: (String) -> Unit,
    onFocusAddressBar: () -> Unit,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(56.dp))

        if (isIncognito) {
            Icon(
                imageVector = Icons.Filled.VisibilityOff,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Private Browsing",
                color = colors.onSurface,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tabs, cookies, and site data are cleared when you close private tabs.",
                color = colors.secondaryText,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                text = "Orbit Browser",
                color = colors.onSurface,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(24.dp))

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.addressBarColor,
            modifier = Modifier.fillMaxWidth(),
            onClick = onFocusAddressBar
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = colors.secondaryText)
                Text(
                    text = "Search or enter address",
                    color = colors.secondaryText,
                    fontSize = 15.sp
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        if (!isIncognito) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(tiles, key = { it.id }) { tile ->
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = { onOpenUrl(tile.url) },
                                onLongClick = { removeTarget = tile }
                            )
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.cardBackground),
                            contentAlignment = Alignment.Center
                        ) {
                            val badge = (tile.title.firstOrNull() ?: extractHost(tile.url).firstOrNull() ?: 'O')
                                .uppercaseChar()
                            Text(
                                text = badge.toString(),
                                color = colors.primary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tile.title,
                            color = colors.onSurface,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                item {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(onClick = { showAddTile = true })
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add shortcut", tint = colors.iconTint)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Add",
                            color = colors.secondaryText,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }

    if (showAddTile) {
        OrbitDialog(
            title = "Add Shortcut",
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
            title = "Remove Shortcut",
            onDismiss = { removeTarget = null },
            confirmText = "Remove",
            onConfirm = {
                HomeTilesStore.saveTiles(context, tiles.filterNot { it.id == target.id })
                removeTarget = null
                revision++
            }
        ) {
            Text(
                text = "Remove \"${target.title}\" from your home screen?",
                color = colors.onSurface,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
    }
}
