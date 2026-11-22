package com.capybanana.tripbunch.feature.trips.calendar.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import com.capybanana.tripbunch.designsystem.theme.color
import com.capybanana.tripbunch.designsystem.theme.glyph
import com.capybanana.tripbunch.feature.trips.calendar.CalendarBar
import com.capybanana.tripbunch.feature.trips.calendar.CalendarWeek
import com.capybanana.tripbunch.feature.trips.calendar.MAX_LANES
import kotlinx.datetime.LocalDate

/**
 * Month card: ‹ "Tháng 12/2026" ›, weekday header, weeks with trip bars (first segment carries icon + title).
 * ponytail: no swipe between months and no dots-only mode at 200% font; buttons cover navigation.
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
            TopBarIconButton(TripIcons.ChevronLeft, stringResource(R.string.cal_prev_month), onPrevious)
            Text(
                stringResource(R.string.spo_range_month, month.monthNumber, month.year),
                style = TripTheme.typography.bodyStrong,
                color = TripTheme.colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            TopBarIconButton(TripIcons.ChevronRight, stringResource(R.string.cal_next_month), onNext)
        }
        val locale = appLocale()
        weeks.firstOrNull()?.let { first ->
            Row(Modifier.fillMaxWidth()) {
                first.days.forEach { day ->
                    Text(
                        TripDateFormat.weekdayShort(day, locale),
                        style = TripTheme.typography.micro,
                        color = TripTheme.colors.onSurfaceMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        weeks.forEach { week -> WeekRow(week, month, today, selectedDate, onSelectDate) }
    }
}

@Composable
private fun WeekRow(week: CalendarWeek, month: LocalDate, today: LocalDate, selected: LocalDate?, onSelect: (LocalDate) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(Modifier.fillMaxWidth()) {
            week.days.forEachIndexed { col, day -> DayCell(day, col, week, month, today, day == selected, onSelect, Modifier.weight(1f)) }
        }
        for (lane in 0 until MAX_LANES) {
            val bars = week.bars.filter { it.lane == lane }.sortedBy { it.startCol }
            if (bars.isEmpty()) continue
            Row(Modifier.fillMaxWidth().height(BAR_HEIGHT + 2.dp).clearAndSetSemantics { }) {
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
    modifier: Modifier,
) {
    val colors = TripTheme.colors
    val inMonth = day.month == month.month
    val isToday = day == today
    Column(
        modifier
            .clip(RoundedCornerShape(TripTheme.radius.sm))
            .background(if (isSelected) colors.primaryContainer else Color.Transparent)
            .selectable(selected = isSelected, role = Role.Button, onClick = { onSelect(day) })
            .padding(vertical = TripTheme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(DAY_SIZE).clip(CircleShape).background(if (isToday) colors.primary else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day.dayOfMonth.toString(),
                style = TripTheme.typography.caption,
                color = when {
                    isToday -> colors.onPrimary
                    inMonth -> colors.onSurface
                    else -> colors.onSurfaceMuted.copy(alpha = OUTSIDE_ALPHA)
                },
            )
        }
        week.moreByCol[col]?.let {
            Text(stringResource(R.string.cal_more, it), style = TripTheme.typography.micro, color = colors.onSurfaceMuted)
        }
    }
}

@Composable
private fun TripBarSegment(bar: CalendarBar, modifier: Modifier) {
    val colors = TripTheme.colors
    // Past trips: neutral grey with muted text, never translucency (FR-09).
    val background = if (bar.isPast) colors.outline else bar.trip.color.color()
    val content = if (bar.isPast) colors.onSurfaceMuted else Color.White
    Box(
        modifier
            .padding(horizontal = 1.dp, vertical = 1.dp)
            .height(BAR_HEIGHT)
            .clip(RoundedCornerShape(TripTheme.radius.sm))
            .background(background)
            .padding(horizontal = TripTheme.spacing.xs),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (bar.isFirstSegment) {
            Text(
                "${bar.trip.icon.glyph()} ${bar.trip.title}",
                style = TripTheme.typography.micro,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val BAR_HEIGHT = 18.dp
private val DAY_SIZE = 28.dp
private const val OUTSIDE_ALPHA = 0.6f

@TripPreviews
@Composable
private fun MonthGridPreview() = TripPreview {
    val state = PreviewData.content
    MonthGrid(state.month, state.today, state.weeks, null, {}, {}, {}, Modifier.padding(TripTheme.spacing.lg))
}
