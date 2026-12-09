package com.devpaul.pagocontrol

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.devpaul.pagocontrol.designsystem.PagoControlTheme
import com.devpaul.pagocontrol.features.home.ui.home.HomeScreen
import com.devpaul.pagocontrol.features.home.ui.home.HomeUiState
import com.devpaul.pagocontrol.ui.MonitoringPreferencesCard
import org.junit.Rule
import org.junit.Test

class ProfileMonitoringPreferencesTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun optionalSwitchesAreIndependentWithLargeText() {
        var reading by mutableStateOf(false)
        var backup by mutableStateOf(false)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.5f)) {
                PagoControlTheme(false) {
                    MonitoringPreferencesCard(
                        reading = reading,
                        backup = backup,
                        enabled = true,
                        failed = false,
                        securityBlocked = false,
                        onReading = { reading = it },
                        onBackup = { backup = it },
                    )
                }
            }
        }
        val readSwitch = compose.onNodeWithContentDescription("Rastrear transferencias")
        val backupSwitch = compose.onNodeWithContentDescription("Respaldo en Firebase")
        readSwitch.assertIsOff().performClick()
        compose.onNodeWithText("Activar rastreo de transferencias").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").performClick()
        readSwitch.assertIsOff().performClick()
        compose.onNodeWithText("Aceptar y activar").performClick()
        readSwitch.assertIsOn()
        backupSwitch.assertIsOff().performClick()
        compose.onNodeWithText("Activar respaldo").assertIsDisplayed()
        val bitmap = compose.onNode(isDialog()).captureToImage().asAndroidBitmap()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.cacheDir, "monitoring-confirmation.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        compose.onNodeWithText("Aceptar y activar").performClick()
        backupSwitch.assertIsOn()
        readSwitch.performClick().assertIsOff()
        backupSwitch.assertIsOn()
        backupSwitch.performClick().assertIsOff()
    }

    @Test
    fun homeDoesNotShowConsentDialogOrManagementBlock() {
        compose.setContent {
            PagoControlTheme(false) {
                HomeScreen(
                    state = HomeUiState(),
                    name = "Test",
                    onIntent = {},
                    themeIndex = 1,
                    onThemeSelected = {},
                    monitoringConsent = false,
                    notificationAccessGranted = true,
                )
            }
        }
        compose.onNode(isDialog()).assertDoesNotExist()
        compose.onNodeWithText("Gestionar lectura y respaldo").assertDoesNotExist()
    }
}
