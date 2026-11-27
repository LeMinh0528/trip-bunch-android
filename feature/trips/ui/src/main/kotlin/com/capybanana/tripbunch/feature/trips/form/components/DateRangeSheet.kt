package com.capybanana.tripbunch.feature.trips.form.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.FullScreenSheet
import com.capybanana.tripbunch.designsystem.component.SheetFooter
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * SCR-004 "Chọn ngày đi" (FR-14): full-screen range picker. Months stacked vertically from [minDate]'s month
 * (2 months before today, or the saved start when earlier), unlimited forward; sticky weekday row; tap 1 = start,
 * tap 2 = end (same day twice = 1-day trip), earlier tap = new start, a third tap restarts. Days before
 * [minDate] are dimmed and not tappable. "Xong" writes both dates; ×, swipe and Back keep the form unchanged.
 */
@Composable
internal fun DateRangeSheet(
    initialStart: LocalDate?,
    initialEnd: LocalDate?,
    minDate: LocalDate,
    today: LocalDate,
    weekStart: DayOfWeek,
    onDone: (start: LocalDate?, end: LocalDate?) -> Unit,
    onDismiss: () -> Unit,
) {
    var startDays by rememberSaveable { mutableStateOf(initialStart?.toEpochDays()) }
    var endDays by rememberSaveable { mutableStateOf(initialEnd?.toEpochDays()) }
    val start = startDays?.let(LocalDate::fromEpochDays)
    val end = endDays?.let(LocalDate::fromEpochDays)
    val onTap: (LocalDate) -> Unit = { day ->
        when {
            start == null || end != null || day < start -> {
                startDays = day.toEpochDays()
                endDays = null
            }
            else -> endDays = day.toEpochDays()
        }
    }
    val firstMonth = LocalDate(minDate.year, minDate.month, 1)
    val focus = start ?: today
    val initialIndex = remember { monthsBetween(firstMonth, focus).coerceAtLeast(0) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    FullScreenSheet(
        title = stringResource(R.string.trf_date_sheet_title),
        subtitle = stringResource(R.string.trf_date_sheet_hint),
        onClose = onDismiss,
        scrollable = false,
        trailing = {
            TripButton(
                text = stringResource(R.string.trf_date_sheet_clear),
                onClick = {
                    startDays = null
                    endDays = null
                },
                style = TripButtonStyle.Text,
                size = TripButtonSize.Small,
                enabled = start != null,
            )
        },
        footer = { RangeFooter(start, end, onDone = { onDone(start, end) }) },
    ) {
        RangeSummary(start, end)
        WeekdayHeader(weekStart)
        LazyColumn(Modifier.fillMaxWidth().weight(1f), state = listState) {
            // ponytail: "unlimited" forward = 100 years of months; raise if anyone plans further ahead.
            items(count = MONTHS_AHEAD) { index ->
                MonthBlock(firstMonth.plus(DatePeriod(months = index)), weekStart, minDate, start, end, onTap)
            }
        }
    }
}

private fun monthsBetween(from: LocalDate, to: LocalDate): Int = (to.year - from.year) * 12 + (to.monthNumber - from.monthNumber)

/** "T7, 12/12/2026" → "T2, 14/12/2026"; empty sides read "Chọn ngày đi" / "Chọn ngày về". Live region. */
@Composable
private fun RangeSummary(start: LocalDate?, end: LocalDate?) {
    val locale = appLocale()
    val format: (LocalDate) -> String = { "${TripDateFormat.weekdayShort(it, locale)}, ${TripDateFormat.fullDate(it, locale)}" }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TripTheme.radius.lg))
            // Wireframe `.range-sum`: secondary container, 12/14 padding, 8dp gaps, primary arrow.
            .background(TripTheme.colors.secondaryContainer)
            .padding(horizontal = 14.dp, vertical = TripTheme.spacing.md)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        SummaryCell(stringResource(R.string.trf_date_sheet_start), start?.let(format) ?: stringResource(R.string.trf_date_sheet_title), Modifier.weight(1f))
        Icon(TripIcons.ArrowRight, contentDescription = null, tint = TripTheme.colors.primary, modifier = Modifier.size(20.dp))
        val endText = end?.let(format) ?: if (start != null) stringResource(R.string.trf_date_sheet_pick_end) else "–"
        SummaryCell(stringResource(R.string.trf_date_sheet_end), endText, Modifier.weight(1f))
    }
}

@Composable
private fun SummaryCell(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = TripTheme.typography.labelMedium, color = TripTheme.colors.onSurfaceVariant)
        Text(value, style = TripTheme.typography.titleSmall, color = TripTheme.colors.onSurface, maxLines = 1)
    }
}

