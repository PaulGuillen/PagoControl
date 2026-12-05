package com.devpaul.pagocontrol.features.home.ui.home.util

import com.devpaul.pagocontrol.features.home.domain.entity.Dashboard
import com.devpaul.pagocontrol.features.home.domain.entity.Movement
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeChartPeriodTest {
    private val zone = ZoneId.of("America/Lima")
    private val today = LocalDate.of(2026, 12, 4)

    @Test fun historicalWeekIncludesBoundaryDaysAndExcludesFollowingWeek() {
        val dashboard = dashboard(listOf(
            movement("2026-09-28", 100), movement("2026-10-01", 250),
            movement("2026-10-04", -50), movement("2026-10-05", 900),
            movement("2025-10-01", 9999),
        )).forChartMonth(YearMonth.of(2026, 10), today, zone)
        assertEquals(listOf(100L, 0L, 0L, 250L, 0L, 0L, -50L), dashboard.weeklyFlow)
        assertEquals(0L, dashboard.weeklyIncomeFlow[6])
        assertEquals(1100L, dashboard.monthlyFlow[9])
        assertEquals(1150L, dashboard.monthlyIncomeFlow[9])
    }

    @Test fun historicalYearAndEmptyMonthUseTheirOwnData() {
        val dashboard = dashboard(listOf(movement("2025-02-03", 200), movement("2026-02-03", 700)))
            .forChartMonth(YearMonth.of(2025, 2), today, zone)
        assertEquals(200L, dashboard.monthlyIncomeFlow[1])
        assertEquals(List(7) { 0L }, dashboard.weeklyIncomeFlow)
    }

    @Test fun currentMonthKeepsCurrentWeekAndPastMonthUsesFirstWeek() {
        assertEquals(LocalDate.of(2026, 11, 30), chartWeekStart(YearMonth.of(2026, 12), today))
        assertEquals(LocalDate.of(2026, 9, 28), chartWeekStart(YearMonth.of(2026, 10), today))
    }

    @Test fun monthlySummaryExcludesOtherMonthsAndYearsAndUpdatesAllTotals() {
        val source = dashboard(listOf(
            movement("2026-12-01", -200000), movement("2026-11-01", -270464),
            movement("2026-11-02", 10000), movement("2025-12-01", -999),
        ))
        val december = source.forSummaryMonth(YearMonth.of(2026, 12), zone)
        assertEquals(-200000L, december.balanceCents)
        assertEquals(200000L, december.expenseCents)
        assertEquals(0L, december.incomeCents)
        assertEquals(1, december.expenseCount)
        val november = source.forSummaryMonth(YearMonth.of(2026, 11), zone)
        assertEquals(-260464L, november.balanceCents)
        assertEquals(270464L, november.expenseCents)
        assertEquals(10000L, november.incomeCents)
        assertEquals(1, november.incomeCount)
        val empty = source.forSummaryMonth(YearMonth.of(2026, 10), zone)
        assertEquals(0L, empty.balanceCents)
        assertEquals(0, empty.expenseCount)
    }

    @Test fun weekOptionsCoverEntireMonthIncludingBoundaryWeeks() {
        val weeks = chartWeeks(YearMonth.of(2026, 11))
        assertEquals(6, weeks.size)
        assertEquals(LocalDate.of(2026, 10, 26), weeks.first())
        assertEquals(LocalDate.of(2026, 11, 30), weeks.last())
        assertEquals(4, chartWeeks(YearMonth.of(2027, 2)).size)
        assertEquals(5, chartWeeks(YearMonth.of(2024, 2)).size)
    }

    @Test fun selectedWeekUpdatesDailyIncomeAndExpensesEvenInCurrentMonth() {
        val source = dashboard(listOf(
            movement("2026-12-01", 100), movement("2026-12-07", 500),
            movement("2026-12-13", -200), movement("2026-12-14", 999),
        ))
        val chart = source.forChartMonth(YearMonth.of(2026, 12), today, zone,
            weekStart = LocalDate.of(2026, 12, 7))
        assertEquals(listOf(500L, 0L, 0L, 0L, 0L, 0L, -200L), chart.weeklyFlow)
        assertEquals(0L, chart.weeklyIncomeFlow[6])
        assertEquals(source.forSummaryMonth(YearMonth.of(2026, 12), zone).balanceCents,
            chart.forSummaryMonth(YearMonth.of(2026, 12), zone).balanceCents)
    }

    private fun movement(date: String, amount: Long) = Movement(
        id = date, title = "", detail = "", source = "", amountCents = amount,
        postedAt = LocalDate.parse(date).atStartOfDay(zone).toInstant().toEpochMilli(),
    )

    private fun dashboard(movements: List<Movement>) = Dashboard(
        balanceCents = 0, incomeCents = 0, expenseCents = 0, incomeCount = 0, expenseCount = 0,
        weeklyFlow = List(7) { 0L }, monthlyFlow = List(12) { 0L }, movements = movements,
    )
}
