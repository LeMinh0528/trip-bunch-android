package com.capybanana.tripbunch.expense.domain

import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.expense.domain.model.DayTotal
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** SCR-013 "Theo ngày": every trip day (zero days included) and the daily average. */
data class DailySpending(val days: List<DayTotal>, val average: Money) {
    companion object {
        /**
         * Days run from trip start to end, widened to the first / last spending day. Average = total / days,
         * half-up to the currency's minor unit. Null when nothing was spent on any day.
         */
        fun of(byDay: List<DayTotal>, tripStart: LocalDate?, tripEnd: LocalDate?): DailySpending? {
            if (byDay.isEmpty()) return null
            val sorted = byDay.sortedBy { it.date }
            val currency = sorted.first().amount.currency
            val first = minOf(tripStart ?: sorted.first().date, sorted.first().date)
            val last = maxOf(tripEnd ?: sorted.last().date, sorted.last().date)
            val amounts = sorted.associate { it.date to it.amount }
            val days = generateSequence(first) { it.plus(1, DateTimeUnit.DAY) }.takeWhile { it <= last }
                .map { DayTotal(it, amounts[it] ?: Money.zero(currency)) }
                .toList()
            val total = days.sumOf { it.amount.amount }
            val n = days.size
            return DailySpending(days, Money((total + n / 2) / n, currency))
        }
    }
}
