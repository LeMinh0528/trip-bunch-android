package com.capybanana.tripbunch.feature.itinerary.wishlist

import com.capybanana.tripbunch.feature.itinerary.wishlist.components.isActive
import com.capybanana.tripbunch.feature.itinerary.wishlist.components.SelectionBar
import com.capybanana.tripbunch.feature.itinerary.wishlist.components.WishlistList
import com.capybanana.tripbunch.feature.itinerary.wishlist.components.WishlistSheets
import com.capybanana.tripbunch.core.model.TripId
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.feature.itinerary.navigation.ItineraryDeps
import com.capybanana.tripbunch.feature.itinerary.navigation.WishlistDestination
import androidx.compose.runtime.getValue
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ContentTray
import com.capybanana.tripbunch.designsystem.component.EmptyState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TopBarNavigation
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripExtendedFab
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.wishlist.components.PreviewData

@Composable
internal fun WishlistRoute(
    destination: WishlistDestination,
    deps: ItineraryDeps,
    onBack: () -> Unit,
    onOpenPlace: (PlaceId) -> Unit,
    onAdd: () -> Unit,
    onEditTripDates: () -> Unit,
    onViewDay: (DayId) -> Unit,
) {
    val viewModel = viewModel {
        val target = destination.dayId?.let { WishlistTarget(DayId(it), destination.startMinute ?: 0) }
        WishlistViewModel(
            TripId(destination.tripId), target, deps.observeWishlist, deps.observeTripMembers, deps.itineraryRepository,
            deps.toggleVote, deps.movePlaces,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                WishlistUiEffect.Back -> onBack()
                WishlistUiEffect.Add -> onAdd()
                is WishlistUiEffect.OpenPlace -> onOpenPlace(effect.placeId)
                is WishlistUiEffect.Moved -> if (
                    snackbar.showActionMessage(
                        context.resources.getQuantityString(R.plurals.wsh_moved_snackbar, effect.count, effect.count, effect.dayIndex),
                        context.getString(R.string.wsh_moved_view),
                    )
                ) {
                    onViewDay(effect.dayId)
                }
                WishlistUiEffect.EditTripDates -> onEditTripDates()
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
            ContentTray(Modifier.weight(1f), bottomInset = false) {
                Column(Modifier.fillMaxSize()) {
                    val wishlist = state.wishlist
                    when {
                        state.isLoading || wishlist == null -> LoadingState()
                        // Centred in the tray, scrolls on short screens / large fonts (same as the trip list).
                        wishlist.pending.isEmpty() && wishlist.scheduled.isEmpty() && !state.filter.isActive() -> BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                            Box(
                                Modifier.verticalScroll(rememberScrollState()).fillMaxWidth().heightIn(min = maxHeight).navigationBarsPadding(),
                                contentAlignment = Alignment.Center,
                            ) {
                                // In-block "+ Thêm" is tonal (wireframe), not the FAB.
                                EmptyState(
                                    illustration = R.drawable.illo_empty_favorites,
                                    title = stringResource(R.string.wsh_empty),
                                    body = stringResource(R.string.wsh_empty_body),
                                    secondaryAction = if (state.canAdd) StateAction(stringResource(R.string.iti_add), { onIntent(WishlistIntent.Add) }, TripIcons.Plus) else null,
                                )
                            }
                        }
                        // The selection bar below pads the system bar itself.
                        else -> WishlistList(state, onIntent, Modifier.weight(1f).then(if (state.selectionMode) Modifier else Modifier.navigationBarsPadding()))
                    }
                    if (state.selectionMode) {
                        SelectionBar(state, onMove = {
                            val target = state.target
                            onIntent(if (target != null) WishlistIntent.MoveTo(target.dayId) else WishlistIntent.OpenSheet(WishlistSheet.PICK_DAY))
                        })
                    }
                }
            }
        }
        // Whenever the unfiltered list has items (also when the filter matches nothing or all are scheduled).
        if (!state.selectionMode && state.canAdd && state.hasItems) {
            TripExtendedFab(
                stringResource(R.string.iti_add),
                TripIcons.Plus,
                { onIntent(WishlistIntent.Add) },
                Modifier.align(Alignment.BottomEnd).padding(TripTheme.spacing.lg).navigationBarsPadding(),
                collapsed = snackbarHostState.currentSnackbarData != null,
            )
        }
        TripSnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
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
