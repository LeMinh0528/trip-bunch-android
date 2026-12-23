package com.capybanana.tripbunch.feature.itinerary.itinerary.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import com.capybanana.tripbunch.designsystem.component.EmptyState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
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
    day.timeline.timed.mapIndexed { i, p -> p.id to i + 1 }.toMap()

/** "+n" sheet: every item intersecting the overflow range, by start time, numbered like on the axis. */
@Composable
internal fun OverlapSheet(overflow: TimelineOverflow, day: ItineraryDay, onOpen: (Place) -> Unit, onLongPress: (Place) -> Unit, onDismiss: () -> Unit) {
    val numbers = timedNumbers(day)
    val places = overflow.places
    FullScreenSheet(
        title = stringResource(R.string.iti_overlap_title, minuteToTime(overflow.startMinute).formatTime(), minuteToTime(overflow.endMinute).formatTime()),
        subtitle = pluralStringResource(R.plurals.iti_overlap_subtitle, places.size, places.size, day.day.index),
        onClose = onDismiss,
    ) {
        GroupedList(places) { place -> ScheduleRow(place, numbers[place.id], onOpen, onLongPress) }
    }
}

/**
 * "Toàn chuyến" day sheet (FR-39): timed places by start time (axis numbers), then "Chưa xếp giờ" by position;
 * budget items hidden. Footer "Xem trên trục giờ" → [onOpenTimeline]. An empty day centres the empty block, with the
 * Owner's "+ Thêm hoạt động" ([onAdd]) as the footer instead.
 */
@Composable
internal fun DaySheet(
    day: ItineraryDay,
    canEdit: Boolean,
    onOpen: (Place) -> Unit,
    onLongPress: (Place) -> Unit,
    onOpenTimeline: () -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    val numbers = timedNumbers(day)
    val timed = day.timeline.timed
    val untimed = day.timeline.untimed
    val empty = timed.isEmpty() && untimed.isEmpty()
    FullScreenSheet(
        title = dayRowTitle(day),
        subtitle = pluralStringResource(R.plurals.iti_trip_row_summary, day.timeline.placeCount, day.timeline.placeCount, day.budget.format()),
        onClose = onDismiss,
        scrollable = !empty,
        footer = when {
            !empty -> {
                {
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
                }
            }
            canEdit -> {
                { SheetFooter { TripButton(stringResource(R.string.iti_empty_add), onAdd, Modifier.weight(1f), icon = TripIcons.Plus) } }
            }
            else -> null
        },
    ) {
        if (empty) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    illustration = R.drawable.illo_empty_itinerary,
                    title = stringResource(R.string.iti_day_empty_title),
                    body = stringResource(if (canEdit) R.string.iti_day_empty_body else R.string.iti_day_empty_participant_body),
                )
            }
        }
        val longPress = onLongPress.takeIf { canEdit }
        if (timed.isNotEmpty()) GroupedList(timed) { place -> ScheduleRow(place, numbers[place.id], onOpen, longPress) }
        if (untimed.isNotEmpty()) {
            SectionHeader(stringResource(R.string.iti_untimed_group))
            GroupedList(untimed) { place -> ScheduleRow(place, null, onOpen, longPress) }
        }
    }
}

/**
 * Wireframe `.evrow`: start/end column ("—" when untimed), category tile, "n · name", category · duration.
 * Long press (Owner) → "Đặt giờ…" / "Chuyển sang ngày…".
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScheduleRow(place: Place, number: Int?, onOpen: (Place) -> Unit, onLongPress: ((Place) -> Unit)?) {
    val start = place.plannedStart
    val duration = place.durationMin ?: TimelineCalculator.DEFAULT_DURATION_MIN
    ListRow(
        title = if (number != null) joinDot(number.toString(), place.name) else place.name,
        titleStyle = TripTheme.typography.labelLarge,
        subtitle = if (start != null || place.durationMin != null) {
            joinDot(stringResource(place.category.labelRes()), durationText(duration))
        } else {
            stringResource(place.category.labelRes())
        },
        modifier = Modifier.combinedClickable(
            role = Role.Button,
            onClick = { onOpen(place) },
            onLongClick = onLongPress?.let { { it(place) } },
        ),
        leading = {
            Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
                // Column as wide as the locale's widest clock ("22:00" / "10:00 PM"), so times never wrap and every row lines up.
                Box(Modifier.widthIn(min = 48.dp)) {
                    Text(
                        minuteToTime(WIDEST_CLOCK_MIN).formatTime(),
                        Modifier.alpha(0f).clearAndSetSemantics {},
                        style = TripTheme.typography.moneyStrong,
                        maxLines = 1,
                    )
                    Column {
                        if (start != null) {
                            Text(start.formatTime(), style = TripTheme.typography.moneyStrong, maxLines = 1)
                            Text(
                                minuteToTime(start.minuteOfDay() + duration).formatTime(),
                                style = TripTheme.typography.bodySmall,
                                color = TripTheme.colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        } else {
                            Text(DASH, style = TripTheme.typography.moneyStrong, color = TripTheme.colors.onSurfaceVariant)
                        }
                    }
                }
                CategoryThumb(place.category)
            }
        },
    )
}

private const val DASH = "—"

/** 22:00 — the widest clock in both 24h and 12h ("10:00 PM"). */
private const val WIDEST_CLOCK_MIN = 22 * 60
