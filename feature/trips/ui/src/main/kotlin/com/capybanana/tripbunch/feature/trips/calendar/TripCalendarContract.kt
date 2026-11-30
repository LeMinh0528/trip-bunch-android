package com.capybanana.tripbunch.feature.trips.calendar

import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** One week segment of a trip bar. Only the first segment shows icon + title (FR-08). */
internal data class CalendarBar(
    val trip: Trip,
    val startCol: Int,
    val endCol: Int,
    val lane: Int,
    val isFirstSegment: Boolean,
    val isPast: Boolean,
)

internal data class CalendarWeek(
    val days: List<LocalDate>,
    /** At most 3 lanes; the rest is counted per column as "+n". */
    val bars: List<CalendarBar>,
    val moreByCol: Map<Int, Int>,
) {
    /** [bars] per lane, left to right; the grid draws one row per non-empty lane. */
    val lanes: List<List<CalendarBar>> = (0 until MAX_LANES).map { lane -> bars.filter { it.lane == lane }.sortedBy { it.startCol } }
}

internal sealed interface CalendarTripTag {
    data object Ongoing : CalendarTripTag
    data class DaysLeft(val days: Int) : CalendarTripTag
    data object NoDate : CalendarTripTag
    data object None : CalendarTripTag
}

internal data class CalendarListItem(val trip: Trip, val today: LocalDate, val tag: CalendarTripTag)

internal data class TripCalendarUiState(
    val isLoading: Boolean = true,
    /** First day of the month on screen. */
    val month: LocalDate,
    val today: LocalDate,
    val weekStart: DayOfWeek,
    val weeks: List<CalendarWeek> = emptyList(),
    val selectedDate: LocalDate? = null,
    /** "Sắp tới" when nothing is selected, otherwise the trips of [selectedDate]. */
    val items: List<CalendarListItem> = emptyList(),
)

internal sealed interface TripCalendarIntent {
    data object PreviousMonth : TripCalendarIntent
    data object NextMonth : TripCalendarIntent
    data object Today : TripCalendarIntent
    data class SelectDate(val date: LocalDate) : TripCalendarIntent
    data class OpenTrip(val tripId: TripId) : TripCalendarIntent
    data object CreateTrip : TripCalendarIntent
    data object Back : TripCalendarIntent
}

internal sealed interface TripCalendarUiEffect {
    data class OpenTrip(val tripId: TripId) : TripCalendarUiEffect
    data object OpenCreate : TripCalendarUiEffect
    data object Back : TripCalendarUiEffect
}
