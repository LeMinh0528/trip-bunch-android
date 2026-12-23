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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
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
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * Hour axis of one day (FR-MAP-12): blocks sized by duration, overlaps side by side (≤ 3 columns, then "+n"),
 * "now" line when the trip is live and today is shown. Empty slots are tappable for the Owner.
 * ponytail: fixed 44dp per hour and no auto-scroll to "now"; tune when long days feel cramped.
 */
@Composable
internal fun DayTimeline(
    lane: TimelineLane?,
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
    val hourPx = with(LocalDensity.current) { TripComponents.Timeline.hour.toPx() }

    Box(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            // Wireframe `.tl.v2 .h`: 44dp per hour, dashed outline-variant line over the 40dp label column only.
            val dash = TripTheme.colors.outlineVariant
            Box(Modifier.width(TripComponents.Timeline.labelWidth).height(TripComponents.Timeline.hour * hours)) {
                (0 until hours).forEach { i ->
                    Text(
                        minuteToTime((firstHour + i) * 60).formatTime(),
                        style = TripTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"),
                        color = TripTheme.colors.onSurfaceVariant, // outline was 4.0:1 on the surface
                        modifier = Modifier
                            .offset(y = TripComponents.Timeline.hour * i)
                            .width(TripComponents.Timeline.labelWidth)
                            .height(TripComponents.Timeline.hour)
                            .drawBehind {
                                drawLine(dash, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
                            }
                            .padding(top = 2.dp),
                    )
                }
            }
            BoxWithConstraints(
                Modifier
                    .weight(1f)
                    .height(TripComponents.Timeline.hour * hours)
                    .onGloballyPositioned { lane?.update(it, windowStart, hourPx) }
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
                // Events start 4dp into the lane, sit 2dp inside their slot and keep 4dp between columns.
                val laneWidth = maxWidth - TripComponents.Timeline.laneInset
                timeline.blocks.forEach { block ->
                    val width = laneWidth / block.columnCount
                    TimelineBlockView(
                        block = block,
                        total = placeTotals[block.place.id],
                        onClick = { onOpen(block.place) },
                        onLongClick = { onLongPress(block.place) },
                        modifier = Modifier
                            .offset(x = TripComponents.Timeline.laneInset + width * block.column, y = minutesToDp(block.startMinute - windowStart) + TripComponents.Timeline.slotInset)
                            .width(if (block.column < block.columnCount - 1) width - TripComponents.Timeline.columnGap else width)
                            .height(maxOf(minutesToDp(block.endMinute - block.startMinute) - TripComponents.Timeline.slotInset * 2, TripComponents.Timeline.minBlock)),
                    )
                }
                timeline.overflows.forEach { overflow ->
                    val width = laneWidth / 3
                    OverflowBlock(
                        overflow = overflow,
                        onClick = { onOverflow(overflow) },
                        modifier = Modifier
                            .offset(x = TripComponents.Timeline.laneInset + width * overflow.column, y = minutesToDp(overflow.startMinute - windowStart) + TripComponents.Timeline.slotInset)
                            .width(width)
                            .height(maxOf(minutesToDp(overflow.endMinute - overflow.startMinute) - TripComponents.Timeline.slotInset * 2, TripComponents.Timeline.minBlock)),
                    )
                }
            }
        }
        // `.tl.v2 .now`: spans the label column, time chip on the left, dot where the lane starts.
        nowMinute?.let { NowLine(it, Modifier.offset(y = minutesToDp(it - windowStart))) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelineBlockView(block: TimelineBlock, total: Money?, onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier) {
    // Wireframe `.tl.v2 .ev`: white, 12dp corners, 3dp primary bar on the left, 28dp category tile with the number
    // badge, title 12/500, lines 11 muted. Past = surface + 1dp ring, muted; live = 2dp primary ring.
    val colors = TripTheme.colors
    val shape = RoundedCornerShape(TripTheme.radius.md)
    val past = block.timeState == TimeState.PAST
    val live = block.timeState == TimeState.LIVE
    val narrow = block.columnCount > 1
    // 44dp/hour: under 90 min only name + time fit (tighter padding, no cost/sync line); under 50 min one line.
    val minutes = block.endMinute - block.startMinute
    val short = minutes < 90
    val tiny = minutes < 50
    val ink = if (past) colors.onSurfaceVariant else colors.onSurface
    val start = minuteToTime(block.startMinute).formatTime()
    val range = start + "–" + minuteToTime(block.endMinute).formatTime()
    val small = TripTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal, lineHeight = 15.sp, letterSpacing = 0.sp, fontFeatureSettings = "tnum")
    val bar = if (past) colors.outline else colors.primary
    Row(
        modifier
            .clip(shape)
            .background(if (past) colors.surface else colors.surfaceContainerLowest)
            .then(
                when {
                    live -> Modifier.border(2.dp, colors.primary, shape)
                    past -> Modifier.border(1.dp, colors.outlineVariant, shape)
                    else -> Modifier
                },
            )
            .drawBehind { drawRect(bar, size = Size(TripComponents.Timeline.bar.toPx(), size.height)) }
            .combinedClickable(role = Role.Button, onClick = onClick, onLongClick = onLongClick)
            .padding(start = if (narrow) 9.dp else 10.dp, end = TripTheme.spacing.sm, top = if (short) 4.dp else 7.dp, bottom = if (short) 4.dp else 7.dp),
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        verticalAlignment = Alignment.Top,
    ) {
        if (!narrow && !tiny) {
            Box(Modifier.size(TripComponents.Timeline.tile)) {
                Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(TripTheme.radius.sm))
                        .background(if (past) colors.outlineVariant else colors.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        block.place.category.icon(),
                        contentDescription = null,
                        tint = if (past) colors.onSurfaceVariant else colors.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Box(
                    Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp)
                        .size(TripComponents.Timeline.numberBadge + 4.dp).clip(CircleShape).background(if (past) colors.surface else colors.surfaceContainerLowest)
                        .padding(2.dp).clip(CircleShape).background(if (past) colors.onSurfaceVariant else colors.primary), // white on outline was 4.3:1
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        block.number.toString(),
                        style = TextStyle(fontSize = 10.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, fontFamily = TripTheme.typography.labelSmall.fontFamily),
                        color = colors.onPrimary,
                    )
                }
            }
        }
        Column {
            if (tiny) {
                Text(
                    joinDot(joinDot(block.number.toString(), block.place.name), start),
                    style = TripTheme.typography.labelMedium.copy(letterSpacing = 0.sp, lineHeight = 16.sp),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                return@Column
            }
            Text(
                if (narrow) joinDot(block.number.toString(), block.place.name) else block.place.name,
                style = TripTheme.typography.labelMedium.copy(letterSpacing = 0.sp, lineHeight = 16.sp),
                color = ink,
                maxLines = if (narrow && !short) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(if (block.columnCount >= 3) start else range, style = small, color = colors.onSurfaceVariant, maxLines = 1)
            if (!narrow && !short) {
                total?.takeIf { !it.isZero }?.let {
                    Text(it.format(), style = small.copy(fontWeight = FontWeight.Medium), color = ink, maxLines = 1)
                }
                if (block.place.syncStatus == SyncStatus.PENDING) {
                    Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(TripIcons.Sync, contentDescription = null, tint = colors.warning, modifier = Modifier.size(11.dp))
                        Text(stringResource(R.string.syn_status_pending), style = small.copy(fontWeight = FontWeight.Medium), color = colors.warning)
                    }
                } else if (block.place.syncStatus == SyncStatus.REJECTED) {
                    SyncBadge(block.place.syncStatus)
                }
            }
        }
    }
}

@Composable
private fun OverflowBlock(overflow: TimelineOverflow, onClick: () -> Unit, modifier: Modifier) {
    // `.ev.more`: secondary container, 1dp outline-variant ring, "+3" 16/500 over "mục" 11/500.
    val shape = RoundedCornerShape(TripTheme.radius.md)
    Column(
        modifier
            .clip(shape)
            .background(TripTheme.colors.secondaryContainer)
            .border(1.dp, TripTheme.colors.outlineVariant, shape)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(R.string.iti_overlap_more, overflow.hiddenCount),
            style = TripTheme.typography.titleMedium.copy(lineHeight = 19.sp, letterSpacing = 0.sp),
            color = TripTheme.colors.onPrimaryContainer,
        )
        Text(stringResource(R.string.iti_more_items), style = TripTheme.typography.labelSmall, color = TripTheme.colors.onPrimaryContainer)
    }
}

