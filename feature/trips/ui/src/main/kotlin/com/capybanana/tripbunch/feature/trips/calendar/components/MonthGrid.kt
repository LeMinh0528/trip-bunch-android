package com.capybanana.tripbunch.feature.trips.calendar.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.capybanana.tripbunch.designsystem.theme.calendarBarColors
import androidx.compose.material3.Icon
import com.capybanana.tripbunch.designsystem.icon.symbol
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.TopBarIconButton
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.trips.calendar.CalendarBar
import com.capybanana.tripbunch.feature.trips.calendar.CalendarWeek
import kotlinx.datetime.LocalDate

/**
 * Month card: ‹ "Tháng 12/2026" ›, weekday header, weeks with trip bars (first segment carries icon + title).
 * 200% font: each day only shows a colour dot per trip under its number (SRS SCR-027), no bars.
 * ponytail: no swipe between months; buttons cover navigation.
 */
@Composable
internal fun MonthGrid(
    month: LocalDate,
    today: LocalDate,
    weeks: List<CalendarWeek>,
    selectedDate: LocalDate?,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Panel(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Wireframe: 40dp tonal round arrows around a Title Month label.
            TopBarIconButton(
                TripIcons.ChevronLeft,
                stringResource(R.string.cal_prev_month),
                onPrevious,
                Modifier.size(40.dp).clip(CircleShape).background(TripTheme.colors.secondaryContainer),
                tint = TripTheme.colors.onSecondaryContainer,
            )
            Text(
                stringResource(R.string.spo_range_month, month.monthNumber, month.year),
                style = TripTheme.typography.titleMonth,
                color = TripTheme.colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            TopBarIconButton(
                TripIcons.ChevronRight,
                stringResource(R.string.cal_next_month),
                onNext,
                Modifier.size(40.dp).clip(CircleShape).background(TripTheme.colors.secondaryContainer),
                tint = TripTheme.colors.onSecondaryContainer,
            )
        }
        val locale = appLocale()
        weeks.firstOrNull()?.let { first ->
            Row(Modifier.fillMaxWidth()) {
                first.days.forEachIndexed { col, day ->
                    // `.mcal .wd`: 11/500, weekend columns primary, 2/6 padding.
                    Text(
                        TripDateFormat.weekdayShort(day, locale),
                        style = TripTheme.typography.labelSmall,
                        color = if (col >= WEEKEND_FROM) TripTheme.colors.primary else TripTheme.colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).padding(top = 2.dp, bottom = 6.dp),
                    )
                }
            }
        }
        weeks.forEach { week -> WeekRow(week, month, today, selectedDate, onSelectDate) }
    }
}

@Composable
private fun WeekRow(week: CalendarWeek, month: LocalDate, today: LocalDate, selected: LocalDate?, onSelect: (LocalDate) -> Unit) {
    // `.mcal .wk`: line on top, ≥ 58dp, 4 / 6 padding, 3dp between rows.
    HorizontalDivider(color = TripTheme.colors.outlineVariant)
    val dotsOnly = TripTheme.isLargeFont
    Column(Modifier.fillMaxWidth().heightIn(min = TripComponents.MonthCalendar.weekMin).padding(top = 4.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth()) {
            week.days.forEachIndexed { col, day -> DayCell(day, col, week, month, today, day == selected, onSelect, dotsOnly, Modifier.weight(1f)) }
        }
        if (!dotsOnly) for (bars in week.lanes) {
            if (bars.isEmpty()) continue
            Row(Modifier.fillMaxWidth().height(TripComponents.MonthCalendar.bar + 2.dp).clearAndSetSemantics { }) {
                var col = 0
                bars.forEach { bar ->
                    gap(bar.startCol - col)
                    TripBarSegment(bar, Modifier.weight((bar.endCol - bar.startCol + 1).toFloat()))
                    col = bar.endCol + 1
                }
                gap(7 - col)
            }
        }
    }
}

@Composable
private fun RowScope.gap(columns: Int) {
    if (columns > 0) Spacer(Modifier.weight(columns.toFloat()))
}

@Composable
private fun DayCell(
    day: LocalDate,
    col: Int,
    week: CalendarWeek,
    month: LocalDate,
    today: LocalDate,
    isSelected: Boolean,
    onSelect: (LocalDate) -> Unit,
    dotsOnly: Boolean,
    modifier: Modifier,
) {
    val colors = TripTheme.colors
    val inMonth = day.month == month.month
    val isToday = day == today
    Column(
        modifier
            .clip(RoundedCornerShape(TripTheme.radius.sm))
            .background(if (isSelected) colors.secondaryContainer else Color.Transparent)
            .selectable(selected = isSelected, role = Role.Button, onClick = { onSelect(day) }),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(TripComponents.MonthCalendar.day).clip(CircleShape).background(if (isToday) colors.primary else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day.dayOfMonth.toString(),
                style = TripTheme.typography.labelMedium.copy(letterSpacing = 0.sp, fontFeatureSettings = "tnum"),
                color = when {
                    isToday -> colors.onPrimary
                    inMonth -> colors.onSurface
                    else -> colors.onSurfaceVariant // AA: the old 60% alpha was ~2.7:1
                },
            )
        }
        if (dotsOnly) {
            Row(Modifier.padding(top = 2.dp).clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                week.bars.filter { col in it.startCol..it.endCol }.sortedBy { it.lane }.forEach { bar ->
                    val color = if (bar.isPast) colors.onSurfaceVariant else bar.trip.color.calendarBarColors().second
                    Box(Modifier.size(DOT).clip(CircleShape).background(color))
                }
            }
        }
        week.moreByCol[col]?.let {
            Text(stringResource(R.string.cal_more, it), style = TripTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun TripBarSegment(bar: CalendarBar, modifier: Modifier) {
    val colors = TripTheme.colors
    // Wireframe `.mcal .ev`: trip tint + trip ink (dark: see calendarBarColors); past = surface + muted (FR-09).
    val (background, content) =
        if (bar.isPast) colors.surface to colors.onSurfaceVariant else bar.trip.color.calendarBarColors()
    Box(
        modifier
            .padding(horizontal = 1.dp, vertical = 1.dp)
            .height(TripComponents.MonthCalendar.bar)
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .padding(horizontal = TripTheme.spacing.xs),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (bar.isFirstSegment) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                Icon(
                    bar.trip.icon.symbol(),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(TripComponents.TripIcon.calendarBarGlyph),
                )
                Text(
                    bar.trip.title,
                    style = TripTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.sp),
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private const val WEEKEND_FROM = 5

/** TODO(design): no token for the 200% day dot. */
private val DOT = 6.dp

@TripPreviews
@Composable
private fun MonthGridPreview() = TripPreview {
    val state = PreviewData.content
    MonthGrid(state.month, state.today, state.weeks, null, {}, {}, {}, Modifier.padding(TripTheme.spacing.lg))
}
