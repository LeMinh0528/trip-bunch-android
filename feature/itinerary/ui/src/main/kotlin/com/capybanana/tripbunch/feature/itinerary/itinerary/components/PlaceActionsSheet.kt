package com.capybanana.tripbunch.feature.itinerary.itinerary.components

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.common.minuteToTime
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind

private data class Action(val icon: ImageVector, val label: String, val run: () -> Unit)

/** Owner long press on a block / tray item: "Đặt giờ…", "Bỏ giờ", "Chuyển sang ngày…", "Về Wishlist". */
@Composable
internal fun PlaceActionsSheet(
    place: Place,
    onSetTime: () -> Unit,
    onClearTime: () -> Unit,
    onMoveToDay: () -> Unit,
    onMoveToWishlist: () -> Unit,
    onDismiss: () -> Unit,
) {
    val actions = buildList {
        add(Action(TripIcons.Clock, stringResource(R.string.iti_set_time), onSetTime))
        if (place.plannedStart != null) add(Action(TripIcons.Close, stringResource(R.string.iti_clear_time), onClearTime))
        add(Action(TripIcons.CalendarDay, stringResource(R.string.iti_move_to_day), onMoveToDay))
        if (place.kind == PlaceKind.PLACE) add(Action(TripIcons.Heart, stringResource(R.string.iti_move_to_wishlist), onMoveToWishlist))
    }
    TripBottomSheet(onDismiss = onDismiss, title = place.name) {
        GroupedList(actions) { action ->
            ListRow(
                title = action.label,
                onClick = action.run,
                leading = { Icon(action.icon, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant) },
            )
        }
    }
}

/** Owner tapped an empty slot: add a new item there, or pick one from the Wishlist. */
@Composable
internal fun SlotSheet(startMinute: Int, onAddNew: () -> Unit, onFromWishlist: () -> Unit, onDismiss: () -> Unit) {
    val actions = listOf(
        Action(TripIcons.Plus, stringResource(R.string.iti_slot_add_new), onAddNew),
        Action(TripIcons.Heart, stringResource(R.string.iti_slot_from_wishlist), onFromWishlist),
    )
    TripBottomSheet(onDismiss = onDismiss, title = minuteToTime(startMinute).formatTime()) {
        GroupedList(actions) { action ->
            ListRow(
                title = action.label,
                onClick = action.run,
                leading = { Icon(action.icon, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant) },
            )
        }
    }
}
