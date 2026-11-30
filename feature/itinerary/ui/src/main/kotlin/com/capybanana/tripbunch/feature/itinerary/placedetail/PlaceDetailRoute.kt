package com.capybanana.tripbunch.feature.itinerary.placedetail

import com.capybanana.tripbunch.feature.itinerary.placedetail.components.PlaceContent
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.TripId
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.feature.itinerary.navigation.ItineraryDeps
import com.capybanana.tripbunch.feature.itinerary.navigation.PlaceDetailDestination
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.navigationBarsPadding
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.ContentTray
import com.capybanana.tripbunch.designsystem.component.ErrorState
import com.capybanana.tripbunch.designsystem.component.FooterBar
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TopBarIconButton
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripMenu
import com.capybanana.tripbunch.designsystem.component.TripMenuItem
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.feature.itinerary.common.DayPickerSheet
import com.capybanana.tripbunch.feature.itinerary.common.minuteOfDay
import com.capybanana.tripbunch.feature.itinerary.common.minuteToTime
import com.capybanana.tripbunch.feature.itinerary.placedetail.components.PreviewData
import com.capybanana.tripbunch.itinerary.domain.TimelineCalculator

@Composable
internal fun PlaceDetailRoute(
    destination: PlaceDetailDestination,
    deps: ItineraryDeps,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onEditTripDates: () -> Unit,
) {
    val viewModel = viewModel(key = destination.placeId) {
        PlaceDetailViewModel(
            TripId(destination.tripId), PlaceId(destination.placeId), deps.itineraryRepository, deps.observeTripMembers,
            deps.deletePlace, deps.toggleVote, deps.movePlaces,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                PlaceDetailUiEffect.Back -> onBack()
                PlaceDetailUiEffect.Edit -> onEdit()
                PlaceDetailUiEffect.EditTripDates -> onEditTripDates()
                is PlaceDetailUiEffect.OpenMap -> if (!context.view(Uri.parse("geo:0,0?q=" + Uri.encode(effect.address)))) {
                    snackbar.showActionMessage(context.getString(R.string.plc_err_open_map))
                }
                is PlaceDetailUiEffect.OpenUrl -> if (!context.view(Uri.parse(effect.url))) {
                    snackbar.showActionMessage(context.getString(R.string.plc_err_open_link))
                }
                is PlaceDetailUiEffect.Message -> snackbar.showActionMessage(context.getString(effect.text))
            }
        }
    }
    PlaceDetailScreen(state, viewModel::onIntent, snackbar)
}

