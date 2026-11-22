package com.capybanana.tripbunch.feature.trips.detail.components

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.feature.trips.detail.TripDetailUiState
import com.capybanana.tripbunch.feature.trips.detail.TripLoadError
import com.capybanana.tripbunch.feature.trips.navigation.TripDetailTabs
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

internal object PreviewData {
    private val today = LocalDate(2026, 12, 15)

    val trip = Trip(
        id = TripId("dl"), title = "Đà Lạt cuối tuần", icon = TripIcon.PLANE, color = TripColor.BLUE, description = "",
        startDate = LocalDate(2026, 12, 12), endDate = LocalDate(2026, 12, 14), destinationName = "Đà Lạt",
        timeZone = TimeZone.of("Asia/Ho_Chi_Minh"), baseCurrency = CurrencyCode.VND, status = TripStatus.ONGOING,
        archivedAt = null, myMemberId = MemberId("me"), myRole = MemberRole.OWNER, isFavorite = true, favoritedAt = null,
        joinUrl = "https://tripbunchapp.com/i/k3P9xQ2mZ7vT1bW4nR8yLq", hasExpenses = true, version = 1,
    )

    val owner = TripDetailUiState(
        isLoading = false,
        trip = trip,
        today = today,
        selectedTab = TripDetailTabs.EXPENSE,
        pendingSyncCount = 2,
        pendingJoinCount = 1,
        joinUrl = trip.joinUrl,
    )
    val archivedParticipant = owner.copy(
        trip = trip.copy(title = "Sapa 2025", icon = TripIcon.MOUNTAIN, color = TripColor.GREEN, myRole = MemberRole.PARTICIPANT,
            status = TripStatus.SETTLED, archivedAt = Instant.parse("2026-11-15T03:00:00Z")),
        syncPaused = true,
    )
    val offlineError = TripDetailUiState(isLoading = false, loadError = TripLoadError.OFFLINE, selectedTab = TripDetailTabs.EXPENSE)
}
