package com.devpaul.pagocontrol

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.devpaul.pagocontrol.designsystem.*
import com.devpaul.pagocontrol.features.home.domain.entity.Movement
import com.devpaul.pagocontrol.features.home.ui.home.components.AllMovementsScreen
import com.devpaul.pagocontrol.features.home.ui.home.util.ChartMovementFilter
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class HomeHistoryMonthUiTest {
    @get:Rule val compose = createComposeRule()
    private val month = YearMonth.now()
    private val formatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-PE"))
    private fun movement(id: String, selected: YearMonth) = Movement(id, "Persona $id", "Detalle $id", "Yape", 100,
        postedAt = selected.atDay(10).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())

    @Test fun selectingAnotherYearReplacesTheVisibleHistory() {
        compose.setContent {
            PagoControlTheme(false) {
                AllMovementsScreen(listOf(movement("actual", month), movement("anterior", month.minusYears(1))),
                    false, false, {}, {})
            }
        }
        compose.onNodeWithText("Detalle actual").assertIsDisplayed()
        compose.onNodeWithText("Detalle anterior").assertDoesNotExist()
        compose.onNodeWithText(month.format(formatter), ignoreCase = true).performClick()
        compose.onNodeWithContentDescription("A\u00f1o anterior").performClick()
        compose.onNodeWithText("Aplicar").performClick()
        compose.onNodeWithText("Detalle anterior").assertIsDisplayed()
        compose.onNodeWithText("Detalle actual").assertDoesNotExist()
    }

    @Test fun chartEntryKeepsItsPeriodUntilAnotherMonthIsApplied() {
        var filter by mutableStateOf<ChartMovementFilter?>(ChartMovementFilter(
            month.minusYears(1).atDay(1), month.minusYears(1).plusMonths(1).atDay(1), true))
        compose.setContent {
            PagoControlTheme(false) {
                AllMovementsScreen(listOf(movement("actual", month), movement("anterior", month.minusYears(1))),
                    true, false, {}, {}, filter, { filter = null })
            }
        }
        compose.onNodeWithText("Detalle anterior").assertIsDisplayed()
        compose.onNodeWithText(month.minusYears(1).format(formatter), ignoreCase = true).performClick()
        compose.onNodeWithContentDescription("A\u00f1o siguiente").performClick()
        compose.onNodeWithText("Aplicar").performClick()
        compose.runOnIdle { assertEquals(null, filter) }
        compose.onNodeWithText("Detalle actual").assertIsDisplayed()
        compose.onNodeWithText("Detalle anterior").assertDoesNotExist()
    }

}
