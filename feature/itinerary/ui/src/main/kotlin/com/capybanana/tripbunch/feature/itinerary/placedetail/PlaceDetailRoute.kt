package com.capybanana.tripbunch.feature.itinerary.placedetail

import androidx.compose.foundation.layout.navigationBarsPadding
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AvatarStack
import com.capybanana.tripbunch.designsystem.component.CategoryThumb
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.ContentTray
import com.capybanana.tripbunch.designsystem.component.ErrorState
import com.capybanana.tripbunch.designsystem.component.FooterBar
import com.capybanana.tripbunch.designsystem.component.GroupedSection
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.SyncBadge
import com.capybanana.tripbunch.designsystem.component.TopBarIconButton
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripMenu
import com.capybanana.tripbunch.designsystem.component.TripMenuItem
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.format.formatDayMonth
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.labelRes
import com.capybanana.tripbunch.feature.itinerary.common.DayPickerSheet
import com.capybanana.tripbunch.feature.itinerary.common.durationText
import com.capybanana.tripbunch.feature.itinerary.common.joinDot
import com.capybanana.tripbunch.feature.itinerary.common.minuteOfDay
import com.capybanana.tripbunch.feature.itinerary.common.minuteToTime
import com.capybanana.tripbunch.feature.itinerary.placedetail.components.CostCard
import com.capybanana.tripbunch.feature.itinerary.placedetail.components.PreviewData
import com.capybanana.tripbunch.itinerary.domain.TimelineCalculator
import com.capybanana.tripbunch.itinerary.domain.model.Place
import kotlinx.datetime.toLocalDateTime

@Composable
internal fun PlaceDetailRoute(viewModel: PlaceDetailViewModel, onBack: () -> Unit, onEdit: () -> Unit, onEditTripDates: () -> Unit) {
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

@Composable
private fun PlaceContent(state: PlaceDetailUiState, place: Place, onIntent: (PlaceDetailIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            CategoryThumb(place.category)
            TripTag(stringResource(place.category.labelRes()))
            if (place.isInWishlist) TripTag(stringResource(R.string.plc_wishlist), icon = TripIcons.Heart)
            if (place.syncStatus != SyncStatus.SYNCED) SyncBadge(place.syncStatus)
        }
        WhenWhereSection(state, place, onOpenMap = { onIntent(PlaceDetailIntent.OpenMap) })
        if (place.estimatedCosts.isNotEmpty()) CostCard(place.estimatedCosts, state.activeMembers, place.isInWishlist)
        if (place.note != null || place.url != null) {
            Panel {
                place.note?.let { Text(it, style = TripTheme.typography.bodyMedium) }
                place.url?.let {
                    Text(
                        it.removePrefix("https://").removePrefix("http://").removeSuffix("/"),
                        style = TripTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.Underline),
                        color = TripTheme.colors.onSurface,
                        modifier = Modifier.clickable { onIntent(PlaceDetailIntent.OpenUrl) },
                    )
                }
            }
        }
        if (place.fromWishlist && !place.isInWishlist) {
            Text(
                pluralStringResource(R.plurals.plc_from_wishlist, place.voterIds.size, place.voterIds.size, place.createdByName),
                style = TripTheme.typography.bodySmall,
                color = TripTheme.colors.onSurfaceVariant,
            )
        }
        val created = place.createdAt.toLocalDateTime(state.timeZone)
        // Wireframe: 40dp avatar + one muted 12/16 line.
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
            MemberAvatar(place.createdByName, place.createdBy.value)
            Text(
                stringResource(R.string.plc_added_by, place.createdByName, joinDot(created.time.formatTime(), created.date.formatDayMonth())),
                style = TripTheme.typography.bodySmall,
                color = TripTheme.colors.onSurfaceVariant,
            )
        }
        if (state.canVote) VoteRow(state, onToggle = { onIntent(PlaceDetailIntent.ToggleVote) })
    }
}

@Composable
private fun WhenWhereSection(state: PlaceDetailUiState, place: Place, onOpenMap: () -> Unit) {
    val duration = place.durationMin?.let { durationText(it) }
    val start = place.plannedStart
    val wishlistEnd = start?.let { minuteToTime(it.minuteOfDay() + (place.durationMin ?: 0)).formatTime() }
    val whenText = when {
        state.day != null && start != null -> {
            val dayLabel = stringResource(R.string.iti_day_label, state.day.index)
            val from = start.formatTime()
            val to = minuteToTime(start.minuteOfDay() + (place.durationMin ?: 0)).formatTime()
            // "Ngày 2 · 09:00 – 12:00 (3 giờ)" — plc_time_range takes day, start, end, duration.
            if (duration != null) {
                stringResource(R.string.plc_time_range, dayLabel, from, to, duration)
            } else {
                joinDot(dayLabel, stringResource(R.string.iti_overlap_title, from, to))
            }
        }
        state.day != null -> joinDot(stringResource(R.string.iti_day_label, state.day.index), stringResource(R.string.iti_untimed_group))
        // Wishlist: "18:00 – 20:00 (2 giờ)" / "Chưa có giờ · 2 giờ", then "Chưa có ngày".
        start != null && duration != null -> stringResource(R.string.plc_time_range_no_day, start.formatTime(), wishlistEnd.orEmpty(), duration)
        start != null -> start.formatTime()
        duration != null -> stringResource(R.string.plc_time_untimed_no_day, duration)
        else -> stringResource(R.string.plc_no_day)
    }
    val noDay = stringResource(R.string.plc_no_day).takeIf { state.day == null && whenText != it }
    GroupedSection {
        ListRow(title = whenText, subtitle = noDay, leading = { Icon(TripIcons.Clock, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant) })
        place.address?.let { address ->
            ListDivider()
            // Wireframe: "Mở bản đồ" sits under the address, 6dp below it.
            ListRow(
                title = address,
                leading = { Icon(TripIcons.MapPin, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant) },
                below = {
                    TripButton(
                        stringResource(R.string.plc_open_maps),
                        onOpenMap,
                        Modifier.padding(top = 6.dp),
                        style = TripButtonStyle.Ghost,
                        size = TripButtonSize.Small,
                        icon = TripIcons.Map,
                    )
                },
            )
        }
    }
}

@Composable
private fun VoteRow(state: PlaceDetailUiState, onToggle: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
        TripButton(
            text = joinDot(stringResource(R.string.plc_vote), state.voters.size.toString()),
            onClick = onToggle,
            icon = if (state.votedByMe) TripIcons.HeartFilled else TripIcons.Heart,
            style = if (state.votedByMe) TripButtonStyle.Primary else TripButtonStyle.Ghost,
            size = TripButtonSize.Small,
        )
        AvatarStack(state.voters.map { it.key to it.name })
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
