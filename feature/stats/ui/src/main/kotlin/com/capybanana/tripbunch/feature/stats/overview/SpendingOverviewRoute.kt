package com.capybanana.tripbunch.feature.stats.overview

import androidx.compose.foundation.layout.WindowInsets
import com.capybanana.tripbunch.designsystem.component.navBarClearance
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BandSegmentedControl
import com.capybanana.tripbunch.designsystem.component.BrandRootHeader
import com.capybanana.tripbunch.designsystem.component.CategoryMeterRow
import com.capybanana.tripbunch.designsystem.component.EmptyCard
import com.capybanana.tripbunch.designsystem.component.ErrorState
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.SectionHeaderValue
import com.capybanana.tripbunch.designsystem.component.TripScaffold
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.expense.domain.model.StatsPeriod
import com.capybanana.tripbunch.feature.stats.navigation.StatsDeps
import com.capybanana.tripbunch.feature.stats.overview.components.PaidCard
import com.capybanana.tripbunch.feature.stats.overview.components.PeriodStepper
import com.capybanana.tripbunch.feature.stats.overview.components.PreviewData
import com.capybanana.tripbunch.feature.stats.overview.components.TravelCard
import com.capybanana.tripbunch.feature.stats.overview.components.TripSpendingCard
import com.capybanana.tripbunch.feature.stats.overview.components.periodLabel
import com.capybanana.tripbunch.feature.stats.overview.components.periodPhrase
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import java.util.Calendar
import androidx.compose.ui.graphics.Color
import com.capybanana.tripbunch.designsystem.component.rootHeaderBackground
import androidx.compose.runtime.key
import androidx.compose.ui.unit.dp

@Composable
internal fun SpendingOverviewRoute(deps: StatsDeps, onOpenTripStats: (String) -> Unit) {
    val viewModel = viewModel {
        SpendingOverviewViewModel(deps.expenseRepository, deps.connectivity, deps.clock, deviceWeekStart(), deps.defaultCurrency)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is SpendingOverviewEffect.OpenTripStats -> onOpenTripStats(effect.tripId)
                is SpendingOverviewEffect.PeriodLoadFailed -> {
                    val what = context.getString(R.string.spo_err_period, periodPhrase(context, effect.period, effect.start, effect.end, state.today))
                    val message = when (effect.code) {
                        ErrorCode.NETWORK -> context.getString(R.string.err_e3_network, what)
                        ErrorCode.RATE_LIMITED -> context.getString(R.string.err_e3_rate_limited, what)
                        else -> context.getString(R.string.err_e3_server, what)
                    }
                    if (snackbar.showActionMessage(message, context.getString(R.string.action_retry))) {
                        viewModel.onIntent(SpendingOverviewIntent.PeriodSelected(effect.period))
                    }
                }
            }
        }
    }
    SpendingOverviewScreen(state, viewModel::onIntent, snackbar)
}

/** Device "first day of week" (Android 14+ honours the regional setting; CODING_RULES §6.1). */
private fun deviceWeekStart(): DayOfWeek =
    DayOfWeek.SUNDAY.plus(Calendar.getInstance().firstDayOfWeek - 1L)

