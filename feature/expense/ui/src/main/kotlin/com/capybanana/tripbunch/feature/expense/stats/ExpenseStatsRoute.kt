package com.capybanana.tripbunch.feature.expense.stats

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.TripScaffold
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.designsystem.text.UiText
import com.capybanana.tripbunch.feature.expense.common.csvLabels
import com.capybanana.tripbunch.designsystem.text.e3
import com.capybanana.tripbunch.feature.expense.common.openUrl
import com.capybanana.tripbunch.feature.expense.common.shareCsv
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDeps
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseStatsDestination
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.feature.expense.stats.components.ChartBlock
import com.capybanana.tripbunch.feature.expense.stats.components.ExportBlock
import com.capybanana.tripbunch.designsystem.component.FooterBar
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.mutableStateOf
import com.capybanana.tripbunch.feature.expense.stats.components.TotalCard
import kotlinx.coroutines.launch

@Composable
internal fun ExpenseStatsRoute(destination: ExpenseStatsDestination, deps: ExpenseDeps, onBack: () -> Unit) {
    val viewModel = viewModel {
        ExpenseStatsViewModel(
            TripId(destination.tripId), deps.observeTripMoney, deps.observePlannedBudget, deps.expenseRepository,
            deps.generateTripReport, deps.buildExpenseCsv, deps.connectivity,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val locale = appLocale()
    val retry = stringResource(R.string.action_retry)
    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is ExpenseStatsUiEffect.ShowMessage -> launch {
                    if (snackbar.showActionMessage(effect.text.resolve(context, locale), effect.retry?.let { retry })) effect.retry?.let(viewModel::onIntent)
                }
                is ExpenseStatsUiEffect.ShowError -> launch {
                    if (snackbar.showActionMessage(e3(effect.what, effect.code).resolve(context, locale), retry)) viewModel.onIntent(effect.retry)
                }
                is ExpenseStatsUiEffect.ShareCsv -> {
                    if (effect.unsyncedCount > 0) launch { snackbar.showActionMessage(context.resources.getQuantityString(R.plurals.csv_info_unsynced, effect.unsyncedCount, effect.unsyncedCount)) }
                    context.shareCsv(effect.fileName, effect.content)
                }
            }
        }
    }
    ExpenseStatsScreen(state, snackbar) { intent ->
        when (intent) {
            ExpenseStatsIntent.Back -> onBack()
            is ExpenseStatsIntent.OpenPdf -> context.openUrl(intent.url)
            ExpenseStatsIntent.RequestCsv -> state.money?.trip?.let { trip ->
                val date = TripDateFormat.fullDate(trip.today(deps.clock), locale).replace('/', '-')
                val fileName = context.getString(R.string.csv_file_name, trip.title, date)
                viewModel.onIntent(ExpenseStatsIntent.ExportCsv(context.csvLabels(trip.baseCurrency), fileName))
            }
            else -> viewModel.onIntent(intent)
        }
    }
}

@Composable
internal fun ExpenseStatsScreen(state: ExpenseStatsUiState, snackbar: SnackbarHostState, onIntent: (ExpenseStatsIntent) -> Unit) {
    val money = state.money
    // Selected day bar (UI only): tapping it again or anywhere outside the chart goes back to the peak day.
    var selectedDay by remember(state.chart) { mutableStateOf<Int?>(null) }
    TripScaffold(
        topBar = { TripTopBar(title = stringResource(R.string.sta_title), onNavigate = { onIntent(ExpenseStatsIntent.Back) }) },
        bottomBar = {
            if (!state.loading && money != null) {
                FooterBar {
                    ExportBlock(
                        pdf = state.pdf,
                        isOnline = state.isOnline,
                        onPdf = { onIntent(ExpenseStatsIntent.ExportPdf) },
                        onPdfOffline = { onIntent(ExpenseStatsIntent.ExplainOffline(UiText(R.string.sta_pdf_need_network))) },
                        onOpenPdf = { onIntent(ExpenseStatsIntent.OpenPdf(it)) },
                        onCsv = { onIntent(ExpenseStatsIntent.RequestCsv) },
                    )
                }
            }
        },
        snackbarHost = { TripSnackbarHost(snackbar) },
    ) { padding ->
        if (state.loading || money == null) {
            LoadingState(Modifier.padding(padding))
            return@TripScaffold
        }
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { selectedDay = null } }
                .verticalScroll(rememberScrollState())
                .padding(TripTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        ) {
            TotalCard(money.summary.totalSpent, state.budget?.total)
            ChartBlock(
                chart = state.chart,
                daily = state.daily,
                selectedDay = selectedDay,
                onSelectDay = { selectedDay = if (selectedDay == it) null else it },
            ) { onIntent(ExpenseStatsIntent.RetryChart) }
        }
    }
}

@TripPreviews
@Composable
private fun ExpenseStatsOfflinePreview() = TripPreview {
    ExpenseStatsScreen(
        ExpenseStatsUiState(loading = false, money = PreviewData.money(), budget = PreviewData.budget, chart = ChartState.Offline, isOnline = false),
        SnackbarHostState(),
    ) {}
}

@TripPreviews
@Composable
private fun ExpenseStatsLoadingPreview() = TripPreview {
    ExpenseStatsScreen(ExpenseStatsUiState(), SnackbarHostState()) {}
}
