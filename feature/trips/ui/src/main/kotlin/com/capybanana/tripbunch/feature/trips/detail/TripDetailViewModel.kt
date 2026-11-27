package com.capybanana.tripbunch.feature.trips.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.core.sync.SyncRepository
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.feature.trips.common.ErrorMessage
import com.capybanana.tripbunch.trip.domain.EndTripUseCase
import com.capybanana.tripbunch.trip.domain.MemberRepository
import com.capybanana.tripbunch.trip.domain.SetTripFavoriteUseCase
import com.capybanana.tripbunch.trip.domain.TripRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

/** SCR-028 shell: header, tabs, invite sheet, created dialog, past-end prompt. Tab contents belong to other features. */
internal class TripDetailViewModel(
    private val tripId: TripId,
    initialTab: Int,
    justCreated: Boolean,
    tripRepository: TripRepository,
    private val memberRepository: MemberRepository,
    syncRepository: SyncRepository,
    private val setFavorite: SetTripFavoriteUseCase,
    private val endTrip: EndTripUseCase,
    connectivity: Flow<Boolean>,
    private val clock: Clock,
) : ViewModel() {

    private val _state = MutableStateFlow(TripDetailUiState(selectedTab = initialTab, showCreatedDialog = justCreated))
    val state: StateFlow<TripDetailUiState> = _state.asStateFlow()

    private val _effects = Channel<TripDetailEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        combine(tripRepository.observeTrip(tripId), connectivity) { trip, online -> trip to online }
            .onEach { (trip, online) ->
                val wasLoaded = _state.value.trip != null
                when {
                    // Removed from the trip / trip deleted while open: leave (TRD-04).
                    trip == null && wasLoaded -> _effects.send(TripDetailEffect.Back)
                    trip == null -> _state.update {
                        it.copy(isLoading = false, isOnline = online, loadError = if (online) TripLoadError.NOT_FOUND else TripLoadError.OFFLINE)
                    }
                    else -> _state.update {
                        it.copy(
                            isLoading = false,
                            loadError = null,
                            trip = trip,
                            today = trip.today(clock),
                            isOnline = online,
                            joinUrl = it.joinUrl ?: trip.joinUrl,
                        )
                    }
                }
            }.launchIn(viewModelScope)
        syncRepository.observeTrip(tripId).onEach { sync ->
            _state.update { it.copy(pendingSyncCount = sync.changes.size, syncPaused = sync.isPaused) }
        }.launchIn(viewModelScope)
        memberRepository.observeJoinRequests(tripId).onEach { requests ->
            _state.update { it.copy(pendingJoinCount = requests.size) }
        }.launchIn(viewModelScope)
    }

    fun onIntent(intent: TripDetailIntent) {
        val trip = _state.value.trip
        when (intent) {
            is TripDetailIntent.SelectTab -> _state.update { it.copy(selectedTab = intent.tab) }
            TripDetailIntent.Back -> send(TripDetailEffect.Back)
            TripDetailIntent.ToggleFavorite -> trip?.let { t -> launchSafely { setFavorite(t.id, !t.isFavorite) } }
            TripDetailIntent.Share -> {
                _state.update { it.copy(isMenuOpen = false) }
                share()
            }
            TripDetailIntent.Edit -> when {
                trip == null -> Unit
                trip.isArchived -> send(TripDetailEffect.Message(R.string.trd_edit_archived))
                trip.status == TripStatus.SETTLED -> send(TripDetailEffect.Message(R.string.trd_edit_settled))
                else -> send(TripDetailEffect.OpenEdit)
            }
            TripDetailIntent.OpenMenu -> _state.update { it.copy(isMenuOpen = true) }
            TripDetailIntent.CloseMenu -> _state.update { it.copy(isMenuOpen = false) }
            TripDetailIntent.OpenHistory -> closeMenuAnd(TripDetailEffect.OpenHistory)
            TripDetailIntent.OpenSettings -> closeMenuAnd(TripDetailEffect.OpenSettings)
            TripDetailIntent.OpenSyncStatus -> send(TripDetailEffect.OpenSyncStatus)
            TripDetailIntent.DismissInvite -> _state.update { it.copy(showInvite = false) }
            TripDetailIntent.SendLink -> withLink { url -> trip?.let { send(TripDetailEffect.ShareLink(it.title, url)) } }
            TripDetailIntent.ShowQr -> {
                _state.update { it.copy(showInvite = false) }
                send(TripDetailEffect.OpenQr)
            }
            TripDetailIntent.CopyLink -> withLink { send(TripDetailEffect.CopyLink(it)) }
            TripDetailIntent.DismissCreated -> _state.update { it.copy(showCreatedDialog = false) }
            TripDetailIntent.InviteFromCreated -> {
                _state.update { it.copy(showCreatedDialog = false) }
                share()
            }
            TripDetailIntent.EndTrip -> if (_state.value.isOnline) _state.update { it.copy(showEndConfirm = true) }
            TripDetailIntent.DismissEnd -> _state.update { it.copy(showEndConfirm = false) }
            TripDetailIntent.ConfirmEnd -> confirmEnd()
            TripDetailIntent.PostponeEnd -> _state.update { it.copy(pastEndPostponedOn = it.today) }
        }
    }

    private fun share() {
        val trip = _state.value.trip ?: return
        if (trip.isArchived) {
            send(TripDetailEffect.Message(R.string.inv_archived))
            return
        }
        _state.update { it.copy(showInvite = true) }
        if (_state.value.joinUrl == null && _state.value.isOnline) {
            launchSafely(ErrorMessage(R.string.inv_err_link, code = ErrorCode.SERVER)) {
                val url = memberRepository.getJoinLink(tripId)
                _state.update { it.copy(joinUrl = url) }
            }
        }
    }

    private fun withLink(action: (String) -> Unit) {
        _state.value.joinUrl?.let(action)
    }

    private fun confirmEnd() {
        _state.update { it.copy(showEndConfirm = false, isEnding = true) }
        launchSafely(ErrorMessage(R.string.ext_err_end, code = ErrorCode.SERVER)) {
            try {
                endTrip(tripId)
            } finally {
                _state.update { it.copy(isEnding = false) }
            }
        }
    }

    private fun launchSafely(onError: ErrorMessage? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                when {
                    // The trip changed elsewhere first: the flow already reloaded it (E4 lite).
                    e.code == ErrorCode.INVALID_TRANSITION -> _effects.send(TripDetailEffect.Message(R.string.err_trip_changed_unknown))
                    onError != null -> _effects.send(TripDetailEffect.Error(onError.copy(code = e.code)))
                }
            } catch (_: Exception) {
                onError?.let { _effects.send(TripDetailEffect.Error(it)) }
            }
        }
    }

    private fun closeMenuAnd(effect: TripDetailEffect) {
        _state.update { it.copy(isMenuOpen = false) }
        send(effect)
    }

    private fun send(effect: TripDetailEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
