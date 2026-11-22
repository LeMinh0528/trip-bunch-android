package com.capybanana.tripbunch.feature.stats.overview

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.expense.domain.model.CurrencySpending
import com.capybanana.tripbunch.expense.domain.model.SpendingOverview
import com.capybanana.tripbunch.expense.domain.model.StatsPeriod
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
    val selectedCurrency: CurrencyCode? = null,
    val selectedBar: Int? = null,
    /** Set when [overview] comes from the cache while offline ("Cập nhật lúc …"). */
    val staleSince: Instant? = null,
    val error: StatsError? = null,
) {
    val currency: CurrencySpending?
        get() = overview?.currencies?.let { list -> list.firstOrNull { it.currency == selectedCurrency } ?: list.firstOrNull() }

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

internal sealed interface SpendingOverviewEffect {
    data class OpenTripStats(val tripId: String) : SpendingOverviewEffect

    /** E3: switching period failed while older data stays on screen. */
    data class PeriodLoadFailed(val period: StatsPeriod, val start: LocalDate, val end: LocalDate, val code: ErrorCode) :
        SpendingOverviewEffect
}
