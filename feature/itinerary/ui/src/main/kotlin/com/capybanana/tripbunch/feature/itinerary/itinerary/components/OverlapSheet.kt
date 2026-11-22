package com.capybanana.tripbunch.feature.itinerary.itinerary.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.CategoryThumb
import com.capybanana.tripbunch.designsystem.component.FullScreenSheet
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.ListRow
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

/** "+n" sheet: every item intersecting the overflow range, by start time, numbered like on the axis. */
@Composable
internal fun OverlapSheet(overflow: TimelineOverflow, day: ItineraryDay, onOpen: (Place) -> Unit, onDismiss: () -> Unit) {
    val timed = (day.timeline.blocks.map { it.place } + day.timeline.overflows.flatMap { it.places })
        .distinctBy { it.id }
        .sortedWith(compareBy({ it.plannedStart }, { it.position }))
    val numbers = timed.mapIndexed { i, p -> p.id to i + 1 }.toMap()
    val places = overflow.places.sortedWith(compareBy({ it.plannedStart }, { it.position }))
    FullScreenSheet(
        title = stringResource(R.string.iti_overlap_title, minuteToTime(overflow.startMinute).formatTime(), minuteToTime(overflow.endMinute).formatTime()),
        subtitle = stringResource(R.string.iti_overlap_subtitle, places.size, day.day.index),
        onClose = onDismiss,
    ) {
        GroupedList(places) { place ->
            val start = place.plannedStart
            val duration = place.durationMin ?: TimelineCalculator.DEFAULT_DURATION_MIN
            ListRow(
                title = joinDot((numbers[place.id] ?: 0).toString(), place.name),
                subtitle = joinDot(stringResource(place.category.labelRes()), durationText(duration)),
                onClick = { onOpen(place) },
                leading = {
                    Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
                        Column(Modifier.width(48.dp)) {
                            start?.let {
                                Text(it.formatTime(), style = TripTheme.typography.moneyStrong)
                                Text(
                                    minuteToTime(it.minuteOfDay() + duration).formatTime(),
                                    style = TripTheme.typography.caption,
                                    color = TripTheme.colors.onSurfaceMuted,
                                )
                            }
                        }
                        CategoryThumb(place.category)
                    }
                },
            )
        }
    }
}
