package com.capybanana.tripbunch.feature.itinerary.itinerary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.MoneyText
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.Satellite
import com.capybanana.tripbunch.designsystem.component.SegmentedControl
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripExtendedFab
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.itinerary.components.DayHeader
import com.capybanana.tripbunch.feature.itinerary.itinerary.components.DayOverviewCard
import com.capybanana.tripbunch.feature.itinerary.itinerary.components.DayStrip
import com.capybanana.tripbunch.feature.itinerary.itinerary.components.DayTimeline
import com.capybanana.tripbunch.feature.itinerary.itinerary.components.NoDatesCard
import com.capybanana.tripbunch.feature.itinerary.itinerary.components.PreviewData
import com.capybanana.tripbunch.feature.itinerary.itinerary.components.UntimedTray
import com.capybanana.tripbunch.feature.itinerary.itinerary.components.WishlistEntryCard
import com.capybanana.tripbunch.itinerary.domain.Itinerary

@Composable
internal fun ItineraryRoute(
    viewModel: ItineraryViewModel,
    onOpenPlace: (PlaceId) -> Unit,
    onAddPlace: (dayId: DayId?, startMinute: Int?, budgetItem: Boolean) -> Unit,
    onEditPlace: (PlaceId) -> Unit,
    onOpenWishlist: () -> Unit,
    onEditTripDates: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ItineraryUiEffect.OpenPlace -> onOpenPlace(effect.placeId)
                is ItineraryUiEffect.EditPlace -> onEditPlace(effect.placeId)
                is ItineraryUiEffect.AddPlace -> onAddPlace(effect.dayId, effect.startMinute, effect.budgetItem)
                ItineraryUiEffect.OpenWishlist -> onOpenWishlist()
                ItineraryUiEffect.EditTripDates -> onEditTripDates()
                is ItineraryUiEffect.Message -> snackbar.showActionMessage(context.getString(effect.text))
            }
        }
    }
    ItineraryScreen(state, viewModel::onIntent, snackbar)
}

@Composable
internal fun ItineraryScreen(
    state: ItineraryUiState,
    onIntent: (ItineraryIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Box(Modifier.fillMaxSize()) {
        val itinerary = state.itinerary
        if (state.isLoading || itinerary == null) {
            LoadingState()
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = TripTheme.spacing.lg, vertical = TripTheme.spacing.md)
                    .padding(bottom = FAB_CLEARANCE),
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
            ) {
                SegmentedControl(
                    options = listOf(stringResource(R.string.iti_view_day), stringResource(R.string.iti_view_trip)),
                    selectedIndex = state.viewMode.ordinal,
                    onSelect = { onIntent(ItineraryIntent.SelectMode(ItineraryViewMode.entries[it])) },
                )
                when (state.viewMode) {
                    ItineraryViewMode.DAY -> DayModeContent(state, itinerary, onIntent)
                    ItineraryViewMode.TRIP -> TripModeContent(state, itinerary, onIntent)
                }
            }
            if (state.canAdd) {
                TripExtendedFab(
                    text = stringResource(R.string.iti_add),
                    icon = TripIcons.Plus,
                    // Owner adds to the day being viewed; everyone else adds to the Wishlist (FR-MAP-08).
                    onClick = { onIntent(ItineraryIntent.AddPlace(state.selectedDay?.day?.id.takeIf { state.canEdit })) },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(TripTheme.spacing.lg),
                )
            }
        }
        TripSnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
    ItinerarySheets(state, onIntent)
}

@Composable
private fun DayModeContent(state: ItineraryUiState, itinerary: Itinerary, onIntent: (ItineraryIntent) -> Unit) {
    WishlistEntryCard(itinerary.wishlistCount, itinerary.budget.total, onClick = { onIntent(ItineraryIntent.OpenWishlist) })
    if (itinerary.days.isEmpty()) {
        NoDatesCard(isOwner = itinerary.trip.isOwner, onSetDates = { onIntent(ItineraryIntent.SetTripDates) })
        return
    }
    DayStrip(itinerary.days.map { it.day }, state.selectedDayIndex, onSelect = { onIntent(ItineraryIntent.SelectDay(it)) })
    val day = state.selectedDay ?: return
    if (day.timeline.placeCount == 0) {
        ItineraryEmptyState(state.canEdit, onAdd = { onIntent(ItineraryIntent.AddPlace(day.day.id)) })
        return
    }
    DayHeader(day, onOpenBudget = { onIntent(ItineraryIntent.OpenBudget(day.day.id)) })
    if (day.timeline.untimed.isNotEmpty()) {
        UntimedTray(
            day.timeline.untimed,
            onOpen = { onIntent(ItineraryIntent.OpenPlace(it.id)) },
            onLongPress = { onIntent(ItineraryIntent.PlaceLongPress(it)) },
        )
    }
    DayTimeline(
        timeline = day.timeline,
        nowMinute = itinerary.nowMinute.takeIf { itinerary.todayIndex == state.selectedDayIndex },
        placeTotals = state.placeTotals,
        onOpen = { onIntent(ItineraryIntent.OpenPlace(it.id)) },
        onLongPress = { onIntent(ItineraryIntent.PlaceLongPress(it)) },
        onOverflow = { onIntent(ItineraryIntent.OpenOverlap(it, day)) },
        onSlot = { minute: Int -> onIntent(ItineraryIntent.TapSlot(day.day.id, minute)) }.takeIf { state.canEdit },
    )
}

