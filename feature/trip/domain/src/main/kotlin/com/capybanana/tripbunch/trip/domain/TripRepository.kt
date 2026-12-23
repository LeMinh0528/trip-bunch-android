package com.capybanana.tripbunch.trip.domain

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.trip.domain.model.FxRate
import com.capybanana.tripbunch.trip.domain.model.FxReference
import com.capybanana.tripbunch.trip.domain.model.JoinPreview
import com.capybanana.tripbunch.trip.domain.model.JoinRequest
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.MyJoinRequest
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.trip.domain.model.TripDraft
import kotlinx.coroutines.flow.Flow

/**
 * Trips of the current user. Reads are Flows over the local DB; writes are online-only except the favourite
 * toggle (outbox, Domain Requirements §9.2).
 */
interface TripRepository {
    /** Every non-deleted trip I am an active member of, archived included. */
    fun observeTrips(): Flow<List<Trip>>

    fun observeTrip(tripId: TripId): Flow<Trip?>

    suspend fun createTrip(tripId: TripId, draft: TripDraft): Trip

    /** Returns names of places moved back to the Wishlist because the new dates no longer cover them (FR-MAP-01). */
    suspend fun updateTrip(tripId: TripId, draft: TripDraft): List<String>

    suspend fun deleteTrip(tripId: TripId)

    suspend fun setFavorite(tripId: TripId, favorite: Boolean)

    suspend fun startTrip(tripId: TripId)

    suspend fun endTrip(tripId: TripId)

    suspend fun reopenTrip(tripId: TripId)

    suspend fun archiveTrip(tripId: TripId)

    suspend fun unarchiveTrip(tripId: TripId)

    /** Owner's group chat switch: online only, never queued (CHAT.md §7.1). */
    suspend fun setChatEnabled(tripId: TripId, enabled: Boolean)

    suspend fun leaveTrip(tripId: TripId)

    suspend fun transferOwner(tripId: TripId, to: MemberId)

    fun observeFxRates(tripId: TripId): Flow<List<FxRate>>

    suspend fun updateFxRate(tripId: TripId, currency: CurrencyCode, rate: String)

    /** Daily reference rate, cached ≤ 1 call/day; null when unknown offline. */
    suspend fun getFxReference(currency: CurrencyCode, base: CurrencyCode): FxReference?
}

/** Members, placeholders and join requests of a trip (SCR-015). */
interface MemberRepository {
    fun observeMembers(tripId: TripId): Flow<List<Member>>

    /** Pending requests, Owner only, online only. */
    fun observeJoinRequests(tripId: TripId): Flow<List<JoinRequest>>

    /** Cached join URL, fetched once when missing. */
    suspend fun getJoinLink(tripId: TripId): String

    suspend fun addPlaceholder(tripId: TripId, memberId: MemberId, name: String)

    /** Placeholder name (Owner) or my own nickname in the trip. */
    suspend fun renameMember(tripId: TripId, memberId: MemberId, name: String)

    suspend fun removeMember(tripId: TripId, memberId: MemberId)

    suspend fun mergePlaceholder(tripId: TripId, placeholderId: MemberId, into: MemberId)

    suspend fun unassignMember(tripId: TripId, memberId: MemberId)

    suspend fun approveJoinRequest(requestId: JoinRequestId)

    suspend fun rejectJoinRequest(requestId: JoinRequestId)
}

/** Invitee side of joining (SCR-016); online only. */
interface JoinRepository {
    /** Throws AppException(JOIN_LINK_INVALID) for 410 / unknown token. */
    suspend fun preview(token: String): JoinPreview

    suspend fun sendRequest(token: String, claimMemberId: MemberId?, displayName: String?): MyJoinRequest

    suspend fun cancelRequest(requestId: JoinRequestId)
}
