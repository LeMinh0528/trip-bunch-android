package com.capybanana.tripbunch.feature.itinerary.itinerary.components

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.itinerary.domain.Itinerary
import com.capybanana.tripbunch.itinerary.domain.ItineraryDay
import com.capybanana.tripbunch.itinerary.domain.ItineraryPermissions
import com.capybanana.tripbunch.itinerary.domain.PlannedBudgetCalculator
import com.capybanana.tripbunch.itinerary.domain.TimelineCalculator
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.EstimatedCost
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

/** Preview fixtures built from real domain models and the real domain calculators (CODING_RULES §4.4). */
internal object PreviewData {
    private val tripId = TripId("trip-dalat")
    private val now = Instant.parse("2026-12-13T04:40:00Z")
    private val vnd = CurrencyCode.VND

    val trip = Trip(
        id = tripId, title = "Đà Lạt cuối tuần", icon = TripIcon.PLANE, color = TripColor.BLUE, description = "",
        startDate = LocalDate(2026, 12, 12), endDate = LocalDate(2026, 12, 14), destinationName = "Đà Lạt",
        timeZone = TimeZone.of("Asia/Ho_Chi_Minh"), baseCurrency = vnd, status = TripStatus.ONGOING, archivedAt = null,
        myMemberId = MemberId("dl-minh"), myRole = MemberRole.OWNER, isFavorite = false, favoritedAt = null,
        joinUrl = null, hasExpenses = true, version = 1,
    )
    val participantTrip = trip.copy(myRole = MemberRole.PARTICIPANT, myMemberId = MemberId("dl-huy"))

    val days = (1..3).map { TripDay(DayId("d$it"), tripId, LocalDate(2026, 12, 11 + it), it, listOf("Đến nơi", "Langbiang", null)[it - 1], null) }

    fun place(
        id: String,
        name: String,
        category: Category,
        day: Int?,
        start: LocalTime? = null,
        duration: Int? = null,
        costs: List<EstimatedCost> = emptyList(),
        kind: PlaceKind = PlaceKind.PLACE,
        voters: List<String> = emptyList(),
        sync: SyncStatus = SyncStatus.SYNCED,
    ) = Place(
        id = PlaceId(id), tripId = tripId, dayId = day?.let { DayId("d$it") }, position = id.hashCode().toLong(), name = name,
        note = null, url = null, category = category, address = null, kind = kind, plannedStart = start, durationMin = duration,
        estimatedCosts = costs, fromWishlist = day == null, createdBy = MemberId("dl-huy"), createdByName = "Huy",
        createdAt = now, voterIds = voters.map(::MemberId), version = 1, syncStatus = sync,
    )

    private fun perPerson(amount: Long, label: String) = EstimatedCost(label, Money(amount, vnd), CostType.PER_PERSON)

    val places = listOf(
        place("a", "Chợ đêm", Category.FOOD, 1, LocalTime(18, 0), 120),
        place("b", "Lẩu gà lá é — một cái tên rất dài để thử cắt chữ", Category.FOOD, 1, LocalTime(18, 30), 90, listOf(perPerson(150_000, "Lẩu"))),
        place("c", "Cafe Túi Mơ To", Category.COFFEE, 1, LocalTime(19, 0), 60),
        place("d", "Quảng trường Lâm Viên", Category.SIGHT, 1, LocalTime(19, 30), 90),
        place("e", "Ăn sáng bánh căn", Category.FOOD, 2, LocalTime(7, 0), 120, listOf(perPerson(20_000, "Bữa sáng"))),
        place("f", "Đỉnh Langbiang", Category.SIGHT, 2, LocalTime(9, 0), 180, listOf(perPerson(30_000, "Vé"), perPerson(45_000, "Xe jeep")), sync = SyncStatus.PENDING),
        place("g", "Đồi chè", Category.SIGHT, 2, LocalTime(14, 0), 120),
        place("h", "Cafe", Category.COFFEE, 2, LocalTime(14, 0), 90),
        place("i", "Chợ đêm Đà Lạt", Category.FOOD, 2),
        place("j", "Thuê xe máy", Category.OTHER, 2, kind = PlaceKind.BUDGET_ITEM, costs = listOf(EstimatedCost(null, Money(400_000, vnd), CostType.TOTAL))),
        place("k", "Thác Datanla", Category.SIGHT, null, duration = 180, voters = listOf("dl-minh", "dl-huy")),
        place("l", "Chợ Đà Lạt", Category.GROCERIES, null, duration = 60),
    )

    fun itinerary(trip: Trip = this.trip, places: List<Place> = this.places, days: List<TripDay> = this.days): Itinerary {
        val budget = PlannedBudgetCalculator.calculate(days, places, vnd, emptyList(), activeMembers = 4)
        return Itinerary(
            trip = trip,
            permissions = ItineraryPermissions.of(trip),
            days = days.map { day ->
                val now = if (day.index == 2) 11 * 60 + 40 else null
                ItineraryDay(day, TimelineCalculator.layout(places.filter { it.dayId == day.id }, now), budget.dayTotal(day.id) ?: Money.zero(vnd))
            },
            budget = budget,
            wishlistCount = places.count { it.isInWishlist },
            todayIndex = 1,
            nowMinute = 11 * 60 + 40,
        )
    }

    val itinerary = itinerary()
}
