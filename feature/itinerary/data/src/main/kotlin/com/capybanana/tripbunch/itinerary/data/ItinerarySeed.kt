package com.capybanana.tripbunch.itinerary.data

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.EstimatedCost
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/** Sample itinerary of "Đà Lạt cuối tuần" (wireframe 04). Ids shared with :core:sync and :feature:history:data. */
internal object ItinerarySeed {
    private val DALAT = TripId("trip-dalat")
    private val VND = CurrencyCode.VND

    val dayTitles: Map<DayId, String> = mapOf(
        dayId(DALAT, 1) to "Đến nơi",
        dayId(DALAT, 2) to "Langbiang",
        dayId(DALAT, 3) to "Về",
    )

    fun dayId(tripId: TripId, index: Int) = DayId("day-${tripId.value}-$index")

    fun places(now: Instant): List<Place> {
        var position = 0L
        fun place(
            id: String,
            name: String,
            category: Category,
            day: Int?,
            start: LocalTime? = null,
            duration: Int? = null,
            costs: List<EstimatedCost> = emptyList(),
            by: String = "dl-minh",
            byName: String = "Minh",
            fromWishlist: Boolean = false,
            voters: List<String> = emptyList(),
            kind: PlaceKind = PlaceKind.PLACE,
            sync: SyncStatus = SyncStatus.SYNCED,
            address: String? = null,
            note: String? = null,
            url: String? = null,
        ) = Place(
            id = PlaceId(id), tripId = DALAT, dayId = day?.let { dayId(DALAT, it) }, position = position++,
            name = name, note = note, url = url, category = category, address = address, kind = kind,
            plannedStart = start, durationMin = duration, estimatedCosts = costs, fromWishlist = fromWishlist,
            createdBy = MemberId(by), createdByName = byName, createdAt = now - (position * 3).hours,
            voterIds = voters.map(::MemberId), version = 1, syncStatus = sync,
        )
        fun total(amount: Long, label: String? = null) = EstimatedCost(label, Money(amount, VND), CostType.TOTAL)
        fun perPerson(amount: Long, label: String? = null) = EstimatedCost(label, Money(amount, VND), CostType.PER_PERSON)

        return listOf(
            place("place-dl-coach-in", "Vé xe khách HN – Đà Lạt", Category.OTHER, 1, kind = PlaceKind.BUDGET_ITEM, costs = listOf(perPerson(225_000))),
            place("place-dl-homestay", "Nhận phòng homestay", Category.STAY, 1, LocalTime(14, 0), 60),
            place("place-dl-lake", "Hồ Xuân Hương", Category.SIGHT, 1, LocalTime(16, 0), 90),
            place("place-dl-nightmarket", "Chợ đêm", Category.FOOD, 1, LocalTime(18, 0), 120),
            place("place-dl-hotpot", "Lẩu gà lá é", Category.FOOD, 1, LocalTime(18, 30), 90,
                costs = listOf(perPerson(150_000, "Lẩu gà")), by = "dl-huy", byName = "Huy", fromWishlist = true, voters = listOf("dl-minh", "dl-huy")),
            place("place-dl-cafe1", "Cafe Túi Mơ To", Category.COFFEE, 1, LocalTime(19, 0), 60),
            place("place-dl-square", "Quảng trường Lâm Viên", Category.SIGHT, 1, LocalTime(19, 30), 90),
            place("place-dl-soymilk", "Sữa đậu nành", Category.DRINKS, 1, LocalTime(20, 0), 30, costs = listOf(total(30_000, "Sữa đậu nành"))),
            place("place-dl-breakfast", "Ăn sáng bánh căn", Category.FOOD, 2, LocalTime(7, 0), 120, costs = listOf(perPerson(20_000, "Bữa sáng"))),
            place("place-dl-langbiang", "Đỉnh Langbiang", Category.SIGHT, 2, LocalTime(9, 0), 180,
                costs = listOf(perPerson(30_000, "Vé vào cổng"), perPerson(45_000, "Xe jeep lên đỉnh")),
                by = "dl-huy", byName = "Huy", fromWishlist = true, voters = listOf("dl-minh", "dl-huy"),
                sync = SyncStatus.PENDING, address = "Lạc Dương, Lâm Đồng", note = "Mua vé xe jeep ở cổng.", url = "https://langbiang.vn"),
            place("place-dl-teahill", "Đồi chè", Category.SIGHT, 2, LocalTime(14, 0), 120, costs = listOf(perPerson(130_000, "Vé tham quan"))),
            place("place-dl-cafe2", "Cafe", Category.COFFEE, 2, LocalTime(14, 0), 90),
            place("place-dl-market", "Chợ đêm Đà Lạt", Category.FOOD, 2),
            place("place-dl-bike", "Thuê xe máy", Category.OTHER, 2, kind = PlaceKind.BUDGET_ITEM, costs = listOf(total(400_000))),
            place("place-dl-cafe3", "Cafe Túi Mơ To", Category.COFFEE, 3, LocalTime(8, 0), 60),
            place("place-dl-souvenir", "Mua đặc sản", Category.SHOPPING, 3, costs = listOf(total(1_100_000, "Mứt, trà, atiso"))),
            place("place-dl-coach-out", "Vé xe khách Đà Lạt – HN", Category.OTHER, 3, kind = PlaceKind.BUDGET_ITEM, costs = listOf(perPerson(225_000))),
            place("place-dl-datanla", "Thác Datanla", Category.SIGHT, null, duration = 180, voters = listOf("dl-minh"), fromWishlist = true),
            place("place-dl-dalatmarket", "Chợ Đà Lạt", Category.GROCERIES, null, duration = 60, by = "dl-huy", byName = "Huy", fromWishlist = true),
            place("place-dl-beefhotpot", "Lẩu bò Ba Toa", Category.FOOD, null, duration = 120,
                costs = listOf(perPerson(150_000, "Lẩu bò")), by = "dl-huy", byName = "Huy", fromWishlist = true,
                voters = listOf("dl-minh", "dl-huy")).let { it.copy(createdAt = now - 2.days) },
        )
    }
}
