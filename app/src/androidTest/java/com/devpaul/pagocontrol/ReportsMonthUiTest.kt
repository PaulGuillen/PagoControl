package com.devpaul.pagocontrol

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.devpaul.pagocontrol.designsystem.PagoControlTheme
import com.devpaul.pagocontrol.domain.RecordedMovement
import com.devpaul.pagocontrol.features.reports.ui.reports.ReportPeriod
import com.devpaul.pagocontrol.features.reports.ui.reports.ReportsScreen
import com.devpaul.pagocontrol.features.reports.ui.reports.ReportsUiIntent
import com.devpaul.pagocontrol.features.reports.ui.reports.ReportsUiState
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ReportsMonthUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun monthPickerUpdatesPieAndReplacesOldDateControls() {
        fun movement(id: String, cents: Long, year: Int) = RecordedMovement(
            id, "Transferencia", "Yape", "com.bcp.innovacxion.yapeapp", cents,
            LocalDate.of(year, 12, 20).atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli(), "", "",
        )
        var state by mutableStateOf(ReportsUiState(
            referenceDate = LocalDate.of(2026, 12, 9), loading = false,
            movements = listOf(movement("old-in", 10_000, 2025), movement("old-out", -2_000, 2025),
                movement("new-in", 50_000, 2026), movement("new-out", -10_000, 2026)),
        ))
        compose.setContent {
            PagoControlTheme(false) {
                ReportsScreen(state, { intent ->
                    state = when (intent) {
                        is ReportsUiIntent.Period -> state.copy(customDialog = intent.value == ReportPeriod.Custom)
                        is ReportsUiIntent.Month -> state.copy(month = intent.value, customDialog = false)
                        ReportsUiIntent.Dismiss -> state.copy(customDialog = false)
                        else -> state
                    }
                }, {}, {}, {})
            }
        }
        compose.onNodeWithText("Seleccionar mes").assertDoesNotExist()
        compose.onNodeWithText("Tus movimientos registrados", substring = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Seleccionar mes").assertDoesNotExist()
        compose.onNodeWithText("diciembre 2026", ignoreCase = true).performClick()
        compose.onNodeWithContentDescription("Año anterior").performClick()
        compose.onNodeWithText("Aplicar").performClick()
        compose.runOnIdle { assertEquals(YearMonth.of(2025, 12), state.month) }
        compose.onNodeWithText("diciembre 2025", ignoreCase = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Flujo: Ingresos (+) S/ 100.00, Egresos (-) S/ 20.00")
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Seleccionar mes").assertDoesNotExist()
    }
}
