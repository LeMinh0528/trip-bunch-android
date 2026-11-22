package com.capybanana.tripbunch.feature.trips.calendar.components

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.feature.trips.calendar.CalendarListItem
import com.capybanana.tripbunch.feature.trips.calendar.CalendarTripTag
import com.capybanana.tripbunch.feature.trips.calendar.TripCalendarUiState
import com.capybanana.tripbunch.feature.trips.calendar.buildMonth
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

internal object PreviewData {
    private val today = LocalDate(2026, 12, 12)

    private fun trip(id: String, title: String, icon: TripIcon, color: TripColor, start: LocalDate, end: LocalDate, status: TripStatus) = Trip(
        id = TripId(id), title = title, icon = icon, color = color, description = "", startDate = start, endDate = end,
        destinationName = title, timeZone = TimeZone.of("Asia/Ho_Chi_Minh"), baseCurrency = CurrencyCode.VND, status = status,
        archivedAt = null, myMemberId = MemberId("me"), myRole = MemberRole.OWNER, isFavorite = false, favoritedAt = null,
        joinUrl = null, hasExpenses = false, version = 1,
    )

    private val trips = listOf(
        trip("vt", "Vũng Tàu", TripIcon.CAR, TripColor.GREEN, LocalDate(2026, 12, 4), LocalDate(2026, 12, 5), TripStatus.SETTLED),
        trip("dl", "Đà Lạt cuối tuần với cả nhóm", TripIcon.PLANE, TripColor.BLUE, LocalDate(2026, 12, 12), LocalDate(2026, 12, 14), TripStatus.ONGOING),
        trip("pq", "Phú Quốc", TripIcon.BEACH, TripColor.ORANGE, LocalDate(2026, 12, 19), LocalDate(2026, 12, 21), TripStatus.PLANNING),
    )

    val content = TripCalendarUiState(
        isLoading = false,
        month = LocalDate(2026, 12, 1),
        today = today,
        weekStart = DayOfWeek.MONDAY,
        weeks = buildMonth(LocalDate(2026, 12, 1), DayOfWeek.MONDAY, trips) { today },
        items = listOf(
            CalendarListItem(trips[1], today, CalendarTripTag.Ongoing),
            CalendarListItem(trips[2], today, CalendarTripTag.DaysLeft(7)),
        ),
    )
    val empty = content.copy(weeks = buildMonth(LocalDate(2026, 12, 1), DayOfWeek.SUNDAY, emptyList()) { today }, items = emptyList())
}
