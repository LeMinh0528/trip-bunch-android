package com.capybanana.tripbunch.feature.itinerary.placedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.itinerary.domain.DeletePlaceUseCase
import com.capybanana.tripbunch.itinerary.domain.ItineraryRepository
import com.capybanana.tripbunch.itinerary.domain.MovePlacesUseCase
import com.capybanana.tripbunch.itinerary.domain.TogglePlaceVoteUseCase
import com.capybanana.tripbunch.trip.domain.ObserveTripMembersUseCase
import com.capybanana.tripbunch.itinerary.domain.ItineraryPermissions
import com.capybanana.tripbunch.itinerary.domain.PlannedBudgetCalculator
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class PlaceDetailViewModel(
    private val tripId: TripId,
    private val placeId: PlaceId,
    itineraryRepository: ItineraryRepository,
    observeTripMembers: ObserveTripMembersUseCase,
    private val deletePlace: DeletePlaceUseCase,
    private val toggleVote: TogglePlaceVoteUseCase,
    private val movePlaces: MovePlacesUseCase,
) : ViewModel() {

    private val dialog = MutableStateFlow<PlaceDetailDialog?>(null)
    private val effectChannel = Channel<PlaceDetailUiEffect>(Channel.BUFFERED)
    val effects: Flow<PlaceDetailUiEffect> = effectChannel.receiveAsFlow()
    private var deleting = false

    val state: StateFlow<PlaceDetailUiState> = combine(
        itineraryRepository.observePlaces(tripId),
        observeTripMembers(tripId).filterNotNull(),
        itineraryRepository.observeDays(tripId),
        dialog,
    ) { places, (trip, members), days, openDialog ->
        val place = places.firstOrNull { it.id == placeId }
        if (place == null) return@combine PlaceDetailUiState(isLoading = false, isDeleted = !deleting)
        val permissions = ItineraryPermissions.of(trip)
        val names = members.associate { it.id to it.displayName }
        val canEditItinerary = permissions.canEditItinerary
        val activeMembers = members.count { it.isActive }
        PlaceDetailUiState(
            isLoading = false,
            place = place,
            day = days.firstOrNull { it.id == place.dayId },
            days = days,
            dayPlaceCounts = places.filter { it.kind == PlaceKind.PLACE }.mapNotNull { it.dayId }.groupingBy { it }.eachCount(),
            timeZone = trip.timeZone,
            myMemberId = trip.myMemberId,
            voters = place.voterIds.map { PersonUi(it.value, names[it].orEmpty()) },
            votedByMe = trip.myMemberId in place.voterIds,
            activeMembers = activeMembers,
            costSummary = PlannedBudgetCalculator.placeCostSummary(place.estimatedCosts, activeMembers),
            canEdit = permissions.canEdit(place, trip),
            canVote = permissions.canVote && place.isInWishlist,
            canMoveToItinerary = canEditItinerary && place.isInWishlist,
            canMoveDay = canEditItinerary && !place.isInWishlist,
            dialog = openDialog,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PlaceDetailUiState())

    fun onIntent(intent: PlaceDetailIntent) {
        val current = state.value
        when (intent) {
            PlaceDetailIntent.Back -> send(PlaceDetailUiEffect.Back)
            PlaceDetailIntent.Edit -> send(PlaceDetailUiEffect.Edit)
            PlaceDetailIntent.RequestDelete -> dialog.value = PlaceDetailDialog.CONFIRM_DELETE
            PlaceDetailIntent.RequestMove -> dialog.value = PlaceDetailDialog.MOVE_TO_DAY
            PlaceDetailIntent.DismissDialog -> dialog.value = null
            PlaceDetailIntent.ConfirmDelete -> write {
                deleting = true
                deletePlace(placeId)
                send(PlaceDetailUiEffect.Back)
            }
            PlaceDetailIntent.ToggleVote -> {
                val place = current.place ?: return
                val me = current.myMemberId ?: return
                write { toggleVote(place, me) }
            }
            // Keeps its start: a timed Wishlist item lands on the day's timeline at that time (SCR-006).
            is PlaceDetailIntent.MoveTo -> write {
                movePlaces(listOf(placeId), intent.dayId, current.place?.plannedStart)
                current.days.firstOrNull { it.id == intent.dayId }?.let { send(PlaceDetailUiEffect.Moved(it.id, it.index)) }
            }
            PlaceDetailIntent.SetTripDates -> send(PlaceDetailUiEffect.EditTripDates)
            PlaceDetailIntent.OpenMap -> current.place?.address?.let { send(PlaceDetailUiEffect.OpenMap(it)) }
            PlaceDetailIntent.OpenUrl -> current.place?.url?.let { send(PlaceDetailUiEffect.OpenUrl(it)) }
        }
    }

    private fun write(block: suspend () -> Unit) {
        dialog.value = null
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                deleting = false
                send(PlaceDetailUiEffect.Message(R.string.err_local_write_failed))
            }
        }
    }

    private fun send(effect: PlaceDetailUiEffect) {
        effectChannel.trySend(effect)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
