package com.devpaul.pagocontrol

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.devpaul.pagocontrol.designsystem.PagoControlTheme
import com.devpaul.pagocontrol.features.home.ui.home.HomeUiState
import com.devpaul.pagocontrol.features.home.ui.home.components.NotificationControls
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaymentAppPickerScrollTest {
    @get:Rule val compose = createComposeRule()

    @Test fun scrollingTheListDoesNotDragResizeOrDismissThePicker() {
        var visible by mutableStateOf(true)
        compose.setContent {
            PagoControlTheme(false) {
                NotificationControls(HomeUiState(), {}, visible, { visible = it }, {})
            }
        }
        compose.onNodeWithText("Elegir apps de pagos").assertIsDisplayed()
        compose.waitForIdle()
        val initial = compose.onNodeWithTag("payment-app-picker").fetchSemanticsNode().boundsInRoot
        repeat(3) {
            compose.onNodeWithTag("payment-app-picker-list").performTouchInput { swipeUp() }
            compose.onNodeWithTag("payment-app-picker-list").performTouchInput { swipeDown() }
        }
        compose.onNodeWithText("Elegir apps de pagos").assertIsDisplayed()
        compose.onNodeWithText("Listo").assertIsDisplayed()
        val after = compose.onNodeWithTag("payment-app-picker").fetchSemanticsNode().boundsInRoot
        assertEquals(initial.top, after.top, 1f)
        assertEquals(initial.height, after.height, 1f)
        compose.runOnIdle { assertTrue(visible) }
        compose.onNodeWithText("Listo").performClick()
        compose.waitUntil(5_000) { !visible }
    }
}
