package com.capybanana.tripbunch.itinerary.domain

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.core.model.UuidV7
import com.capybanana.tripbunch.itinerary.domain.model.GeoResult
import com.capybanana.tripbunch.itinerary.domain.model.LatLng
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceDraft
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import com.capybanana.tripbunch.trip.domain.MemberRepository
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class ItineraryDay(val day: TripDay, val timeline: DayTimeline, val budget: Money)

/** SCR-005 read model. */
data class Itinerary(
    val trip: Trip,
    val permissions: ItineraryPermissions,
    val days: List<ItineraryDay>,
    val budget: PlannedBudget,
    val wishlistCount: Int,
    /** Today's index in [days] when the trip is ongoing and today is a trip day (drives "now" line). */
    val todayIndex: Int?,
    val nowMinute: Int?,
) {
    val isEmpty: Boolean get() = days.all { it.timeline.placeCount == 0 }
    val canAddDay: Boolean get() = permissions.canEditItinerary && trip.endDate == null && trip.startDate != null
}

/** Combines trip, days, places, fx and members into the itinerary read model (FR-MAP-12, FR-MAP-21). */
class ObserveItineraryUseCase(
    private val itinerary: ItineraryRepository,
    private val trips: TripRepository,
    private val members: MemberRepository,
    private val clock: Clock,
) {
    operator fun invoke(tripId: TripId): Flow<Itinerary> = combine(
        trips.observeTrip(tripId).filterNotNull(),
        itinerary.observeDays(tripId),
        itinerary.observePlaces(tripId),
        trips.observeFxRates(tripId),
        members.observeMembers(tripId),
    ) { trip, days, places, fx, memberList ->
        val now = clock.now().toLocalDateTime(trip.timeZone)
        val live = trip.status == TripStatus.ONGOING
        val todayIndex = days.indexOfFirst { it.date == now.date }.takeIf { live && it >= 0 }
        val budget = PlannedBudgetCalculator.calculate(days, places, trip.baseCurrency, fx, memberList.count { it.isActive })
        Itinerary(
            trip = trip,
            permissions = ItineraryPermissions.of(trip),
            days = days.sortedBy { it.index }.map { day ->
                val nowMinute = if (todayIndex != null && days[todayIndex].id == day.id) now.hour * 60 + now.minute else null
                ItineraryDay(
                    day = day,
                    timeline = TimelineCalculator.layout(places.filter { it.dayId == day.id }, nowMinute),
                    budget = budget.dayTotal(day.id) ?: Money.zero(trip.baseCurrency),
                )
            },
            budget = budget,
            wishlistCount = places.count { it.isInWishlist },
            todayIndex = todayIndex,
            nowMinute = now.hour * 60 + now.minute,
        )
    }
}

/** Planned budget alone, for the "Ngân sách dự kiến" card and "Khoản dự kiến" sheet on SCR-010. */
class ObservePlannedBudgetUseCase(
    private val itinerary: ItineraryRepository,
    private val trips: TripRepository,
    private val members: MemberRepository,
) {
    operator fun invoke(tripId: TripId): Flow<PlannedBudget> = combine(
        trips.observeTrip(tripId).filterNotNull(),
        itinerary.observeDays(tripId),
        itinerary.observePlaces(tripId),
        trips.observeFxRates(tripId),
        members.observeMembers(tripId),
    ) { trip, days, places, fx, memberList ->
        PlannedBudgetCalculator.calculate(days, places, trip.baseCurrency, fx, memberList.count { it.isActive })
    }
}

enum class WishlistSort { POPULAR, NEWEST }

data class WishlistFilter(val sort: WishlistSort = WishlistSort.POPULAR, val category: Category? = null, val mineOnly: Boolean = false)

/** SCR-029: items waiting for the Owner, and items already moved into a day. */
data class Wishlist(val pending: List<Place>, val scheduled: List<Place>, val days: List<TripDay>)

