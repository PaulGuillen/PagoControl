package com.devpaul.pagocontrol.features.home.ui.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.devpaul.pagocontrol.designsystem.formatSoles
import com.devpaul.pagocontrol.features.home.R
import com.devpaul.pagocontrol.features.home.domain.entity.Dashboard
import com.devpaul.pagocontrol.features.home.ui.home.HomeUiIntent
import com.devpaul.pagocontrol.features.home.ui.home.util.chartWeekStart
import com.devpaul.pagocontrol.features.home.ui.home.util.chartWeeks
import com.devpaul.pagocontrol.features.home.ui.home.util.forChartMonth
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun FlowCard(
    dashboard: Dashboard,
    monthly: Boolean,
    selected: Int,
    onIntent: (HomeUiIntent) -> Unit,
    mail: Boolean = false,
    chartMonth: YearMonth = YearMonth.now(),
    chartWeek: LocalDate? = null,
    onOpenBar: (Int, Boolean) -> Unit = { _, _ -> },
    animationsEnabled: Boolean = true,
) {
    var cashflowMode by rememberSaveable(mail) { mutableStateOf<String?>(null) }
    val showIncome = !mail || cashflowMode != "expense"
    val showExpense = mail && cashflowMode != "income"
    var showMonthPicker by rememberSaveable { mutableStateOf(false) }
    var showWeeks by rememberSaveable(chartMonth) { mutableStateOf(false) }
    val chart = remember(dashboard, chartMonth, chartWeek) {
        dashboard.forChartMonth(chartMonth, weekStart = chartWeek)
    }
    val values = if (monthly) chart.monthlyIncomeFlow else chart.weeklyIncomeFlow
    val netValues = if (monthly) chart.monthlyFlow else chart.weeklyFlow
    val expenses = remember(values, netValues) {
        values.mapIndexed { index, income ->
            (income - netValues.getOrElse(index) { 0L }).coerceAtLeast(
                0
            )
        }
    }
    val incomeLabel = stringResource(R.string.gmail_income)
    val expenseLabel = stringResource(R.string.gmail_expense)
    val labels = stringArrayResource(if (monthly) R.array.home_months else R.array.home_days)
    val monthScroll = rememberScrollState()
    val monthCellWidth = with(LocalDensity.current) { 56.dp.roundToPx() }
    LaunchedEffect(monthly, selected, animationsEnabled) {
        if (monthly) {
            val position = (selected - 2).coerceAtLeast(0) * monthCellWidth
            if (monthScroll.value != position) {
                if (animationsEnabled) monthScroll.animateScrollTo(position)
                else monthScroll.scrollTo(position)
            }
        }
    }
    if (showMonthPicker) {
        HomeMonthDialog(chartMonth, onDismiss = { showMonthPicker = false }, onSelect = {
            onIntent(HomeUiIntent.SelectMonth(it))
            showMonthPicker = false
        })
    }
    val colors = MaterialTheme.colorScheme
    val border = colors.outlineVariant
    val panel = colors.surfaceContainerLow
    val locale = Locale.forLanguageTag("es-PE")
    val selectedLabel =
        if (monthly) chartMonth.month.getDisplayName(java.time.format.TextStyle.FULL, locale)
        else (chartWeek ?: chartWeekStart(chartMonth)).plusDays(selected.toLong())
            .dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, locale)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, border),
        shadowElevation = 1.dp,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(if (mail) R.string.home_chart_cashflow_title else R.string.home_chart_payments_title),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                    )
                    Text(
                        chartMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale)),
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp), color = panel,
                    border = BorderStroke(1.dp, border)
                ) {
                    IconButton(
                        onClick = { showMonthPicker = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CalendarMonth,
                            stringResource(R.string.select_month),
                            Modifier.size(22.dp)
                        )
                    }
                }
            }
            if (!monthly) {
                val weeks = chartWeeks(chartMonth)
                val start = chartWeek ?: chartWeekStart(chartMonth)
                val formatter = DateTimeFormatter.ofPattern("dd MMM", locale)
                Box {
                    Surface(
                        shape = RoundedCornerShape(12.dp), color = panel,
                        border = BorderStroke(1.dp, border), modifier = Modifier.fillMaxWidth()
                            .clickable(role = Role.Button) { showWeeks = true }) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(
                                    R.string.home_chart_week_option, weeks.indexOf(start) + 1,
                                    start.format(formatter), start.plusDays(6).format(formatter)
                                ),
                                Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface, fontWeight = FontWeight.SemiBold
                            )
                            Icon(Icons.Outlined.ExpandMore, null, Modifier.size(20.dp))
                        }
                    }
                    DropdownMenu(expanded = showWeeks, onDismissRequest = { showWeeks = false }) {
                        weeks.forEachIndexed { index, week ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            R.string.home_chart_week_option,
                                            index + 1,
                                            week.format(formatter),
                                            week.plusDays(6).format(formatter)
                                        )
                                    )
                                },
                                modifier = Modifier.semantics { this.selected = start == week },
                                onClick = {
                                    onIntent(HomeUiIntent.SelectWeek(week)); showWeeks = false
                                },
                            )
                        }
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = panel,
                border = BorderStroke(1.dp, border)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(false, true).forEach { isMonthly ->
                        val active = monthly == isMonthly
                        Surface(
                            modifier = Modifier.weight(1f).semantics { this.selected = active }
                                .clickable(role = Role.Tab) {
                                    onIntent(
                                        HomeUiIntent.SelectPeriod(
                                            isMonthly
                                        )
                                    )
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) colors.primary else Color.Transparent,
                            contentColor = if (active) colors.onPrimary else colors.onSurfaceVariant,
                            shadowElevation = if (active) 2.dp else 0.dp,
                        ) {
                            Text(
                                stringResource(if (isMonthly) R.string.home_month else R.string.home_week),
                                Modifier.padding(vertical = 12.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = panel,
                border = BorderStroke(1.dp, border)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            stringResource(if (monthly) R.string.home_chart_month_summary else R.string.home_chart_day_summary),
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            selectedLabel.replaceFirstChar { it.titlecase(locale) },
                            Modifier.clip(CircleShape)
                                .background(colors.primary.copy(alpha = 0.22f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    HorizontalDivider(color = border)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ChartKpi(
                            incomeLabel, values.getOrElse(selected) { 0L }, colors.secondary,
                            Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (mail && cashflowMode == "income") colors.secondary.copy(
                                        alpha = 0.1f
                                    ) else Color.Transparent
                                )
                                .semantics { if (mail) this.selected = cashflowMode == "income" }
                                .clickable(role = Role.Button) {
                                    if (mail) cashflowMode = "income" else onOpenBar(selected, true)
                                }.padding(8.dp)
                        )
                        if (mail) {
                            Box(Modifier.width(1.dp).height(48.dp).background(border))
                            ChartKpi(
                                expenseLabel,
                                expenses.getOrElse(selected) { 0L },
                                colors.tertiary,
                                Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (cashflowMode == "expense") colors.tertiary.copy(
                                            alpha = 0.1f
                                        ) else Color.Transparent
                                    )
                                    .semantics { this.selected = cashflowMode == "expense" }
                                    .clickable(role = Role.Button) { cashflowMode = "expense" }
                                    .padding(8.dp)
                            )
                        }
                    }
                }
            }
            val maximum =
                (((if (showIncome) values else emptyList()) + (if (showExpense) expenses else emptyList())).maxOrNull()
                    ?: 1L).coerceAtLeast(1L)
            val gridColor = border
            Box(Modifier.fillMaxWidth()) {
                Canvas(Modifier.fillMaxWidth().height(168.dp)) {
                    for (line in 0..3) {
                        val y = 8.dp.toPx() + (size.height - 8.dp.toPx()) * line / 3
                        drawLine(
                            gridColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx(),
                            pathEffect = if (line == 3) null else PathEffect.dashPathEffect(
                                floatArrayOf(8f, 6f)
                            )
                        )
                    }
                }
                Row(
                    modifier = if (monthly) Modifier.fillMaxWidth()
                        .horizontalScroll(monthScroll) else Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    values.forEachIndexed { index, amount ->
                        val label = labels.getOrElse(index) { "" }
                        val expense = expenses.getOrElse(index) { 0L }
                        val active = selected == index
                        Column(
                            modifier = (if (monthly) Modifier.width(48.dp) else Modifier.weight(1f))
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button) {
                                    onIntent(
                                        HomeUiIntent.SelectBar(
                                            index
                                        )
                                    )
                                }
                                .semantics { this.selected = active },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().height(168.dp).padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(
                                    3.dp,
                                    Alignment.CenterHorizontally
                                ),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                if (showIncome) ChartBar(
                                    amount, maximum, colors.secondary, Modifier.weight(1f), border,
                                    onClick = { onOpenBar(index, true) },
                                    description = "$label: $incomeLabel ${formatSoles(amount)}"
                                )
                                if (showExpense) ChartBar(
                                    expense, maximum, colors.tertiary, Modifier.weight(1f), border,
                                    onClick = { onOpenBar(index, false) },
                                    description = "$label: $expenseLabel ${formatSoles(expense)}"
                                )
                            }
                            Text(
                                label, modifier = Modifier.clip(CircleShape)
                                    .background(if (active) colors.primary.copy(alpha = 0.22f) else Color.Transparent)
                                    .padding(horizontal = 4.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) colors.onSurface else colors.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = border)
            Row(
                Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showIncome) ChartLegend(incomeLabel, colors.secondary)
                if (showExpense) ChartLegend(expenseLabel, colors.tertiary)
                Spacer(Modifier.weight(1f))
                Text(
                    stringResource(R.string.home_chart_currency),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ChartKpi(label: String, amount: Long, tint: Color, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ChartLegend(label, tint)
        Text(
            formatSoles(amount), color = tint, style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ChartLegend(label: String, tint: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(7.dp).background(tint, CircleShape))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChartBar(
    amount: Long, maximum: Long, tint: Color, modifier: Modifier, emptyColor: Color,
    onClick: () -> Unit, description: String
) {
    Box(
        modifier.fillMaxHeight().clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = description },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            Modifier.widthIn(max = 14.dp).fillMaxWidth()
                .height(
                    if (amount == 0L) 3.dp else (160f * amount.toFloat() / maximum).coerceAtLeast(
                        6f
                    ).dp
                )
                .clip(
                    RoundedCornerShape(
                        topStart = 8.dp,
                        topEnd = 8.dp,
                        bottomStart = 2.dp,
                        bottomEnd = 2.dp
                    )
                )
                .background(if (amount == 0L) emptyColor.copy(alpha = 0.6f) else tint)
        )
    }
}
