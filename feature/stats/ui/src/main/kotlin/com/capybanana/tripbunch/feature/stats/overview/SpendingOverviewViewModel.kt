package com.capybanana.tripbunch.feature.stats.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.expense.domain.ExpenseRepository
import com.capybanana.tripbunch.expense.domain.StatsPeriods
import com.capybanana.tripbunch.expense.domain.model.SpendingOverview
import com.capybanana.tripbunch.expense.domain.model.StatsPeriod
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/** SCR-026. Online-only reads; periods already viewed stay available offline (FR-EXP-28). */
internal class SpendingOverviewViewModel(
    private val repository: ExpenseRepository,
    private val connectivity: Flow<Boolean>,
    private val clock: Clock,
    private val weekStart: DayOfWeek,
    defaultCurrency: Flow<CurrencyCode>,
) : ViewModel() {

    private val state = MutableStateFlow(SpendingOverviewUiState())
    val uiState: StateFlow<SpendingOverviewUiState> = state.asStateFlow()

    private val effects = Channel<SpendingOverviewUiEffect>(Channel.BUFFERED)
    val effect = effects.receiveAsFlow()

    // ponytail: cache lives as long as the ViewModel (tab back stack); persist it in :core:database to survive restarts.
    private val cache = HashMap<Pair<StatsPeriod, LocalDate>, SpendingOverview>()
    private var anchor: LocalDate = today()
    private var loadJob: Job? = null

    init {
        defaultCurrency.onEach { code -> state.update { it.copy(defaultCurrency = code) } }.launchIn(viewModelScope)
        load(StatsPeriod.MONTH, anchor)
    }

    fun onIntent(intent: SpendingOverviewIntent) {
        val current = state.value
        when (intent) {
            is SpendingOverviewIntent.PeriodSelected -> load(intent.period, anchor)
            SpendingOverviewIntent.PreviousPeriod -> load(current.period, StatsPeriods.shift(current.period, anchor, -1))
            SpendingOverviewIntent.NextPeriod ->
                if (current.canGoNext) load(current.period, StatsPeriods.shift(current.period, anchor, 1))
            SpendingOverviewIntent.BackToCurrent -> load(current.period, today())
            is SpendingOverviewIntent.CurrencySelected -> state.update { it.copy(selectedCurrency = intent.currency, selectedBar = null) }
            is SpendingOverviewIntent.BarSelected -> state.update { it.copy(selectedBar = intent.index) }
            is SpendingOverviewIntent.TripTapped -> effects.trySend(SpendingOverviewUiEffect.OpenTripStats(intent.tripId))
            SpendingOverviewIntent.Retry -> load(current.period, anchor)
        }
    }

    private fun load(period: StatsPeriod, newAnchor: LocalDate) {
        val previous = state.value
        val previousAnchor = anchor
        val range = StatsPeriods.range(period, newAnchor, weekStart)
        val key = period to range.start
        anchor = newAnchor
        state.update {
            it.copy(
                period = period,
                start = range.start,
                end = range.endInclusive,
                canGoNext = StatsPeriods.canGoNext(period, newAnchor, weekStart, today()),
                today = today(),
                isLoading = true,
                error = null,
            )
        }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (!connectivity.first()) {
                val cached = cache[key]
                state.update {
                    if (cached != null) show(it, cached, stale = true) else it.copy(isLoading = false, overview = null, error = StatsError.NO_CACHE_OFFLINE)
                }
                return@launch
            }
            try {
                val overview = repository.getSpendingOverview(period, newAnchor, weekStart)
                cache[key] = overview
                state.update { show(it, overview, stale = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val code = (e as? AppException)?.code ?: ErrorCode.SERVER
                if (previous.overview != null) {
                    // E3: keep the old period on screen and say which one failed.
                    anchor = previousAnchor
                    state.value = previous.copy(isLoading = false)
                    effects.send(SpendingOverviewUiEffect.PeriodLoadFailed(period, range.start, range.endInclusive, code))
                } else {
                    state.update { it.copy(isLoading = false, overview = null, error = StatsError.LOAD_FAILED) }
                }
            }
        }
    }

    private fun show(current: SpendingOverviewUiState, overview: SpendingOverview, stale: Boolean): SpendingOverviewUiState {
        val keep = current.selectedCurrency?.takeIf { code -> overview.currencies.any { it.currency == code } }
        return current.copy(
            isLoading = false,
            overview = overview,
            trips = overview.currencies.flatMap { it.trips }.sortedByDescending { it.startDate },
            canGoNext = overview.canGoNext,
            // Default: the currency with the biggest amount (SRS-SCR-026-FR-03).
            selectedCurrency = keep ?: overview.currencies.maxByOrNull { it.myPaid.amount }?.currency,
            selectedBar = null,
            staleSince = if (stale) overview.fetchedAt else null,
            error = null,
        )
    }

    // ponytail: "today" in the device zone; per-trip zones are applied by the server when bucketing.
    private fun today(): LocalDate = clock.todayIn(TimeZone.currentSystemDefault())
}
