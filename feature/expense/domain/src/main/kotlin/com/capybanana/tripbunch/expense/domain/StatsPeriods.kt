package com.capybanana.tripbunch.expense.domain

import com.capybanana.tripbunch.expense.domain.model.StatsPeriod
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** SCR-026 period maths. Week start follows the device setting (CODING_RULES §6.1). */
object StatsPeriods {
    fun range(period: StatsPeriod, anchor: LocalDate, weekStart: DayOfWeek): ClosedRange<LocalDate> = when (period) {
        StatsPeriod.WEEK -> {
            val back = (anchor.dayOfWeek.isoDayNumber - weekStart.isoDayNumber + 7) % 7
            val start = anchor.minus(DatePeriod(days = back))
            start..start.plus(DatePeriod(days = 6))
        }
        StatsPeriod.MONTH -> {
            val start = LocalDate(anchor.year, anchor.month, 1)
            start..start.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1))
        }
        StatsPeriod.YEAR -> LocalDate(anchor.year, 1, 1)..LocalDate(anchor.year, 12, 31)
    }

    fun shift(period: StatsPeriod, anchor: LocalDate, steps: Int): LocalDate = when (period) {
        StatsPeriod.WEEK -> anchor.plus(DatePeriod(days = 7 * steps))
        StatsPeriod.MONTH -> anchor.plus(DatePeriod(months = steps))
        StatsPeriod.YEAR -> anchor.plus(DatePeriod(years = steps))
    }

    /** "›" is disabled on the current period (`canGoNext`). */
    fun canGoNext(period: StatsPeriod, anchor: LocalDate, weekStart: DayOfWeek, today: LocalDate): Boolean =
        range(period, anchor, weekStart).endInclusive < today
}
