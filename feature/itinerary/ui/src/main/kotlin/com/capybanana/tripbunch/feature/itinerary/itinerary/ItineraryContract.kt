package com.capybanana.tripbunch.feature.itinerary.itinerary

import androidx.annotation.StringRes
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.itinerary.domain.DayBudget
import com.capybanana.tripbunch.itinerary.domain.Itinerary
import com.capybanana.tripbunch.itinerary.domain.ItineraryDay
import com.capybanana.tripbunch.itinerary.domain.PlaceBudget
import com.capybanana.tripbunch.itinerary.domain.TimelineOverflow
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import kotlinx.datetime.LocalTime

internal enum class ItineraryViewMode { DAY, TRIP }

/** Sheets / dialogs owned by the tab; never routes (CODING_RULES §7.3). */
internal sealed interface ItinerarySheet {
    /** "Khoản dự kiến", whole trip ([dayId] null) or one day (budget chip). */
    data class Budget(val dayId: DayId?) : ItinerarySheet
    data class Overlap(val overflow: TimelineOverflow, val day: ItineraryDay) : ItinerarySheet

    /** "Toàn chuyến" day row tapped: that day's schedule (FR-39); by index so it follows live data. */
    data class Day(val dayIndex: Int) : ItinerarySheet
    data class PlaceActions(val place: Place) : ItinerarySheet
    /** [initial]: the place's start, or the suggested one after the day's last timed place (SCR-007). */
    data class SetTime(val place: Place, val initial: LocalTime) : ItinerarySheet
    data class MoveToDay(val place: Place) : ItinerarySheet

    /** Owner tapped an empty slot on the hour axis. */
    data class Slot(val dayId: DayId, val startMinute: Int) : ItinerarySheet
}

internal data class ItineraryUiState(
    val isLoading: Boolean = true,
    val itinerary: Itinerary? = null,
    val viewMode: ItineraryViewMode = ItineraryViewMode.DAY,
    val selectedDayIndex: Int = 0,
    val isOnline: Boolean = true,
    val sheet: ItinerarySheet? = null,
    val isAddingDay: Boolean = false,
    /** Day blocks of the open "Khoản dự kiến" sheet: every day, or the one whose chip was tapped. */
    val budgetSheetDays: List<DayBudget> = emptyList(),
    /** Undated budget items; trip-level sheet only. */
    val budgetSheetUndated: List<PlaceBudget> = emptyList(),
) {
    val selectedDay: ItineraryDay? get() = itinerary?.days?.getOrNull(selectedDayIndex)
    val canEdit: Boolean get() = itinerary?.permissions?.canEditItinerary == true

    /** Estimated total per place in base currency (FR-MAP-21), for the timeline blocks. */
    val placeTotals: Map<PlaceId, Money>
        get() {
            val budget = itinerary?.budget ?: return emptyMap()
            return budget.days.flatMap { it.places }.associate { it.place.id to it.totalBase(budget.total.currency) }
        }
}

internal sealed interface ItineraryIntent {
    data class SelectMode(val mode: ItineraryViewMode) : ItineraryIntent
    data class SelectDay(val index: Int) : ItineraryIntent
    data class OpenDaySheet(val index: Int) : ItineraryIntent

    /** "Xem trên trục giờ": close the day sheet and show that day in "Theo ngày". */
    data class OpenDayFromOverview(val index: Int) : ItineraryIntent
    /** [slot]: "Chọn từ Muốn đi" from an empty timeline slot (pick one item for that day / time). */
    data class OpenWishlist(val slot: ItinerarySheet.Slot? = null) : ItineraryIntent

    /** "Xem" after moving items into [dayId] (SCR-006 / SCR-029): show that day in "Theo ngày". */
    data class ShowDay(val dayId: DayId) : ItineraryIntent
    data class OpenPlace(val placeId: PlaceId) : ItineraryIntent
    data class OpenBudgetLine(val place: Place) : ItineraryIntent
    data class AddPlace(val dayId: DayId?, val startMinute: Int? = null) : ItineraryIntent
    data class OpenBudget(val dayId: DayId?) : ItineraryIntent
    data class OpenOverlap(val overflow: TimelineOverflow, val day: ItineraryDay) : ItineraryIntent
    data class PlaceLongPress(val place: Place) : ItineraryIntent
    data class TapSlot(val dayId: DayId, val minute: Int) : ItineraryIntent
    data class RequestSetTime(val place: Place) : ItineraryIntent
    data class SetTime(val place: Place, val time: LocalTime?) : ItineraryIntent
    data class RequestMoveToDay(val place: Place) : ItineraryIntent
    data class MoveToDay(val place: Place, val dayId: DayId?) : ItineraryIntent
    data object DismissSheet : ItineraryIntent
    data object AddDay : ItineraryIntent
    data object SetTripDates : ItineraryIntent

    /** Map button next to the view switch: SCR-038 on the viewed day ("Theo ngày") or on every day ("Toàn chuyến"). */
    data object OpenMap : ItineraryIntent
}

internal sealed interface ItineraryUiEffect {
    data class OpenPlace(val placeId: PlaceId) : ItineraryUiEffect
    data class EditPlace(val placeId: PlaceId) : ItineraryUiEffect
    data class AddPlace(val dayId: DayId?, val startMinute: Int?, val budgetItem: Boolean = false) : ItineraryUiEffect
    data class OpenWishlist(val dayId: DayId? = null, val startMinute: Int? = null) : ItineraryUiEffect
    data object EditTripDates : ItineraryUiEffect
    data class OpenMap(val dayId: DayId?) : ItineraryUiEffect
    data class Message(@StringRes val text: Int) : ItineraryUiEffect
}

internal val Place.isBudgetItem: Boolean get() = kind == PlaceKind.BUDGET_ITEM
