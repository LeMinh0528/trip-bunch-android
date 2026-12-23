package com.capybanana.tripbunch.feature.trips.settings

import com.capybanana.tripbunch.designsystem.text.e3
import com.capybanana.tripbunch.designsystem.text.UiText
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
import com.capybanana.tripbunch.feature.trips.common.tripChangedText
import com.capybanana.tripbunch.settlement.domain.ObserveTripMoneyUseCase
import com.capybanana.tripbunch.trip.domain.ArchiveTripUseCase
import com.capybanana.tripbunch.trip.domain.DeleteTripUseCase
import com.capybanana.tripbunch.trip.domain.EndTripUseCase
import com.capybanana.tripbunch.trip.domain.LeaveTripUseCase
import com.capybanana.tripbunch.trip.domain.ReopenTripUseCase
import com.capybanana.tripbunch.trip.domain.SetTripChatUseCase
import com.capybanana.tripbunch.trip.domain.StartTripUseCase
import com.capybanana.tripbunch.trip.domain.TransferOwnerUseCase
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.UnarchiveTripUseCase
import com.capybanana.tripbunch.trip.domain.UpdateFxRateUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock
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
    private val tripRepository: TripRepository,
    syncRepository: SyncRepository,
    observeTripMoney: ObserveTripMoneyUseCase,
    private val startTrip: StartTripUseCase,
    private val endTrip: EndTripUseCase,
    private val reopenTrip: ReopenTripUseCase,
    private val archiveTrip: ArchiveTripUseCase,
    private val unarchiveTrip: UnarchiveTripUseCase,
    private val deleteTrip: DeleteTripUseCase,
    private val leaveTrip: LeaveTripUseCase,
    private val transferOwner: TransferOwnerUseCase,
    private val updateFxRate: UpdateFxRateUseCase,
    private val setTripChat: SetTripChatUseCase,
    connectivity: Flow<Boolean>,
    private val clock: Clock,
) : ViewModel() {

    private val _state = MutableStateFlow(TripSettingsUiState())
    val state: StateFlow<TripSettingsUiState> = _state.asStateFlow()

    private val _effects = Channel<TripSettingsUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var loaded = false

    init {
        combine(tripRepository.observeTrip(tripId), tripRepository.observeFxRates(tripId), connectivity) { trip, fx, online ->
            if (trip == null) {
                // Deleted or left (here or elsewhere) after it was shown: back to the list, once.
                if (loaded) {
                    loaded = false
                    _effects.send(TripSettingsUiEffect.TripGone)
                } else {
                    _state.update { it.copy(isLoading = false, notFound = true) }
                }
                return@combine
            }
            loaded = true
            _state.update {
                // The switch keeps the value being sent until the trip row has it (no flicker back).
                val pending = it.pendingChat?.takeIf { p -> p != trip.chatEnabled }
                it.copy(isLoading = false, trip = trip, today = trip.today(clock), fxRates = fx, isOnline = online, pendingChat = pending)
            }
        }.launchIn(viewModelScope)
        observeTripMoney(tripId).onEach { money ->
            _state.update {
                it.copy(
                    myBalance = money.mine?.balance,
                    hasUnsettledBalance = money.balances.any { b -> !b.balance.isZero },
                    transferCandidates = money.members.filter { m -> m.isActive && !m.isMe && !m.isPlaceholder },
                )
            }
        }.launchIn(viewModelScope)
        pendingExpenses(syncRepository).launchIn(viewModelScope)
    }

    private fun pendingExpenses(sync: SyncRepository) = sync.observeTrip(tripId).onEach { s ->
        _state.update { it.copy(pendingExpenseCount = s.changes.count { c -> c.entity == SyncEntity.EXPENSE }) }
    }

    fun onIntent(intent: TripSettingsIntent) {
        val s = _state.value
        val trip = s.trip
        when (intent) {
            TripSettingsIntent.Back -> send(TripSettingsUiEffect.Back)
            TripSettingsIntent.Edit -> send(TripSettingsUiEffect.OpenEdit)
            TripSettingsIntent.Start -> act(R.string.tse_err_start, intent = intent) { startTrip(tripId) }
            // FR-03: warn first when my own expenses are still waiting to sync.
            TripSettingsIntent.End -> dialog(SettingsDialog.ConfirmEnd(s.pendingExpenseCount))
            TripSettingsIntent.ConfirmEnd -> act(R.string.ext_err_end, intent = intent) { endTrip(tripId) }
            TripSettingsIntent.Reopen -> act(R.string.tse_err_reopen, intent = intent) { reopenTrip(tripId) }
            TripSettingsIntent.Archive -> dialog(SettingsDialog.ConfirmArchive(s.hasUnsettledBalance, trip?.chatEnabled == true))
            TripSettingsIntent.ConfirmArchive -> act(R.string.tse_err_archive, intent = intent) { archiveTrip(tripId) }
            TripSettingsIntent.Unarchive -> act(R.string.tse_err_unarchive, intent = intent) { unarchiveTrip(tripId) }
            // Online only, no confirmation (TSE-14); failure → the switch shows the trip's value again.
            is TripSettingsIntent.SetChat -> act(R.string.tse_err_chat_toggle, intent = intent) {
                _state.update { it.copy(pendingChat = intent.enabled) }
                try {
                    setTripChat(tripId, intent.enabled)
                } catch (e: Exception) {
                    _state.update { it.copy(pendingChat = null) }
                    throw e
                }
            }
            TripSettingsIntent.Delete -> dialog(SettingsDialog.ConfirmDelete)
            TripSettingsIntent.ConfirmDelete -> act(R.string.tse_err_delete, listOfNotNull(trip?.title), intent) {
                deleteTrip(tripId)
                _effects.send(TripSettingsUiEffect.TripGone)
            }
            TripSettingsIntent.Leave -> when {
                s.isOwner -> send(TripSettingsUiEffect.Rule(SettingsRule.OwnerMustTransfer))
                s.myBalance?.isZero == false -> send(TripSettingsUiEffect.Rule(SettingsRule.LeaveBlocked(requireNotNull(s.myBalance))))
                else -> dialog(SettingsDialog.ConfirmLeave)
            }
            TripSettingsIntent.ConfirmLeave -> act(R.string.tse_err_leave, listOfNotNull(trip?.title), intent) {
                leaveTrip(tripId)
                _effects.send(TripSettingsUiEffect.TripGone)
            }
            TripSettingsIntent.ViewMyBalance -> send(TripSettingsUiEffect.OpenMyBalance)
            TripSettingsIntent.OpenTransfer -> _state.update { it.copy(sheet = SettingsSheet.TransferOwner) }
            is TripSettingsIntent.Transfer -> {
                val name = s.transferCandidates.firstOrNull { it.id == intent.to }?.displayName.orEmpty()
                _state.update { it.copy(sheet = null) }
                act(R.string.tse_err_transfer, listOf(name), intent) { transferOwner(tripId, intent.to) }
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
                    tripRepository.getFxReference(currency, trip.baseCurrency)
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
                updateFxRate(tripId, editor.currency, editor.rateText)
                _state.update { it.copy(sheet = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                if (e.code == ErrorCode.VALIDATION_FAILED) {
                    _state.update { it.copy(sheet = editor.copy(invalid = true)) }
                } else {
                    _effects.send(TripSettingsUiEffect.Error(e3(UiText(R.string.tse_err_fx_save, listOf(editor.currency.code)), e.code), TripSettingsIntent.SaveFx))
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
                handle(e, e3(UiText(what, args), e.code), intent)
            } catch (_: Exception) {
                _effects.send(TripSettingsUiEffect.Error(e3(UiText(what, args), ErrorCode.SERVER), intent))
            } finally {
                _state.update { it.copy(isBusy = false) }
            }
        }
    }

    private suspend fun handle(e: AppException, message: UiText, intent: TripSettingsIntent) {
        when (e.code) {
            ErrorCode.INVALID_TRANSITION -> _effects.send(TripSettingsUiEffect.Rule(SettingsRule.TripChanged(e.tripChangedText(_state.value.trip?.status))))
            ErrorCode.FORBIDDEN_ROLE -> _effects.send(TripSettingsUiEffect.Rule(SettingsRule.NotOwner))
            ErrorCode.TRIP_LOCKED -> if (intent == TripSettingsIntent.Reopen) {
                _effects.send(TripSettingsUiEffect.Rule(SettingsRule.ReopenArchived))
            } else {
                _effects.send(TripSettingsUiEffect.Message(R.string.err_trip_locked_body))
            }
            ErrorCode.MEMBER_HAS_BALANCE -> _state.value.myBalance?.let { _effects.send(TripSettingsUiEffect.Rule(SettingsRule.LeaveBlocked(it))) }
            else -> _effects.send(TripSettingsUiEffect.Error(message, intent))
        }
    }

    private fun dialog(dialog: SettingsDialog?) = _state.update { it.copy(dialog = dialog) }

    private fun send(effect: TripSettingsUiEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
