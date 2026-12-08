package com.devpaul.pagocontrol

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import com.devpaul.pagocontrol.designsystem.PagoControlTheme
import com.devpaul.pagocontrol.features.home.ui.home.components.MonitoringDisclosureDialog
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MonitoringDisclosureUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun lightDialogShowsSummaryAndAcceptsExplicitly() {
        var choice: Boolean? = null
        var dismissed = false
        render(onChange = { choice = it }, onDismiss = { dismissed = true })
        compose.onNodeWithText("Lectura y respaldo").assertIsDisplayed()
        compose.onNodeWithText("Aceptar y continuar").assertIsDisplayed()
        capture("monitoring-light")
        compose.onNodeWithText("Aceptar y continuar").performClick()
        assertEquals(true, choice)
        assertEquals(false, dismissed)
    }

    @Test
    fun darkDialogKeepsActionsVisibleWithLargeTextAndExpandedDetails() {
        var dismissed = false
        render(dark = true, largeText = true, onDismiss = { dismissed = true })
        compose.onNodeWithText("Ver detalles").assertIsDisplayed().performClick()
        compose.onNodeWithText("Ocultar detalles").assertIsDisplayed()
        compose.onNodeWithText("Aceptar y continuar").assertIsDisplayed()
        compose.onNodeWithText("Cerrar").assertIsDisplayed()
        val details = compose.onNodeWithTag("monitoring-details").fetchSemanticsNode().boundsInRoot
        val buttons =
            compose.onNodeWithText("Aceptar y continuar").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("monitoring-details").performTouchInput { swipeUp() }
        assertEquals(
            buttons,
            compose.onNodeWithText("Aceptar y continuar").fetchSemanticsNode().boundsInRoot
        )
        assertTrue(
            details.height < compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot.height / 2
        )
        capture("monitoring-dark-large-text")
        compose.onNodeWithText("Cerrar").performClick()
        assertEquals(true, dismissed)
    }

    @Test
    fun savingDisablesConsentActionsAndPreservesPauseLabel() {
        render(accepted = true, saving = true, error = true)
        compose.onNodeWithText("Pausar captura y respaldo").assertIsNotEnabled()
        compose.onNodeWithText("Cerrar").assertIsNotEnabled()
    }

    private fun render(
        dark: Boolean = false,
        largeText: Boolean = false,
        accepted: Boolean = false,
        saving: Boolean = false,
        error: Boolean = false,
        onChange: (Boolean) -> Unit = {},
        onDismiss: () -> Unit = {},
    ) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, if (largeText) 1.5f else 1f)
            ) {
                PagoControlTheme(dark) {
                    MonitoringDisclosureDialog(
                        accepted = accepted,
                        saving = saving,
                        error = error,
                        onChange = onChange,
                        onDismiss = onDismiss,
                    )
                }
            }
        }
    }

    private fun capture(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = compose.onNode(isDialog()).captureToImage().asAndroidBitmap()
        File(context.cacheDir, "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
