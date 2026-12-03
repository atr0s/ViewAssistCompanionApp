package com.msp1974.vacompanion.ui.layouts

import android.content.Context
import android.graphics.Color
import android.view.View
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.viewinterop.AndroidView
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The screen saver must draw over the dashboard rather than remove it. Taking the WebView out of the
 * view tree and adding it back breaks hardware video decoding for streams opened afterwards
 * (NullVideoDecoder, 0 frames) until the page is reloaded.
 */
@RunWith(AndroidJUnit4::class)
class ScreenSaverTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private class DashboardView(context: Context) : View(context) {
        var attaches = 0
        var detaches = 0
        var clicks = 0

        init {
            setBackgroundColor(Color.RED)
            setOnClickListener { clicks++ }
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            attaches++
        }

        override fun onDetachedFromWindow() {
            super.onDetachedFromWindow()
            detaches++
        }
    }

    private class RecordingWebView(context: Context) : WebView(context) {
        val calls = mutableListOf<String>()

        override fun onPause() {
            super.onPause()
            calls += "onPause"
        }

        override fun onResume() {
            super.onResume()
            calls += "onResume"
        }

        override fun pauseTimers() {
            super.pauseTimers()
            calls += "pauseTimers"
        }

        override fun resumeTimers() {
            super.resumeTimers()
            calls += "resumeTimers"
        }
    }

    private var screenBlank by mutableStateOf(false)
    private val dashboards = mutableListOf<DashboardView>()

    private fun showDashboard() {
        // As MainActivity: content is drawn under the status bar.
        rule.runOnUiThread { rule.activity.enableEdgeToEdge() }
        rule.setContent {
            Box(Modifier.fillMaxSize()) {
                MainScreenContent(
                    screenBlank = screenBlank,
                    satelliteRunning = true,
                    dashboard = {
                        AndroidView(
                            factory = { DashboardView(it).also(dashboards::add) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    },
                    connecting = {},
                )
            }
        }
        rule.waitForIdle()
    }

    private fun setBlank(blank: Boolean) {
        screenBlank = blank
        rule.waitForIdle()
    }

    private fun centrePixel(): Int {
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        return bitmap.getPixel(bitmap.width / 2, bitmap.height / 2)
    }

    // The centre, and the top edge, which lies inside BlackScreen's status bar padding.
    private fun tapCentreAndTopEdge() {
        rule.onRoot().performTouchInput { click(center) }
        rule.onRoot().performTouchInput { click(Offset(centerX, 1f)) }
        rule.waitForIdle()
    }

    @Test
    fun dashboardStaysAttachedThroughScreenSaverCycles() {
        showDashboard()
        repeat(3) {
            setBlank(true)
            setBlank(false)
        }

        assertEquals("dashboard views created", 1, dashboards.size)
        assertEquals("attaches", 1, dashboards.first().attaches)
        assertEquals("detaches", 0, dashboards.first().detaches)
    }

    @Test
    fun screenSaverIsBlackOverTheDashboard() {
        showDashboard()
        assertEquals("dashboard visible", Color.RED, centrePixel())

        setBlank(true)
        assertEquals("screen saver black", Color.BLACK, centrePixel())

        setBlank(false)
        assertEquals("dashboard visible again", Color.RED, centrePixel())
    }

    @Test
    fun tapsWhileBlankDoNotReachTheDashboard() {
        showDashboard()
        setBlank(true)
        tapCentreAndTopEdge()
        assertEquals("clicks while blank", 0, dashboards.last().clicks)

        setBlank(false)
        tapCentreAndTopEdge()
        assertEquals("clicks after screen saver", 2, dashboards.last().clicks)
    }

    @Test
    fun webViewIsPausedWhileBlank() {
        lateinit var webView: RecordingWebView
        rule.runOnUiThread { webView = RecordingWebView(rule.activity) }
        rule.setContent { PauseWhileBlank(webView, screenBlank) }
        rule.waitForIdle()

        setBlank(true)
        setBlank(false)

        assertEquals(
            listOf(
                "onResume", "resumeTimers",
                "onPause", "pauseTimers",
                "onResume", "resumeTimers",
            ),
            webView.calls,
        )
    }
}
