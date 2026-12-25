package com.capybanana.tripbunch.feature.itinerary.itinerary

import com.capybanana.tripbunch.itinerary.domain.TimelineCalculator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.itinerary.domain.AddTripDayUseCase
import com.capybanana.tripbunch.itinerary.domain.MovePlacesUseCase
import com.capybanana.tripbunch.itinerary.domain.ObserveItineraryUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class ItineraryViewModel(
    private val tripId: TripId,
    private val observeItinerary: ObserveItineraryUseCase,
    private val movePlaces: MovePlacesUseCase,
    private val addTripDay: AddTripDayUseCase,
    connectivity: Flow<Boolean>,
) : ViewModel() {

    private data class Local(
        val viewMode: ItineraryViewMode = ItineraryViewMode.DAY,
        val selectedDayIndex: Int? = null,
        val sheet: ItinerarySheet? = null,
        val isAddingDay: Boolean = false,
    )

    private val local = MutableStateFlow(Local())
    private val effectChannel = Channel<ItineraryUiEffect>(Channel.BUFFERED)
    val effects: Flow<ItineraryUiEffect> = effectChannel.receiveAsFlow()

    // ponytail: re-reads the read model every minute so the "now" line and past/live blocks move;
    // a dedicated clock flow inside the use case is cleaner once the read model is Room-backed.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val itinerary = flow {
        while (true) {
            emit(Unit)
            delay(MINUTE_MS)
        }
    }.flatMapLatest { observeItinerary(tripId) }

    val state: StateFlow<ItineraryUiState> = combine(itinerary, connectivity, local) { data, online, l ->
        val fallbackDay = data.todayIndex ?: 0
        val budgetSheet = l.sheet as? ItinerarySheet.Budget
        ItineraryUiState(
            isLoading = false,
            itinerary = data,
            viewMode = l.viewMode,
            selectedDayIndex = (l.selectedDayIndex ?: fallbackDay).coerceIn(0, maxOf(0, data.days.lastIndex)),
            isOnline = online,
            sheet = l.sheet,
            isAddingDay = l.isAddingDay,
            budgetSheetDays = budgetSheet?.let { s -> data.budget.days.filter { s.dayId == null || it.day.id == s.dayId } }.orEmpty(),
            budgetSheetUndated = if (budgetSheet?.dayId == null) data.budget.undated else emptyList(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ItineraryUiState())

    fun onIntent(intent: ItineraryIntent) {
        when (intent) {
            is ItineraryIntent.SelectMode -> local.update { it.copy(viewMode = intent.mode) }
            is ItineraryIntent.SelectDay -> local.update { it.copy(selectedDayIndex = intent.index) }
            is ItineraryIntent.OpenDayFromOverview ->
                local.update { it.copy(viewMode = ItineraryViewMode.DAY, selectedDayIndex = intent.index, sheet = null) }
            is ItineraryIntent.OpenDaySheet -> showSheet(ItinerarySheet.Day(intent.index))
            is ItineraryIntent.OpenWishlist -> {
                dismiss()
                send(ItineraryUiEffect.OpenWishlist(intent.slot?.dayId, intent.slot?.startMinute))
            }
            is ItineraryIntent.ShowDay -> {
                val index = state.value.itinerary?.days?.indexOfFirst { it.day.id == intent.dayId } ?: -1
                if (index >= 0) onIntent(ItineraryIntent.OpenDayFromOverview(index))
            }
            is ItineraryIntent.OpenPlace -> {
                dismiss()
                send(ItineraryUiEffect.OpenPlace(intent.placeId))
            }
            is ItineraryIntent.OpenBudgetLine -> {
                dismiss()
                // Budget items have no detail screen; the Owner edits them in the form (SCR-007 edit mode).
                send(
                    if (intent.place.isBudgetItem) ItineraryUiEffect.EditPlace(intent.place.id) else ItineraryUiEffect.OpenPlace(intent.place.id),
                )
            }
            is ItineraryIntent.AddPlace -> {
                // The day sheet stays: back from SCR-007 the new item shows in it (wireframe).
                if (local.value.sheet !is ItinerarySheet.Day) dismiss()
                send(ItineraryUiEffect.AddPlace(intent.dayId, intent.startMinute))
            }
            is ItineraryIntent.OpenBudget -> showSheet(ItinerarySheet.Budget(intent.dayId))
            is ItineraryIntent.OpenOverlap -> showSheet(ItinerarySheet.Overlap(intent.overflow, intent.day))
            is ItineraryIntent.PlaceLongPress ->
                if (state.value.canEdit) showSheet(ItinerarySheet.PlaceActions(intent.place)) else send(ItineraryUiEffect.OpenPlace(intent.place.id))
            is ItineraryIntent.TapSlot -> if (state.value.canEdit) showSheet(ItinerarySheet.Slot(intent.dayId, intent.minute))
            is ItineraryIntent.RequestSetTime -> {
                val days = state.value.itinerary?.days.orEmpty()
                val initial = intent.place.plannedStart
                    ?: TimelineCalculator.suggestedStart(days.flatMap { it.timeline.timed }, intent.place.dayId)
                showSheet(ItinerarySheet.SetTime(intent.place, initial))
            }
            is ItineraryIntent.SetTime -> write { movePlaces(listOf(intent.place.id), intent.place.dayId, intent.time) }
            is ItineraryIntent.RequestMoveToDay -> showSheet(ItinerarySheet.MoveToDay(intent.place))
            // "Về Muốn đi" keeps the start too: it comes back with the item when it is scheduled again (SCR-005 ITI-04).
            is ItineraryIntent.MoveToDay -> write { movePlaces(listOf(intent.place.id), intent.dayId, intent.place.plannedStart) }
            ItineraryIntent.DismissSheet -> dismiss()
            ItineraryIntent.AddDay -> addDay()
            ItineraryIntent.SetTripDates -> send(ItineraryUiEffect.EditTripDates)
            ItineraryIntent.OpenMap -> state.value.let { s ->
                send(ItineraryUiEffect.OpenMap(s.selectedDay?.day?.id.takeIf { s.viewMode == ItineraryViewMode.DAY }))
            }
        }
    }

    private fun addDay() {
        if (local.value.isAddingDay) return
        local.update { it.copy(isAddingDay = true) }
        viewModelScope.launch {
            try {
                addTripDay(tripId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                send(ItineraryUiEffect.Message(R.string.iti_err_day_add))
            } finally {
                local.update { it.copy(isAddingDay = false) }
            }
        }
    }

    /** Place writes are offline (outbox): they only fail when the local write fails. */
    private fun write(block: suspend () -> Unit) {
        dismiss()
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                send(ItineraryUiEffect.Message(R.string.err_local_write_failed))
            }
        }
    }

    private fun showSheet(sheet: ItinerarySheet) = local.update { it.copy(sheet = sheet) }

    private fun dismiss() = local.update { it.copy(sheet = null) }

    private fun send(effect: ItineraryUiEffect) {
        effectChannel.trySend(effect)
    }

    private companion object {
        const val MINUTE_MS = 60_000L
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
