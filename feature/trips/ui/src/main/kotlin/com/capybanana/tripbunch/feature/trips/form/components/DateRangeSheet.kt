package com.capybanana.tripbunch.feature.trips.form.components

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
import kotlinx.datetime.minus
import kotlinx.datetime.plus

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
