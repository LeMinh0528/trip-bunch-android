package com.capybanana.tripbunch.itinerary.data

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.itinerary.domain.ItineraryRepository
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceDraft
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.model.DateChangeImpact
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/**
 * ponytail: in-memory `trip_days` / `places` / `place_votes`. Days are derived from the trip dates the way the
 * server creates them (FR-TRIP-02); place writes mark the row PENDING like the outbox would.
 */
internal class InMemoryItineraryRepository(
    private val trips: TripRepository,
    private val clock: Clock,
) : ItineraryRepository {

    private val places = MutableStateFlow(ItinerarySeed.places(clock.now()))
    private val dayTitles = MutableStateFlow(ItinerarySeed.dayTitles)
    private val dayNotes = MutableStateFlow<Map<DayId, String>>(emptyMap())
    private val extraDays = MutableStateFlow<Map<TripId, Int>>(emptyMap())

    // TODO(api): getItinerary (+ Room `trip_days` Flow)
    override fun observeDays(tripId: TripId): Flow<List<TripDay>> =
        combine(trips.observeTrip(tripId), dayTitles, dayNotes, extraDays) { trip, titles, notes, extra ->
            trip?.let { daysOf(it, extra[tripId] ?: 0, titles, notes) }.orEmpty()
        }

    // TODO(api): getItinerary (+ Room `places` Flow)
    override fun observePlaces(tripId: TripId): Flow<List<Place>> = places.map { all -> all.filter { it.tripId == tripId } }

    override fun observePlace(placeId: PlaceId): Flow<Place?> = places.map { all -> all.firstOrNull { it.id == placeId } }

    // TODO(api): createPlace (outbox entity place)
    override suspend fun createPlace(tripId: TripId, placeId: PlaceId, draft: PlaceDraft, createdBy: MemberId) {
        delay(LOCAL_WRITE_DELAY)
        val position = (places.value.maxOfOrNull { it.position } ?: 0L) + 1
        places.update {
            it + Place(
                id = placeId, tripId = tripId, dayId = draft.dayId, position = position, name = draft.name,
                note = draft.note, url = draft.url, category = draft.category, address = draft.address, kind = draft.kind,
                plannedStart = draft.plannedStart, durationMin = draft.durationMin, estimatedCosts = draft.estimatedCosts,
                fromWishlist = draft.dayId == null, createdBy = createdBy, createdByName = "Minh", createdAt = clock.now(),
                voterIds = emptyList(), version = 1, syncStatus = SyncStatus.PENDING,
            )
        }
    }

    // TODO(api): updatePlace (outbox entity place)
    override suspend fun updatePlace(placeId: PlaceId, draft: PlaceDraft) {
        delay(LOCAL_WRITE_DELAY)
        mutate(placeId) {
            it.copy(
                name = draft.name, note = draft.note, url = draft.url, category = draft.category, address = draft.address,
                dayId = draft.dayId, plannedStart = draft.plannedStart, durationMin = draft.durationMin,
                estimatedCosts = draft.estimatedCosts, version = it.version + 1, syncStatus = SyncStatus.PENDING,
            )
        }
    }

    // TODO(api): deletePlace (outbox entity place)
    override suspend fun deletePlace(placeId: PlaceId) {
        delay(LOCAL_WRITE_DELAY)
        places.update { all -> all.filterNot { it.id == placeId } }
    }

    // TODO(api): votePlace / unvotePlace (outbox entity place_vote)
    override suspend fun setVote(placeId: PlaceId, memberId: MemberId, voted: Boolean) {
        delay(LOCAL_WRITE_DELAY)
        mutate(placeId) { p ->
            p.copy(voterIds = if (voted) (p.voterIds + memberId).distinct() else p.voterIds - memberId)
        }
    }

    // TODO(api): updatePlace (batch, one outbox transaction)
    override suspend fun movePlaces(placeIds: List<PlaceId>, dayId: DayId?, start: LocalTime?, keepStart: Boolean) {
        delay(LOCAL_WRITE_DELAY)
        places.update { all ->
            all.map { p ->
                if (p.id in placeIds) {
                    val newStart = if (keepStart) p.plannedStart else start
                    p.copy(dayId = dayId, plannedStart = newStart, version = p.version + 1, syncStatus = SyncStatus.PENDING)
                } else {
                    p
                }
            }
        }
    }

    // TODO(api): computed from the local `trip_days` / `places` (Room) before calling updateTrip.
    override suspend fun previewDateChange(tripId: TripId, start: LocalDate?, end: LocalDate?): DateChangeImpact {
        val trip = trips.observeTrip(tripId).first() ?: return DateChangeImpact(0, 0, 0)
        val old = daysOf(trip, extraDays.value[tripId] ?: 0, emptyMap(), emptyMap()).map { it.id }
        val new = dayCount(start, end, extraDays.value[tripId] ?: 0)
        val dropped = old.drop(new).toSet()
        val moving = places.value.count { it.tripId == tripId && it.kind == PlaceKind.PLACE && it.dayId in dropped }
        return DateChangeImpact(new, dropped.size, moving)
    }

    // TODO(api): server side of updateTrip (days follow their order, `moved_to_wishlist` in the response).
    override suspend fun applyDateChange(tripId: TripId): List<String> {
        val trip = trips.observeTrip(tripId).first() ?: return emptyList()
        // Days added one by one only exist while the trip has no end date.
        if (trip.endDate != null) extraDays.update { it - tripId }
        val days = daysOf(trip, extraDays.value[tripId] ?: 0, emptyMap(), emptyMap()).map { it.id }
        // Budget items always sit on the last day; with no days left (dates removed) they keep no day and still
        // count in the trip total, then go to the last day once the trip has dates again.
        val orphans = places.value.filter {
            it.tripId == tripId && it.dayId !in days && (it.dayId != null || it.kind == PlaceKind.BUDGET_ITEM && days.isNotEmpty())
        }
        if (orphans.isEmpty()) return emptyList()
        val moved = orphans.filter { it.kind == PlaceKind.PLACE }
        places.update { all ->
            all.map { p ->
                when {
                    p !in orphans -> p
                    // Keeps plannedStart, duration and costs; they count again once moved back into a day.
                    p.kind == PlaceKind.PLACE -> p.copy(dayId = null, version = p.version + 1, syncStatus = SyncStatus.PENDING)
                    else -> p.copy(dayId = days.lastOrNull(), version = p.version + 1, syncStatus = SyncStatus.PENDING)
                }
            }
        }
        return moved.map { it.name }
    }

    // TODO(api): addTripDay
    override suspend fun addDay(tripId: TripId) {
        delay(WRITE_DELAY)
        extraDays.update { it + (tripId to (it[tripId] ?: 0) + 1) }
    }

    // TODO(api): updateTripDay
    override suspend fun updateDay(dayId: DayId, title: String?, note: String?) {
        delay(WRITE_DELAY)
        dayTitles.update { if (title == null) it - dayId else it + (dayId to title) }
        dayNotes.update { if (note == null) it - dayId else it + (dayId to note) }
    }

    private fun mutate(placeId: PlaceId, change: (Place) -> Place) {
        if (places.value.none { it.id == placeId }) throw AppException(ErrorCode.NOT_FOUND)
        places.update { all -> all.map { if (it.id == placeId) change(it) else it } }
    }

    private fun daysOf(trip: Trip, extra: Int, titles: Map<DayId, String>, notes: Map<DayId, String>): List<TripDay> {
        val start = trip.startDate ?: return emptyList()
        return (1..dayCount(start, trip.endDate, extra)).map { index ->
            val id = ItinerarySeed.dayId(trip.id, index)
            TripDay(id, trip.id, start.plus(DatePeriod(days = index - 1)), index, titles[id], notes[id])
        }
    }

    /** Days follow their order: Day n is always `dayId(trip, n)`, whatever its date. */
    private fun dayCount(start: LocalDate?, end: LocalDate?, extra: Int): Int = when {
        start == null -> 0
        end == null -> 1 + extra
        else -> start.daysUntil(end) + 1
    }

    private companion object {
        const val WRITE_DELAY = 400L
        const val LOCAL_WRITE_DELAY = 100L
    }
}

fun itineraryRepository(trips: TripRepository, clock: Clock = Clock.System): ItineraryRepository =
    InMemoryItineraryRepository(trips, clock)
