package com.capybanana.tripbunch.feature.trips.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.feature.trips.navigation.TripListResults
import kotlinx.coroutines.flow.filterNotNull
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
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripButton
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.HeaderActionButton
import com.capybanana.tripbunch.designsystem.component.BrandRootHeader
import com.capybanana.tripbunch.designsystem.component.ContentTray
import com.capybanana.tripbunch.designsystem.component.GuestBanner
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.SectionHeader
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
import com.capybanana.tripbunch.designsystem.component.rootHeaderBackground
import com.capybanana.tripbunch.designsystem.component.cardSurface
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.res.pluralStringResource

@Composable
internal fun TripListRoute(
    deps: TripsDeps,
    onOpenTrip: (TripId) -> Unit,
    onCreateTrip: () -> Unit,
    onJoinScan: () -> Unit,
    onJoinLink: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenArchive: () -> Unit,
    onUpgradeAccount: () -> Unit,
    /** Results other screens leave on this back stack entry ([TripListResults]). */
    results: SavedStateHandle,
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
                TripListUiEffect.OpenArchive -> onOpenArchive()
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
    LaunchedEffect(results) {
        results.getStateFlow<String?>(TripListResults.REMOVED_FROM_TRIP, null).filterNotNull().collect { title ->
            results[TripListResults.REMOVED_FROM_TRIP] = null
            snackbar.showActionMessage(context.getString(R.string.trd_removed, title))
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
            TripListHeader(onIntent)
            ContentTray(Modifier.weight(1f), bottomInset = false, topLine = false) {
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
private fun TripListHeader(onIntent: (TripListIntent) -> Unit) {
    BrandRootHeader(
        title = stringResource(R.string.gap_trl_title),
        actions = {
            HeaderActionButton(TripIcons.Calendar, stringResource(R.string.trl_open_calendar), { onIntent(TripListIntent.OpenCalendar) })
        },
    )
}

/** One list (hướng B): Yêu thích pinned on top, then the phase sections, then the archive row. */
@Composable
private fun TripListBody(state: TripListUiState, onIntent: (TripListIntent) -> Unit) {
    // Top 8: with the header title's own 8 below it, 16 to the first item (no controls under the title).
    val padding = PaddingValues(start = TripTheme.spacing.lg, end = TripTheme.spacing.lg, top = TripTheme.spacing.sm, bottom = navBarClearance() + FAB_CLEARANCE)
    if (state.hasNoTrips) return TripListEmpty(state, padding, onIntent)
    LazyColumn(
        contentPadding = padding,
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        if (state.isGuest) item(key = "guest") { GuestBanner(onClick = { onIntent(TripListIntent.UpgradeAccount) }) }
        section(R.string.trl_section_favorites, state.favorites, onIntent)
        section(R.string.trl_section_ongoing, state.ongoing, onIntent)
        section(R.string.trl_section_upcoming, state.upcoming, onIntent)
        section(R.string.trl_section_past, state.past, onIntent)
        // Spaced 8 from the card above like the cards (`archiveRow.marginTop`); FAB_CLEARANCE keeps it clear of "+".
        if (state.archived.isNotEmpty()) {
            item(key = "archive") { ArchiveRow(state.archived.size, { onIntent(TripListIntent.OpenArchive) }, Modifier.animateItem().padding(top = TripComponents.ArchiveRow.marginTop)) }
        }
    }
}

/** No active trip: the illustration block sits centred in the tray (under the guest banner), archive row below; scrolls on short screens. */
@Composable
private fun TripListEmpty(state: TripListUiState, padding: PaddingValues, onIntent: (TripListIntent) -> Unit) {
    Column(Modifier.fillMaxSize().padding(padding)) {
        if (state.isGuest) GuestBanner(onClick = { onIntent(TripListIntent.UpgradeAccount) })
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            Box(
                Modifier.verticalScroll(rememberScrollState()).fillMaxWidth().heightIn(min = maxHeight),
                contentAlignment = Alignment.Center,
            ) {
                TabEmpty(
                    R.drawable.illo_empty_trips_scene,
                    stringResource(R.string.trl_empty),
                    stringResource(R.string.trl_empty_body),
                    TripComponents.EmptyTrips.illustrationWidth,
                    TripComponents.EmptyTrips.illustrationHeight,
                ) {
                    val c = TripComponents.EmptyTrips
                    val wide = Modifier.fillMaxWidth().heightIn(min = c.buttonHeight)
                    TripButton(stringResource(R.string.trl_create_trip), { onIntent(TripListIntent.CreateTrip) }, wide, icon = TripIcons.Plus)
                    TripButton(
                        stringResource(R.string.trl_join_scan),
                        { onIntent(TripListIntent.JoinByScan) },
                        Modifier.padding(top = c.buttonGap - c.gap).then(wide),
                        style = TripButtonStyle.Ghost,
                        icon = TripIcons.ScanQr,
                    )
                }
            }
        }
        if (state.archived.isNotEmpty()) ArchiveRow(state.archived.size, { onIntent(TripListIntent.OpenArchive) })
    }
}

/** Sections hide when empty (wireframe 02). Yêu thích cards carry the phase chip. */
private fun LazyListScope.section(@StringRes title: Int, items: List<TripListItem>, onIntent: (TripListIntent) -> Unit) {
    if (items.isEmpty()) return
    item(key = "header-$title") { SectionHeader(stringResource(title)) }
    // Keyed by trip only: a starred / unstarred card animates between Yêu thích and its phase section.
    items(items, key = { it.trip.id.value }) { item ->
        TripListCard(
            item = item,
            ongoing = title == R.string.trl_section_ongoing,
            phaseTag = title == R.string.trl_section_favorites,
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
private fun TripListEmptyWithArchivePreview() = TripPreview {
    TripListScreen(PreviewData.empty.copy(isGuest = false, archived = listOf(PreviewData.archived)), {})
}

@TripPreviews
@Composable
private fun TripListLoadingPreview() = TripPreview { TripListScreen(TripListUiState(), {}) }

/**
 * Empty tab of the trip list (wireframe 02 `.empty.wide`, `component.emptyTrips`): wide scene as wide as the column
 * (at most its frame), title Title Large bold, body, then the tab's actions (Tất cả: create, join by QR).
 */
@Composable
private fun TabEmpty(
    @androidx.annotation.DrawableRes illustration: Int,
    title: String,
    body: String,
    width: androidx.compose.ui.unit.Dp = TripComponents.EmptyTrips.tabIllustrationWidth,
    height: androidx.compose.ui.unit.Dp = TripComponents.EmptyTrips.tabIllustrationHeight,
    actions: @Composable () -> Unit = {},
) {
    val c = TripComponents.EmptyTrips
    Column(
        Modifier.fillMaxWidth().padding(vertical = TripTheme.spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(c.gap),
    ) {
        androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(illustration),
            contentDescription = null,
            modifier = Modifier.padding(bottom = c.illustrationGap).widthIn(max = width).fillMaxWidth().aspectRatio(width / height),
        )
        androidx.compose.material3.Text(
            title,
            style = TripTheme.typography.titleLarge,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            color = TripTheme.colors.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        androidx.compose.material3.Text(
            body,
            style = TripTheme.typography.bodyMedium,
            color = TripTheme.colors.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(bottom = c.bodyBottom),
        )
        actions()
    }
}

/**
 * Last item of the list (wireframe `.arcrow`, `component.archiveRow`): card with outline ring (dark: surface container
 * low), suitcase art, "Đã lưu trữ" over "n chuyến · chỉ xem", chevron. One button → Archive screen (SCR-003a).
 */
@Composable
private fun ArchiveRow(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = TripComponents.ArchiveRow
    val colors = TripTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = c.minHeight)
            .cardSurface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(c.radius),
                color = if (colors.isDark) colors.surfaceContainerLow else colors.card,
                onClick = onClick,
            )
            .padding(start = c.paddingStart, end = c.paddingEnd, top = c.paddingY, bottom = c.paddingY),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(c.gap),
    ) {
        androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(R.drawable.illo_empty_archive_scene),
            contentDescription = null,
            modifier = Modifier.size(c.artWidth, c.artHeight),
        )
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.trl_tab_archived),
                style = TripTheme.typography.titleSmall,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                pluralStringResource(R.plurals.trl_archive_row_sub, count, count),
                style = TripTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        Icon(TripIcons.ChevronRight, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(c.chevron))
    }
}
