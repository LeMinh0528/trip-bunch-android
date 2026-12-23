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

    private val _effects = Channel<TripListUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        combine(observeTripList(), userRepository.observeCurrentUser()) { list, user ->
            // Favourites are pinned on top and not repeated in their phase section; archived trips only on SCR-003a.
            _state.update {
                it.copy(
                    isLoading = false,
                    isGuest = user?.isGuest == true,
                    ongoing = list.ongoing.filterNot { t -> t.isFavorite }.map(::item),
                    upcoming = list.upcoming.filterNot { t -> t.isFavorite }.map(::item),
                    past = list.past.filterNot { t -> t.isFavorite }.map(::item),
                    favorites = list.favorites.filterNot { t -> t.isArchived }.map(::item),
                    archived = list.archived.map(::item),
                )
            }
        }.launchIn(viewModelScope)
    }

    fun onIntent(intent: TripListIntent) {
        when (intent) {
            is TripListIntent.OpenTrip -> send(TripListUiEffect.OpenTrip(intent.tripId))
            is TripListIntent.ToggleFavorite -> toggle(intent.trip.id, !intent.trip.isFavorite)
            is TripListIntent.UndoUnfavorite -> toggle(intent.tripId, true)
            TripListIntent.CreateTrip -> send(TripListUiEffect.OpenCreate)
            TripListIntent.JoinByScan -> send(TripListUiEffect.OpenJoinScan)
            TripListIntent.JoinByLink -> send(TripListUiEffect.OpenJoinLink)
            TripListIntent.OpenCalendar -> send(TripListUiEffect.OpenCalendar)
            TripListIntent.OpenArchive -> send(TripListUiEffect.OpenArchive)
            TripListIntent.UpgradeAccount -> send(TripListUiEffect.OpenUpgrade)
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
                if (!favorite) _effects.send(TripListUiEffect.Unfavorited(tripId))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Local write failed (storage full): nothing changed on screen, nothing to undo.
            }
        }
    }


    private fun send(effect: TripListUiEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
