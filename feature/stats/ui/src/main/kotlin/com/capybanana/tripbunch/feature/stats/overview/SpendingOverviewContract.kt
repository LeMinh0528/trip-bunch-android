package com.capybanana.tripbunch.feature.stats.overview

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.expense.domain.StatsPeriods
import com.capybanana.tripbunch.expense.domain.model.CurrencySpending
import com.capybanana.tripbunch.expense.domain.model.SpendingBucket
import com.capybanana.tripbunch.expense.domain.model.SpendingOverview
import com.capybanana.tripbunch.expense.domain.model.StatsPeriod
import com.capybanana.tripbunch.expense.domain.model.TripSpending
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/** E7 variants of the content area; header and period picker stay usable (SRS-SCR-026-FR-12). */
internal enum class StatsError { NO_CACHE_OFFLINE, LOAD_FAILED }

internal data class SpendingOverviewUiState(
    val period: StatsPeriod = StatsPeriod.MONTH,
    val start: LocalDate? = null,
    val end: LocalDate? = null,
    val canGoNext: Boolean = false,
    val isLoading: Boolean = true,
    val overview: SpendingOverview? = null,
    /** Trips of every currency in [overview], newest first; each in its own base currency (FR-EXP-25). */
    val trips: List<TripSpending> = emptyList(),
    val selectedCurrency: CurrencyCode? = null,
    val selectedBar: Int? = null,
    /** Set when [overview] comes from the cache while offline ("Cập nhật lúc …"). */
    val staleSince: Instant? = null,
    val error: StatsError? = null,
    /** Days after it get no bar at all (FR-10). */
    val today: LocalDate? = null,
    val defaultCurrency: CurrencyCode = CurrencyCode.VND,
) {
    /** Selected currency; a period without any becomes all zeros in [defaultCurrency] so every card stays (FR-13). */
    val currency: CurrencySpending
        get() {
            val list = overview?.currencies.orEmpty()
            return list.firstOrNull { it.currency == selectedCurrency } ?: list.firstOrNull() ?: zeroSpending()
        }

    private fun zeroSpending(): CurrencySpending {
        val zero = Money.zero(defaultCurrency)
        val buckets = if (start != null && end != null) StatsPeriods.bucketStarts(period, start..end) else emptyList()
        return CurrencySpending(defaultCurrency, zero, zero, zero, buckets.map { SpendingBucket(it, zero) }, emptyList(), emptyList())
    }

    val showCurrencyChip: Boolean get() = (overview?.currencies?.size ?: 0) > 1
}

internal sealed interface SpendingOverviewIntent {
    data class PeriodSelected(val period: StatsPeriod) : SpendingOverviewIntent
    data object PreviousPeriod : SpendingOverviewIntent
    data object NextPeriod : SpendingOverviewIntent
    data object BackToCurrent : SpendingOverviewIntent
    data class CurrencySelected(val currency: CurrencyCode) : SpendingOverviewIntent
    data class BarSelected(val index: Int) : SpendingOverviewIntent
    data class TripTapped(val tripId: String) : SpendingOverviewIntent
    data object Retry : SpendingOverviewIntent
}

internal sealed interface SpendingOverviewUiEffect {
    data class OpenTripStats(val tripId: String) : SpendingOverviewUiEffect

    /** E3: switching period failed while older data stays on screen. */
    data class PeriodLoadFailed(val period: StatsPeriod, val start: LocalDate, val end: LocalDate, val code: ErrorCode) :
        SpendingOverviewUiEffect
}
