package com.capybanana.tripbunch.feature.expense.tab

import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.expense.domain.ExpensePermissions
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.SettlementId
import com.capybanana.tripbunch.expense.domain.ExpenseFilter
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.designsystem.text.UiText
import com.capybanana.tripbunch.itinerary.domain.BudgetLine
import com.capybanana.tripbunch.itinerary.domain.PlannedBudget
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.settlement.domain.CsvLabels
import com.capybanana.tripbunch.settlement.domain.TripMoney
import com.capybanana.tripbunch.settlement.domain.model.PlanRow
import kotlinx.datetime.LocalDate

/** One "Mọi khoản chi" day group. */
internal data class FeedDay(val date: LocalDate, val expenses: List<Expense>)

/** SCR-010 single source of state. */
internal data class ExpenseTabUiState(
    val loading: Boolean = true,
    val error: Boolean = false,
    val money: TripMoney? = null,
    val budget: PlannedBudget? = null,
    /** Expenses after filters, newest first, grouped by day in the trip time zone. */
    val feedDays: List<FeedDay> = emptyList(),
    val filter: ExpenseFilter = ExpenseFilter(),
    val isOnline: Boolean = true,
    /** Head of this trip's outbox was rejected (FR-SYNC-03). */
    val syncPaused: Boolean = false,
    val rejectedCount: Int = 0,
    /** Expense changes still in this trip's outbox (end-trip warning). */
    val unsyncedExpenses: Int = 0,
    val today: LocalDate? = null,
    val pastEndSnoozed: Boolean = false,
    val endingTrip: Boolean = false,
    val busySettlements: Set<SettlementId> = emptySet(),
) {
    private val trip get() = money?.trip

    val isEmpty: Boolean get() = money?.hasActivity == false

    val canAddExpense: Boolean get() = trip?.let { ExpensePermissions.of(it).canAddExpense } == true
    val canEndTrip: Boolean get() = trip?.canEnd == true

    /** "Khoản dự kiến" opens on today while the trip is ongoing. */
    val budgetOpenDate: LocalDate? get() = today?.takeIf { trip?.status == TripStatus.ONGOING }

    val showPastEndPrompt: Boolean
        get() = canEndTrip && !pastEndSnoozed && today != null && trip?.isPastEndDate(today) == true
}

internal sealed interface ExpenseTabIntent {
    data object Retry : ExpenseTabIntent
    data object EndTrip : ExpenseTabIntent
    data object SnoozePastEnd : ExpenseTabIntent

    /** Tap on a control disabled for lack of network (E2): repeat the reason in a snackbar for screen readers. */
    data class ExplainOffline(val reason: UiText) : ExpenseTabIntent
    data class FilterCategory(val category: Category?) : ExpenseTabIntent
    data class FilterPayer(val memberId: MemberId?) : ExpenseTabIntent
    data object ToggleInvolvesMe : ExpenseTabIntent
    data object ClearFilters : ExpenseTabIntent
    data class MarkPaid(val row: PlanRow) : ExpenseTabIntent
    data class Unmark(val row: PlanRow) : ExpenseTabIntent
    data class ExportCsv(val labels: CsvLabels, val fileName: String) : ExpenseTabIntent

    // Navigation, handled by the entry point.
    data object AddExpense : ExpenseTabIntent
    data class OpenExpense(val expense: Expense) : ExpenseTabIntent
    data class OpenBalance(val memberId: MemberId) : ExpenseTabIntent
    data object OpenStats : ExpenseTabIntent
    data object OpenSyncStatus : ExpenseTabIntent

    /** Entry builds the localised CSV labels, then sends [ExportCsv]. */
    data object RequestCsv : ExpenseTabIntent
    data class RecordPlanned(val place: Place, val line: BudgetLine) : ExpenseTabIntent
}

internal sealed interface ExpenseTabUiEffect {
    /** Info bar; with [retry] an E3 bar with "Thử lại" (CSV write failure). */
    data class ShowMessage(val text: UiText, val retry: ExpenseTabIntent? = null) : ExpenseTabUiEffect

    /** E3 with "Thử lại". */
    data class ShowError(val what: UiText, val code: ErrorCode, val retry: ExpenseTabIntent) : ExpenseTabUiEffect

    /** E4 "Chuyến đi vừa được cập nhật" (409 INVALID_TRANSITION): rule snackbar, no action, 10 s. */
    data object TripChanged : ExpenseTabUiEffect
    data class ShareCsv(val fileName: String, val content: String, val unsyncedCount: Int) : ExpenseTabUiEffect
}
