package com.devpaul.pagocontrol.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PagoMonthSelector(
    month: YearMonth,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = month != YearMonth.now(),
) {
    val formatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-PE"))
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = if (LocalDensity.current.fontScale >= 1.3f) 1 else 2,
    ) {
        Text(
            stringResource(R.string.month_picker_date_label),
            modifier = Modifier.align(Alignment.CenterVertically),
            style = MaterialTheme.typography.titleSmall,
        )
        FilledTonalButton(
            onClick = onClick,
            modifier = Modifier.weight(1f).align(Alignment.CenterVertically),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(16.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = if (highlighted) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (highlighted) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        ) {
            Icon(Icons.Outlined.CalendarMonth, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(month.format(formatter), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}
