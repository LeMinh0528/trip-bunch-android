package com.capybanana.tripbunch.feature.history.list

import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BlockError
import com.capybanana.tripbunch.designsystem.component.ChipRow
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.ErrorState
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.TripBanner
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripFilterChip
import com.capybanana.tripbunch.designsystem.component.TripScaffold
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.format.formatDayMonth
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.history.list.components.HistoryRowItem
import com.capybanana.tripbunch.feature.history.list.components.PreviewData
import com.capybanana.tripbunch.feature.history.navigation.HistoryDeps
import com.capybanana.tripbunch.history.domain.model.HistoryCategory
import com.capybanana.tripbunch.history.domain.model.HistoryTargetKind
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn

@Composable
internal fun HistoryRoute(
    tripId: String,
    deps: HistoryDeps,
    onBack: () -> Unit,
    onOpenExpense: (expenseId: String) -> Unit,
    onOpenPlace: (placeId: String) -> Unit,
    onOpenMembers: () -> Unit,
    onOpenSettlements: () -> Unit,
) {
    val viewModel = viewModel(key = "history-$tripId") { HistoryViewModel(TripId(tripId), deps.observeTripMembers, deps.loadHistoryPage, deps.connectivity) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is HistoryUiEffect.Open -> when (effect.target.kind) {
                    HistoryTargetKind.EXPENSE -> onOpenExpense(effect.target.entityId)
                    HistoryTargetKind.PLACE -> onOpenPlace(effect.target.entityId)
                    HistoryTargetKind.MEMBER -> onOpenMembers()
                    HistoryTargetKind.SETTLEMENT -> onOpenSettlements()
                }
            }
        }
    }
    HistoryScreen(state, viewModel::onIntent, onBack)
}

@Composable
internal fun HistoryScreen(state: HistoryUiState, onIntent: (HistoryIntent) -> Unit, onBack: () -> Unit) {
    TripScaffold(
        topBar = { TripTopBar(stringResource(R.string.his_title), onBack) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(TripTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        ) {
            if (!state.canQuery && state.error == null) {
                item { TripBanner(stringResource(R.string.his_offline_banner), icon = TripIcons.CloudOff) }
            }
            item { Filters(state, onIntent) }
            when {
                state.isLoading -> item { LoadingState() }
                state.error != null -> item {
                    ErrorState(
                        title = stringResource(R.string.his_err_load_title),
                        body = stringResource(if (state.error == HistoryError.OFFLINE) R.string.err_load_offline_body else R.string.err_load_server_body),
                        illustration = if (state.error == HistoryError.OFFLINE) R.drawable.illo_offline else R.drawable.illo_load_error,
                        onRetry = if (state.error == HistoryError.SERVER) ({ onIntent(HistoryIntent.Retry) }) else null,
                    )
                }
                state.isEmpty -> item { EmptyState(illustration = R.drawable.illo_empty_archive, title = stringResource(R.string.his_empty)) }
                else -> {
                    items(state.days, key = { it.date.toString() }) { day ->
                        Column {
                            SectionHeader(dayLabel(day.date, state))
                            GroupedList(day.rows) { row ->
                                HistoryRowItem(
                                    row = row,
                                    timeZone = state.timeZone,
                                    expanded = row.first.eventId in state.expanded,
                                    onToggle = { onIntent(HistoryIntent.ToggleGroup(row.first.eventId)) },
                                    onOpen = { onIntent(HistoryIntent.Open(it)) },
                                )
                            }
                        }
                    }
                    item { LoadMore(state, onIntent) }
                }
            }
        }
    }
    if (state.actorPickerOpen) ActorPicker(state, onIntent)
}

@Composable
private fun Filters(state: HistoryUiState, onIntent: (HistoryIntent) -> Unit) {
    val enabled = state.canQuery
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        ChipRow {
            TripFilterChip(stringResource(R.string.his_filter_all), state.filter.category == null, { if (enabled) onIntent(HistoryIntent.SelectCategory(null)) })
            HistoryCategory.entries.forEach { category ->
                TripFilterChip(
                    stringResource(category.labelRes()),
                    state.filter.category == category,
                    { if (enabled) onIntent(HistoryIntent.SelectCategory(category)) },
                )
            }
            val actor = state.actors.firstOrNull { it.memberId == state.filter.actorMemberId }
            TripFilterChip(
                actor?.name ?: stringResource(R.string.his_filter_actor),
                selected = actor != null,
                onClick = { onIntent(HistoryIntent.OpenActorPicker) },
                trailingIcon = TripIcons.ChevronDown,
            )
        }
        if (!enabled && state.error == null) OfflineNote(stringResource(R.string.his_filter_need_network))
    }
}