/** Red "now" line with its time chip; screen readers hear "Bây giờ, 11:40". */
@Composable
private fun NowLine(minute: Int, modifier: Modifier) {
    val time = minuteToTime(minute).formatTime()
    val label = stringResource(R.string.iti_now, time)
    val red = TripTheme.colors.error
    Box(modifier.fillMaxWidth().height(16.dp).offset(y = (-8).dp).semantics { contentDescription = label }) {
        Box(Modifier.align(Alignment.CenterStart).fillMaxWidth().height(2.dp).background(red))
        Box(Modifier.align(Alignment.CenterStart).offset(x = TripComponents.Timeline.labelWidth - 4.dp).size(8.dp).clip(CircleShape).background(red))
        Text(
            time,
            style = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum", fontFamily = TripTheme.typography.labelSmall.fontFamily),
            color = TripTheme.colors.onError,
            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(red).padding(horizontal = 5.dp),
        )
    }
}

/** The hour lane as a drop target for "Chưa xếp giờ" pills; updated on layout, read on drop (not state). */
internal class TimelineLane {
    private var coordinates: LayoutCoordinates? = null
    private var windowStart = 0
    private var hourPx = 1f

    fun update(coordinates: LayoutCoordinates, windowStart: Int, hourPx: Float) {
        this.coordinates = coordinates
        this.windowStart = windowStart
        this.hourPx = hourPx
    }

    /** Start minute (5-minute step) under [position] of [source], or null when it is not over the lane. */
    fun minuteAt(source: LayoutCoordinates, position: Offset): Int? {
        val lane = coordinates?.takeIf { it.isAttached && source.isAttached } ?: return null
        val p = lane.localPositionOf(source, position)
        if (p.y < 0f || p.y > lane.size.height || p.x > lane.size.width) return null
        val minute = windowStart + (p.y / hourPx * 60).toInt()
        return (minute / SLOT_STEP * SLOT_STEP).coerceAtMost(LAST_START)
    }
}

private fun minutesToDp(minutes: Int): Dp = TripComponents.Timeline.hour * minutes / 60

private const val DEFAULT_START = 7 * 60
private const val MIN_HOURS = 6
private const val MAX_HOUR = 26
private const val SLOT_STEP = 5
private const val LAST_START = 24 * 60 - SLOT_STEP

@TripPreviews
@Composable
private fun DayTimelinePreview() = TripPreview {
    val day = PreviewData.itinerary.days[0]
    Box(Modifier.fillMaxSize().padding(TripTheme.spacing.lg)) {
        DayTimeline(null, day.timeline, nowMinute = 18 * 60 + 40, placeTotals = emptyMap(), onOpen = {}, onLongPress = {}, onOverflow = {}, onSlot = {})
    }
}
