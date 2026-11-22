package com.capybanana.tripbunch.feature.trips.settings

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.core.sync.SyncRepository
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.feature.trips.common.ErrorMessage
import com.capybanana.tripbunch.feature.trips.navigation.TripsDeps
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * SCR-022. Every action is online-only (FR-18); the app only hides by cached role, the server re-checks (FR-19).
 * Errors: E3 snackbar + Thử lại, E4 dialogs for INVALID_TRANSITION / FORBIDDEN_ROLE / TRIP_LOCKED / MEMBER_HAS_BALANCE.
 */
internal class TripSettingsViewModel(
    private val tripId: TripId,
    private val deps: TripsDeps,
) : ViewModel() {

    private val _state = MutableStateFlow(TripSettingsUiState())
    val state: StateFlow<TripSettingsUiState> = _state.asStateFlow()

    private val _effects = Channel<TripSettingsEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var loaded = false

    init {
        combine(deps.tripRepository.observeTrip(tripId), deps.tripRepository.observeFxRates(tripId), deps.connectivity) { trip, fx, online ->
            if (trip == null) {
                // Deleted or left (here or elsewhere) after it was shown: back to the list, once.
                if (loaded) {
                    loaded = false
                    _effects.send(TripSettingsEffect.TripGone)
                } else {
                    _state.update { it.copy(isLoading = false, notFound = true) }
                }
                return@combine
            }
            loaded = true
            _state.update { it.copy(isLoading = false, trip = trip, today = trip.today(deps.clock), fxRates = fx, isOnline = online) }
        }.launchIn(viewModelScope)
        deps.observeTripMoney(tripId).onEach { money ->
            _state.update {
                it.copy(
                    myBalance = money.mine?.balance,
                    hasUnsettledBalance = money.balances.any { b -> !b.balance.isZero },
                    transferCandidates = money.members.filter { m -> m.isActive && !m.isMe && !m.isPlaceholder },
                )
            }
        }.launchIn(viewModelScope)
        pendingExpenses(deps.syncRepository).launchIn(viewModelScope)
    }

    private fun pendingExpenses(sync: SyncRepository) = sync.observeTrip(tripId).onEach { s ->
        _state.update { it.copy(pendingExpenseCount = s.changes.count { c -> c.entity == SyncEntity.EXPENSE }) }
    }

    fun onIntent(intent: TripSettingsIntent) {
        val s = _state.value
        val trip = s.trip
        when (intent) {
            TripSettingsIntent.Back -> send(TripSettingsEffect.Back)
            TripSettingsIntent.Edit -> send(TripSettingsEffect.OpenEdit)
            TripSettingsIntent.Start -> act(R.string.tse_err_start, intent = intent) { deps.startTrip(tripId) }
            // FR-03: warn first when my own expenses are still waiting to sync.
            TripSettingsIntent.End -> dialog(SettingsDialog.ConfirmEnd(s.pendingExpenseCount))
            TripSettingsIntent.ConfirmEnd -> act(R.string.ext_err_end, intent = intent) { deps.endTrip(tripId) }
            TripSettingsIntent.Reopen -> act(R.string.tse_err_reopen, intent = intent) { deps.reopenTrip(tripId) }
            TripSettingsIntent.Archive ->
                if (s.hasUnsettledBalance) dialog(SettingsDialog.ConfirmArchive) else onIntent(TripSettingsIntent.ConfirmArchive)
            TripSettingsIntent.ConfirmArchive -> act(R.string.tse_err_archive, intent = intent) { deps.archiveTrip(tripId) }
            TripSettingsIntent.Unarchive -> act(R.string.tse_err_unarchive, intent = intent) { deps.unarchiveTrip(tripId) }
            TripSettingsIntent.Delete -> dialog(SettingsDialog.ConfirmDelete)
            TripSettingsIntent.ConfirmDelete -> act(R.string.tse_err_delete, listOfNotNull(trip?.title), intent) {
                deps.deleteTrip(tripId)
                _effects.send(TripSettingsEffect.TripGone)
            }
            TripSettingsIntent.Leave -> when {
                s.isOwner -> dialog(SettingsDialog.OwnerMustTransfer)
                s.myBalance?.isZero == false -> dialog(SettingsDialog.LeaveBlocked(requireNotNull(s.myBalance)))
                else -> dialog(SettingsDialog.ConfirmLeave)
            }
            TripSettingsIntent.ConfirmLeave -> act(R.string.tse_err_leave, listOfNotNull(trip?.title), intent) {
                deps.leaveTrip(tripId)
                _effects.send(TripSettingsEffect.TripGone)
            }
            TripSettingsIntent.ViewMyBalance -> {
                dialog(null)
                send(TripSettingsEffect.OpenMyBalance)
            }
            TripSettingsIntent.OpenTransfer -> _state.update { it.copy(dialog = null, sheet = SettingsSheet.TransferOwner) }
            is TripSettingsIntent.Transfer -> {
                val name = s.transferCandidates.firstOrNull { it.id == intent.to }?.displayName.orEmpty()
                _state.update { it.copy(sheet = null) }
                act(R.string.tse_err_transfer, listOf(name), intent) { deps.transferOwner(tripId, intent.to) }
            }
            TripSettingsIntent.AddCurrency -> _state.update { it.copy(sheet = SettingsSheet.PickCurrency) }
            is TripSettingsIntent.CurrencyPicked -> openFxEditor(intent.currency)
            is TripSettingsIntent.EditFx -> openFxEditor(intent.currency)
            is TripSettingsIntent.FxTextChanged -> _state.update { st ->
                st.copy(sheet = (st.sheet as? SettingsSheet.FxEditor)?.copy(rateText = intent.text, invalid = false))
            }
            TripSettingsIntent.SaveFx -> saveFx()
            TripSettingsIntent.DismissDialog -> dialog(null)
            TripSettingsIntent.DismissSheet -> _state.update { it.copy(sheet = null) }
        }
    }

    /** Pre-fills the trip rate, else today's reference rate (FR-12, AC-25). */
    private fun openFxEditor(currency: CurrencyCode) {
        val trip = _state.value.trip ?: return
        val current = _state.value.fxRates.firstOrNull { it.currency == currency }
        _state.update { it.copy(sheet = SettingsSheet.FxEditor(currency, current?.rate.orEmpty(), current?.referenceRate)) }
        if (current != null) return
        viewModelScope.launch {
            val reference = (
                try {
                    deps.tripRepository.getFxReference(currency, trip.baseCurrency)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                ) ?: return@launch
            _state.update { st ->
                val editor = st.sheet as? SettingsSheet.FxEditor ?: return@update st
                st.copy(sheet = editor.copy(rateText = editor.rateText.ifEmpty { reference.rate }, reference = reference.rate))
            }
        }
    }

    private fun saveFx() {
        val editor = _state.value.sheet as? SettingsSheet.FxEditor ?: return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            try {
                deps.updateFxRate(tripId, editor.currency, editor.rateText)
                _state.update { it.copy(sheet = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                if (e.code == ErrorCode.VALIDATION_FAILED) {
                    _state.update { it.copy(sheet = editor.copy(invalid = true)) }
                } else {
                    _effects.send(TripSettingsEffect.Error(ErrorMessage(R.string.tse_err_fx_save, listOf(editor.currency.code), e.code), TripSettingsIntent.SaveFx))
                }
            } finally {
                _state.update { it.copy(isBusy = false) }
            }
        }
    }

    private fun act(@StringRes what: Int, args: List<Any> = emptyList(), intent: TripSettingsIntent, block: suspend () -> Unit) {
        if (!_state.value.canAct) return
        _state.update { it.copy(isBusy = true, dialog = null) }
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                handle(e, ErrorMessage(what, args, e.code), intent)
            } catch (_: Exception) {
                _effects.send(TripSettingsEffect.Error(ErrorMessage(what, args, ErrorCode.SERVER), intent))
            } finally {
                _state.update { it.copy(isBusy = false) }
            }
        }
    }

    private suspend fun handle(e: AppException, message: ErrorMessage, intent: TripSettingsIntent) {
        when (e.code) {
            ErrorCode.INVALID_TRANSITION -> dialog(SettingsDialog.TripChanged)
            ErrorCode.FORBIDDEN_ROLE -> dialog(SettingsDialog.NotOwner)
            ErrorCode.TRIP_LOCKED -> if (intent == TripSettingsIntent.Reopen) {
                dialog(SettingsDialog.ReopenArchived)
            } else {
                _effects.send(TripSettingsEffect.Message(R.string.err_trip_locked_body))
            }
            ErrorCode.MEMBER_HAS_BALANCE -> _state.value.myBalance?.let { dialog(SettingsDialog.LeaveBlocked(it)) }
            else -> _effects.send(TripSettingsEffect.Error(message, intent))
        }
    }

    private fun dialog(dialog: SettingsDialog?) = _state.update { it.copy(dialog = dialog) }

    private fun send(effect: TripSettingsEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
