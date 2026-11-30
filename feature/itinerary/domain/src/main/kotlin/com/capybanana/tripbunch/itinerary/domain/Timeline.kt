package com.capybanana.tripbunch.itinerary.domain

import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import kotlinx.datetime.LocalTime

enum class TimeState { NONE, PAST, LIVE }

/** One block on the hour axis. Minutes are from 00:00 of the day; end may exceed 1440 (crosses midnight). */
data class TimelineBlock(
    val place: Place,
    /** Order number among timed places, by start time. */
    val number: Int,
    val startMinute: Int,
    val endMinute: Int,
    val column: Int,
    val columnCount: Int,
    val durationMissing: Boolean,
    val timeState: TimeState,
)

/** "+n mục" block covering a cluster with more than 3 overlapping items; [places] (by start) feed the sheet. */
data class TimelineOverflow(val startMinute: Int, val endMinute: Int, val hiddenCount: Int, val column: Int, val places: List<Place>)

data class DayTimeline(
    val blocks: List<TimelineBlock>,
    val overflows: List<TimelineOverflow>,
    /** Every timed place of the day by start, then position: the hour-axis order (numbers 1..n). */
    val timed: List<Place>,
    /** Places of the day without a start time ("Chưa xếp giờ" tray), by position. */
    val untimed: List<Place>,
    val placeCount: Int,
    val scheduledMinutes: Int,
)

/** FR-MAP-12 layout: overlapping items side by side, at most 3 columns; beyond that 2 columns + "+n". */
object TimelineCalculator {
    const val MAX_COLUMNS = 3
    const val DEFAULT_DURATION_MIN = 60

    fun layout(places: List<Place>, nowMinute: Int?): DayTimeline {
        val dayPlaces = places.filter { it.kind == PlaceKind.PLACE }
        val timed = dayPlaces.filter { it.plannedStart != null }
            .sortedWith(compareBy<Place> { it.plannedStart }.thenBy { it.position })
        val numbers = timed.mapIndexed { i, p -> p.id to i + 1 }.toMap()

        val blocks = mutableListOf<TimelineBlock>()
        val overflows = mutableListOf<TimelineOverflow>()
        for (cluster in clusters(timed)) {
            val columns = assignColumns(cluster)
            val columnCount = columns.values.maxOrNull()?.plus(1) ?: 1
            if (columnCount <= MAX_COLUMNS) {
                cluster.forEach { p -> blocks += block(p, numbers.getValue(p.id), columns.getValue(p), columnCount, nowMinute) }
            } else {
                val kept = cluster.filter { columns.getValue(it) < MAX_COLUMNS - 1 }
                val hidden = cluster - kept.toSet()
                kept.forEach { p -> blocks += block(p, numbers.getValue(p.id), columns.getValue(p), MAX_COLUMNS, nowMinute) }
                overflows += TimelineOverflow(
                    startMinute = hidden.minOf { start(it) },
                    endMinute = hidden.maxOf { end(it) },
                    hiddenCount = hidden.size,
                    column = MAX_COLUMNS - 1,
                    places = cluster,
                )
            }
        }
        return DayTimeline(
            blocks = blocks,
            overflows = overflows,
            timed = timed,
            untimed = dayPlaces.filter { it.plannedStart == null }.sortedBy { it.position },
            placeCount = dayPlaces.size,
            scheduledMinutes = timed.sumOf { it.durationMin ?: 0 },
        )
    }

    private fun block(p: Place, number: Int, column: Int, columnCount: Int, now: Int?) = TimelineBlock(
        place = p,
        number = number,
        startMinute = start(p),
        endMinute = end(p),
        column = column,
        columnCount = columnCount,
        durationMissing = p.durationMin == null,
        timeState = when {
            now == null -> TimeState.NONE
            end(p) <= now -> TimeState.PAST
            start(p) <= now -> TimeState.LIVE
            else -> TimeState.NONE
        },
    )

    /**
     * Where the start-time wheel opens for a place without a start (SCR-007): end of the last timed place of [dayId]
     * rounded up to 5 min (≤ 23:55); 09:00 for the Wishlist (null) or a day with nothing timed.
     */
    fun suggestedStart(places: List<Place>, dayId: DayId?): LocalTime {
        val last = places.filter { dayId != null && it.dayId == dayId && it.kind == PlaceKind.PLACE && it.plannedStart != null }
            .maxWithOrNull(compareBy(::start).thenBy(::end)) ?: return LocalTime(9, 0)
        val minute = minOf((end(last) + 4) / 5 * 5, 23 * 60 + 55)
        return LocalTime(minute / 60, minute % 60)
    }

    private fun start(p: Place): Int = requireNotNull(p.plannedStart) { "timed place" }.let { it.hour * 60 + it.minute }

    private fun end(p: Place): Int = start(p) + (p.durationMin ?: DEFAULT_DURATION_MIN)

    /** Groups of transitively overlapping items (input sorted by start). */
    private fun clusters(sorted: List<Place>): List<List<Place>> {
        val result = mutableListOf<MutableList<Place>>()
        var clusterEnd = -1
        for (p in sorted) {
            if (result.isEmpty() || start(p) >= clusterEnd) {
                result += mutableListOf(p)
                clusterEnd = end(p)
            } else {
                result.last() += p
                clusterEnd = maxOf(clusterEnd, end(p))
            }
        }
        return result
    }

    /** Greedy: each item takes the first column whose last item already ended. */
    private fun assignColumns(cluster: List<Place>): Map<Place, Int> {
        val columnEnds = mutableListOf<Int>()
        return cluster.associateWith { p ->
            val free = columnEnds.indexOfFirst { it <= start(p) }
            if (free >= 0) {
                columnEnds[free] = end(p)
                free
            } else {
                columnEnds += end(p)
                columnEnds.lastIndex
            }
        }
    }
}
