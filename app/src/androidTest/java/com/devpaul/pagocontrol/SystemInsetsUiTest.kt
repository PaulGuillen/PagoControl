package com.devpaul.pagocontrol

import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.devpaul.pagocontrol.designsystem.PagoControlTheme
import com.devpaul.pagocontrol.features.reports.ui.reports.ReportsScreen
import com.devpaul.pagocontrol.features.reports.ui.reports.ReportsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SystemInsetsUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun lightReportAvoidsSystemBars() = verifyReport(false)
    @Test fun darkReportAvoidsSystemBars() = verifyReport(true)

    private fun verifyReport(dark: Boolean) {
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                PagoControlTheme(dark) {
                    ReportsScreen(ReportsUiState(loading = false), {}, {}, {}, {})
                }
            }
        }
        compose.waitForIdle()
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val header = compose.onNodeWithText("Reportes financieros").fetchSemanticsNode().boundsInRoot
        val dock = compose.onNodeWithText("Perfil").fetchSemanticsNode().boundsInRoot
        compose.activityRule.scenario.onActivity { activity ->
            val decor = activity.window.decorView
            val insets = checkNotNull(ViewCompat.getRootWindowInsets(decor)).getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            assertEquals("Content must extend across the window", decor.height.toFloat(), root.height, 1f)
            assertTrue("Header overlaps status bar or cutout", header.top >= insets.top)
            assertTrue("Dock overlaps navigation bar", dock.bottom <= root.bottom - insets.bottom)
            assertTrue("Header overlaps side cutout", header.left >= insets.left)
        }
    }
}
