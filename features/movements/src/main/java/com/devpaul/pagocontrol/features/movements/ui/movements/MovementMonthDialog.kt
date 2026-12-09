package com.devpaul.pagocontrol.features.movements.ui.movements

import androidx.compose.runtime.Composable
import com.devpaul.pagocontrol.designsystem.PagoMonthDialog
import java.time.YearMonth

@Composable
internal fun MovementMonthDialog(selected: YearMonth, onDismiss: () -> Unit, onSelect: (YearMonth) -> Unit) {
    PagoMonthDialog(selected = selected, onDismiss = onDismiss, onSelect = onSelect)
}
