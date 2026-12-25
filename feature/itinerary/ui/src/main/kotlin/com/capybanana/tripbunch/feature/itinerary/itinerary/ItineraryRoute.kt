package com.capybanana.tripbunch.feature.itinerary.itinerary

import com.capybanana.tripbunch.core.model.TripId
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.feature.itinerary.navigation.ItineraryDeps
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.capybanana.tripbunch.designsystem.format.format
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.SegmentedControl
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripExtendedFab
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.spacedByCentringLast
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
import com.capybanana.tripbunch.feature.itinerary.common.minuteToTime
import com.capybanana.tripbunch.feature.itinerary.itinerary.components.TimelineLane
import com.capybanana.tripbunch.itinerary.domain.Itinerary
import com.capybanana.tripbunch.itinerary.domain.model.Place
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.zIndex
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

@Composable
internal fun ItineraryRoute(
    tripId: String,
    deps: ItineraryDeps,
    onOpenPlace: (PlaceId) -> Unit,
    onAddPlace: (dayId: DayId?, startMinute: Int?, budgetItem: Boolean) -> Unit,
    onEditPlace: (PlaceId) -> Unit,
    onOpenWishlist: (dayId: DayId?, startMinute: Int?) -> Unit,
    onEditTripDates: () -> Unit,
    onOpenMap: (dayId: DayId?) -> Unit = {},
    /** Day to show, left by "Xem" after moving items into it; [onDayShown] clears it. */
    shownDay: StateFlow<String?>? = null,
    onDayShown: () -> Unit = {},
) {
    val viewModel = viewModel(key = "itinerary-$tripId") {
        ItineraryViewModel(TripId(tripId), deps.observeItinerary, deps.movePlaces, deps.addTripDay, deps.connectivity)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ItineraryUiEffect.OpenPlace -> onOpenPlace(effect.placeId)
                is ItineraryUiEffect.EditPlace -> onEditPlace(effect.placeId)
                is ItineraryUiEffect.AddPlace -> onAddPlace(effect.dayId, effect.startMinute, effect.budgetItem)
                is ItineraryUiEffect.OpenWishlist -> onOpenWishlist(effect.dayId, effect.startMinute)
                ItineraryUiEffect.EditTripDates -> onEditTripDates()
                is ItineraryUiEffect.OpenMap -> onOpenMap(effect.dayId)
                is ItineraryUiEffect.Message -> snackbar.showActionMessage(context.getString(effect.text))
            }
        }
    }
    LaunchedEffect(viewModel, shownDay) {
        shownDay?.filterNotNull()?.collect {
            viewModel.state.first { s -> s.itinerary != null }
            viewModel.onIntent(ItineraryIntent.ShowDay(DayId(it)))
            onDayShown()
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
            // An empty day centres "No activities yet" in the height left under the day strip (above the FAB clearance).
            val emptyDay = itinerary.days.isNotEmpty() && state.viewMode == ItineraryViewMode.DAY && state.selectedDay?.timeline?.placeCount == 0
            BoxWithConstraints(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(horizontal = TripTheme.spacing.lg, vertical = TripTheme.spacing.md)
                        .padding(bottom = FAB_CLEARANCE),
                    verticalArrangement = if (emptyDay) spacedByCentringLast(TripTheme.spacing.sm) else Arrangement.spacedBy(TripTheme.spacing.sm),
                ) {
                    if (itinerary.days.isEmpty()) {
                        // Trip without dates: no day / trip switch, day strip or hour axis; the trip view holds the no-date card.
                        // The map still opens (on "Tất cả"): Wishlist places have pins too.
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { MapButton(onIntent) }
                        TripModeContent(state, itinerary, onIntent)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                            SegmentedControl(
                                options = listOf(stringResource(R.string.iti_view_day), stringResource(R.string.iti_view_trip)),
                                selectedIndex = state.viewMode.ordinal,
                                onSelect = { onIntent(ItineraryIntent.SelectMode(ItineraryViewMode.entries[it])) },
                                modifier = Modifier.weight(1f),
                            )
                            MapButton(onIntent)
                        }
                        when (state.viewMode) {
                            ItineraryViewMode.DAY -> DayModeContent(state, itinerary, onIntent)
                            ItineraryViewMode.TRIP -> TripModeContent(state, itinerary, onIntent)
                        }
                    }
                }
            }
            // Owner only (SRS-SCR-005-FR-37), also on the empty state: it is the only "add" there. Participants suggest
            // places through the Wishlist card.
            if (state.canEdit) {
                TripExtendedFab(
                    text = stringResource(R.string.iti_add),
                    icon = TripIcons.Plus,
                    // Adds to the day being viewed; a trip without dates has none, so it goes to the Wishlist.
                    onClick = { onIntent(ItineraryIntent.AddPlace(state.selectedDay?.day?.id)) },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(TripTheme.spacing.lg),
                    collapsed = snackbarHostState.currentSnackbarData != null,
                )
            }
        }
        TripSnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
    ItinerarySheets(state, onIntent)
}

