package com.capybanana.tripbunch.feature.expense.balance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.settlement.domain.ObserveBalanceBreakdownUseCase
import com.capybanana.tripbunch.trip.domain.TripRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn

/** SCR-014: same numbers as the member's row on SCR-010 (both come from ObserveBalanceBreakdown / TripMoney). Read-only. */
internal class BalanceBreakdownViewModel(
    tripId: TripId,
    memberId: MemberId,
    observeBalanceBreakdown: ObserveBalanceBreakdownUseCase,
    tripRepository: TripRepository,
) : ViewModel() {
    val state: StateFlow<BalanceBreakdownUiState> = combine(
        observeBalanceBreakdown(tripId, memberId),
        tripRepository.observeTrip(tripId).filterNotNull(),
    ) { breakdown, trip ->
        BalanceBreakdownUiState(loading = false, notFound = breakdown == null, breakdown = breakdown, timeZone = trip.timeZone)
    }
        .catch { emit(BalanceBreakdownUiState(loading = false, notFound = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), BalanceBreakdownUiState())

    private companion object {
        const val STOP_TIMEOUT = 5_000L
    }
}
