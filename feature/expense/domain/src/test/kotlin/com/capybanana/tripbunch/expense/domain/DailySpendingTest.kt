package com.capybanana.tripbunch.expense.domain

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.expense.domain.model.DayTotal
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DailySpendingTest {
    private fun vnd(amount: Long) = Money(amount, CurrencyCode.VND)

    @Test
    fun fillsTripDaysAndRoundsAverageHalfUp() {
        val daily = DailySpending.of(
            listOf(DayTotal(LocalDate(2026, 12, 12), vnd(100)), DayTotal(LocalDate(2026, 12, 14), vnd(150))),
            tripStart = LocalDate(2026, 12, 11),
            tripEnd = LocalDate(2026, 12, 14),
        )!!
        assertEquals(4, daily.days.size)
        assertEquals(vnd(0), daily.days.first().amount)
        // 250 / 4 = 62.5 → 63.
        assertEquals(vnd(63), daily.average)
    }

    @Test
    fun widensToSpendingOutsideTripDates() {
        val daily = DailySpending.of(listOf(DayTotal(LocalDate(2026, 12, 20), vnd(10))), LocalDate(2026, 12, 19), null)!!
        assertEquals(2, daily.days.size)
    }

    @Test
    fun nothingSpentIsNull() = assertNull(DailySpending.of(emptyList(), null, null))
}
