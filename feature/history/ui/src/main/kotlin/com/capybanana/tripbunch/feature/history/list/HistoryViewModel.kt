package com.capybanana.tripbunch.feature.history.list

import kotlinx.coroutines.flow.map
import com.capybanana.tripbunch.history.domain.LoadHistoryPageUseCase
import com.capybanana.tripbunch.trip.domain.ObserveTripMembersUseCase
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.history.domain.model.HistoryFilter
import com.capybanana.tripbunch.history.domain.model.HistoryRow
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime
import kotlin.coroutines.cancellation.CancellationException

/** SCR-020: online cursor pages, grouped by day in the trip time zone; loaded on open and on filter change. */
internal class HistoryViewModel(
    private val tripId: TripId,
    observeTripMembers: ObserveTripMembersUseCase,
    private val loadHistoryPage: LoadHistoryPageUseCase,
    connectivity: Flow<Boolean>,
) : ViewModel() {

    private val mutableState = MutableStateFlow(HistoryUiState())
    val state: StateFlow<HistoryUiState> = mutableState.asStateFlow()
    private val effectChannel = Channel<HistoryUiEffect>(Channel.BUFFERED)
    val effects: Flow<HistoryUiEffect> = effectChannel.receiveAsFlow()

    /** Rows of every loaded page, in server order. */
    private var rows: List<HistoryRow> = emptyList()
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            observeTripMembers(tripId).filterNotNull().map { (trip, members) ->
                trip.timeZone to members.map { HistoryActorOption(it.id, it.displayName) }
            }.collect { (zone, actors) ->
                val changed = zone != mutableState.value.timeZone
                mutableState.update { it.copy(timeZone = zone, actors = actors) }
                if (changed) regroup()
            }
        }
        viewModelScope.launch {
            connectivity.collect { online ->
                val cameBack = online && !mutableState.value.isOnline
                mutableState.update { it.copy(isOnline = online) }
                // Back online: reload automatically (no "Thử lại" needed, E6/E7 rules).
                if (cameBack && (mutableState.value.error != null || mutableState.value.isStale)) load(mutableState.value.filter)
            }
        }
        load(HistoryFilter())
    }

    fun onIntent(intent: HistoryIntent) {
        val s = mutableState.value
        when (intent) {
            HistoryIntent.Retry -> load(s.filter)
            HistoryIntent.LoadMore -> loadMore()
            is HistoryIntent.SelectCategory -> if (s.canQuery) load(s.filter.copy(category = intent.category))
            HistoryIntent.OpenActorPicker -> if (s.canQuery) mutableState.update { it.copy(actorPickerOpen = true) }
            is HistoryIntent.SelectActor -> {
                mutableState.update { it.copy(actorPickerOpen = false) }
                load(s.filter.copy(actorMemberId = intent.memberId))
            }
            HistoryIntent.DismissActorPicker -> mutableState.update { it.copy(actorPickerOpen = false) }
            is HistoryIntent.ToggleGroup -> mutableState.update {
                it.copy(expanded = if (intent.eventId in it.expanded) it.expanded - intent.eventId else it.expanded + intent.eventId)
            }
            is HistoryIntent.Open -> if (intent.target.isOpenable) effectChannel.trySend(HistoryUiEffect.Open(intent.target))
        }
    }

    private fun load(filter: HistoryFilter) {
        loadJob?.cancel()
        mutableState.update { it.copy(isLoading = true, error = null, filter = filter, loadMoreError = null) }
        loadJob = viewModelScope.launch {
            try {
                val page = loadHistoryPage(tripId, filter, cursor = null)
                rows = page.rows
                mutableState.update { it.copy(isLoading = false, nextCursor = page.nextCursor, isStale = page.isStale) }
                regroup()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val code = (e as? AppException)?.code
                mutableState.update {
                    it.copy(isLoading = false, error = if (code == ErrorCode.NETWORK || !it.isOnline) HistoryError.OFFLINE else HistoryError.SERVER)
                }
            }
        }
    }

    private fun loadMore() {
        val s = mutableState.value
        val cursor = s.nextCursor ?: return
        if (s.isLoadingMore) return
        if (!s.isOnline) {
            mutableState.update { it.copy(loadMoreError = HistoryError.OFFLINE) }
            return
        }
        mutableState.update { it.copy(isLoadingMore = true, loadMoreError = null) }
        viewModelScope.launch {
            try {
                val page = loadHistoryPage(tripId, s.filter, cursor)
                rows = rows + page.rows
                mutableState.update { it.copy(isLoadingMore = false, nextCursor = page.nextCursor) }
                regroup()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update { it.copy(isLoadingMore = false, loadMoreError = HistoryError.SERVER) }
            }
        }
    }

    /** Day headers follow the trip time zone, not the device (SRS-SCR-020-AC-16). */
    private fun regroup() {
        val zone = mutableState.value.timeZone
        val days = rows.groupBy { it.first.occurredAt.toLocalDateTime(zone).date }
            .map { (date, dayRows) -> HistoryDay(date, dayRows) }
            .sortedByDescending { it.date }
        mutableState.update { it.copy(days = days) }
    }
}
