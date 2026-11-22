package com.capybanana.tripbunch.feature.trips.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.trip.domain.ObserveTripListUseCase
import com.capybanana.tripbunch.trip.domain.SetTripFavoriteUseCase
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.user.domain.UserRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

internal class TripListViewModel(
    observeTripList: ObserveTripListUseCase,
    userRepository: UserRepository,
    private val setFavorite: SetTripFavoriteUseCase,
    private val clock: Clock,
) : ViewModel() {

    private val _state = MutableStateFlow(TripListUiState())
    val state: StateFlow<TripListUiState> = _state.asStateFlow()

    private val _effects = Channel<TripListEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        combine(observeTripList(), userRepository.observeCurrentUser()) { list, user ->
            _state.update {
                it.copy(
                    isLoading = false,
                    isGuest = user?.isGuest == true,
                    ongoing = list.ongoing.map(::item),
                    upcoming = list.upcoming.map(::item),
                    past = list.past.map(::item),
                    favorites = list.favorites.map(::item),
                    archived = list.archived.map(::item),
                )
            }
        }.launchIn(viewModelScope)
    }

    fun onIntent(intent: TripListIntent) {
        when (intent) {
            is TripListIntent.SelectSegment -> _state.update { it.copy(segment = intent.segment) }
            is TripListIntent.OpenTrip -> send(TripListEffect.OpenTrip(intent.tripId))
            is TripListIntent.ToggleFavorite -> toggle(intent.trip.id, !intent.trip.isFavorite)
            is TripListIntent.UndoUnfavorite -> toggle(intent.tripId, true)
            TripListIntent.OpenMenu -> _state.update { it.copy(isMenuOpen = true) }
            TripListIntent.CloseMenu -> _state.update { it.copy(isMenuOpen = false) }
            TripListIntent.CreateTrip -> closeMenuAnd(TripListEffect.OpenCreate)
            TripListIntent.JoinByScan -> closeMenuAnd(TripListEffect.OpenJoinScan)
            TripListIntent.JoinByLink -> closeMenuAnd(TripListEffect.OpenJoinLink)
            TripListIntent.OpenCalendar -> send(TripListEffect.OpenCalendar)
            TripListIntent.UpgradeAccount -> send(TripListEffect.OpenUpgrade)
        }
    }

    private fun item(trip: Trip): TripListItem {
        val today = trip.today(clock)
        return TripListItem(trip, today, trip.statusLabel(today))
    }

    /** Favourite is an offline write (outbox): never fails for connectivity, so no error UI here. */
    private fun toggle(tripId: TripId, favorite: Boolean) {
        viewModelScope.launch {
            try {
                setFavorite(tripId, favorite)
                if (!favorite) _effects.send(TripListEffect.Unfavorited(tripId))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Local write failed (storage full): nothing changed on screen, nothing to undo.
            }
        }
    }

    private fun closeMenuAnd(effect: TripListEffect) {
        _state.update { it.copy(isMenuOpen = false) }
        send(effect)
    }

    private fun send(effect: TripListEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