@Composable
private fun TripModeContent(state: ItineraryUiState, itinerary: Itinerary, onIntent: (ItineraryIntent) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.iti_budget_label), style = TripTheme.typography.body, color = TripTheme.colors.onSurfaceMuted, modifier = Modifier.weight(1f))
        TripButton(
            text = stringResource(R.string.ext_budget_lines, itinerary.budget.lineCount),
            onClick = { onIntent(ItineraryIntent.OpenBudget(null)) },
            style = TripButtonStyle.Ghost,
            size = TripButtonSize.Small,
        )
        MoneyText(itinerary.budget.total, Modifier.padding(start = TripTheme.spacing.sm), style = TripTheme.typography.moneyStrong)
    }
    if (itinerary.budget.missingFxCurrencies.isNotEmpty()) HelpText(stringResource(R.string.iti_budget_missing_fx))
    WishlistEntryCard(itinerary.wishlistCount, total = null, onClick = { onIntent(ItineraryIntent.OpenWishlist) })
    if (itinerary.days.isEmpty()) NoDatesCard(isOwner = itinerary.trip.isOwner, onSetDates = { onIntent(ItineraryIntent.SetTripDates) })
    itinerary.days.forEachIndexed { index, day -> DayOverviewCard(day, onClick = { onIntent(ItineraryIntent.OpenDayFromOverview(index)) }) }
    if (itinerary.canAddDay) {
        TripButton(
            text = stringResource(R.string.iti_add_day),
            onClick = { onIntent(ItineraryIntent.AddDay) },
            style = TripButtonStyle.Ghost,
            enabled = state.isOnline,
            loading = state.isAddingDay,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!state.isOnline) OfflineNote(stringResource(R.string.iti_error_offline))
    }
}

@Composable
private fun ItineraryEmptyState(canEdit: Boolean, onAdd: () -> Unit) {
    EmptyState(
        icon = TripIcons.Route,
        title = stringResource(if (canEdit) R.string.iti_empty_title else R.string.iti_empty_participant),
        body = if (canEdit) stringResource(R.string.iti_empty_body) else null,
        satellites = listOf(Satellite(TripIcons.MapPin, TripColor.ORANGE), Satellite(TripIcons.Clock, TripColor.SKY)),
        primaryAction = if (canEdit) StateAction(stringResource(R.string.iti_empty_add), onAdd, TripIcons.Plus) else null,
    )
}

private val FAB_CLEARANCE = 88.dp

@TripPreviews
@Composable
private fun ItineraryDayPreview() = TripPreview {
    ItineraryScreen(ItineraryUiState(isLoading = false, itinerary = PreviewData.itinerary, selectedDayIndex = 0), {})
}

@TripPreviews
@Composable
private fun ItineraryTripPreview() = TripPreview {
    ItineraryScreen(ItineraryUiState(isLoading = false, itinerary = PreviewData.itinerary, viewMode = ItineraryViewMode.TRIP, isOnline = false), {})
}

@TripPreviews
@Composable
private fun ItineraryEmptyParticipantPreview() = TripPreview {
    val itinerary = PreviewData.itinerary(trip = PreviewData.participantTrip, places = emptyList())
    ItineraryScreen(ItineraryUiState(isLoading = false, itinerary = itinerary), {})
}

@TripPreviews
@Composable
private fun ItineraryNoDatesPreview() = TripPreview {
    val itinerary = PreviewData.itinerary(trip = PreviewData.trip.copy(startDate = null, endDate = null), days = emptyList())
    ItineraryScreen(ItineraryUiState(isLoading = false, itinerary = itinerary), {})
}

@TripPreviews
@Composable
private fun ItineraryLoadingPreview() = TripPreview {
    ItineraryScreen(ItineraryUiState(), {})
}
