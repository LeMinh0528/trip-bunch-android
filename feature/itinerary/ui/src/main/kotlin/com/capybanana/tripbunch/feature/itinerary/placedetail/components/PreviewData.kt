package com.capybanana.tripbunch.feature.itinerary.placedetail.components

import com.capybanana.tripbunch.itinerary.domain.PlannedBudgetCalculator
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.feature.itinerary.placedetail.PersonUi
import com.capybanana.tripbunch.feature.itinerary.placedetail.PlaceDetailUiState
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.EstimatedCost
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

internal object PreviewData {
    val day = TripDay(DayId("d2"), TripId("trip-dalat"), LocalDate(2026, 12, 13), 2, null)

    val place = Place(
        id = PlaceId("p1"), tripId = TripId("trip-dalat"), dayId = day.id, position = 1, name = "Đỉnh Langbiang",
        note = "Mua vé xe jeep ở cổng.", url = "https://langbiang.vn", category = Category.SIGHT,
        address = "Lạc Dương, Lâm Đồng", kind = PlaceKind.PLACE, plannedStart = LocalTime(9, 0), durationMin = 180,
        estimatedCosts = listOf(
            EstimatedCost("Vé vào cổng", Money(30_000, CurrencyCode.VND), CostType.PER_PERSON),
            EstimatedCost("Xe jeep lên đỉnh", Money(45_000, CurrencyCode.VND), CostType.PER_PERSON),
        ),
        fromWishlist = true, createdBy = MemberId("dl-lan"), createdByName = "Lan",
        createdAt = Instant.parse("2026-12-10T13:15:00Z"), voterIds = listOf(MemberId("dl-lan"), MemberId("dl-minh")),
        version = 2, syncStatus = SyncStatus.PENDING,
    )

    val content = PlaceDetailUiState(
        isLoading = false,
        place = place,
        day = day,
        days = listOf(day),
        timeZone = TimeZone.of("Asia/Ho_Chi_Minh"),
        myMemberId = MemberId("dl-minh"),
        voters = listOf(PersonUi("dl-lan", "Lan"), PersonUi("dl-minh", "Minh")),
        activeMembers = 4,
        costSummary = PlannedBudgetCalculator.placeCostSummary(place.estimatedCosts, activeMembers = 4),
        canEdit = true,
        canMoveDay = true,
    )

    val wishlistParticipant = content.copy(
        place = place.copy(dayId = null, plannedStart = null, syncStatus = SyncStatus.SYNCED),
        day = null,
        canEdit = false,
        canMoveDay = false,
        canVote = true,
        votedByMe = true,
    )
}
