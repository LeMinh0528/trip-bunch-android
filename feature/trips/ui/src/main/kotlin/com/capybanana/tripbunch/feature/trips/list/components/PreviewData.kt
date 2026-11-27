package com.capybanana.tripbunch.feature.trips.list.components

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.feature.trips.list.TripListItem
import com.capybanana.tripbunch.feature.trips.list.TripListUiState
import com.capybanana.tripbunch.trip.domain.model.MemberPreview
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.trip.domain.model.TripStatusLabel
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

internal object PreviewData {
    val today = LocalDate(2026, 12, 13)

    fun trip(
        id: String,
        title: String,
        icon: TripIcon,
        color: TripColor,
        start: LocalDate?,
        end: LocalDate?,
        status: TripStatus = TripStatus.PLANNING,
        role: MemberRole = MemberRole.OWNER,
        favorite: Boolean = false,
        archivedAt: Instant? = null,
    ) = Trip(
        id = TripId(id), title = title, icon = icon, color = color, description = "", startDate = start, endDate = end,
        destinationName = title.substringBefore(' '), timeZone = TimeZone.of("Asia/Ho_Chi_Minh"),
        baseCurrency = CurrencyCode.VND, status = status, archivedAt = archivedAt, myMemberId = MemberId("me"),
        myRole = role, isFavorite = favorite, favoritedAt = null, joinUrl = "https://tripbunchapp.com/i/k3P9xQ2mZ7vT1bW4nR8yLq",
        hasExpenses = true, version = 1,
    )

    val ongoing = TripListItem(
        trip("1", "Đà Lạt cuối tuần với cả nhóm đại học và gia đình", TripIcon.PLANE, TripColor.BLUE, LocalDate(2026, 12, 12), LocalDate(2026, 12, 14), TripStatus.ONGOING)
            .copy(
                memberCount = 4,
                memberPreview = listOf(
                    MemberPreview(MemberId("m"), "Minh", false),
                    MemberPreview(MemberId("l"), "Lan", false),
                    MemberPreview(MemberId("p"), "Phúc", true),
                ),
            ),
        today,
        TripStatusLabel.ONGOING,
    )
    val upcoming = TripListItem(
        trip("2", "Phú Quốc", TripIcon.BEACH, TripColor.ORANGE, LocalDate(2026, 12, 19), LocalDate(2026, 12, 21), role = MemberRole.PARTICIPANT, favorite = true),
        today,
        TripStatusLabel.UPCOMING,
    )
    val undated = TripListItem(trip("3", "Hà Giang mùa hoa", TripIcon.MOTORBIKE, TripColor.RED, null, null), today, TripStatusLabel.UPCOMING)
    val archived = TripListItem(
        trip("4", "Sapa 2025", TripIcon.MOUNTAIN, TripColor.GREEN, LocalDate(2025, 3, 3), LocalDate(2025, 3, 6), TripStatus.SETTLED,
            MemberRole.PARTICIPANT, favorite = true, archivedAt = Instant.parse("2026-11-15T03:00:00Z")),
        today,
        TripStatusLabel.ARCHIVED,
    )

    val content = TripListUiState(
        isLoading = false,
        ongoing = listOf(ongoing),
        upcoming = listOf(upcoming, undated),
        favorites = listOf(upcoming, archived),
        archived = listOf(archived),
    )
    val empty = TripListUiState(isLoading = false, isGuest = true)
}
