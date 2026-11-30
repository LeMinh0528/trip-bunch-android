package com.capybanana.tripbunch.feature.trips.list

import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.feature.trips.navigation.TripsDeps
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.capybanana.tripbunch.designsystem.component.navBarClearance
import com.capybanana.tripbunch.designsystem.component.rootFabBottom
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.HeaderActionButton
import com.capybanana.tripbunch.designsystem.component.BandSegmentedControl
import com.capybanana.tripbunch.designsystem.component.BrandRootHeader
import com.capybanana.tripbunch.designsystem.component.ContentTray
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.GuestBanner
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripMenuFab
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.trips.list.components.FabMenu
import com.capybanana.tripbunch.feature.trips.list.components.PreviewData
import com.capybanana.tripbunch.feature.trips.list.components.TripListCard
import androidx.compose.ui.graphics.Color
import com.capybanana.tripbunch.designsystem.component.rootHeaderBackground

@Composable
internal fun TripListRoute(
    deps: TripsDeps,
    onOpenTrip: (TripId) -> Unit,
    onCreateTrip: () -> Unit,
    onJoinScan: () -> Unit,
    onJoinLink: () -> Unit,
    onOpenCalendar: () -> Unit,
    onUpgradeAccount: () -> Unit,
) {
    val viewModel = viewModel { TripListViewModel(deps.observeTripList, deps.userRepository, deps.setFavorite, deps.clock) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is TripListUiEffect.OpenTrip -> onOpenTrip(effect.tripId)
                TripListUiEffect.OpenCreate -> onCreateTrip()
                TripListUiEffect.OpenJoinScan -> onJoinScan()
                TripListUiEffect.OpenJoinLink -> onJoinLink()
                TripListUiEffect.OpenCalendar -> onOpenCalendar()
                TripListUiEffect.OpenUpgrade -> onUpgradeAccount()
                is TripListUiEffect.Unfavorited -> {
                    val undo = snackbar.showActionMessage(
                        context.getString(R.string.trl_unfavorite_snackbar),
                        context.getString(R.string.trl_undo),
                    )
                    if (undo) viewModel.onIntent(TripListIntent.UndoUnfavorite(effect.tripId))
                }
            }
        }
    }
    TripListScreen(state, viewModel::onIntent, snackbar)
}

@Composable
internal fun TripListScreen(state: TripListUiState, onIntent: (TripListIntent) -> Unit, snackbar: SnackbarHostState = remember { SnackbarHostState() }) {
    // UI-only: the ViewModel never reads it (rule: ephemeral toggles stay local).
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    val pick = { intent: TripListIntent -> menuOpen = false; onIntent(intent) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().rootHeaderBackground()) {
            TripListHeader(state.segment, onIntent)
            ContentTray(Modifier.weight(1f), bottomInset = false, ground = Color.Transparent) {
                if (state.isLoading) LoadingState() else TripListBody(state, onIntent)
            }
        }
        FabMenu(
            visible = menuOpen,
            onScan = { pick(TripListIntent.JoinByScan) },
            onLink = { pick(TripListIntent.JoinByLink) },
            onCreate = { pick(TripListIntent.CreateTrip) },
            onDismiss = { menuOpen = false },
        )
        if (state.showFab) {
            TripMenuFab(
                expanded = menuOpen,
                contentDescription = stringResource(if (menuOpen) R.string.trl_fab_close else R.string.trl_fab_label),
                onClick = { menuOpen = !menuOpen },
                // 16 from the edge, 16 above the floating navigation bar (inset + 16 while the bar hides on scroll).
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = TripTheme.spacing.lg, bottom = rootFabBottom()),
            )
        }
        TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = rootFabBottom() + TripTheme.sizes.fab + TripComponents.NavigationBar.fabGapAbove))
    }
}

@Composable
private fun TripListHeader(segment: TripListSegment, onIntent: (TripListIntent) -> Unit) {
    BrandRootHeader(
        title = stringResource(R.string.gap_trl_title),
        actions = {
            HeaderActionButton(TripIcons.Calendar, stringResource(R.string.trl_open_calendar), { onIntent(TripListIntent.OpenCalendar) })
        },
    ) {
        BandSegmentedControl(
            options = listOf(
                stringResource(R.string.trl_filter_all),
                stringResource(R.string.trl_tab_favorites),
                stringResource(R.string.trl_tab_archived),
            ),
            selectedIndex = segment.ordinal,
            onSelect = { onIntent(TripListIntent.SelectSegment(TripListSegment.entries[it])) },
        )
    }
}