class ObserveWishlistUseCase(private val itinerary: ItineraryRepository, private val trips: TripRepository) {
    operator fun invoke(tripId: TripId, filter: WishlistFilter): Flow<Wishlist> = combine(
        trips.observeTrip(tripId).filterNotNull(),
        itinerary.observePlaces(tripId),
        itinerary.observeDays(tripId),
    ) { trip, places, days ->
        val visible = places.filter { p ->
            (filter.category == null || p.category == filter.category) &&
                (!filter.mineOnly || p.createdBy == trip.myMemberId)
        }
        val order = when (filter.sort) {
            WishlistSort.POPULAR -> compareByDescending<Place> { it.voterIds.size }.thenByDescending { it.createdAt }
            WishlistSort.NEWEST -> compareByDescending { it.createdAt }
        }
        Wishlist(
            pending = visible.filter { it.isInWishlist }.sortedWith(order),
            scheduled = visible.filter { !it.isInWishlist && it.fromWishlist }.sortedWith(order),
            days = days.sortedBy { it.index },
        )
    }
}

class CreatePlaceUseCase(private val repository: ItineraryRepository) {
    suspend operator fun invoke(tripId: TripId, draft: PlaceDraft, createdBy: MemberId): PlaceId {
        if (PlaceRules.validate(draft).isNotEmpty()) throw AppException(ErrorCode.VALIDATION_FAILED)
        val normalized = if (draft.kind == PlaceKind.BUDGET_ITEM) draft.copy(category = Category.OTHER) else draft
        val id = PlaceId(UuidV7.generate())
        repository.createPlace(tripId, id, normalized.copy(name = draft.name.trim()), createdBy)
        return id
    }
}

class UpdatePlaceUseCase(private val repository: ItineraryRepository) {
    suspend operator fun invoke(placeId: PlaceId, draft: PlaceDraft) {
        if (PlaceRules.validate(draft).isNotEmpty()) throw AppException(ErrorCode.VALIDATION_FAILED)
        repository.updatePlace(placeId, draft.copy(name = draft.name.trim()))
    }
}

class SetPlaceLocationUseCase(private val repository: ItineraryRepository) {
    suspend operator fun invoke(placeId: PlaceId, location: LatLng?) = repository.setLocation(placeId, location)
}

/**
 * Network back (SCR-007 offline): geocode the places this device saved offline and send their point, once.
 * Not found → give up (the place lands in "Chưa có vị trí"); still offline → keep for the next time.
 */
class RetryPendingGeocodesUseCase(
    private val repository: ItineraryRepository,
    private val geocode: suspend (String) -> GeoResult,
) {
    suspend operator fun invoke() {
        for ((placeId, address) in repository.pendingGeocodes()) {
            when (val result = geocode(address)) {
                is GeoResult.Found -> {
                    repository.setLocation(placeId, result.point.copy(manual = false))
                    repository.clearGeocodePending(placeId)
                }
                GeoResult.NotFound -> repository.clearGeocodePending(placeId)
                GeoResult.Offline -> return
            }
        }
    }
}

class DeletePlaceUseCase(private val repository: ItineraryRepository) {
    suspend operator fun invoke(placeId: PlaceId) = repository.deletePlace(placeId)
}

class TogglePlaceVoteUseCase(private val repository: ItineraryRepository) {
    suspend operator fun invoke(place: Place, memberId: MemberId) {
        // "Muốn đi" only on Wishlist items (the UI also hides it while settling, ItineraryPermissions.canVote).
        if (!place.isInWishlist) return
        repository.setVote(place.id, memberId, voted = memberId !in place.voterIds)
    }
}

/** "Đưa n mục vào lịch trình" / "Chuyển sang ngày…" / "Đặt giờ…" / drag from the tray. Start rounds down to 5 min. */
class MovePlacesUseCase(private val repository: ItineraryRepository) {
    suspend operator fun invoke(placeIds: List<PlaceId>, dayId: DayId?, start: LocalTime? = null, keepStart: Boolean = false) {
        if (placeIds.isEmpty()) return
        val rounded = start?.let { LocalTime(it.hour, it.minute / 5 * 5) }
        repository.movePlaces(placeIds, dayId, rounded, keepStart)
    }
}

class AddTripDayUseCase(private val repository: ItineraryRepository) {
    suspend operator fun invoke(tripId: TripId) = repository.addDay(tripId)
}

class UpdateTripDayUseCase(private val repository: ItineraryRepository) {
    suspend operator fun invoke(dayId: DayId, note: String?) = repository.updateDay(dayId, note?.trim()?.ifEmpty { null })
}

/** Current minute of the day in the trip zone, for the "Bây giờ" line (ticked by the UI each minute). */
fun Clock.minuteOfDay(zone: TimeZone): Int = now().toLocalDateTime(zone).let { it.hour * 60 + it.minute }
