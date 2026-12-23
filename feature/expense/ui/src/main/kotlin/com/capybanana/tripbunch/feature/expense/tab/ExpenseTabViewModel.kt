package com.capybanana.tripbunch.feature.expense.tab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.SettlementId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.expense.domain.ExpenseFilter
import com.capybanana.tripbunch.designsystem.text.UiText
import com.capybanana.tripbunch.core.model.asAppException
import com.capybanana.tripbunch.core.sync.SyncRepository
import com.capybanana.tripbunch.expense.domain.ObserveExpenseFeedUseCase
import com.capybanana.tripbunch.itinerary.domain.ObservePlannedBudgetUseCase
import com.capybanana.tripbunch.settlement.domain.BuildExpenseCsvUseCase
import com.capybanana.tripbunch.settlement.domain.MarkSettlementPaidUseCase
import com.capybanana.tripbunch.settlement.domain.ObserveTripMoneyUseCase
import com.capybanana.tripbunch.settlement.domain.UnmarkSettlementPaidUseCase
import com.capybanana.tripbunch.trip.domain.EndTripUseCase
import kotlinx.datetime.Clock
import com.capybanana.tripbunch.settlement.domain.model.PlanRow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
internal class ExpenseTabViewModel(
    private val tripId: TripId,
    private val observeTripMoney: ObserveTripMoneyUseCase,
    private val observePlannedBudget: ObservePlannedBudgetUseCase,
    private val observeExpenseFeed: ObserveExpenseFeedUseCase,
    private val syncRepository: SyncRepository,
    private val endTrip: EndTripUseCase,
    private val markSettlementPaid: MarkSettlementPaidUseCase,
    private val unmarkSettlementPaid: UnmarkSettlementPaidUseCase,
    private val buildExpenseCsv: BuildExpenseCsvUseCase,
    private val connectivity: Flow<Boolean>,
    private val clock: Clock,
) : ViewModel() {

    /** Screen-local choices; ponytail: "Để sau" snooze lives in memory, persist per trip if users complain. */
    private data class Local(
        val filter: ExpenseFilter = ExpenseFilter(),
        val snoozedOn: LocalDate? = null,
        val ending: Boolean = false,
        val busy: Set<SettlementId> = emptySet(),
    )

    private val local = MutableStateFlow(Local())
    private val retry = MutableStateFlow(0)
    private val effects = Channel<ExpenseTabUiEffect>(Channel.BUFFERED)
    val effect: Flow<ExpenseTabUiEffect> = effects.receiveAsFlow()

    val state: StateFlow<ExpenseTabUiState> = retry.flatMapLatest { observe() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), ExpenseTabUiState())

    private fun observe(): Flow<ExpenseTabUiState> {
        val feed = local.map { it.filter }.distinctUntilChanged().flatMapLatest { f -> observeExpenseFeed(tripId, f) }
        val data = combine(
            observeTripMoney(tripId),
            observePlannedBudget(tripId),
            feed,
            syncRepository.observeTrip(tripId),
        ) { money, budget, items, sync ->
            ExpenseTabUiState(
                loading = false,
                money = money,
                budget = budget.takeIf { it.lineCount > 0 },
                feedDays = items.groupBy { it.spentAt.toLocalDateTime(money.trip.timeZone).date }.map { (date, e) -> FeedDay(date, e) },
                syncPaused = sync.isPaused,
                rejectedCount = sync.rejected.count { it.entity == SyncEntity.EXPENSE },
                unsyncedExpenses = sync.changes.count { it.entity == SyncEntity.EXPENSE },
                today = money.trip.today(clock),
            )
        }
        return combine(data, connectivity, local) { s, online, l ->
            s.copy(
                filter = l.filter,
                isOnline = online,
                pastEndSnoozed = l.snoozedOn != null && l.snoozedOn == s.today,
                endingTrip = l.ending,
                busySettlements = l.busy,
            )
        }.catch { e ->
            emit(ExpenseTabUiState(loading = false, error = true))
        }
    }

    fun onIntent(intent: ExpenseTabIntent) {
        when (intent) {
            ExpenseTabIntent.Retry -> retry.update { it + 1 }
            ExpenseTabIntent.EndTrip -> end()
            ExpenseTabIntent.SnoozePastEnd -> local.update { it.copy(snoozedOn = state.value.today) }
            is ExpenseTabIntent.ExplainOffline -> send(ExpenseTabUiEffect.ShowMessage(intent.reason))
            is ExpenseTabIntent.FilterCategory -> local.update { it.copy(filter = it.filter.copy(category = intent.category)) }
            is ExpenseTabIntent.FilterPayer -> local.update { it.copy(filter = it.filter.copy(payer = intent.memberId)) }
            ExpenseTabIntent.ToggleInvolvesMe -> local.update { it.copy(filter = it.filter.copy(involvesMe = !it.filter.involvesMe)) }
            ExpenseTabIntent.ClearFilters -> local.update { it.copy(filter = ExpenseFilter()) }
            is ExpenseTabIntent.MarkPaid -> settle(intent.row, paid = true)
            is ExpenseTabIntent.Unmark -> settle(intent.row, paid = false)
            is ExpenseTabIntent.ExportCsv -> exportCsv(intent)
            // Navigation intents never reach the ViewModel.
            ExpenseTabIntent.AddExpense, is ExpenseTabIntent.OpenExpense, is ExpenseTabIntent.OpenBalance,
            ExpenseTabIntent.OpenStats, ExpenseTabIntent.OpenSyncStatus, is ExpenseTabIntent.RecordPlanned, ExpenseTabIntent.RequestCsv,
            -> Unit
        }
    }

    private fun end() {
        if (local.value.ending) return
        viewModelScope.launch {
            local.update { it.copy(ending = true) }
            try {
                endTrip(tripId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                when (val code = e.asAppException().code) {
                    ErrorCode.INVALID_TRANSITION -> send(ExpenseTabUiEffect.TripChanged)
                    else -> send(ExpenseTabUiEffect.ShowError(UiText(R.string.ext_err_end), code, ExpenseTabIntent.EndTrip))
                }
            } finally {
                local.update { it.copy(ending = false) }
            }
        }
    }

    private fun settle(row: PlanRow, paid: Boolean) {
        val id = requireNotNull(row.settlementId) { "official plan rows always have an id" }
        if (id in local.value.busy) return
        viewModelScope.launch {
            local.update { it.copy(busy = it.busy + id) }
            try {
                if (paid) markSettlementPaid(id) else unmarkSettlementPaid(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val code = e.asAppException().code
                if (code == ErrorCode.INVALID_TRANSITION) {
                    send(ExpenseTabUiEffect.TripChanged)
                } else {
                    val what = UiText(if (paid) R.string.ext_err_mark_paid else R.string.ext_err_unmark, listOf(row.amount, row.to.displayName))
                    send(ExpenseTabUiEffect.ShowError(what, code, if (paid) ExpenseTabIntent.MarkPaid(row) else ExpenseTabIntent.Unmark(row)))
                }
            } finally {
                local.update { it.copy(busy = it.busy - id) }
            }
        }
    }

    private fun exportCsv(intent: ExpenseTabIntent.ExportCsv) {
        viewModelScope.launch {
            try {
                val csv = buildExpenseCsv(tripId, intent.labels)
                send(ExpenseTabUiEffect.ShareCsv(intent.fileName, csv.content, csv.unsyncedCount))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                send(ExpenseTabUiEffect.ShowMessage(UiText(R.string.csv_err_write), retry = intent))
            }
        }
    }

    private fun send(effect: ExpenseTabUiEffect) {
        viewModelScope.launch { effects.send(effect) }
    }

    private companion object {
        const val STOP_TIMEOUT = 5_000L
    }
}
