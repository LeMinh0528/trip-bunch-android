package com.capybanana.tripbunch.feature.trips.calendar

import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.trip.domain.model.TripPhase
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Days a trip covers (FR-02): open-ended ongoing trips run to today; other undated ends cover the start only. */
internal fun Trip.span(today: LocalDate): ClosedRange<LocalDate>? {
    val start = startDate ?: return null
    val end = endDate ?: if (status == TripStatus.ONGOING && today > start) today else start
    return start..end
}

/** Month grid (whole weeks) starting on [weekStart], with trip bars cut per week and packed into ≤ 3 lanes. */
internal fun buildMonth(month: LocalDate, weekStart: DayOfWeek, trips: List<Trip>, todayOf: (Trip) -> LocalDate): List<CalendarWeek> {
    val first = LocalDate(month.year, month.month, 1)
    val last = first.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1))
    var weekFirst = first.minus(DatePeriod(days = (first.dayOfWeek.isoDayNumber - weekStart.isoDayNumber + 7) % 7))
    val spans = trips.mapNotNull { trip -> trip.span(todayOf(trip))?.let { trip to it } }.sortedBy { it.second.start }
    val weeks = mutableListOf<CalendarWeek>()
    while (weekFirst <= last) {
        val days = (0 until 7).map { weekFirst.plus(DatePeriod(days = it)) }
        val weekLast = days.last()
        val bars = mutableListOf<CalendarBar>()
        val laneEnds = mutableListOf<Int>()
        val more = mutableMapOf<Int, Int>()
        for ((trip, span) in spans) {
            if (span.endInclusive < days.first() || span.start > weekLast) continue
            val startCol = days.indexOfFirst { it >= span.start }
            val endCol = days.indexOfLast { it <= span.endInclusive }
            var lane = laneEnds.indexOfFirst { it < startCol }
            if (lane < 0) {
                laneEnds += endCol
                lane = laneEnds.lastIndex
            } else {
                laneEnds[lane] = endCol
            }
            if (lane < MAX_LANES) {
                val isPast = trip.phase(todayOf(trip)) == TripPhase.PAST
                bars += CalendarBar(trip, startCol, endCol, lane, isFirstSegment = span.start >= days.first(), isPast = isPast)
            } else {
                for (col in startCol..endCol) more[col] = (more[col] ?: 0) + 1
            }
        }
        weeks += CalendarWeek(days, bars, more)
        weekFirst = weekFirst.plus(DatePeriod(days = 7))
    }
    return weeks
}

internal const val MAX_LANES = 3
