package com.capybanana.tripbunch.expense.data

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.expense.domain.StatsPeriods
import com.capybanana.tripbunch.expense.domain.model.CategoryTotal
import com.capybanana.tripbunch.expense.domain.model.CurrencySpending
import com.capybanana.tripbunch.expense.domain.model.SpendingBucket
import com.capybanana.tripbunch.expense.domain.model.SpendingOverview
import com.capybanana.tripbunch.expense.domain.model.StatsPeriod
import com.capybanana.tripbunch.expense.domain.model.TravelStats
import com.capybanana.tripbunch.expense.domain.model.TripSpending
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

/** Canned `/me/stats` numbers from wireframe 02 (SCR-026 Tháng). Periods older than ~2 months return empty. */
internal object SpendingSample {
    private val VND = CurrencyCode.VND
    private val VN = TimeZone.of("Asia/Ho_Chi_Minh")

    fun overview(period: StatsPeriod, anchor: LocalDate, weekStart: DayOfWeek, clock: Clock): SpendingOverview {
        val today = clock.todayIn(VN)
        val range = StatsPeriods.range(period, anchor, weekStart)
        val canGoNext = StatsPeriods.canGoNext(period, anchor, weekStart, today)
        val empty = range.endInclusive < today.minus(DatePeriod(days = 60))
        val bucketStarts = bucketStarts(period, range)
        val currencies = if (empty) emptyList() else listOf(sampleCurrency(bucketStarts, today, range))
        return SpendingOverview(
            period = period,
            start = range.start,
            end = range.endInclusive,
            canGoNext = canGoNext,
            travel = if (empty) TravelStats(0, 0, 0, 0) else TravelStats(2, 5, 2, 1),
            currencies = currencies,
            fetchedAt = clock.now(),
        )
    }

    private fun bucketStarts(period: StatsPeriod, range: ClosedRange<LocalDate>): List<LocalDate> = when (period) {
        StatsPeriod.YEAR -> (0 until 12).map { range.start.plus(DatePeriod(months = it)) }
        else -> (0..range.start.daysUntil(range.endInclusive)).map { range.start.plus(DatePeriod(days = it)) }
    }

    private fun sampleCurrency(starts: List<LocalDate>, today: LocalDate, range: ClosedRange<LocalDate>): CurrencySpending {
        // Five spending days spread over the period, adding up to 3.450.000đ.
        val amounts = listOf(900_000L, 700_000L, 400_000L, 1_200_000L, 250_000L)
        val slots = listOf(25, 28, 31, 70, 74).map { it * (starts.size - 1) / 100 }
        val buckets = starts.mapIndexed { index, start ->
            val paid = slots.indexOf(index).takeIf { it >= 0 && start <= today }?.let { amounts[it] } ?: 0L
            SpendingBucket(start, Money(paid, VND))
        }
        val myPaid = buckets.sumOf { it.myPaid.amount }
        val myShare = myPaid * 84 / 100
        return CurrencySpending(
            currency = VND,
            myPaid = Money(myPaid, VND),
            myShare = Money(myShare, VND),
            tripTotal = Money(myPaid * 3, VND),
            buckets = buckets,
            byCategory = listOf(
                Category.FOOD to 42, Category.STAY to 30, Category.TRANSPORT to 18, Category.SIGHT to 10,
            ).map { (category, pct) -> CategoryTotal(category, Money(myShare * pct / 100, VND), pct) },
            trips = listOf(
                TripSpending(TripId("trip-hoian"), "Hội An", TripIcon.CITY, TripColor.PURPLE, false,
                    range.start, range.start.plus(DatePeriod(days = 2)), "Hội An", 3,
                    Money(myPaid * 58 / 100, VND), Money(myShare * 55 / 100, VND)),
                TripSpending(TripId("trip-bavi"), "Cắm trại Ba Vì", TripIcon.CAMPING, TripColor.TEAL, true,
                    range.start.plus(DatePeriod(days = 3)), range.start.plus(DatePeriod(days = 4)), "Ba Vì", 2,
                    Money(myPaid - myPaid * 58 / 100, VND), Money(myShare - myShare * 55 / 100, VND)),
            ),
        )
    }
}
