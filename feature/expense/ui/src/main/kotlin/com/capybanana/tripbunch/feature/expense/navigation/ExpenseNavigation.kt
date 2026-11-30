package com.capybanana.tripbunch.feature.expense.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.capybanana.tripbunch.core.sync.SyncRepository
import com.capybanana.tripbunch.expense.domain.DeleteExpenseUseCase
import com.capybanana.tripbunch.expense.domain.ExpenseRepository
import com.capybanana.tripbunch.expense.domain.ObserveExpenseFeedUseCase
import com.capybanana.tripbunch.expense.domain.PreviewSplitUseCase
import com.capybanana.tripbunch.expense.domain.ResolveDefaultFxRateUseCase
import com.capybanana.tripbunch.expense.domain.SaveExpenseUseCase
import com.capybanana.tripbunch.feature.expense.balance.BalanceBreakdownRoute
import com.capybanana.tripbunch.feature.expense.detail.ExpenseDetailRoute
import com.capybanana.tripbunch.feature.expense.form.ExpenseFormRoute
import com.capybanana.tripbunch.feature.expense.stats.ExpenseStatsRoute
import com.capybanana.tripbunch.feature.expense.tab.ExpenseTabRoute
import com.capybanana.tripbunch.itinerary.domain.ObservePlannedBudgetUseCase
import com.capybanana.tripbunch.settlement.domain.BuildExpenseCsvUseCase
import com.capybanana.tripbunch.settlement.domain.GenerateTripReportUseCase
import com.capybanana.tripbunch.settlement.domain.MarkSettlementPaidUseCase
import com.capybanana.tripbunch.settlement.domain.ObserveBalanceBreakdownUseCase
import com.capybanana.tripbunch.settlement.domain.ObserveTripMoneyUseCase
import com.capybanana.tripbunch.settlement.domain.UnmarkSettlementPaidUseCase
import com.capybanana.tripbunch.trip.domain.EndTripUseCase
import com.capybanana.tripbunch.trip.domain.ObserveTripMembersUseCase
import com.capybanana.tripbunch.trip.domain.TripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock
import kotlinx.serialization.Serializable

/** SCR-011. [expenseId] = edit mode; [title]/[amount]/[currency]/[category] prefill "Ghi chi" from planned costs. */
@Serializable
data class ExpenseFormDestination(
    val tripId: String,
    val expenseId: String? = null,
    val transfer: Boolean = false,
    val title: String? = null,
    val amount: Long? = null,
    val currency: String? = null,
    val category: String? = null,
)

/** SCR-012. */
@Serializable
data class ExpenseDetailDestination(val tripId: String, val expenseId: String)

/** SCR-013. */
@Serializable
data class ExpenseStatsDestination(val tripId: String)

/** SCR-014. */
@Serializable
data class BalanceBreakdownDestination(val tripId: String, val memberId: String)

/** Everything the expense screens need, built by hand in :app (ADR-014 §2.4). Routes pick what each ViewModel uses. */
class ExpenseDeps(
    val tripRepository: TripRepository,
    val expenseRepository: ExpenseRepository,
    val syncRepository: SyncRepository,
    val observeTripMembers: ObserveTripMembersUseCase,
    val observeTripMoney: ObserveTripMoneyUseCase,
    val observePlannedBudget: ObservePlannedBudgetUseCase,
    val observeExpenseFeed: ObserveExpenseFeedUseCase,
    val previewSplit: PreviewSplitUseCase,
    val saveExpense: SaveExpenseUseCase,
    val resolveDefaultFxRate: ResolveDefaultFxRateUseCase,
    val deleteExpense: DeleteExpenseUseCase,
    val observeBalanceBreakdown: ObserveBalanceBreakdownUseCase,
    val markSettlementPaid: MarkSettlementPaidUseCase,
    val unmarkSettlementPaid: UnmarkSettlementPaidUseCase,
    val generateTripReport: GenerateTripReportUseCase,
    val buildExpenseCsv: BuildExpenseCsvUseCase,
    val endTrip: EndTripUseCase,
    val connectivity: Flow<Boolean>,
    val clock: Clock,
)

fun NavGraphBuilder.expenseGraph(navController: NavController, deps: ExpenseDeps) {
    composable<ExpenseFormDestination> { entry ->
        ExpenseFormRoute(entry.toRoute(), deps, onClose = { navController.popBackStack() })
    }
    composable<ExpenseDetailDestination> { entry ->
        val destination = entry.toRoute<ExpenseDetailDestination>()
        ExpenseDetailRoute(
            destination = destination,
            deps = deps,
            onBack = { navController.popBackStack() },
            onEdit = { navController.navigate(ExpenseFormDestination(destination.tripId, expenseId = destination.expenseId)) },
        )
    }
    composable<ExpenseStatsDestination> { entry ->
        ExpenseStatsRoute(entry.toRoute(), deps, onBack = { navController.popBackStack() })
    }
    composable<BalanceBreakdownDestination> { entry ->
        val destination = entry.toRoute<BalanceBreakdownDestination>()
        BalanceBreakdownRoute(
            destination = destination,
            deps = deps,
            onBack = { navController.popBackStack() },
            onOpenExpense = { navController.navigate(ExpenseDetailDestination(destination.tripId, it)) },
        )
    }
}

/** Content of the "Chi phí" tab inside SCR-028 (renders its own FAB). */
@Composable
fun ExpenseTab(tripId: String, deps: ExpenseDeps, navController: NavController, onOpenSyncStatus: (tripId: String) -> Unit) {
    ExpenseTabRoute(
        tripId = tripId,
        deps = deps,
        onNavigate = { destination -> navController.navigate(destination) },
        onOpenSyncStatus = { onOpenSyncStatus(tripId) },
    )
}
