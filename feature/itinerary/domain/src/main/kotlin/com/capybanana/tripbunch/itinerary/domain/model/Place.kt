package com.capybanana.tripbunch.itinerary.domain.model

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

data class TripDay(
    val id: DayId,
    val tripId: TripId,
    val date: LocalDate,
    /** 1-based "Ngày n". */
    val index: Int,
    val note: String?,
)

enum class PlaceKind { PLACE, BUDGET_ITEM }

/** TOTAL: amount once; PER_PERSON: amount × active members (FR-MAP-21). */
enum class CostType { TOTAL, PER_PERSON }

data class EstimatedCost(val label: String?, val amount: Money, val type: CostType)

/**
 * WGS84 point of a place on the map (FR-MAP-30, proposed): geocoded from the address on the device, or a dropped pin.
 * [manual]: placed by hand, so editing the address no longer re-geocodes it (SCR-007).
 */
data class LatLng(val lat: Double, val lng: Double, val manual: Boolean = false)

/** Device geocoder answer for an address: [Offline] is retried once the network is back (SCR-007). */
sealed interface GeoResult {
    data class Found(val point: LatLng) : GeoResult
    data object NotFound : GeoResult
    data object Offline : GeoResult
}

/** An itinerary item. A place with `dayId == null` sits in the Wishlist; a budget item without a day (trip dates removed) does not. */
data class Place(
    val id: PlaceId,
    val tripId: TripId,
    val dayId: DayId?,
    /** Order inside the day / wishlist (fractional index on the server; a Long is enough here). */
    val position: Long,
    val name: String,
    val note: String?,
    val url: String?,
    val category: Category,
    val address: String?,
    val location: LatLng? = null,
    val kind: PlaceKind,
    val plannedStart: LocalTime?,
    val durationMin: Int?,
    val estimatedCosts: List<EstimatedCost>,
    val fromWishlist: Boolean,
    val createdBy: MemberId,
    val createdByName: String,
    val createdAt: Instant,
    val voterIds: List<MemberId>,
    val version: Int,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
) {
    val isInWishlist: Boolean get() = dayId == null && kind == PlaceKind.PLACE
}

/** Create / edit input (SCR-007). Budget items carry exactly one unlabeled cost and always target a day. */
data class PlaceDraft(
    val kind: PlaceKind,
    val name: String,
    val note: String? = null,
    val url: String? = null,
    val category: Category = Category.DEFAULT,
    val address: String? = null,
    val location: LatLng? = null,
    val dayId: DayId? = null,
    val plannedStart: LocalTime? = null,
    val durationMin: Int? = null,
    val estimatedCosts: List<EstimatedCost> = emptyList(),
)
