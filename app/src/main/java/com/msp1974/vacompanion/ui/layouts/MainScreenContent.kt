package com.msp1974.vacompanion.ui.layouts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * While the satellite is running the dashboard stays composed and the screen saver is drawn on top
 * of it. Removing the WebView from the view tree and adding it back breaks hardware video decoding
 * of streams opened afterwards until the page is reloaded.
 */
@Composable
fun MainScreenContent(
    screenBlank: Boolean,
    satelliteRunning: Boolean,
    dashboard: @Composable () -> Unit,
    connecting: @Composable () -> Unit,
) {
    when {
        satelliteRunning -> Box(modifier = Modifier.fillMaxSize()) {
            dashboard()
            if (screenBlank) BlackScreen()
        }
        screenBlank -> BlackScreen()
        else -> connecting()
    }
}