@Composable
private fun TripListBody(state: TripListUiState, onIntent: (TripListIntent) -> Unit) {
    val padding = PaddingValues(start = TripTheme.spacing.lg, end = TripTheme.spacing.lg, top = TripTheme.spacing.lg, bottom = navBarClearance() + FAB_CLEARANCE)
    val empty = when (state.segment) {
        TripListSegment.ALL -> state.hasNoTrips
        TripListSegment.FAVORITES -> state.favorites.isEmpty()
        TripListSegment.ARCHIVED -> state.archived.isEmpty()
    }
    if (empty) return TripListEmpty(state, padding, onIntent)
    LazyColumn(
        contentPadding = padding,
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        if (state.isGuest) item(key = "guest") { GuestBanner(onClick = { onIntent(TripListIntent.UpgradeAccount) }) }
        when (state.segment) {
            TripListSegment.ALL -> {
                section(R.string.trl_section_ongoing, state.ongoing, state.segment, onIntent)
                section(R.string.trl_section_upcoming, state.upcoming, state.segment, onIntent)
                section(R.string.trl_section_past, state.past, state.segment, onIntent)
            }
            TripListSegment.FAVORITES -> cards(state.favorites, state.segment, onIntent)
            TripListSegment.ARCHIVED -> cards(state.archived, state.segment, onIntent)
        }
    }
}

/** Empty segment: the illustration block sits centred in the tray (under the guest banner); scrolls on short screens. */
@Composable
private fun TripListEmpty(state: TripListUiState, padding: PaddingValues, onIntent: (TripListIntent) -> Unit) {
    Column(Modifier.fillMaxSize().padding(padding)) {
        if (state.isGuest) GuestBanner(onClick = { onIntent(TripListIntent.UpgradeAccount) })
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            Box(
                Modifier.verticalScroll(rememberScrollState()).fillMaxWidth().heightIn(min = maxHeight),
                contentAlignment = Alignment.Center,
            ) {
                when (state.segment) {
                    TripListSegment.ALL -> EmptyState(
                        illustration = R.drawable.illo_empty_trips,
                        title = stringResource(R.string.trl_empty),
                        body = stringResource(R.string.trl_empty_body),
                        primaryAction = StateAction(stringResource(R.string.trl_create_trip), { onIntent(TripListIntent.CreateTrip) }, TripIcons.Plus),
                        secondaryAction = StateAction(stringResource(R.string.trl_join_scan), { onIntent(TripListIntent.JoinByScan) }, TripIcons.ScanQr),
                    )
                    TripListSegment.FAVORITES -> EmptyState(
                        illustration = R.drawable.illo_empty_favorites,
                        title = stringResource(R.string.trl_favorites_empty_title),
                        body = stringResource(R.string.trl_favorites_empty),
                    )
                    TripListSegment.ARCHIVED -> EmptyState(
                        illustration = R.drawable.illo_empty_archive,
                        title = stringResource(R.string.trl_archived_empty_title),
                        body = stringResource(R.string.trl_archived_empty_body),
                    )
                }
            }
        }
    }
}

/** Sections hide when empty (wireframe 02). */
private fun LazyListScope.section(@StringRes title: Int, items: List<TripListItem>, segment: TripListSegment, onIntent: (TripListIntent) -> Unit) {
    if (items.isEmpty()) return
    item(key = "header-$title") { SectionHeader(stringResource(title)) }
    cards(items, segment, onIntent, ongoing = title == R.string.trl_section_ongoing)
}

private fun LazyListScope.cards(items: List<TripListItem>, segment: TripListSegment, onIntent: (TripListIntent) -> Unit, ongoing: Boolean = false) {
    items(items, key = { "${segment.name}-${it.trip.id.value}" }) { item ->
        TripListCard(
            item = item,
            segment = segment,
            ongoing = ongoing,
            onClick = { onIntent(TripListIntent.OpenTrip(item.trip.id)) },
            onToggleFavorite = { onIntent(TripListIntent.ToggleFavorite(item.trip)) },
            modifier = Modifier.animateItem(),
        )
    }
}

/** Keeps the last card clear of the FAB: 16 gap + FAB 56 + 16 (constant, so nothing hides when the bar comes back). */
private val FAB_CLEARANCE = 88.dp

@TripPreviews
@Composable
private fun TripListContentPreview() = TripPreview { TripListScreen(PreviewData.content, {}) }

@TripPreviews
@Composable
private fun TripListEmptyGuestPreview() = TripPreview { TripListScreen(PreviewData.empty, {}) }

@TripPreviews
@Composable
private fun TripListFavoritesPreview() = TripPreview {
    TripListScreen(PreviewData.content.copy(segment = TripListSegment.FAVORITES), {})
}

@TripPreviews
@Composable
private fun TripListArchivedEmptyPreview() = TripPreview {
    TripListScreen(PreviewData.empty.copy(segment = TripListSegment.ARCHIVED, isGuest = false), {})
}

@TripPreviews
@Composable
private fun TripListLoadingPreview() = TripPreview { TripListScreen(TripListUiState(), {}) }