@Composable
internal fun PlaceDetailScreen(
    state: PlaceDetailUiState,
    onIntent: (PlaceDetailIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val place = state.place
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TripTopBar(
                title = place?.name.orEmpty(),
                onNavigate = { onIntent(PlaceDetailIntent.Back) },
                actions = { if (place != null) PlaceActions(state, onIntent) },
            )
            // Owner + Wishlist item: "Đưa vào lịch trình" is a sticky footer (SCR-006); the footer brings its own inset.
            val footer = place != null && state.canMoveToItinerary
            ContentTray(Modifier.weight(1f), bottomInset = !footer) {
                Column(Modifier.fillMaxSize()) {
                    when {
                        state.isDeleted -> ErrorState(
                            title = stringResource(R.string.plc_err_deleted_title),
                            body = stringResource(R.string.plc_err_deleted_body),
                            illustration = R.drawable.illo_empty_itinerary,
                            secondaryAction = StateAction(stringResource(R.string.action_back), { onIntent(PlaceDetailIntent.Back) }),
                        )
                        place == null -> LoadingState()
                        else -> PlaceContent(state, place, onIntent, Modifier.weight(1f))
                    }
                    if (footer) {
                        FooterBar {
                            TripButton(
                                stringResource(R.string.plc_move_to_itinerary),
                                { onIntent(PlaceDetailIntent.RequestMove) },
                                Modifier.fillMaxWidth(),
                                icon = TripIcons.CalendarPlus,
                            )
                        }
                    }
                }
            }
        }
        TripSnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
    when (state.dialog) {
        PlaceDetailDialog.CONFIRM_DELETE -> ConfirmDialog(
            title = stringResource(R.string.plc_delete),
            text = place?.name.orEmpty(),
            confirmText = stringResource(R.string.plc_delete),
            onConfirm = { onIntent(PlaceDetailIntent.ConfirmDelete) },
            onDismiss = { onIntent(PlaceDetailIntent.DismissDialog) },
            destructive = true,
        )
        PlaceDetailDialog.MOVE_TO_DAY -> {
            val fromWishlist = place?.isInWishlist == true
            val start = place?.plannedStart
            DayPickerSheet(
                title = stringResource(if (fromWishlist) R.string.wsh_pick_day_single else R.string.plc_move_to_day),
                days = state.days,
                placeCounts = state.dayPlaceCounts,
                hint = when {
                    !fromWishlist -> null
                    start != null -> stringResource(
                        R.string.wsh_pick_day_hint_timed,
                        start.formatTime(),
                        minuteToTime(start.minuteOfDay() + (place.durationMin ?: TimelineCalculator.DEFAULT_DURATION_MIN)).formatTime(),
                    )
                    else -> stringResource(R.string.wsh_pick_day_hint_1)
                },
                initial = place?.dayId,
                onConfirm = { onIntent(PlaceDetailIntent.MoveTo(it)) },
                onDismiss = { onIntent(PlaceDetailIntent.DismissDialog) },
                onSetDates = { onIntent(PlaceDetailIntent.SetTripDates) },
            )
        }
        null -> Unit
    }
}

/** Pencil (edit) + ⋯ menu: "Chuyển sang ngày…" / "Đưa vào lịch trình" / "Xoá", each only when allowed. */
@Composable
private fun PlaceActions(state: PlaceDetailUiState, onIntent: (PlaceDetailIntent) -> Unit) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    if (state.canEdit) TopBarIconButton(TripIcons.Edit, stringResource(R.string.plc_edit), { onIntent(PlaceDetailIntent.Edit) })
    if (state.canEdit || state.canMoveDay || state.canMoveToItinerary) {
        Box {
            TopBarIconButton(TripIcons.More, stringResource(R.string.ds_more_actions), { menuOpen = true })
            TripMenu(expanded = menuOpen, onDismiss = { menuOpen = false }) {
                if (state.canMoveDay) {
                    TripMenuItem(TripIcons.CalendarDay, stringResource(R.string.plc_move_to_day), { menuOpen = false; onIntent(PlaceDetailIntent.RequestMove) })
                }
                if (state.canMoveToItinerary) {
                    TripMenuItem(TripIcons.Route, stringResource(R.string.plc_move_to_itinerary), { menuOpen = false; onIntent(PlaceDetailIntent.RequestMove) })
                }
                if (state.canEdit) {
                    TripMenuItem(TripIcons.Delete, stringResource(R.string.plc_delete), { menuOpen = false; onIntent(PlaceDetailIntent.RequestDelete) }, danger = true)
                }
            }
        }
    }
}

/** ACTION_VIEW; false when no app can handle it (no map app / browser). */
private fun Context.view(uri: Uri): Boolean = try {
    startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (e: ActivityNotFoundException) {
    false
}

@TripPreviews
@Composable
private fun PlaceDetailContentPreview() = TripPreview { PlaceDetailScreen(PreviewData.content, {}) }

@TripPreviews
@Composable
private fun PlaceDetailWishlistPreview() = TripPreview { PlaceDetailScreen(PreviewData.wishlistParticipant, {}) }

@TripPreviews
@Composable
private fun PlaceDetailDeletedPreview() = TripPreview { PlaceDetailScreen(PlaceDetailUiState(isLoading = false, isDeleted = true), {}) }
