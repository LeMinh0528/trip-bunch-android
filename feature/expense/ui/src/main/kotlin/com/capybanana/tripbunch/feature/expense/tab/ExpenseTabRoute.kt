package com.capybanana.tripbunch.feature.expense.tab

import com.capybanana.tripbunch.core.model.TripId
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BalanceCard
import com.capybanana.tripbunch.designsystem.component.CategoryPickerSheet
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.IconTileTone
import com.capybanana.tripbunch.designsystem.component.ErrorState
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.TripExtendedFab
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripSnackbarKind
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.component.showTripMessage
import com.capybanana.tripbunch.designsystem.component.spacedByCentringLast
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.feature.expense.common.SEP
import com.capybanana.tripbunch.feature.expense.common.csvLabels
import com.capybanana.tripbunch.designsystem.text.e3
import com.capybanana.tripbunch.feature.expense.common.shareCsv
import com.capybanana.tripbunch.feature.expense.navigation.BalanceBreakdownDestination
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDeps
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDetailDestination
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseFormDestination
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseStatsDestination
import com.capybanana.tripbunch.feature.expense.tab.components.PayerFilterSheet
import com.capybanana.tripbunch.feature.expense.tab.components.PlannedBudgetCard
import com.capybanana.tripbunch.feature.expense.tab.components.PlannedBudgetSheet
import com.capybanana.tripbunch.feature.expense.tab.components.SummaryCard
import com.capybanana.tripbunch.feature.expense.tab.components.expenseSections
import com.capybanana.tripbunch.feature.expense.tab.components.headerCards
import kotlinx.coroutines.launch

@Composable
internal fun ExpenseTabRoute(tripId: String, deps: ExpenseDeps, onNavigate: (Any) -> Unit, onOpenSyncStatus: () -> Unit) {
    val viewModel = viewModel(key = "expense-tab-$tripId") {
        ExpenseTabViewModel(
            TripId(tripId), deps.observeTripMoney, deps.observePlannedBudget, deps.observeExpenseFeed, deps.syncRepository,
            deps.endTrip, deps.markSettlementPaid, deps.unmarkSettlementPaid, deps.buildExpenseCsv, deps.connectivity, deps.clock,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val locale = appLocale()
    val retryLabel = stringResource(R.string.action_retry)

    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is ExpenseTabUiEffect.ShowMessage -> launch {
                    if (snackbar.showActionMessage(effect.text.resolve(context, locale), effect.retry?.let { retryLabel })) effect.retry?.let(viewModel::onIntent)
                }
                is ExpenseTabUiEffect.ShowError -> launch {
                    if (snackbar.showActionMessage(e3(effect.what, effect.code).resolve(context, locale), retryLabel)) {
                        viewModel.onIntent(effect.retry)
                    }
                }
                ExpenseTabUiEffect.TripChanged -> launch {
                    snackbar.showTripMessage(
                        context.getString(R.string.err_trip_changed_unknown),
                        TripSnackbarKind.Rule,
                        title = context.getString(R.string.err_trip_changed_title),
                        icon = TripIcons.Sync,
                    )
                }
                is ExpenseTabUiEffect.ShareCsv -> {
                    if (effect.unsyncedCount > 0) {
                        launch { snackbar.showActionMessage(context.resources.getQuantityString(R.plurals.csv_info_unsynced, effect.unsyncedCount, effect.unsyncedCount)) }
                    }
                    context.shareCsv(effect.fileName, effect.content)
                }
            }
        }
    }

    ExpenseTabScreen(state, snackbar) { intent ->
        when (intent) {
            ExpenseTabIntent.AddExpense -> onNavigate(ExpenseFormDestination(tripId))
            is ExpenseTabIntent.OpenExpense ->
                if (intent.expense.syncStatus == SyncStatus.REJECTED) onOpenSyncStatus() else onNavigate(ExpenseDetailDestination(tripId, intent.expense.id.value))
            is ExpenseTabIntent.OpenBalance -> onNavigate(BalanceBreakdownDestination(tripId, intent.memberId.value))
            ExpenseTabIntent.OpenStats -> onNavigate(ExpenseStatsDestination(tripId))
            ExpenseTabIntent.OpenSyncStatus -> onOpenSyncStatus()
            is ExpenseTabIntent.RecordPlanned -> {
                val label = intent.line.cost.label
                onNavigate(
                    ExpenseFormDestination(
                        tripId = tripId,
                        title = if (label == null) intent.place.name else intent.place.name + SEP + label,
                        amount = intent.line.lineTotal.amount,
                        currency = intent.line.lineTotal.currency.code,
                        category = intent.place.category.key,
                    ),
                )
            }
            ExpenseTabIntent.RequestCsv -> state.money?.trip?.let { trip ->
                val date = state.today?.let { TripDateFormat.fullDate(it, locale) }.orEmpty().replace('/', '-')
                val fileName = context.getString(R.string.csv_file_name, trip.title, date)
                viewModel.onIntent(ExpenseTabIntent.ExportCsv(context.csvLabels(trip.baseCurrency), fileName))
            }
            else -> viewModel.onIntent(intent)
        }
    }
}