@Composable
private fun DayModeContent(state: ItineraryUiState, itinerary: Itinerary, onIntent: (ItineraryIntent) -> Unit) {
    WishlistEntryCard(itinerary.wishlistCount, itinerary.budget.total, onClick = { onIntent(ItineraryIntent.OpenWishlist()) })
    DayStrip(itinerary.days.map { it.day }, state.selectedDayIndex, onSelect = { onIntent(ItineraryIntent.SelectDay(it)) })
    val day = state.selectedDay ?: return
    if (day.timeline.placeCount == 0) {
        ItineraryEmptyState(state.canEdit, noDates = false)
        return
    }
    DayHeader(day, onOpenBudget = { onIntent(ItineraryIntent.OpenBudget(day.day.id)) })
    val lane = remember { TimelineLane() }
    if (day.timeline.untimed.isNotEmpty()) {
        UntimedTray(
            day.timeline.untimed,
            onOpen = { onIntent(ItineraryIntent.OpenPlace(it.id)) },
            onLongPress = { onIntent(ItineraryIntent.PlaceLongPress(it)) },
            // Owner drags a pill onto the hour axis to set its start (5-minute steps).
            onDrop = { place: Place, source: LayoutCoordinates, position: Offset ->
                val minute = lane.minuteAt(source, position)
                if (minute != null) onIntent(ItineraryIntent.SetTime(place, minuteToTime(minute)))
            }.takeIf { state.canEdit },
            modifier = Modifier.zIndex(1f),
        )
    }
    DayTimeline(
        lane = lane,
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
    // Wireframe: one muted `.m` line "Ngân sách dự kiến 4.200.000đ"; tapping it opens "Khoản dự kiến".
    Text(
        stringResource(R.string.iti_budget_label) + " " + itinerary.budget.total.format(),
        style = TripTheme.typography.moneySmall,
        color = TripTheme.colors.onSurfaceVariant,
        modifier = Modifier.clickable(role = Role.Button) { onIntent(ItineraryIntent.OpenBudget(null)) },
    )
    if (itinerary.budget.missingFxCurrencies.isNotEmpty()) HelpText(stringResource(R.string.iti_budget_missing_fx))
    WishlistEntryCard(itinerary.wishlistCount, total = null, onClick = { onIntent(ItineraryIntent.OpenWishlist()) })
    if (itinerary.days.isEmpty()) {
        NoDatesCard(isOwner = itinerary.trip.isOwner, onSetDates = { onIntent(ItineraryIntent.SetTripDates) })
        // Shown even without dates: nothing is planned yet (new places wait in the Wishlist).
        ItineraryEmptyState(state.canEdit, noDates = true)
    }
    itinerary.days.forEachIndexed { index, day -> DayOverviewCard(day, onClick = { onIntent(ItineraryIntent.OpenDaySheet(index)) }) }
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

/**
 * No button: the Owner adds with the FAB ([canEdit] = it is shown). Wireframe sizes the 136×116 art down to leave
 * room: 104 wide with the FAB or under the no-date card, 80 with both. The column's [FAB_CLEARANCE] keeps the text
 * clear of the FAB.
 */
@Composable
private fun ItineraryEmptyState(canEdit: Boolean, noDates: Boolean) {
    EmptyState(
        illustration = R.drawable.illo_empty_itinerary,
        title = stringResource(if (canEdit) R.string.iti_empty_title else R.string.iti_empty_participant),
        body = stringResource(if (canEdit) R.string.iti_empty_body else R.string.iti_empty_participant_body),
        illustrationScale = when {
            canEdit && noDates -> SMALL_ART
            canEdit || noDates -> MEDIUM_ART
            else -> 1f
        },
    )
}

// wireframe.css: empty `.illo` 104 / 80 of 136 wide.
private const val MEDIUM_ART = 104f / 136f
private const val SMALL_ART = 80f / 136f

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

/** Round 48dp on the segmented track colour (wireframe 15 "Nút mở bản đồ"), for every member, locked trips included. */
@Composable
private fun MapButton(onIntent: (ItineraryIntent) -> Unit) {
    IconButton(
        onClick = { onIntent(ItineraryIntent.OpenMap) },
        modifier = Modifier.size(48.dp).background(TripTheme.colors.surfaceContainerHigh, CircleShape),
    ) {
        Icon(TripIcons.Map, contentDescription = stringResource(R.string.iti_open_map), tint = TripTheme.colors.onSurfaceVariant)
    }
}
