package com.capybanana.tripbunch.feature.itinerary.common

import androidx.compose.runtime.Composable
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.format.formatDayMonth
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import kotlinx.datetime.LocalTime

/** "3 giờ", "45 phút", "1 giờ 30 phút". */
@Composable
internal fun durationText(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> stringResource(R.string.iti_duration_minutes, m)
        m == 0 -> stringResource(R.string.iti_duration_hours, h)
        else -> stringResource(R.string.iti_duration_hours_minutes, h, m)
    }
}

/** "Ngày n" (days have no title in the product). */
@Composable
internal fun dayTitle(day: TripDay): String = stringResource(R.string.iti_day_label, day.index)

/** "Ngày 2 · 13/12". */
@Composable
internal fun dayWithDate(day: TripDay): String =
    // "Ngày 1 · T7 12/12" (wireframe).
    stringResource(R.string.wsh_pick_day_row, day.index, TripDateFormat.weekdayShort(day.date, appLocale()) + " " + day.date.formatDayMonth())

@Composable
internal fun joinDot(first: String, second: String): String = stringResource(R.string.iti_join_dot, first, second)

/** Minutes from 00:00 (may exceed a day) → wall-clock time. */
internal fun minuteToTime(minute: Int): LocalTime = LocalTime((minute / 60) % 24, minute % 60)

internal fun LocalTime.minuteOfDay(): Int = hour * 60 + minute
