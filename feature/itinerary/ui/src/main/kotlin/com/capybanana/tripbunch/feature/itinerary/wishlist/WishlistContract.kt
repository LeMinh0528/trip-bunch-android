package com.capybanana.tripbunch.feature.itinerary.wishlist

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.itinerary.domain.Wishlist
import com.capybanana.tripbunch.itinerary.domain.WishlistFilter
import com.capybanana.tripbunch.itinerary.domain.WishlistSort
import com.capybanana.tripbunch.itinerary.domain.model.Place

internal enum class WishlistSheet { SORT, CATEGORY, PICK_DAY }

/** Opened from an empty timeline slot ("Chọn từ Muốn đi"): pick exactly one item for this day / start. */
internal data class WishlistTarget(val dayId: DayId, val startMinute: Int)

internal data class WishlistUiState(
    val isLoading: Boolean = true,
    val wishlist: Wishlist? = null,
    /** Any Wishlist item at all, ignoring filters (pending or scheduled): the "+ Thêm" FAB stays then. */
    val hasItems: Boolean = false,
    val target: WishlistTarget? = null,
    val filter: WishlistFilter = WishlistFilter(),
    val myMemberId: MemberId? = null,
    val memberNames: Map<MemberId, String> = emptyMap(),
    val dayPlaceCounts: Map<DayId, Int> = emptyMap(),
    val canAdd: Boolean = false,
    val canVote: Boolean = false,
    /** Owner: "Chọn" → selection mode → move into a day. */
    val canMove: Boolean = false,
    val selectionMode: Boolean = false,
    val selected: Set<PlaceId> = emptySet(),
    val showScheduled: Boolean = false,
    val sheet: WishlistSheet? = null,
    /** "Ai muốn đi" sheet of this item. */
    val votersOf: PlaceId? = null,
    val isMoving: Boolean = false,
) {
    val pendingCount: Int get() = wishlist?.pending?.size ?: 0
}

internal sealed interface WishlistIntent {
    data object Back : WishlistIntent
    data object Add : WishlistIntent
    data class OpenPlace(val place: Place) : WishlistIntent
    data class ToggleVote(val place: Place) : WishlistIntent
    data class OpenVoters(val place: Place) : WishlistIntent
    data class SetSort(val sort: WishlistSort) : WishlistIntent
    data object ToggleMine : WishlistIntent
    data class SetCategory(val category: Category?) : WishlistIntent
    data class OpenSheet(val sheet: WishlistSheet) : WishlistIntent
    data object DismissSheet : WishlistIntent
    data object EnterSelection : WishlistIntent
    data object ExitSelection : WishlistIntent
    data object ToggleScheduled : WishlistIntent
    data class MoveTo(val dayId: DayId) : WishlistIntent
    /** "Đặt ngày đi" in the day picker of a trip without dates. */
    data object SetTripDates : WishlistIntent
}

internal sealed interface WishlistUiEffect {
    data object Back : WishlistUiEffect
    data object Add : WishlistUiEffect
    data class OpenPlace(val placeId: PlaceId) : WishlistUiEffect
    data class Moved(val count: Int, val dayId: DayId, val dayIndex: Int) : WishlistUiEffect
    data object WriteFailed : WishlistUiEffect
    data object EditTripDates : WishlistUiEffect
}
