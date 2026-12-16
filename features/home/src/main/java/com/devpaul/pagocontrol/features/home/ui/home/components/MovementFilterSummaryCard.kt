package com.devpaul.pagocontrol.features.home.ui.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devpaul.pagocontrol.designsystem.formatSoles
import com.devpaul.pagocontrol.features.home.R
import com.devpaul.pagocontrol.features.home.ui.home.util.ChartMovementFilter
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun MovementFilterSummaryCard(
    filter: ChartMovementFilter,
    amountCents: Long,
    count: Int,
    onClearFilter: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tint = if (filter.income) colors.secondary else colors.tertiary
    val actionTint = if (colors.surface.luminance() > 0.5f) Color(0xFFB4830E) else colors.primary
    val locale = Locale.forLanguageTag("es-PE")
    val formatter = DateTimeFormatter.ofPattern("dd MMM yyyy", locale)
    val last = filter.endExclusive.minusDays(1)
    val dateLabel = when {
        filter.start == last -> filter.start.format(formatter)
        filter.start.dayOfMonth == 1 && last == YearMonth.from(filter.start).atEndOfMonth() ->
            filter.start.format(DateTimeFormatter.ofPattern("MMM yyyy", locale))
        else -> "${filter.start.format(formatter)} - ${last.format(formatter)}"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = 1.dp,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(36.dp).background(tint.copy(alpha = 0.1f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center) {
                    Icon(if (filter.income) Icons.AutoMirrored.Outlined.TrendingUp else Icons.AutoMirrored.Outlined.TrendingDown,
                        contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
                Text(stringResource(if (filter.income) R.string.gmail_income else R.string.gmail_expense),
                    modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold)
                Surface(shape = RoundedCornerShape(50), color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f))) {
                    Text(dateLabel, Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
            Text(formatSoles(amountCents, signed = true),
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp),
                fontWeight = FontWeight.ExtraBold, color = tint)
            Surface(shape = RoundedCornerShape(10.dp), color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ReceiptLong, null, Modifier.size(15.dp), tint = colors.onSurfaceVariant)
                    Text(stringResource(R.string.home_chart_transaction_count, count),
                        style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.7f))
            TextButton(onClick = onClearFilter, modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 0.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = actionTint)) {
                Icon(Icons.Outlined.FilterAlt, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.home_chart_clear_filter), Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(18.dp))
            }
        }
    }
}
