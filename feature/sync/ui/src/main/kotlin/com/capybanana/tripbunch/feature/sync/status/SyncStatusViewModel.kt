package com.capybanana.tripbunch.feature.sync.status

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.sync.DiscardPendingChangeUseCase
import com.capybanana.tripbunch.core.sync.PendingChange
import com.capybanana.tripbunch.core.sync.ResendPendingChangeUseCase
import com.capybanana.tripbunch.core.sync.SyncRepository
import com.capybanana.tripbunch.trip.domain.TripRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** SCR-025: local outbox only, so there is no network error state (§5). */
internal class SyncStatusViewModel(
    syncRepository: SyncRepository,
    tripRepository: TripRepository,
    private val discardPendingChange: DiscardPendingChangeUseCase,
    private val resendPendingChange: ResendPendingChangeUseCase,
    connectivity: Flow<Boolean>,
    focusTripId: String?,
) : ViewModel() {

    private val pendingDiscard = MutableStateFlow<PendingChange?>(null)

    val uiState: StateFlow<SyncStatusUiState> = combine(
        syncRepository.observeTrips(),
        tripRepository.observeTrips(),
        connectivity,
        pendingDiscard,
    ) { syncTrips, trips, online, discard ->
        val byId = trips.associateBy { it.id }
        SyncStatusUiState(
            isLoading = false,
            trips = syncTrips.filter { it.changes.isNotEmpty() }.map { state ->
                val trip = byId[state.tripId]
                SyncTripUi(state, trip?.title, trip?.icon, trip?.color)
            },
            isOnline = online,
            focusTripId = focusTripId,
            confirmDiscard = discard,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), SyncStatusUiState(focusTripId = focusTripId))

    private val effects = Channel<SyncStatusUiEffect>(Channel.BUFFERED)
    val effect = effects.receiveAsFlow()

    fun onIntent(intent: SyncStatusIntent) {
        when (intent) {
            SyncStatusIntent.Back -> effects.trySend(SyncStatusUiEffect.NavigateBack)
            is SyncStatusIntent.Edit -> if (intent.change.resendsInsteadOfEdit) {
                viewModelScope.launch { resendPendingChange(intent.change.opId) }
            } else {
                effects.trySend(SyncStatusUiEffect.OpenEditor(intent.change.tripId.value, intent.change.entity, intent.change.entityId))
            }
            is SyncStatusIntent.RequestDiscard -> pendingDiscard.value = intent.change
            SyncStatusIntent.DismissDiscard -> pendingDiscard.value = null
            SyncStatusIntent.ConfirmDiscard -> discard()
        }
    }

    private fun discard() {
        val change = pendingDiscard.value ?: return
        pendingDiscard.value = null
        viewModelScope.launch {
            try {
                discardPendingChange(change.opId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                effects.send(SyncStatusUiEffect.DiscardFailed((e as? AppException)?.code))
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT = 5_000L
    }
}
