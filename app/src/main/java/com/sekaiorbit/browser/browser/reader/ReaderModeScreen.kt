package com.sekaiorbit.browser.browser.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors

data class ReaderArticle(
    val title: String,
    val url: String,
    val content: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderModeScreen(
    article: ReaderArticle,
    onDismiss: () -> Unit
) {
    val colors = LocalOrbitColors.current
    var fontSizeSp by remember { mutableIntStateOf(17) }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.surface, titleContentColor = colors.onSurface),
                title = { Text("Reader Mode", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.iconTint)
                    }
                },
                actions = {
                    IconButton(onClick = { fontSizeSp = if (fontSizeSp >= 22) 15 else fontSizeSp + 2 }) {
                        Icon(Icons.Filled.FormatSize, contentDescription = "Text size", tint = colors.iconTint)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                text = article.title.ifBlank { "Article" },
                color = colors.onSurface,
                fontSize = (fontSizeSp + 7).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (fontSizeSp + 12).sp
            )
            Spacer(Modifier.height(6.dp))
            Text(text = article.url, color = colors.secondaryText, fontSize = 12.sp)
            Spacer(Modifier.height(18.dp))
            Text(
                text = article.content.ifBlank { "Open a web article to read in distraction-free Reader Mode." },
                color = colors.onSurface,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp + 9).sp
            )
        }
    }
}
