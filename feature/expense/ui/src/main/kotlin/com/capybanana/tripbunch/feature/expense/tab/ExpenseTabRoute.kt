package com.capybanana.tripbunch.feature.expense.tab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripDialog
import com.capybanana.tripbunch.designsystem.component.TripExtendedFab
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.feature.expense.common.SEP
import com.capybanana.tripbunch.feature.expense.common.csvLabels
import com.capybanana.tripbunch.feature.expense.common.e3Message
import com.capybanana.tripbunch.feature.expense.common.shareCsv
import com.capybanana.tripbunch.feature.expense.navigation.BalanceBreakdownRoute
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDeps
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDetailRoute
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseFormRoute
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseStatsRoute
import com.capybanana.tripbunch.feature.expense.tab.components.PayerFilterSheet
import com.capybanana.tripbunch.feature.expense.tab.components.PlannedBudgetCard
import com.capybanana.tripbunch.feature.expense.tab.components.PlannedBudgetSheet
import com.capybanana.tripbunch.feature.expense.tab.components.SummaryCard
import com.capybanana.tripbunch.feature.expense.tab.components.expenseSections
import com.capybanana.tripbunch.feature.expense.tab.components.headerCards
import kotlinx.coroutines.launch
import com.capybanana.tripbunch.designsystem.component.DialogArt

@Composable
internal fun ExpenseTabEntry(tripId: String, deps: ExpenseDeps, onNavigate: (Any) -> Unit, onOpenSyncStatus: () -> Unit) {
    val viewModel = viewModel(key = "expense-tab-$tripId") { ExpenseTabViewModel(tripId, deps) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val locale = appLocale()
    val retryLabel = stringResource(R.string.action_retry)
    var tripChanged by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is ExpenseTabUiEffect.ShowMessage -> launch { snackbar.showActionMessage(effect.text.resolve(context, locale)) }
                is ExpenseTabUiEffect.ShowError -> launch {
                    if (snackbar.showActionMessage(e3Message(context, locale, effect.what, effect.code), retryLabel)) {
                        viewModel.onIntent(effect.retry)
                    }
                }
                ExpenseTabUiEffect.TripChanged -> tripChanged = true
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
            ExpenseTabIntent.AddExpense -> onNavigate(ExpenseFormRoute(tripId))
            is ExpenseTabIntent.OpenExpense ->
                if (intent.expense.syncStatus == SyncStatus.REJECTED) onOpenSyncStatus() else onNavigate(ExpenseDetailRoute(tripId, intent.expense.id.value))
            is ExpenseTabIntent.OpenBalance -> onNavigate(BalanceBreakdownRoute(tripId, intent.memberId.value))
            ExpenseTabIntent.OpenStats -> onNavigate(ExpenseStatsRoute(tripId))
            ExpenseTabIntent.OpenSyncStatus -> onOpenSyncStatus()
            is ExpenseTabIntent.RecordPlanned -> {
                val label = intent.line.cost.label
                onNavigate(
                    ExpenseFormRoute(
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

    if (tripChanged) {
        TripDialog(
            title = stringResource(R.string.err_trip_changed_title),
            text = stringResource(R.string.err_trip_changed_unknown),
            art = DialogArt.TripChanged,
            onDismiss = { tripChanged = false },
            confirm = StateAction(stringResource(R.string.action_ok), { tripChanged = false }),
        )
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
            else -> LazyColumn(
                contentPadding = PaddingValues(start = TripTheme.spacing.lg, end = TripTheme.spacing.lg, top = TripTheme.spacing.lg, bottom = FAB_SPACE),
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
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
            )
        }
        TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    if (budgetSheet && money != null && state.budget != null) {
        PlannedBudgetSheet(
            budget = state.budget,
            memberCount = money.members.count { it.isActive },
            canRecord = state.canAddExpense,
            openDate = state.today?.takeIf { money.trip.status == TripStatus.ONGOING },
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
        ExpenseTabUiState(loading = false, money = PreviewData.money(), budget = PreviewData.budget, feed = PreviewData.expenses, today = PreviewData.today),
        SnackbarHostState(),
    ) {}
}

@TripPreviews
@Composable
private fun ExpenseTabSettlingOfflinePreview() = TripPreview {
    ExpenseTabScreen(
        ExpenseTabUiState(
            loading = false, money = PreviewData.money(TripStatus.SETTLING, owner = false), feed = PreviewData.expenses,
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
