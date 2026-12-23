package com.capybanana.tripbunch.feature.itinerary.wishlist.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.CategoryPickerSheet
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.feature.itinerary.common.DayPickerSheet
import com.capybanana.tripbunch.feature.itinerary.wishlist.WishlistIntent
import com.capybanana.tripbunch.feature.itinerary.wishlist.WishlistSheet
import com.capybanana.tripbunch.feature.itinerary.wishlist.WishlistUiState
import com.capybanana.tripbunch.itinerary.domain.WishlistSort
import com.capybanana.tripbunch.itinerary.domain.model.Place

@Composable
internal fun WishlistSheets(state: WishlistUiState, onIntent: (WishlistIntent) -> Unit) {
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
            title = pluralStringResource(R.plurals.wsh_pick_day, state.selected.size, state.selected.size),
            days = state.wishlist?.days.orEmpty(),
            placeCounts = state.dayPlaceCounts,
            hint = when {
                // Any timed item keeps its start; the rest go to "Chưa xếp giờ".
                state.wishlist?.pending.orEmpty().any { it.id in state.selected && it.plannedStart != null } ->
                    stringResource(R.string.wsh_pick_day_hint_mixed)
                state.selected.size == 1 -> stringResource(R.string.wsh_pick_day_hint_1)
                state.selected.size == 2 -> stringResource(R.string.wsh_pick_day_hint_2)
                else -> stringResource(R.string.wsh_pick_day_hint_other, state.selected.size)
            },
            onConfirm = { onIntent(WishlistIntent.MoveTo(it)) },
            onDismiss = dismiss,
            onSetDates = { onIntent(WishlistIntent.SetTripDates) },
        )
        null -> Unit
    }
    state.wishlist?.pending?.firstOrNull { it.id == state.votersOf }?.let { place -> VotersSheet(state, place, dismiss) }
}

/** "Ai muốn đi": every voter, me first when I voted. */
@Composable
private fun VotersSheet(state: WishlistUiState, place: Place, onDismiss: () -> Unit) {
    val people = place.voterIds.sortedByDescending { it == state.myMemberId }
    TripBottomSheet(onDismiss = onDismiss, title = stringResource(R.string.wsh_voters_title), onClose = onDismiss) {
        GroupedList(people) { id ->
            val name = state.memberNames[id].orEmpty()
            ListRow(
                title = name,
                titleExtra = if (id == state.myMemberId) stringResource(R.string.ds_member_you_suffix) else null,
                leading = { MemberAvatar(name, id.value) },
            )
        }
    }
}

internal fun voters(state: WishlistUiState, place: Place): List<Pair<String, String>> =
    place.voterIds.map { it.value to state.memberNames[it].orEmpty() }
