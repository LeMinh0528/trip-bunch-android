package com.capybanana.tripbunch.feature.trips.settings.components

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.feature.trips.detail.components.PreviewData as DetailPreview
import com.capybanana.tripbunch.feature.trips.settings.SettingsDialog
import com.capybanana.tripbunch.feature.trips.settings.TripSettingsUiState
import com.capybanana.tripbunch.trip.domain.model.FxRate
import com.capybanana.tripbunch.trip.domain.model.Member
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

internal object PreviewData {
    private val trip = DetailPreview.trip.copy(description = "Hẹn 6h sáng ở bến xe Miền Đông. Mang áo ấm.")

    val owner = TripSettingsUiState(
        isLoading = false,
        trip = trip,
        today = LocalDate(2026, 12, 13),
        transferCandidates = listOf(Member(MemberId("huy"), TripId("dl"), "Huy", MemberRole.PARTICIPANT, false, false, false)),
        fxRates = listOf(FxRate(CurrencyCode.USD, "25400", "25380"), FxRate(CurrencyCode("THB"), "720", "718")),
        myBalance = Money(350_000, CurrencyCode.VND),
        hasUnsettledBalance = true,
    )
    val participantOffline = owner.copy(trip = trip.copy(myRole = MemberRole.PARTICIPANT), isOnline = false)
    val archived = owner.copy(trip = trip.copy(status = TripStatus.SETTLED, archivedAt = Instant.parse("2026-11-15T03:00:00Z")))
    val leaveBlocked = participantOffline.copy(isOnline = true, myBalance = Money(-600_000, CurrencyCode.VND),
        dialog = SettingsDialog.LeaveBlocked(Money(-600_000, CurrencyCode.VND)))
}