@Composable
internal fun SpendingOverviewScreen(
    state: SpendingOverviewUiState,
    onIntent: (SpendingOverviewIntent) -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    TripScaffold(
        modifier = Modifier.rootHeaderBackground(),
        containerColor = Color.Transparent,
        // Root tab: content runs under the floating navigation bar, which owns the bottom inset.
        snackbarHost = { TripSnackbarHost(snackbar, Modifier.padding(bottom = navBarClearance())) },
        topBar = { StatsHeader(state, onIntent) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.overview != null -> OverviewContent(state, onIntent)
                state.error != null -> StatsErrorContent(state, onIntent)
                else -> LoadingState(Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun StatsHeader(state: SpendingOverviewUiState, onIntent: (SpendingOverviewIntent) -> Unit) {
    val periods = StatsPeriod.entries
    BrandRootHeader(title = stringResource(R.string.spo_title)) {
        BandSegmentedControl(
            options = listOf(
                stringResource(R.string.spo_period_week),
                stringResource(R.string.spo_period_month),
                stringResource(R.string.spo_period_year),
            ),
            selectedIndex = periods.indexOf(state.period),
            onSelect = { onIntent(SpendingOverviewIntent.PeriodSelected(periods[it])) },
        )
        if (state.start != null && state.end != null) {
            PeriodStepper(
                label = periodLabel(LocalContext.current, state.period, state.start, state.end),
                canGoNext = state.canGoNext,
                onPrevious = { onIntent(SpendingOverviewIntent.PreviousPeriod) },
                onNext = { onIntent(SpendingOverviewIntent.NextPeriod) },
                onLabelClick = { onIntent(SpendingOverviewIntent.BackToCurrent) },
            )
        }
    }
}

@Composable
private fun StatsErrorContent(state: SpendingOverviewUiState, onIntent: (SpendingOverviewIntent) -> Unit) {
    val label = if (state.start != null && state.end != null) periodPhrase(LocalContext.current, state.period, state.start, state.end, state.today) else ""
    val retry = { onIntent(SpendingOverviewIntent.Retry) }
    Column(Modifier.fillMaxSize()) {
        when (state.error) {
            StatsError.NO_CACHE_OFFLINE -> ErrorState(stringResource(R.string.spo_err_no_cache_title, label), stringResource(R.string.spo_need_network), illustration = R.drawable.illo_offline, onRetry = retry)
            else -> ErrorState(stringResource(R.string.spo_err_load_title, label), stringResource(R.string.err_load_server_body), onRetry = retry)
        }
    }
}

@Composable
private fun OverviewContent(state: SpendingOverviewUiState, onIntent: (SpendingOverviewIntent) -> Unit) {
    val overview = requireNotNull(state.overview)
    val spacing = TripTheme.spacing
    LazyColumn(
        contentPadding = PaddingValues(start = spacing.lg, end = spacing.lg, top = spacing.lg, bottom = spacing.xl + navBarClearance()),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        state.staleSince?.let { since ->
            item(key = "stale") {
                Text(
                    stringResource(R.string.spo_updated_at, since.formatTime(TimeZone.currentSystemDefault())),
                    style = TripTheme.typography.bodySmall,
                    color = TripTheme.colors.onSurfaceVariant,
                )
            }
        }
        overviewSections(state, onIntent)
    }
}

/**
 * No empty state in the middle of Thống kê (DESIGN "trạng thái 0"): every card stays; the paid figure turns
 * outline, the ticket shows 0, and the two lists become hue empty cards (categories coral, trips blue).
 */
private fun LazyListScope.overviewSections(state: SpendingOverviewUiState, onIntent: (SpendingOverviewIntent) -> Unit) {
    val overview = requireNotNull(state.overview)
    val currency = state.currency
    // Order (FR-14): Đã thanh toán → Chuyến đã đi → Theo danh mục → Theo chuyến đi.
    item(key = "paid") {
        PaidCard(
            period = state.period,
            spending = currency,
            currencies = if (state.showCurrencyChip) overview.currencies.map { it.currency } else emptyList(),
            selectedBar = state.selectedBar,
            today = state.today,
            onCurrencySelected = { onIntent(SpendingOverviewIntent.CurrencySelected(it)) },
            onBarSelected = { onIntent(SpendingOverviewIntent.BarSelected(it)) },
            isEmpty = overview.isEmpty,
        )
    }
    item(key = "travel") { TravelCard(overview.travel) }
    item(key = "category-header") {
        SectionHeader(stringResource(R.string.spo_by_category)) { SectionHeaderValue(stringResource(R.string.spo_my_share)) }
    }
    val categories = currency.byCategory
    item(key = "categories") {
        if (categories.isEmpty()) {
            val label = periodPhrase(LocalContext.current, state.period, overview.start, overview.end, state.today)
            EmptyCard(stringResource(R.string.spo_empty_categories, label), R.drawable.illo_stats_empty_expenses_mini, TripTheme.hues.coral)
        } else {
            Panel { categories.forEach { CategoryMeterRow(it.category, it.amount, it.percent) } }
        }
    }
    // Trips of every currency, newest first; each row is in its trip's own base currency (FR-EXP-25).
    val trips = overview.currencies.flatMap { it.trips }.sortedByDescending { it.startDate }
    item(key = "trip-header") {
        SectionHeader(stringResource(R.string.spo_by_trip)) {
            // "0 chuyến" too (FR-13).
            SectionHeaderValue(pluralStringResource(R.plurals.spo_trip_count, trips.size, trips.size))
        }
    }
    item(key = "trips") {
        if (trips.isEmpty()) {
            val label = periodPhrase(LocalContext.current, state.period, overview.start, overview.end, state.today)
            EmptyCard(stringResource(R.string.spo_empty, label), R.drawable.illo_stats_empty_trips_mini, TripTheme.hues.blue)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(TRIP_CARD_GAP)) {
                trips.forEach { trip ->
                    key(trip.tripId.value) { TripSpendingCard(trip, state.period, onClick = { onIntent(SpendingOverviewIntent.TripTapped(trip.tripId.value)) }) }
                }
            }
        }
    }
}

/** Wireframe `.tscs`: trip cards 10dp apart. */
private val TRIP_CARD_GAP = 10.dp

@TripPreviews
@Composable
private fun ContentPreview() = TripPreview { SpendingOverviewScreen(PreviewData.content, {}) }

@TripPreviews
@Composable
private fun MultiCurrencyPreview() = TripPreview { SpendingOverviewScreen(PreviewData.multiCurrency, {}) }

@TripPreviews
@Composable
private fun LoadingPreview() = TripPreview { SpendingOverviewScreen(PreviewData.loading, {}) }

@TripPreviews
@Composable
private fun EmptyPreview() = TripPreview { SpendingOverviewScreen(PreviewData.empty, {}) }

@TripPreviews
@Composable
private fun OfflineCachePreview() = TripPreview { SpendingOverviewScreen(PreviewData.offlineCache, {}) }

@TripPreviews
@Composable
private fun OfflineNoCachePreview() = TripPreview { SpendingOverviewScreen(PreviewData.offlineNoCache, {}) }

@TripPreviews
@Composable
private fun ErrorPreview() = TripPreview { SpendingOverviewScreen(PreviewData.loadFailed, {}) }
