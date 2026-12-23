package com.capybanana.tripbunch.feature.itinerary.wishlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.itinerary.domain.ItineraryRepository
import com.capybanana.tripbunch.itinerary.domain.MovePlacesUseCase
import com.capybanana.tripbunch.itinerary.domain.ObserveWishlistUseCase
import com.capybanana.tripbunch.itinerary.domain.TogglePlaceVoteUseCase
import com.capybanana.tripbunch.trip.domain.ObserveTripMembersUseCase
import com.capybanana.tripbunch.itinerary.domain.ItineraryPermissions
import com.capybanana.tripbunch.feature.itinerary.common.minuteToTime
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class WishlistViewModel(
    private val tripId: TripId,
    target: WishlistTarget?,
    observeWishlist: ObserveWishlistUseCase,
    observeTripMembers: ObserveTripMembersUseCase,
    itineraryRepository: ItineraryRepository,
    private val toggleVote: TogglePlaceVoteUseCase,
    private val movePlaces: MovePlacesUseCase,
) : ViewModel() {

    /** Screen-local part of the state (filters, selection, sheets). */
    private val local = MutableStateFlow(WishlistUiState(isLoading = false, target = target, selectionMode = target != null))
    private val effectChannel = Channel<WishlistUiEffect>(Channel.BUFFERED)
    val effects: Flow<WishlistUiEffect> = effectChannel.receiveAsFlow()

    /** Each result carries the filter it was built with (see [state]). */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val wishlist = local.map { it.filter }.distinctUntilChanged().flatMapLatest { f -> observeWishlist(tripId, f).map { f to it } }

    val state: StateFlow<WishlistUiState> = combine(
        wishlist,
        observeTripMembers(tripId).filterNotNull(),
        itineraryRepository.observePlaces(tripId),
        local,
    ) { (filter, data), (trip, members), places, l ->
        val permissions = ItineraryPermissions.of(trip)
        l.copy(
            isLoading = false,
            // The chips follow the data: pairing a new filter with the previous filter's result for a frame flashed
            // the wrong state (toggling "Mine" off over 0 items showed the unfiltered empty state before the list).
            filter = filter,
            wishlist = data,
            hasItems = places.any { it.isInWishlist || it.fromWishlist },
            myMemberId = trip.myMemberId,
            memberNames = members.associate { it.id to it.displayName },
            dayPlaceCounts = places.filter { it.kind == PlaceKind.PLACE }.mapNotNull { it.dayId }.groupingBy { it }.eachCount(),
            canAdd = permissions.canAddToWishlist,
            canVote = permissions.canVote,
            canMove = permissions.canEditItinerary,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), WishlistUiState())

    fun onIntent(intent: WishlistIntent) {
        when (intent) {
            WishlistIntent.Back -> if (local.value.selectionMode && local.value.target == null) exitSelection() else send(WishlistUiEffect.Back)
            WishlistIntent.Add -> send(WishlistUiEffect.Add)
            is WishlistIntent.OpenPlace -> if (local.value.selectionMode) {
                // In selection mode the whole card toggles; scheduled items are not selectable.
                if (intent.place.isInWishlist) {
                    local.update { s ->
                        val id = intent.place.id
                        // From a timeline slot exactly one item is chosen.
                        s.copy(selected = if (id in s.selected) s.selected - id else if (s.target != null) setOf(id) else s.selected + id)
                    }
                }
            } else {
                send(WishlistUiEffect.OpenPlace(intent.place.id))
            }
            is WishlistIntent.ToggleVote -> {
                val me = state.value.myMemberId ?: return
                write { toggleVote(intent.place, me) }
            }
            is WishlistIntent.SetSort -> local.update { it.copy(filter = it.filter.copy(sort = intent.sort), sheet = null) }
            WishlistIntent.ToggleMine -> local.update { it.copy(filter = it.filter.copy(mineOnly = !it.filter.mineOnly)) }
            is WishlistIntent.SetCategory -> local.update { it.copy(filter = it.filter.copy(category = intent.category), sheet = null) }
            is WishlistIntent.OpenSheet -> local.update { it.copy(sheet = intent.sheet) }
            is WishlistIntent.OpenVoters -> local.update { it.copy(votersOf = intent.place.id) }
            WishlistIntent.DismissSheet -> local.update { it.copy(sheet = null, votersOf = null) }
            WishlistIntent.EnterSelection -> local.update { it.copy(selectionMode = true, selected = emptySet()) }
            WishlistIntent.ExitSelection -> if (local.value.target != null) send(WishlistUiEffect.Back) else exitSelection()
            WishlistIntent.ToggleScheduled -> local.update { it.copy(showScheduled = !it.showScheduled) }
            is WishlistIntent.MoveTo -> move(intent)
            WishlistIntent.SetTripDates -> send(WishlistUiEffect.EditTripDates)
        }
    }

    private fun move(intent: WishlistIntent.MoveTo) {
        val ids = local.value.selected.toList()
        val dayIndex = state.value.wishlist?.days?.firstOrNull { it.id == intent.dayId }?.index ?: return
        local.update { it.copy(sheet = null, isMoving = true) }
        val target = local.value.target
        if (target != null) {
            // Slot mode: the one item goes straight to the tapped day / time, then back to SCR-005 (SCR-029 AC-05).
            write {
                movePlaces(ids, target.dayId, minuteToTime(target.startMinute))
                send(WishlistUiEffect.Back)
            }
            return
        }
        write {
            // Timed items land at their own start; the rest go to "Chưa xếp giờ" (SCR-029).
            movePlaces(ids, intent.dayId, keepStart = true)
            exitSelection()
            send(WishlistUiEffect.Moved(ids.size, intent.dayId, dayIndex))
        }
    }

    private fun exitSelection() = local.update { it.copy(selectionMode = false, selected = emptySet(), isMoving = false) }

    /** Votes and moves are offline writes: only a local storage failure lands in catch. */
    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                local.update { it.copy(isMoving = false) }
                send(WishlistUiEffect.WriteFailed)
            }
        }
    }

    private fun send(effect: WishlistUiEffect) {
        effectChannel.trySend(effect)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

