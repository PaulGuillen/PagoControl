package com.devpaul.pagocontrol.features.home.ui.home.util

import com.devpaul.pagocontrol.features.home.domain.entity.Movement
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class ChartMovementFilterTest {
    private val zone = ZoneId.of("America/Lima")
    private fun movement(id: String, date: String, amount: Long) = Movement(
        id = id, title = id, detail = "", source = "", amountCents = amount,
        postedAt = LocalDate.parse(date).atStartOfDay(zone).toInstant().toEpochMilli(),
    )

    @Test fun monthlyIncomeShowsExactlyTheTransactionsMakingUpSevenHundred() {
        val rows = listOf(movement("a", "2026-11-01", 20000), movement("b", "2026-11-30", 50000),
            movement("expense", "2026-11-04", -4000), movement("december", "2026-12-01", 90000),
            movement("oldYear", "2025-11-01", 10000))
        val filter = chartMovementFilter(YearMonth.of(2026, 12), null, true, 10, true)
        val visible = filter.apply(rows, zone)
        assertEquals(listOf("b", "a"), visible.map { it.id })
        assertEquals(70000L, visible.sumOf { it.amountCents })
        assertEquals(listOf("expense"), filter.copy(income = false).apply(rows, zone).map { it.id })
    }

    @Test fun dailyExpenseUsesSelectedWeekAcrossMonthAndYearBoundary() {
        val filter = chartMovementFilter(YearMonth.of(2026, 12), LocalDate.of(2026, 12, 28), false, 4, false)
        assertEquals(LocalDate.of(2027, 1, 1), filter.start)
        val rows = listOf(movement("lastDay", "2026-12-31", -100),
            movement("selected", "2027-01-01", -200000), movement("income", "2027-01-01", 999),
            movement("nextDay", "2027-01-02", -300))
        assertEquals(listOf("selected"), filter.apply(rows, zone).map { it.id })
    }

    @Test fun listAndChartAgreeForEachDailyIncomeAndExpenseBar() {
        val month = YearMonth.of(2026, 11)
        val week = LocalDate.of(2026, 11, 9)
        val rows = listOf(movement("a", "2026-11-09", 100), movement("b", "2026-11-09", -200),
            movement("c", "2026-11-15", 300), movement("d", "2026-11-16", -400))
        val chart = com.devpaul.pagocontrol.features.home.domain.entity.Dashboard(
            balanceCents = 0, incomeCents = 0, expenseCents = 0, incomeCount = 0, expenseCount = 0,
            weeklyFlow = emptyList(), monthlyFlow = emptyList(), movements = rows,
        ).forChartMonth(month, LocalDate.of(2026, 12, 4), zone, week)
        for (index in 0..6) {
            val income = chartMovementFilter(month, week, false, index, true).apply(rows, zone).sumOf { it.amountCents }
            val expense = -chartMovementFilter(month, week, false, index, false).apply(rows, zone).sumOf { it.amountCents }
            assertEquals(chart.weeklyIncomeFlow[index], income)
            assertEquals(chart.weeklyIncomeFlow[index] - chart.weeklyFlow[index], expense)
        }
    }
}
