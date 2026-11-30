package com.capybanana.tripbunch.feature.trips.common

import kotlinx.datetime.DayOfWeek
import java.util.Calendar

/** First day of week from the device setting (CODING_RULES §6.1). */
internal fun deviceWeekStart(): DayOfWeek {
    val day = Calendar.getInstance().firstDayOfWeek // SUNDAY = 1 … SATURDAY = 7
    return DayOfWeek(if (day == Calendar.SUNDAY) 7 else day - 1)
}
