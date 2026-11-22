package com.capybanana.tripbunch.feature.itinerary.wishlist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.SnackbarHostState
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
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.CategoryPickerSheet
import com.capybanana.tripbunch.designsystem.component.ChipRow
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.Satellite
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TopBarIconButton
import com.capybanana.tripbunch.designsystem.component.TopBarNavigation
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripExtendedFab
import com.capybanana.tripbunch.designsystem.component.TripFilterChip
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.labelRes
import com.capybanana.tripbunch.feature.itinerary.common.DayPickerSheet
import com.capybanana.tripbunch.feature.itinerary.common.joinDot
import com.capybanana.tripbunch.feature.itinerary.wishlist.components.PreviewData
import com.capybanana.tripbunch.feature.itinerary.wishlist.components.WishlistCard
import com.capybanana.tripbunch.feature.itinerary.wishlist.components.WishlistCardMode
import com.capybanana.tripbunch.itinerary.domain.WishlistFilter
import com.capybanana.tripbunch.itinerary.domain.WishlistSort
import com.capybanana.tripbunch.itinerary.domain.model.Place

@Composable
internal fun WishlistRoute(viewModel: WishlistViewModel, onBack: () -> Unit, onOpenPlace: (PlaceId) -> Unit, onAdd: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                WishlistUiEffect.Back -> onBack()
                WishlistUiEffect.Add -> onAdd()
                is WishlistUiEffect.OpenPlace -> onOpenPlace(effect.placeId)
                // ponytail: "Xem" goes back to the itinerary tab without preselecting the day; pass a day arg when needed.
                is WishlistUiEffect.Moved -> if (
                    snackbar.showActionMessage(
                        context.getString(R.string.wsh_moved_snackbar, effect.count, effect.dayIndex),
                        context.getString(R.string.wsh_moved_view),
                    )
                ) {
                    onBack()
                }
                WishlistUiEffect.WriteFailed -> snackbar.showActionMessage(context.getString(R.string.err_local_write_failed))
            }
        }
    }
    WishlistScreen(state, viewModel::onIntent, snackbar)
}

@Composable
internal fun WishlistScreen(
    state: WishlistUiState,
    onIntent: (WishlistIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    BackHandler(enabled = state.selectionMode) { onIntent(WishlistIntent.ExitSelection) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            WishlistTopBar(state, onIntent)
            val wishlist = state.wishlist
            when {
                state.isLoading || wishlist == null -> LoadingState()
                wishlist.pending.isEmpty() && wishlist.scheduled.isEmpty() && !state.filter.isActive() -> EmptyState(
                    icon = TripIcons.Heart,
                    title = stringResource(R.string.wsh_empty),
                    satellites = listOf(Satellite(TripIcons.MapPin, TripColor.ORANGE)),
                    primaryAction = if (state.canAdd) StateAction(stringResource(R.string.iti_add), { onIntent(WishlistIntent.Add) }, TripIcons.Plus) else null,
                )
                else -> WishlistList(state, onIntent, Modifier.weight(1f))
            }
            if (state.selectionMode) SelectionBar(state, onMove = { onIntent(WishlistIntent.OpenSheet(WishlistSheet.PICK_DAY)) })
        }
        if (!state.selectionMode && state.canAdd && state.wishlist?.pending?.isNotEmpty() == true) {
            TripExtendedFab(
                stringResource(R.string.iti_add),
                TripIcons.Plus,
                { onIntent(WishlistIntent.Add) },
                Modifier.align(Alignment.BottomEnd).padding(TripTheme.spacing.lg).navigationBarsPadding(),
            )
        }
        TripSnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
    WishlistSheets(state, onIntent)
}

@Composable
private fun WishlistTopBar(state: WishlistUiState, onIntent: (WishlistIntent) -> Unit) {
    if (state.selectionMode) {
        TripTopBar(
            title = stringResource(R.string.wsh_selected_count, state.selected.size),
            subtitle = stringResource(R.string.wsh_selected_sub, state.pendingCount),
            navigation = TopBarNavigation.Close,
            onNavigate = { onIntent(WishlistIntent.ExitSelection) },
        )
    } else {
        TripTopBar(
            title = stringResource(R.string.iti_wishlist_title),
            subtitle = stringResource(R.string.wsh_count, state.pendingCount),
            onNavigate = { onIntent(WishlistIntent.Back) },
            actions = {
                if (state.canMove && state.pendingCount > 0) {
                    TripButton(stringResource(R.string.wsh_select), { onIntent(WishlistIntent.EnterSelection) }, style = TripButtonStyle.Ghost, size = TripButtonSize.Small)
                }
            },
        )
    }
}

@Composable
private fun WishlistList(state: WishlistUiState, onIntent: (WishlistIntent) -> Unit, modifier: Modifier) {
    val wishlist = state.wishlist ?: return
    val selecting = state.selectionMode
    LazyColumn(
        modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = TripTheme.spacing.lg, end = TripTheme.spacing.lg, top = TripTheme.spacing.md, bottom = LIST_BOTTOM),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        if (!selecting) item(key = "filters") { WishlistFilters(state, onIntent) }
        item(key = "pending-header") { SectionHeader(stringResource(R.string.wsh_section_pending)) }
        items(wishlist.pending, key = { it.id.value }) { place ->
            WishlistCard(
                place = place,
                mode = if (selecting) WishlistCardMode.SELECTING else WishlistCardMode.NORMAL,
                voters = voters(state, place),
                votedByMe = state.myMemberId in place.voterIds,
                canVote = state.canVote,
                selected = place.id in state.selected,
                onClick = { onIntent(WishlistIntent.OpenPlace(place)) },
                onVote = { onIntent(WishlistIntent.ToggleVote(place)) },
            )
        }
        if (wishlist.scheduled.isNotEmpty()) {
            item(key = "scheduled-header") {
                SectionHeader(joinDot(stringResource(R.string.wsh_section_scheduled), wishlist.scheduled.size.toString())) {
                    TopBarIconButton(
                        icon = if (state.showScheduled) TripIcons.ChevronUp else TripIcons.ChevronDown,
                        contentDescription = stringResource(R.string.wsh_section_scheduled),
                        onClick = { onIntent(WishlistIntent.ToggleScheduled) },
                        enabled = !selecting,
                    )
                }
            }
            if (state.showScheduled && !selecting) {
                items(wishlist.scheduled, key = { it.id.value }) { place ->
                    val day = wishlist.days.firstOrNull { it.id == place.dayId }
                    val time = place.plannedStart?.formatTime() ?: stringResource(R.string.wsh_no_time)
                    WishlistCard(
                        place = place,
                        mode = WishlistCardMode.SCHEDULED,
                        voters = voters(state, place),
                        votedByMe = false,
                        canVote = false,
                        scheduledLabel = day?.let { joinDot(stringResource(R.string.iti_day_label, it.index), time) },
                        onClick = { onIntent(WishlistIntent.OpenPlace(place)) },
                        onVote = {},
                    )
                }
            }
        }
    }
}

