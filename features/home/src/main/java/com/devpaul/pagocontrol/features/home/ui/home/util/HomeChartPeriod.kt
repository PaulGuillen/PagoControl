package com.devpaul.pagocontrol.features.home.ui.home.util

import com.devpaul.pagocontrol.features.home.domain.entity.Dashboard
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek

internal fun chartWeekStart(month: YearMonth, today: LocalDate = LocalDate.now()): LocalDate =
    (if (month == YearMonth.from(today)) today else month.atDay(1))
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

internal fun chartWeeks(month: YearMonth): List<LocalDate> {
    val first = month.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return generateSequence(first) { it.plusWeeks(1) }
        .takeWhile { it <= month.atEndOfMonth() }.toList()
}

internal fun Dashboard.forChartMonth(
    month: YearMonth,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
    weekStart: LocalDate? = null,
): Dashboard {
    if (month == YearMonth.from(today) && weekStart == null) return this
    val start = weekStart ?: chartWeekStart(month, today)
    val end = start.plusDays(7)
    val weekly = MutableList(7) { 0L }
    val weeklyIncome = MutableList(7) { 0L }
    val yearly = MutableList(12) { 0L }
    val yearlyIncome = MutableList(12) { 0L }
    movements.forEach { movement ->
        val date = java.time.Instant.ofEpochMilli(movement.postedAt).atZone(zone).toLocalDate()
        if (date >= start && date < end) {
            val index = date.dayOfWeek.value - 1
            weekly[index] += movement.amountCents
            weeklyIncome[index] += movement.amountCents.coerceAtLeast(0)
        }
        if (date.year == month.year) {
            yearly[date.monthValue - 1] += movement.amountCents
            yearlyIncome[date.monthValue - 1] += movement.amountCents.coerceAtLeast(0)
        }
    }
    return copy(weeklyFlow = weekly, weeklyIncomeFlow = weeklyIncome,
        monthlyFlow = yearly, monthlyIncomeFlow = yearlyIncome)
}

internal fun Dashboard.forSummaryMonth(
    month: YearMonth,
    zone: ZoneId = ZoneId.systemDefault(),
): Dashboard {
    val rows = movements.filter {
        YearMonth.from(java.time.Instant.ofEpochMilli(it.postedAt).atZone(zone)) == month
    }
    val income = rows.filter { it.amountCents > 0 }
    val expenses = rows.filter { it.amountCents < 0 }
    return copy(
        balanceCents = rows.sumOf { it.amountCents },
        incomeCents = income.sumOf { it.amountCents },
        expenseCents = -expenses.sumOf { it.amountCents },
        incomeCount = income.size,
        expenseCount = expenses.size,
    )
}
