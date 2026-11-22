package com.capybanana.tripbunch.feature.itinerary.itinerary.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.SyncBadge
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.icon
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.common.joinDot
import com.capybanana.tripbunch.feature.itinerary.common.minuteToTime
import com.capybanana.tripbunch.itinerary.domain.DayTimeline
import com.capybanana.tripbunch.itinerary.domain.TimeState
import com.capybanana.tripbunch.itinerary.domain.TimelineBlock
import com.capybanana.tripbunch.itinerary.domain.TimelineOverflow
import com.capybanana.tripbunch.itinerary.domain.model.Place

/**
 * Hour axis of one day (FR-MAP-12): blocks sized by duration, overlaps side by side (≤ 3 columns, then "+n"),
 * "now" line when the trip is live and today is shown. Empty slots are tappable for the Owner.
 * ponytail: fixed 56dp per hour and no auto-scroll to "now"; tune when long days feel cramped.
 */
@Composable
internal fun DayTimeline(
    timeline: DayTimeline,
    nowMinute: Int?,
    placeTotals: Map<PlaceId, Money>,
    onOpen: (Place) -> Unit,
    onLongPress: (Place) -> Unit,
    onOverflow: (TimelineOverflow) -> Unit,
    onSlot: ((minute: Int) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val starts = timeline.blocks.map { it.startMinute } + timeline.overflows.map { it.startMinute } + listOfNotNull(nowMinute)
    val ends = timeline.blocks.map { it.endMinute } + timeline.overflows.map { it.endMinute } + listOfNotNull(nowMinute)
    val firstHour = ((starts.minOrNull() ?: DEFAULT_START) / 60).coerceAtMost(DEFAULT_START / 60)
    val lastHour = maxOf((ends.maxOrNull() ?: 0) / 60 + 1, firstHour + MIN_HOURS).coerceAtMost(MAX_HOUR)
    val windowStart = firstHour * 60
    val hours = lastHour - firstHour
    val hourPx = with(LocalDensity.current) { HOUR.toPx() }

    Row(modifier.fillMaxWidth()) {
        Box(Modifier.width(LABEL_WIDTH).height(HOUR * hours)) {
            (0 until hours).forEach { i ->
                Text(
                    minuteToTime((firstHour + i) * 60).formatTime(),
                    style = TripTheme.typography.micro,
                    color = TripTheme.colors.onSurfaceMuted,
                    modifier = Modifier.offset(y = HOUR * i),
                )
            }
        }
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .height(HOUR * hours)
                .then(
                    if (onSlot != null) {
                        Modifier.pointerInput(windowStart) {
                            detectTapGestures { offset ->
                                val minute = windowStart + (offset.y / hourPx * 60).toInt()
                                onSlot(minute / SLOT_STEP * SLOT_STEP)
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            val laneWidth = maxWidth
            (0..hours).forEach { i -> HorizontalDivider(Modifier.offset(y = HOUR * i), color = TripTheme.colors.outline) }
            timeline.blocks.forEach { block ->
                val width = laneWidth / block.columnCount
                TimelineBlockView(
                    block = block,
                    total = placeTotals[block.place.id],
                    onClick = { onOpen(block.place) },
                    onLongClick = { onLongPress(block.place) },
                    modifier = Modifier
                        .offset(x = width * block.column, y = minutesToDp(block.startMinute - windowStart))
                        .width(width - GAP)
                        .height(maxOf(minutesToDp(block.endMinute - block.startMinute) - GAP, MIN_BLOCK)),
                )
            }
            timeline.overflows.forEach { overflow ->
                val width = laneWidth / 3
                OverflowBlock(
                    overflow = overflow,
                    onClick = { onOverflow(overflow) },
                    modifier = Modifier
                        .offset(x = width * overflow.column, y = minutesToDp(overflow.startMinute - windowStart))
                        .width(width - GAP)
                        .height(maxOf(minutesToDp(overflow.endMinute - overflow.startMinute) - GAP, MIN_BLOCK)),
                )
            }
            nowMinute?.let { NowLine(it, Modifier.offset(y = minutesToDp(it - windowStart))) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelineBlockView(block: TimelineBlock, total: Money?, onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier) {
    val colors = TripTheme.colors
    val shape = RoundedCornerShape(TripTheme.radius.sm)
    val past = block.timeState == TimeState.PAST
    val textColor = if (past) colors.onSurfaceMuted else colors.onSurface
    val start = minuteToTime(block.startMinute).formatTime()
    val range = stringResource(R.string.iti_overlap_title, start, minuteToTime(block.endMinute).formatTime())
    Column(
        modifier
            .clip(shape)
            .background(if (past) colors.background else colors.surface)
            .border(if (block.timeState == TimeState.LIVE) 1.5.dp else 1.dp, if (block.timeState == TimeState.LIVE) colors.primary else colors.outline, shape)
            .combinedClickable(role = Role.Button, onClick = onClick, onLongClick = onLongClick)
            .padding(TripTheme.spacing.xs),
    ) {
        if (block.columnCount == 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs), verticalAlignment = Alignment.Top) {
                Icon(block.place.category.icon(), contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(16.dp))
                Column {
                    Text(joinDot(block.number.toString(), block.place.name), style = TripTheme.typography.label, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(range, style = TripTheme.typography.micro, color = colors.onSurfaceMuted)
                    total?.takeIf { !it.isZero }?.let { Text(it.format(), style = TripTheme.typography.micro, color = colors.onSurfaceMuted) }
                    if (block.place.syncStatus != SyncStatus.SYNCED) SyncBadge(block.place.syncStatus)
                }
            }
        } else {
            // Side-by-side blocks drop the icon; narrow (3-column) ones show only the start time.
            Text(joinDot(block.number.toString(), block.place.name), style = TripTheme.typography.label, color = textColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(if (block.columnCount >= 3) start else range, style = TripTheme.typography.micro, color = colors.onSurfaceMuted)
        }
    }
}

@Composable
private fun OverflowBlock(overflow: TimelineOverflow, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(TripTheme.radius.sm))
            .background(TripTheme.colors.primaryContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(TripTheme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.iti_overlap_more, overflow.hiddenCount), style = TripTheme.typography.bodyStrong, color = TripTheme.colors.onPrimaryContainer)
        Text(stringResource(R.string.iti_more_items), style = TripTheme.typography.micro, color = TripTheme.colors.onPrimaryContainer)
    }
}

/** Red "now" line with its time; screen readers hear "Bây giờ, 11:40". */
@Composable
private fun NowLine(minute: Int, modifier: Modifier) {
    val time = minuteToTime(minute).formatTime()
    val label = stringResource(R.string.iti_now, time)
    Row(modifier.fillMaxWidth().semantics { contentDescription = label }, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(TripTheme.colors.negative))
        Box(Modifier.weight(1f).height(1.5.dp).background(TripTheme.colors.negative))
        Text(time, style = TripTheme.typography.micro, color = TripTheme.colors.negative, modifier = Modifier.padding(start = TripTheme.spacing.xs))
    }
}

private fun minutesToDp(minutes: Int): Dp = HOUR * minutes / 60

private val HOUR = 56.dp
private val LABEL_WIDTH = 44.dp
private val GAP = 3.dp
private val MIN_BLOCK = 28.dp
private const val DEFAULT_START = 7 * 60
private const val MIN_HOURS = 6
private const val MAX_HOUR = 26
private const val SLOT_STEP = 15

@TripPreviews
@Composable
private fun DayTimelinePreview() = TripPreview {
    val day = PreviewData.itinerary.days[0]
    Box(Modifier.fillMaxSize().padding(TripTheme.spacing.lg)) {
        DayTimeline(day.timeline, nowMinute = 18 * 60 + 40, placeTotals = emptyMap(), onOpen = {}, onLongPress = {}, onOverflow = {}, onSlot = {})
    }
}
