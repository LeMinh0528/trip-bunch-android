package com.capybanana.tripbunch.feature.itinerary.wishlist.components

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.feature.itinerary.wishlist.WishlistUiState
import com.capybanana.tripbunch.itinerary.domain.Wishlist
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.EstimatedCost
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

internal object PreviewData {
    private val trip = TripId("trip-dalat")
    private val days = (1..3).map { TripDay(DayId("d$it"), trip, LocalDate(2026, 12, 11 + it), it, null, null) }

    private fun place(id: String, name: String, category: Category, voters: List<String>, day: DayId? = null) = Place(
        id = PlaceId(id), tripId = trip, dayId = day, position = 0, name = name, note = null, url = null, category = category,
        address = null, kind = PlaceKind.PLACE, plannedStart = if (day != null) LocalTime(18, 30) else null, durationMin = 120,
        estimatedCosts = if (category == Category.FOOD) listOf(EstimatedCost(null, Money(150_000, CurrencyCode.VND), CostType.PER_PERSON)) else emptyList(),
        fromWishlist = true, createdBy = MemberId("dl-huy"), createdByName = "Huy", createdAt = Instant.parse("2026-12-10T13:15:00Z"),
        voterIds = voters.map(::MemberId), version = 1,
    )

    val pending = listOf(
        place("a", "Lẩu bò Ba Toa", Category.FOOD, listOf("dl-minh", "dl-huy")),
        place("b", "Thác Datanla — một cái tên rất dài để thử xuống dòng", Category.SIGHT, listOf("dl-minh")),
        place("c", "Chợ Đà Lạt", Category.GROCERIES, emptyList()),
    )
    private val scheduled = listOf(place("d", "Lẩu gà lá é", Category.FOOD, listOf("dl-huy"), day = days[0].id))

    private val names = mapOf(MemberId("dl-minh") to "Minh", MemberId("dl-huy") to "Huy")

    val owner = WishlistUiState(
        isLoading = false,
        wishlist = Wishlist(pending, scheduled, days),
        myMemberId = MemberId("dl-minh"),
        memberNames = names,
        canAdd = true,
        canVote = true,
        canMove = true,
    )
    val selecting = owner.copy(selectionMode = true, selected = setOf(PlaceId("a"), PlaceId("b")))
    val empty = owner.copy(wishlist = Wishlist(emptyList(), emptyList(), days), canMove = false)
}
