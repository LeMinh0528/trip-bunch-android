package com.capybanana.tripbunch.feature.itinerary.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.itinerary.domain.ItineraryRepository
import com.capybanana.tripbunch.itinerary.domain.ObserveItineraryUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** SCR-038: the itinerary read model (days + hour-axis numbering) plus the Wishlist, as pins. */
internal class TripMapViewModel(
    tripId: TripId,
    private val initialDay: DayId?,
    observeItinerary: ObserveItineraryUseCase,
    itineraryRepository: ItineraryRepository,
) : ViewModel() {

    private data class Local(val filter: MapFilter? = null, val selected: com.capybanana.tripbunch.core.model.PlaceId? = null, val showUnlocated: Boolean = false)

    private val local = MutableStateFlow(Local())
    private val effectChannel = Channel<TripMapUiEffect>(Channel.BUFFERED)
    val effects: Flow<TripMapUiEffect> = effectChannel.receiveAsFlow()

    val state: StateFlow<TripMapUiState> = combine(
        observeItinerary(tripId),
        itineraryRepository.observePlaces(tripId),
        local,
    ) { itinerary, places, l ->
        val all = itinerary.days.flatMapIndexed { i, d ->
            d.timeline.timed.mapIndexed { n, p -> MapPin(p, i, n + 1) } + d.timeline.untimed.map { MapPin(it, i, null) }
        } + places.filter { it.isInWishlist }.map { MapPin(it, null, null) }
        val (located, unlocated) = all.partition { it.place.location != null }
        val days = itinerary.days.map { it.day }
        TripMapUiState(
            isLoading = false,
            tripTitle = itinerary.trip.title,
            days = days,
            pins = located,
            unlocated = unlocated,
            editable = all.filter { itinerary.permissions.canEdit(it.place, itinerary.trip) }.map { it.place.id }.toSet(),
            filter = l.filter ?: days.indexOfFirst { it.id == initialDay }.takeIf { it >= 0 }?.let { MapFilter.Day(it) } ?: MapFilter.All,
            selected = l.selected,
            showUnlocated = l.showUnlocated,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TripMapUiState())

    fun onIntent(intent: TripMapIntent) {
        when (intent) {
            is TripMapIntent.SelectFilter -> local.update { it.copy(filter = intent.filter, selected = null) }
            is TripMapIntent.SelectPin -> local.update { it.copy(selected = intent.placeId) }
            TripMapIntent.ShowUnlocated -> local.update { it.copy(showUnlocated = true) }
            TripMapIntent.HideUnlocated -> local.update { it.copy(showUnlocated = false) }
            is TripMapIntent.OpenPlace -> effectChannel.trySend(TripMapUiEffect.OpenPlace(intent.placeId))
            is TripMapIntent.DropPin -> {
                local.update { it.copy(showUnlocated = false) }
                effectChannel.trySend(TripMapUiEffect.DropPin(intent.place))
            }
            TripMapIntent.Back -> effectChannel.trySend(TripMapUiEffect.Back)
        }
    }
}

private const val STOP_TIMEOUT_MS = 5_000L
