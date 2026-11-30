package com.capybanana.tripbunch.feature.stats.overview.components

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.expense.domain.model.CategoryTotal
import com.capybanana.tripbunch.expense.domain.model.CurrencySpending
import com.capybanana.tripbunch.expense.domain.model.SpendingBucket
import com.capybanana.tripbunch.expense.domain.model.SpendingOverview
import com.capybanana.tripbunch.expense.domain.model.StatsPeriod
import com.capybanana.tripbunch.expense.domain.model.TravelStats
import com.capybanana.tripbunch.expense.domain.model.TripSpending
import com.capybanana.tripbunch.feature.stats.overview.SpendingOverviewUiState
import com.capybanana.tripbunch.feature.stats.overview.StatsError
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Wireframe 02 numbers (Tháng 11/2026), built from real domain models. */
internal object PreviewData {
    private val VND = CurrencyCode.VND
    private val THB = CurrencyCode("THB")
    private val start = LocalDate(2026, 11, 1)
    private val end = LocalDate(2026, 11, 30)
    private val fetchedAt = Instant.parse("2026-11-22T03:02:00Z")

    private fun dong(amount: Long) = Money(amount, VND)

    val trip = TripSpending(
        TripId("trip-hoian"), "Hội An — chuyến đi rất dài để thử dấu ba chấm", TripIcon.CITY, TripColor.PURPLE, true,
        LocalDate(2026, 11, 8), LocalDate(2026, 11, 10), "Hội An", 3, dong(2_000_000), dong(1_600_000),
    )

    private val paidByDay = mapOf(7 to 700_000L, 8 to 580_000L, 9 to 330_000L, 21 to 1_200_000L, 22 to 640_000L)

    val vnd = CurrencySpending(
        currency = VND,
        myPaid = dong(3_450_000),
        myShare = dong(2_900_000),
        tripTotal = dong(11_200_000),
        buckets = (0 until 30).map { SpendingBucket(start.plus(DatePeriod(days = it)), dong(paidByDay[it] ?: 0)) },
        byCategory = listOf(
            CategoryTotal(Category.FOOD, dong(1_218_000), 42),
            CategoryTotal(Category.STAY, dong(870_000), 30),
            CategoryTotal(Category.TRANSPORT, dong(522_000), 18),
            CategoryTotal(Category.SIGHT, dong(290_000), 10),
        ),
        trips = listOf(
            trip,
            TripSpending(TripId("trip-bavi"), "Cắm trại Ba Vì", TripIcon.CAMPING, TripColor.TEAL, false,
                LocalDate(2026, 11, 22), LocalDate(2026, 11, 23), "Ba Vì", 2, dong(1_450_000), dong(1_300_000)),
        ),
    )

    private val thb = CurrencySpending(
        currency = THB,
        myPaid = Money(300_000, THB),
        myShare = Money(250_000, THB),
        tripTotal = Money(900_000, THB),
        buckets = (0 until 30).map { SpendingBucket(start.plus(DatePeriod(days = it)), Money(if (it == 14) 300_000 else 0, THB)) },
        byCategory = listOf(CategoryTotal(Category.FOOD, Money(250_000, THB), 100)),
        trips = listOf(
            TripSpending(TripId("trip-bkk"), "Bangkok", TripIcon.CITY, TripColor.PINK, false,
                LocalDate(2026, 11, 14), LocalDate(2026, 11, 16), "Bangkok", 3, Money(300_000, THB), Money(250_000, THB)),
        ),
    )

    private val overview = SpendingOverview(StatsPeriod.MONTH, start, end, false, TravelStats(2, 5, 2, 1), listOf(vnd), fetchedAt)

    private val base = SpendingOverviewUiState(period = StatsPeriod.MONTH, start = start, end = end, isLoading = false)

    val content = base.copy(overview = overview, trips = vnd.trips, selectedCurrency = VND)
    val multiCurrency = base.copy(overview = overview.copy(currencies = listOf(vnd, thb)), trips = thb.trips + vnd.trips, selectedCurrency = VND)
    val loading = base.copy(isLoading = true)
    val empty = base.copy(overview = overview.copy(travel = TravelStats(0, 0, 0, 0), currencies = emptyList()))
    val offlineCache = content.copy(staleSince = fetchedAt)
    val offlineNoCache = base.copy(error = StatsError.NO_CACHE_OFFLINE)
    val loadFailed = base.copy(error = StatsError.LOAD_FAILED)
}