/** Sort ("Phổ biến ▾"), "Của tôi" toggle, category ("Danh mục ▾" / "Đồ ăn ×"). */
@Composable
private fun WishlistFilters(state: WishlistUiState, onIntent: (WishlistIntent) -> Unit) {
    val filter = state.filter
    ChipRow {
        TripFilterChip(
            text = stringResource(if (filter.sort == WishlistSort.POPULAR) R.string.wsh_sort_votes else R.string.wsh_sort_newest),
            selected = false,
            onClick = { onIntent(WishlistIntent.OpenSheet(WishlistSheet.SORT)) },
            trailingIcon = TripIcons.ChevronDown,
        )
        TripFilterChip(stringResource(R.string.wsh_filter_mine), selected = filter.mineOnly, onClick = { onIntent(WishlistIntent.ToggleMine) })
        val category = filter.category
        TripFilterChip(
            text = category?.let { stringResource(it.labelRes()) } ?: stringResource(R.string.flt_category),
            selected = category != null,
            onClick = {
                if (category != null) onIntent(WishlistIntent.SetCategory(null)) else onIntent(WishlistIntent.OpenSheet(WishlistSheet.CATEGORY))
            },
            trailingIcon = if (category != null) TripIcons.Close else TripIcons.ChevronDown,
        )
    }
}

@Composable
private fun SelectionBar(state: WishlistUiState, onMove: () -> Unit) {
    TripButton(
        text = stringResource(R.string.wsh_move, state.selected.size),
        onClick = onMove,
        enabled = state.selected.isNotEmpty(),
        loading = state.isMoving,
        icon = TripIcons.CalendarPlus,
        modifier = Modifier.fillMaxWidth().padding(TripTheme.spacing.lg).navigationBarsPadding(),
    )
}

@Composable
private fun WishlistSheets(state: WishlistUiState, onIntent: (WishlistIntent) -> Unit) {
    val dismiss = { onIntent(WishlistIntent.DismissSheet) }
    when (state.sheet) {
        WishlistSheet.SORT -> TripBottomSheet(onDismiss = dismiss) {
            GroupedList(WishlistSort.entries) { sort ->
                RadioRow(
                    selected = state.filter.sort == sort,
                    onClick = { onIntent(WishlistIntent.SetSort(sort)) },
                    title = stringResource(if (sort == WishlistSort.POPULAR) R.string.wsh_sort_votes else R.string.wsh_sort_newest),
                    subtitle = if (sort == WishlistSort.POPULAR) stringResource(R.string.wsh_sort_votes_hint) else null,
                )
            }
        }
        WishlistSheet.CATEGORY -> CategoryPickerSheet(
            selected = state.filter.category,
            onSelect = { onIntent(WishlistIntent.SetCategory(it)) },
            onDismiss = dismiss,
            allowAll = true,
        )
        WishlistSheet.PICK_DAY -> DayPickerSheet(
            title = stringResource(R.string.wsh_pick_day, state.selected.size),
            days = state.wishlist?.days.orEmpty(),
            placeCounts = state.dayPlaceCounts,
            hint = stringResource(R.string.wsh_pick_day_hint),
            onConfirm = { onIntent(WishlistIntent.MoveTo(it)) },
            onDismiss = dismiss,
        )
        null -> Unit
    }
}

private fun voters(state: WishlistUiState, place: Place): List<Pair<String, String>> =
    place.voterIds.map { it.value to state.memberNames[it].orEmpty() }

private fun WishlistFilter.isActive(): Boolean = category != null || mineOnly

private val LIST_BOTTOM = 96.dp

@TripPreviews
@Composable
private fun WishlistOwnerPreview() = TripPreview { WishlistScreen(PreviewData.owner, {}) }

@TripPreviews
@Composable
private fun WishlistSelectingPreview() = TripPreview { WishlistScreen(PreviewData.selecting, {}) }

@TripPreviews
@Composable
private fun WishlistEmptyPreview() = TripPreview { WishlistScreen(PreviewData.empty, {}) }

@TripPreviews
@Composable
private fun WishlistLoadingPreview() = TripPreview { WishlistScreen(WishlistUiState(), {}) }