@Composable
private fun WeekdayHeader(weekStart: DayOfWeek) {
    val locale = appLocale()
    // Any Monday works as an anchor to name the weekdays.
    val monday = LocalDate(2026, 11, 23)
    Row(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
        (0 until 7).forEach { col ->
            val day = monday.plus(DatePeriod(days = (weekStart.isoDayNumber - 1 + col) % 7))
            Text(
                TripDateFormat.weekdayShort(day, locale),
                style = TripTheme.typography.labelMedium,
                color = if (day.dayOfWeek.isWeekend()) TripTheme.colors.primary else TripTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun DayOfWeek.isWeekend() = this == DayOfWeek.SATURDAY || this == DayOfWeek.SUNDAY

@Composable
private fun MonthBlock(
    month: LocalDate,
    weekStart: DayOfWeek,
    minDate: LocalDate,
    start: LocalDate?,
    end: LocalDate?,
    onTap: (LocalDate) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(bottom = TripTheme.spacing.md)) {
        Text(
            stringResource(R.string.trf_date_sheet_month, month.monthNumber.toString(), month.year.toString()),
            style = TripTheme.typography.titleMonth,
            color = TripTheme.colors.onSurface,
            modifier = Modifier.padding(vertical = TripTheme.spacing.sm).semantics { heading() },
        )
        val lead = (month.dayOfWeek.isoDayNumber - weekStart.isoDayNumber + 7) % 7
        val length = month.daysUntil(month.plus(DatePeriod(months = 1)))
        val cells = lead + length
        for (row in 0 until (cells + 6) / 7) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val dayIndex = row * 7 + col - lead
                    if (dayIndex !in 0 until length) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        DayCell(month.plus(DatePeriod(days = dayIndex)), minDate, start, end, onTap, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: LocalDate, minDate: LocalDate, start: LocalDate?, end: LocalDate?, onTap: (LocalDate) -> Unit, modifier: Modifier) {
    val colors = TripTheme.colors
    val enabled = day >= minDate
    val isStart = day == start
    val isEnd = day == end
    val inside = start != null && end != null && day > start && day < end
    val isEdge = isStart || isEnd
    val hasBand = start != null && end != null && end > start
    val band = colors.secondaryContainer
    val label = stringResource(
        when {
            isStart -> R.string.trf_date_sheet_start
            isEnd -> R.string.trf_date_sheet_end
            else -> R.string.trf_date_sheet_title
        },
    )
    val spoken = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(appLocale()).format(day.toJavaLocalDate())
    val notSelectable = stringResource(R.string.gap_trf_date_unavailable)
    val inRange = stringResource(R.string.gap_trf_date_in_range)
    Box(
        modifier
            .height(TripComponents.RangeCalendar.cell)
            .clickable(enabled = enabled, role = Role.Button) { onTap(day) }
            .semantics {
                contentDescription = spoken
                when {
                    isEdge -> stateDescription = label
                    inside -> stateDescription = inRange
                    !enabled -> {
                        stateDescription = notSelectable
                        disabled()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // Pale band joining start → end: full cell inside, half cell on the edges.
        if (hasBand && (inside || isEdge)) {
            Row(Modifier.fillMaxWidth().height(TripComponents.RangeCalendar.disc)) {
                Box(Modifier.weight(1f).fillMaxHeight().background(if (inside || isEnd) band else Color.Transparent))
                Box(Modifier.weight(1f).fillMaxHeight().background(if (inside || isStart) band else Color.Transparent))
            }
        }
        Box(
            Modifier.size(TripComponents.RangeCalendar.disc).clip(CircleShape).background(if (isEdge) colors.primary else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day.dayOfMonth.toString(),
                style = TripTheme.typography.bodyMedium,
                color = when {
                    isEdge -> colors.onPrimary
                    !enabled -> colors.onSurface.copy(alpha = DISABLED_ALPHA)
                    day.dayOfWeek.isWeekend() -> colors.primary
                    else -> colors.onSurface
                },
            )
        }
    }
}

/** "{n} ngày · {n−1} đêm" + "Lịch trình tạo sẵn Ngày 1 → Ngày {n}" when both dates are set; "Xong" on the right. */
@Composable
private fun RangeFooter(start: LocalDate?, end: LocalDate?, onDone: () -> Unit) {
    SheetFooter {
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            if (start != null && end != null) {
                val days = start.daysUntil(end) + 1
                val context = LocalContext.current
                val nights = if (days == 1) {
                    stringResource(R.string.trf_date_sheet_nights_one)
                } else {
                    pluralStringResource(
                        R.plurals.trf_date_sheet_nights, days, days,
                        pluralStringResource(R.plurals.trf_date_sheet_nights_nights, days - 1, days - 1),
                    )
                }
                val itinerary = if (days == 1) {
                    context.getString(R.string.trf_date_sheet_itinerary_one)
                } else {
                    pluralStringResource(R.plurals.trf_date_sheet_itinerary, days, days)
                }
                Text(nights, style = TripTheme.typography.titleSmall, color = TripTheme.colors.onSurface)
                Text(itinerary, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
            }
        }
        TripButton(
            text = stringResource(R.string.trf_date_sheet_done),
            onClick = onDone,
            // Dimmed while a start waits for its end; on with both dates or none (after "Xoá ngày").
            enabled = (start == null) == (end == null),
            // Wireframe `.sheetfoot .btn`: regular 40dp, ≥ 112dp wide.
            modifier = Modifier.widthIn(min = 112.dp),
        )
    }
}

/** Earliest pickable day: 2 months before today, or the saved start when earlier (edit keeps old ranges). */
internal fun dateSheetMinDate(today: LocalDate, savedStart: LocalDate?): LocalDate {
    val limit = today.minus(DatePeriod(months = 2))
    return if (savedStart != null && savedStart < limit) savedStart else limit
}

private const val MONTHS_AHEAD = 1200
private const val DISABLED_ALPHA = 0.38f


@TripPreviews
@Composable
private fun DateRangeSheetPreview() = TripPreview {
    Box(Modifier.fillMaxSize()) {
        DateRangeSheet(
            initialStart = LocalDate(2026, 12, 12),
            initialEnd = LocalDate(2026, 12, 14),
            minDate = LocalDate(2026, 9, 23),
            today = LocalDate(2026, 11, 23),
            weekStart = DayOfWeek.MONDAY,
            onDone = { _, _ -> },
            onDismiss = {},
        )
    }
}
