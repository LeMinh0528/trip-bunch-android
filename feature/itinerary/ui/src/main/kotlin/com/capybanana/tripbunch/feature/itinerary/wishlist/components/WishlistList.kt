package com.capybanana.tripbunch.feature.itinerary.wishlist.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ChipRow
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripFilterChip
import com.capybanana.tripbunch.designsystem.component.spacedByCentringLast
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.labelRes
import com.capybanana.tripbunch.designsystem.theme.tripShadow
import com.capybanana.tripbunch.feature.itinerary.common.joinDot
import com.capybanana.tripbunch.feature.itinerary.common.minuteToTime
import com.capybanana.tripbunch.feature.itinerary.wishlist.WishlistIntent
import com.capybanana.tripbunch.feature.itinerary.wishlist.WishlistSheet
import com.capybanana.tripbunch.feature.itinerary.wishlist.WishlistUiState
import com.capybanana.tripbunch.feature.itinerary.wishlist.components.WishlistCard
import com.capybanana.tripbunch.feature.itinerary.wishlist.components.WishlistCardMode
import com.capybanana.tripbunch.feature.itinerary.wishlist.components.voters
import com.capybanana.tripbunch.itinerary.domain.WishlistFilter
import com.capybanana.tripbunch.itinerary.domain.WishlistSort

@Composable
internal fun WishlistList(state: WishlistUiState, onIntent: (WishlistIntent) -> Unit, modifier: Modifier) {
    val wishlist = state.wishlist ?: return
    val selecting = state.selectionMode
    // Only reached with a filter on (the unfiltered empty state is the screen's): keep the chips, centre the empty state.
    val filteredEmpty = wishlist.pending.isEmpty() && wishlist.scheduled.isEmpty()
    LazyColumn(
        modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = TripTheme.spacing.lg,
            end = TripTheme.spacing.lg,
            top = TripTheme.spacing.md,
            bottom = if (filteredEmpty) TripTheme.spacing.lg else LIST_BOTTOM,
        ),
        verticalArrangement = if (filteredEmpty) spacedByCentringLast(TripTheme.spacing.sm) else Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        if (!selecting) item(key = "filters") { WishlistFilters(state, onIntent) }
        if (filteredEmpty) {
            item(key = "filtered-empty") {
                EmptyState(
                    illustration = R.drawable.illo_empty_favorites,
                    title = stringResource(R.string.wsh_filter_empty),
                    body = stringResource(R.string.wsh_filter_empty_body),
                )
            }
            return@LazyColumn
        }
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
                onVoters = { onIntent(WishlistIntent.OpenVoters(place)) },
            )
        }
        if (wishlist.scheduled.isNotEmpty()) {
            item(key = "scheduled-header") {
                // Wireframe: `.k` "Đã vào lịch trình (2)" + 16dp muted chevron; the whole row toggles.
                SectionHeader(
                    stringResource(R.string.wsh_section_scheduled_count, wishlist.scheduled.size.toString()),
                    Modifier
                        .alpha(if (selecting) DISABLED_SECTION else 1f)
                        .clickable(enabled = !selecting, role = Role.Button) { onIntent(WishlistIntent.ToggleScheduled) },
                ) {
                    Icon(
                        if (state.showScheduled) TripIcons.ChevronUp else TripIcons.ChevronDown,
                        contentDescription = null,
                        tint = TripTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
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
internal fun WishlistFilters(state: WishlistUiState, onIntent: (WishlistIntent) -> Unit) {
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
internal fun SelectionBar(state: WishlistUiState, onMove: () -> Unit) {
    // Wireframe `.selbar`: white bar with an upward shadow, 12/16 padding (+ system bar), full-width primary button.
    Box(
        Modifier
            .fillMaxWidth()
            .tripShadow(TripTheme.elevation.selectionBar, RectangleShape)
            .background(TripTheme.colors.surfaceContainerLowest)
            .navigationBarsPadding()
            .padding(start = TripTheme.spacing.lg, end = TripTheme.spacing.lg, top = TripTheme.spacing.md, bottom = TripTheme.spacing.md),
    ) {
        val target = state.target
        val targetDay = target?.let { t -> state.wishlist?.days?.firstOrNull { it.id == t.dayId } }
        TripButton(
            text = if (target != null && targetDay != null) {
                stringResource(R.string.wsh_move_to_slot, minuteToTime(target.startMinute).formatTime(), targetDay.index)
            } else {
                pluralStringResource(R.plurals.wsh_move, state.selected.size, state.selected.size)
            },
            onClick = onMove,
            enabled = state.selected.isNotEmpty(),
            loading = state.isMoving,
            icon = TripIcons.CalendarPlus,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

internal const val DISABLED_SECTION = 0.5f

internal fun WishlistFilter.isActive(): Boolean = category != null || mineOnly

internal val LIST_BOTTOM = 96.dp
