package com.capybanana.tripbunch.itinerary.domain

import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceDraft
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import com.capybanana.tripbunch.trip.domain.model.DateChangeImpact
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Days, places, wishlist and votes. Place writes and votes are offline (outbox); day writes are online. */
interface ItineraryRepository {
    fun observeDays(tripId: TripId): Flow<List<TripDay>>

    /** Every non-deleted place of the trip, day items and wishlist alike. */
    fun observePlaces(tripId: TripId): Flow<List<Place>>

    fun observePlace(placeId: PlaceId): Flow<Place?>

    suspend fun createPlace(tripId: TripId, placeId: PlaceId, draft: PlaceDraft, createdBy: MemberId)

    suspend fun updatePlace(placeId: PlaceId, draft: PlaceDraft)

    suspend fun deletePlace(placeId: PlaceId)

    suspend fun setVote(placeId: PlaceId, memberId: MemberId, voted: Boolean)

    /**
     * Moves places into [dayId] (null = back to Wishlist) at [start] (null = "Chưa xếp giờ"), one transaction.
     * [keepStart]: each place keeps its own start instead (Wishlist → day, SCR-029).
     */
    suspend fun movePlaces(placeIds: List<PlaceId>, dayId: DayId?, start: LocalTime?, keepStart: Boolean = false)

    /** SCR-004, before saving new dates: how many days / places the change would drop. */
    suspend fun previewDateChange(tripId: TripId, start: LocalDate?, end: LocalDate?): DateChangeImpact

    /**
     * After the trip dates changed: places on days that no longer exist go back to the Wishlist (keeping start,
     * duration, costs), budget items to the last remaining day. Returns the names moved to the Wishlist.
     */
    suspend fun applyDateChange(tripId: TripId): List<String>

    /** Only for trips without an end date (Owner). */
    suspend fun addDay(tripId: TripId)

    suspend fun updateDay(dayId: DayId, title: String?, note: String?)
}
