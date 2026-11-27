package com.capybanana.tripbunch.feature.itinerary.itinerary.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.CategoryThumb
import com.capybanana.tripbunch.designsystem.component.FullScreenSheet
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.SheetFooter
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.labelRes
import com.capybanana.tripbunch.feature.itinerary.common.durationText
import com.capybanana.tripbunch.feature.itinerary.common.joinDot
import com.capybanana.tripbunch.feature.itinerary.common.minuteOfDay
import com.capybanana.tripbunch.feature.itinerary.common.minuteToTime
import com.capybanana.tripbunch.itinerary.domain.ItineraryDay
import com.capybanana.tripbunch.itinerary.domain.TimelineCalculator
import com.capybanana.tripbunch.itinerary.domain.TimelineOverflow
import com.capybanana.tripbunch.itinerary.domain.model.Place

/** Axis numbers: every timed item of the day by start time, 1-based (same order as the hour axis). */
private fun timedNumbers(day: ItineraryDay): Map<PlaceId, Int> =
    (day.timeline.blocks.map { it.place } + day.timeline.overflows.flatMap { it.places })
        .distinctBy { it.id }
        .sortedWith(compareBy({ it.plannedStart }, { it.position }))
        .mapIndexed { i, p -> p.id to i + 1 }
        .toMap()

/** "+n" sheet: every item intersecting the overflow range, by start time, numbered like on the axis. */
@Composable
internal fun OverlapSheet(overflow: TimelineOverflow, day: ItineraryDay, onOpen: (Place) -> Unit, onDismiss: () -> Unit) {
    val numbers = timedNumbers(day)
    val places = overflow.places.sortedWith(compareBy({ it.plannedStart }, { it.position }))
    FullScreenSheet(
        title = stringResource(R.string.iti_overlap_title, minuteToTime(overflow.startMinute).formatTime(), minuteToTime(overflow.endMinute).formatTime()),
        subtitle = pluralStringResource(R.plurals.iti_overlap_subtitle, places.size, places.size, day.day.index),
        onClose = onDismiss,
    ) {
        GroupedList(places) { place -> ScheduleRow(place, numbers[place.id], onOpen) }
    }
}

/**
 * "Toàn chuyến" day sheet (FR-39): timed places by start time (axis numbers), then "Chưa xếp giờ" by position;
 * budget items hidden. Footer "Xem trên trục giờ" → [onOpenTimeline].
 */
@Composable
internal fun DaySheet(day: ItineraryDay, onOpen: (Place) -> Unit, onOpenTimeline: () -> Unit, onDismiss: () -> Unit) {
    val numbers = timedNumbers(day)
    val timed = (day.timeline.blocks.map { it.place } + day.timeline.overflows.flatMap { it.places })
        .distinctBy { it.id }
        .filter { it.kind == PlaceKind.PLACE }
        .sortedWith(compareBy({ it.plannedStart }, { it.position }))
    val untimed = day.timeline.untimed.filter { it.kind == PlaceKind.PLACE }.sortedBy { it.position }
    FullScreenSheet(
        title = dayRowTitle(day),
        subtitle = pluralStringResource(R.plurals.iti_trip_row_summary, day.timeline.placeCount, day.timeline.placeCount, day.budget.format()),
        onClose = onDismiss,
        footer = {
            SheetFooter {
                TripButton(
                    stringResource(R.string.iti_day_sheet_open_timeline),
                    onOpenTimeline,
                    Modifier.weight(1f),
                    style = TripButtonStyle.Ghost,
                    size = TripButtonSize.Medium,
                    icon = TripIcons.Clock,
                )
            }
        },
    ) {
        if (timed.isEmpty() && untimed.isEmpty()) {
            Text(stringResource(R.string.iti_empty_title), style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurfaceVariant)
        }
        if (timed.isNotEmpty()) GroupedList(timed) { place -> ScheduleRow(place, numbers[place.id], onOpen) }
        if (untimed.isNotEmpty()) {
            SectionHeader(stringResource(R.string.iti_untimed_group))
            GroupedList(untimed) { place -> ScheduleRow(place, null, onOpen) }
        }
    }
}

/** Wireframe `.evrow`: start/end column ("—" when untimed), category tile, "n · name", category · duration. */
@Composable
private fun ScheduleRow(place: Place, number: Int?, onOpen: (Place) -> Unit) {
    val start = place.plannedStart
    val duration = place.durationMin ?: TimelineCalculator.DEFAULT_DURATION_MIN
    ListRow(
        title = if (number != null) joinDot(number.toString(), place.name) else place.name,
        subtitle = if (start != null || place.durationMin != null) {
            joinDot(stringResource(place.category.labelRes()), durationText(duration))
        } else {
            stringResource(place.category.labelRes())
        },
        onClick = { onOpen(place) },
        leading = {
            Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
                Column(Modifier.width(48.dp)) {
                    if (start != null) {
                        Text(start.formatTime(), style = TripTheme.typography.moneyStrong)
                        Text(
                            minuteToTime(start.minuteOfDay() + duration).formatTime(),
                            style = TripTheme.typography.bodySmall,
                            color = TripTheme.colors.onSurfaceVariant,
                        )
                    } else {
                        Text(DASH, style = TripTheme.typography.moneyStrong, color = TripTheme.colors.onSurfaceVariant)
                    }
                }
                CategoryThumb(place.category)
            }
        },
    )
}

private const val DASH = "—"