@Composable
private fun LoadMore(state: HistoryUiState, onIntent: (HistoryIntent) -> Unit) {
    when {
        state.nextCursor == null -> Unit
        state.loadMoreError == HistoryError.OFFLINE || !state.isOnline -> OfflineNote(stringResource(R.string.his_load_more_need_network))
        state.loadMoreError == HistoryError.SERVER ->
            BlockError(stringResource(R.string.his_err_load_more), onRetry = { onIntent(HistoryIntent.LoadMore) })
        else -> TripButton(
            stringResource(R.string.his_load_more),
            { onIntent(HistoryIntent.LoadMore) },
            Modifier.fillMaxWidth(),
            style = TripButtonStyle.Secondary,
            loading = state.isLoadingMore,
        )
    }
}

@Composable
private fun ActorPicker(state: HistoryUiState, onIntent: (HistoryIntent) -> Unit) {
    TripBottomSheet(onDismiss = { onIntent(HistoryIntent.DismissActorPicker) }, title = stringResource(R.string.his_filter_actor)) {
        RadioRow(
            selected = state.filter.actorMemberId == null,
            onClick = { onIntent(HistoryIntent.SelectActor(null)) },
            title = stringResource(R.string.his_filter_all),
        )
        state.actors.forEach { actor ->
            RadioRow(
                selected = state.filter.actorMemberId == actor.memberId,
                onClick = { onIntent(HistoryIntent.SelectActor(actor.memberId)) },
                title = actor.name,
            )
        }
    }
}

/** "Hôm nay · 13/12", "Hôm qua · 12/12", else just the date — "today" in the trip zone. */
@Composable
private fun dayLabel(date: LocalDate, state: HistoryUiState): String {
    val today = Clock.System.todayIn(state.timeZone)
    val dayMonth = date.formatDayMonth()
    return when (date) {
        today -> stringResource(R.string.his_day_header, stringResource(R.string.date_today), dayMonth)
        today.minus(DatePeriod(days = 1)) -> stringResource(R.string.his_day_header, stringResource(R.string.his_yesterday), dayMonth)
        else -> dayMonth
    }
}

private fun HistoryCategory.labelRes(): Int = when (this) {
    HistoryCategory.EXPENSE -> R.string.his_cat_expense
    HistoryCategory.SETTLEMENT -> R.string.his_cat_settlement
    HistoryCategory.TRIP -> R.string.his_cat_trip
    HistoryCategory.MEMBER -> R.string.his_cat_member
    HistoryCategory.ITINERARY -> R.string.his_cat_itinerary
    HistoryCategory.WISHLIST -> R.string.his_cat_wishlist
    HistoryCategory.PREP -> R.string.his_cat_prep
}

@TripPreviews
@Composable
private fun HistoryContentPreview() = TripPreview { HistoryScreen(PreviewData.content, {}, {}) }

@TripPreviews
@Composable
private fun HistoryOfflinePreview() = TripPreview { HistoryScreen(PreviewData.offline, {}, {}) }

@TripPreviews
@Composable
private fun HistoryEmptyPreview() = TripPreview { HistoryScreen(PreviewData.empty, {}, {}) }

@TripPreviews
@Composable
private fun HistoryErrorPreview() = TripPreview { HistoryScreen(PreviewData.error, {}, {}) }

@TripPreviews
@Composable
private fun HistoryLoadingPreview() = TripPreview { HistoryScreen(HistoryUiState(), {}, {}) }
