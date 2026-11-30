package com.capybanana.tripbunch.feature.trips.form.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toJavaLocalDate

@Composable
internal fun WeekdayHeader(weekStart: DayOfWeek) {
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

internal fun DayOfWeek.isWeekend() = this == DayOfWeek.SATURDAY || this == DayOfWeek.SUNDAY

@Composable
internal fun MonthBlock(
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
internal fun DayCell(day: LocalDate, minDate: LocalDate, start: LocalDate?, end: LocalDate?, onTap: (LocalDate) -> Unit, modifier: Modifier) {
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

internal const val DISABLED_ALPHA = 0.38f
