package com.sekaiorbit.browser.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.sekaiorbit.browser.engine.EngineAdapter
import com.sekaiorbit.browser.security.UrlInputResolver
import com.sekaiorbit.browser.ui.theme.OrbitTheme

/**
 * Root Compose UI for Orbit Browser.
 * M1b provides navigation controls, an address/search bar, loading progress, and the web view.
 */
@Composable
fun BrowserApp(engineAdapter: EngineAdapter) {
    val pageState by engineAdapter.pageState.collectAsState()
    val focusManager = LocalFocusManager.current
    var addressText by remember { mutableStateOf(pageState.currentUrl) }
    var isAddressFocused by remember { mutableStateOf(false) }

    LaunchedEffect(pageState.currentUrl, isAddressFocused) {
        if (!isAddressFocused) {
            addressText = pageState.currentUrl
        }
    }

    BackHandler(enabled = pageState.canGoBack) {
        engineAdapter.goBack()
    }

    OrbitTheme {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                BrowserTopBar(
                    addressText = addressText,
                    canGoBack = pageState.canGoBack,
                    canGoForward = pageState.canGoForward,
                    isLoading = pageState.isLoading,
                    onAddressChange = { addressText = it },
                    onFocusChange = { isAddressFocused = it },
                    onSubmitAddress = {
                        val resolvedUrl = UrlInputResolver.resolve(addressText)
                        addressText = resolvedUrl
                        engineAdapter.loadUrl(resolvedUrl)
                        focusManager.clearFocus()
                    },
                    onBack = { engineAdapter.goBack() },
                    onForward = { engineAdapter.goForward() },
                    onReload = { engineAdapter.reload() },
                    onStop = { engineAdapter.stop() },
                )

                if (pageState.isLoading) {
                    LinearProgressIndicator(
                        progress = { (pageState.progress / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    factory = { context -> engineAdapter.createView(context) },
                )
            }
        }
    }
}

@Composable
private fun BrowserTopBar(
    addressText: String,
    canGoBack: Boolean,
    canGoForward: Boolean,
    isLoading: Boolean,
    onAddressChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onSubmitAddress: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
) {
    Surface(
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                enabled = canGoBack,
                onClick = onBack,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                )
            }

            IconButton(
                enabled = canGoForward,
                onClick = onForward,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Forward",
                )
            }

            OutlinedTextField(
                value = addressText,
                onValueChange = onAddressChange,
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { focusState ->
                        onFocusChange(focusState.isFocused)
                    },
                singleLine = true,
                placeholder = { Text("Search or enter URL") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(
                    onGo = { onSubmitAddress() },
                ),
            )

            IconButton(
                onClick = if (isLoading) onStop else onReload,
            ) {
                Icon(
                    imageVector = if (isLoading) Icons.Filled.Close else Icons.Filled.Refresh,
                    contentDescription = if (isLoading) "Stop" else "Reload",
                )
            }
        }
    }
}
