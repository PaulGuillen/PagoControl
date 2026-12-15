package com.devpaul.pagocontrol

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.devpaul.pagocontrol.designsystem.*
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class MonthSelectorAlignmentUiTest {
    @get:Rule val compose = createComposeRule()
    private val month = YearMonth.now()
    private val formatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-PE"))

    @Test fun dateLabelAndButtonHaveTheSameVerticalCenter() {
        compose.setContent {
            PagoControlTheme(false) {
                Column(Modifier.width(400.dp)) { PagoMonthSelector(month, {}) }
            }
        }
        val label = compose.onNodeWithText("Seleccionar fecha:").fetchSemanticsNode().boundsInRoot
        val button = compose.onNode(hasClickAction() and hasText(month.format(formatter), ignoreCase = true)).fetchSemanticsNode().boundsInRoot
        assertTrue("Date controls must share their vertical center", kotlin.math.abs(label.center.y - button.center.y) < 2f)
    }
}