@Composable
internal fun ExpenseTabScreen(state: ExpenseTabUiState, snackbar: SnackbarHostState, onIntent: (ExpenseTabIntent) -> Unit) {
    var budgetSheet by rememberSaveable { mutableStateOf(false) }
    var categorySheet by rememberSaveable { mutableStateOf(false) }
    var payerSheet by rememberSaveable { mutableStateOf(false) }
    var confirmEnd by rememberSaveable { mutableStateOf(false) }
    val money = state.money

    Box(Modifier.fillMaxSize()) {
        when {
            state.loading -> LoadingState()
            state.error || money == null -> ErrorState(
                title = stringResource(R.string.err_local_read_failed_title),
                body = stringResource(R.string.err_local_read_failed_body),
                onRetry = { onIntent(ExpenseTabIntent.Retry) },
            )
            // No expenses: no FAB (the empty state has the button), and the empty state sits centred under the cards.
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = TripTheme.spacing.lg,
                    end = TripTheme.spacing.lg,
                    top = TripTheme.spacing.lg,
                    bottom = if (state.isEmpty) TripTheme.spacing.lg else FAB_SPACE,
                ),
                verticalArrangement = if (state.isEmpty) spacedByCentringLast(TripTheme.spacing.sm) else Arrangement.spacedBy(TripTheme.spacing.sm),
            ) {
                headerCards(state, onIntent, onEnd = { confirmEnd = true })
                item(key = "summary") { SummaryCard(money.summary, showDetails = !state.isEmpty) }
                state.budget?.let { budget ->
                    item(key = "budget") { PlannedBudgetCard(budget, money.summary.totalSpent, onClick = { budgetSheet = true }) }
                }
                if (!state.isEmpty) {
                    money.mine?.let { mine ->
                        item(key = "my-balance") {
                            BalanceCard(
                                label = stringResource(
                                    when {
                                        mine.balance.isPositive -> R.string.ext_my_balance_owed_caption
                                        mine.balance.isNegative -> R.string.ext_my_balance_owe_caption
                                        else -> R.string.ext_my_balance_even
                                    },
                                ),
                                balance = mine.balance,
                                onClick = { onIntent(ExpenseTabIntent.OpenBalance(mine.member.id)) },
                                hint = stringResource(R.string.ext_my_balance_hint),
                            )
                        }
                    }
                }
                expenseSections(
                    state = state,
                    onIntent = onIntent,
                    onCategoryFilter = { categorySheet = true },
                    onPayerFilter = { payerSheet = true },
                )
            }
        }
        if (state.canAddExpense && !state.isEmpty) {
            TripExtendedFab(
                text = stringResource(R.string.ext_fab_add),
                icon = TripIcons.Plus,
                onClick = { onIntent(ExpenseTabIntent.AddExpense) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(TripTheme.spacing.lg),
                collapsed = snackbar.currentSnackbarData != null,
            )
        }
        TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    if (budgetSheet && money != null && state.budget != null) {
        PlannedBudgetSheet(
            budget = state.budget,
            canRecord = state.canAddExpense,
            openDate = state.budgetOpenDate,
            onRecord = { place, line ->
                budgetSheet = false
                onIntent(ExpenseTabIntent.RecordPlanned(place, line))
            },
            onDismiss = { budgetSheet = false },
        )
    }
    if (categorySheet) {
        CategoryPickerSheet(
            selected = state.filter.category,
            allowAll = true,
            onSelect = {
                categorySheet = false
                onIntent(ExpenseTabIntent.FilterCategory(it))
            },
            onDismiss = { categorySheet = false },
        )
    }
    if (payerSheet && money != null) {
        PayerFilterSheet(money.members, state.filter.payer, onSelect = {
            payerSheet = false
            onIntent(ExpenseTabIntent.FilterPayer(it))
        }, onDismiss = { payerSheet = false })
    }
    if (confirmEnd) {
        // Unsynced expenses would be left out of the settlement: say so (FR-TRIP-06).
        val unsynced = state.unsyncedExpenses.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.ext_end_confirm_unsynced, it, it) }
        ConfirmDialog(
            title = stringResource(R.string.ext_end_confirm_title),
            text = listOfNotNull(stringResource(R.string.ext_end_confirm_body), unsynced).joinToString("\n\n"),
            confirmText = stringResource(R.string.ext_end_confirm),
            icon = TripIcons.Flag,
            iconTone = IconTileTone.Neutral, // wireframe `.dic.brand`
            onConfirm = {
                confirmEnd = false
                onIntent(ExpenseTabIntent.EndTrip)
            },
            onDismiss = { confirmEnd = false },
        )
    }
}

private val FAB_SPACE = 96.dp

@TripPreviews
@Composable
private fun ExpenseTabOngoingPreview() = TripPreview {
    ExpenseTabScreen(
        ExpenseTabUiState(loading = false, money = PreviewData.money(), budget = PreviewData.budget, feedDays = listOf(FeedDay(PreviewData.today, PreviewData.expenses)), today = PreviewData.today),
        SnackbarHostState(),
    ) {}
}

@TripPreviews
@Composable
private fun ExpenseTabSettlingOfflinePreview() = TripPreview {
    ExpenseTabScreen(
        ExpenseTabUiState(
            loading = false, money = PreviewData.money(TripStatus.SETTLING, owner = false), feedDays = listOf(FeedDay(PreviewData.today, PreviewData.expenses)),
            isOnline = false, syncPaused = true, rejectedCount = 1, today = PreviewData.today,
        ),
        SnackbarHostState(),
    ) {}
}

@TripPreviews
@Composable
private fun ExpenseTabEmptyPreview() = TripPreview {
    ExpenseTabScreen(ExpenseTabUiState(loading = false, money = PreviewData.money(empty = true), today = PreviewData.today), SnackbarHostState()) {}
}

@TripPreviews
@Composable
private fun ExpenseTabLoadingPreview() = TripPreview {
    ExpenseTabScreen(ExpenseTabUiState(), SnackbarHostState()) {}
}

@TripPreviews
@Composable
private fun ExpenseTabErrorPreview() = TripPreview {
    ExpenseTabScreen(ExpenseTabUiState(loading = false, error = true), SnackbarHostState()) {}
}
