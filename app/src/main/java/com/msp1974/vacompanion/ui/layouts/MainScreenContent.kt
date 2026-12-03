package com.msp1974.vacompanion.ui.layouts

import androidx.compose.runtime.Composable

@Composable
fun MainScreenContent(
    screenBlank: Boolean,
    satelliteRunning: Boolean,
    dashboard: @Composable () -> Unit,
    connecting: @Composable () -> Unit,
) {
    when {
        screenBlank -> BlackScreen()
        satelliteRunning -> dashboard()
        else -> connecting()
    }
}
