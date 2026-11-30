package com.capybanana.tripbunch.feature.trips.qr

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.trip.domain.MemberRepository
import com.capybanana.tripbunch.trip.domain.TripRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

internal class TripQrViewModel(
    tripId: TripId,
    tripRepository: TripRepository,
    memberRepository: MemberRepository,
    clock: Clock,
) : ViewModel() {

    private val _state = MutableStateFlow(TripQrUiState())
    val state: StateFlow<TripQrUiState> = _state.asStateFlow()

    private val _effects = Channel<TripQrUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            val trip = tripRepository.observeTrip(tripId).filterNotNull().first()
            _state.update { it.copy(trip = trip, today = trip.today(clock), joinUrl = trip.joinUrl) }
            if (trip.joinUrl == null) {
                try {
                    val url = memberRepository.getJoinLink(tripId)
                    _state.update { it.copy(joinUrl = url) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    _state.update { it.copy(linkUnavailable = true) }
                }
            }
        }
    }

    fun onIntent(intent: TripQrIntent) {
        val s = _state.value
        val effect = when (intent) {
            TripQrIntent.Share -> s.trip?.let { t -> s.joinUrl?.let { TripQrUiEffect.Share(t.title, it) } }
            TripQrIntent.Close -> TripQrUiEffect.Close
        } ?: return
        viewModelScope.launch { _effects.send(effect) }
    }
}
