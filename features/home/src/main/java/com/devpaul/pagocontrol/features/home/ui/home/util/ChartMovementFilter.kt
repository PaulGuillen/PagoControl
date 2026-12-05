package com.devpaul.pagocontrol.features.home.ui.home.util

import com.devpaul.pagocontrol.features.home.domain.entity.Movement
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class ChartMovementFilter(val start: LocalDate, val endExclusive: LocalDate, val income: Boolean) {
    fun apply(movements: List<Movement>, zone: ZoneId = ZoneId.systemDefault()): List<Movement> {
        val from = start.atStartOfDay(zone).toInstant().toEpochMilli()
        val until = endExclusive.atStartOfDay(zone).toInstant().toEpochMilli()
        return movements.filter {
            it.postedAt >= from && it.postedAt < until &&
                (if (income) it.amountCents > 0 else it.amountCents < 0)
        }.sortedByDescending { it.postedAt }
    }
}

internal fun chartMovementFilter(month: YearMonth, week: LocalDate?, monthly: Boolean, index: Int,
    income: Boolean): ChartMovementFilter {
    val start = if (monthly) month.withMonth(index + 1).atDay(1)
        else (week ?: chartWeekStart(month)).plusDays(index.toLong())
    return ChartMovementFilter(start, if (monthly) start.plusMonths(1) else start.plusDays(1), income)
}
