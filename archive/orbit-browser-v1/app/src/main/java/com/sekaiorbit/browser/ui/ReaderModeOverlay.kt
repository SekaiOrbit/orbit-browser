package com.sekaiorbit.browser.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.engine.EngineReaderArticle

private enum class ReaderTheme(
    val label: String,
    val background: Color,
    val foreground: Color,
    val muted: Color,
) {
    LIGHT(
        label = "Light",
        background = Color(0xFFFAFAFA),
        foreground = Color(0xFF1C1B1F),
        muted = Color(0xFF5F5E62),
    ),
    SEPIA(
        label = "Sepia",
        background = Color(0xFFF4ECD8),
        foreground = Color(0xFF3B2F23),
        muted = Color(0xFF6E5C49),
    ),
    DARK(
        label = "Dark",
        background = Color(0xFF121212),
        foreground = Color(0xFFE6E1E5),
        muted = Color(0xFFA09BA3),
    ),
}

/**
 * Distraction-free Reader Mode view with Light/Sepia/Dark themes and font sizing.
 */
@Composable
fun ReaderModeOverlay(
    article: EngineReaderArticle,
    initialDarkTheme: Boolean,
    onClose: () -> Unit,
) {
    var readerTheme by remember(initialDarkTheme) {
        mutableStateOf(if (initialDarkTheme) ReaderTheme.DARK else ReaderTheme.LIGHT)
    }
    var fontSizeSp by remember { mutableIntStateOf(18) }

    Surface(
        color = readerTheme.background,
        contentColor = readerTheme.foreground,
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Exit Reader Mode",
                        tint = readerTheme.foreground,
                    )
                }
                Text(
                    text = "Reader",
                    style = MaterialTheme.typography.titleMedium,
                    color = readerTheme.foreground,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { fontSizeSp = (fontSizeSp - 2).coerceAtLeast(14) },
                ) {
                    Text("A-", color = readerTheme.foreground)
                }
                TextButton(
                    onClick = { fontSizeSp = (fontSizeSp + 2).coerceAtMost(26) },
                ) {
                    Text("A+", color = readerTheme.foreground)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReaderTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = readerTheme == theme,
                        onClick = { readerTheme = theme },
                        label = { Text(theme.label) },
                    )
                }
            }

            HorizontalDivider(color = readerTheme.muted.copy(alpha = 0.25f))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (article.siteName.isNotBlank()) {
                            Text(
                                text = article.siteName,
                                style = MaterialTheme.typography.labelMedium,
                                color = readerTheme.muted,
                            )
                        }
                        Text(
                            text = article.title.ifBlank { article.url },
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = readerTheme.foreground,
                        )
                        if (article.byline.isNotBlank()) {
                            Text(
                                text = article.byline,
                                style = MaterialTheme.typography.bodySmall,
                                color = readerTheme.muted,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(color = readerTheme.muted.copy(alpha = 0.25f))
                    }
                }

                if (article.paragraphs.isEmpty()) {
                    item {
                        Text(
                            text = "No readable article content found on this page.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = readerTheme.muted,
                        )
                    }
                } else {
                    items(article.paragraphs) { paragraph ->
                        Text(
                            text = paragraph,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.6f).sp,
                            color = readerTheme.foreground,
                        )
                    }
                }
            }
        }
    }
}
