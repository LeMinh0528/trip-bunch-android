package com.capybanana.tripbunch.trip.domain

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.trip.domain.model.FxRate
import com.capybanana.tripbunch.trip.domain.model.FxReference
import com.capybanana.tripbunch.trip.domain.model.JoinRequest
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.trip.domain.model.TripDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ObserveTripMembersUseCaseTest {
    private val tripId = TripId("t1")
    private val trip = Trip(
        id = tripId, title = "Đà Lạt", icon = TripIcon.entries.first(), color = TripColor.entries.first(), description = "",
        startDate = null, endDate = null, destinationName = null, timeZone = TimeZone.UTC, baseCurrency = CurrencyCode.VND,
        status = TripStatus.PLANNING, archivedAt = null, myMemberId = MemberId("me"), myRole = MemberRole.OWNER,
        isFavorite = false, favoritedAt = null, joinUrl = null, hasExpenses = false, version = 1,
    )
    private val active = Member(MemberId("me"), tripId, "Minh", MemberRole.OWNER, false, false, true)
    private val left = active.copy(id = MemberId("lan"), displayName = "Lan", isMe = false, leftAt = Instant.fromEpochSeconds(0))

    @Test
    fun combinesTripAndMembers() = runBlocking {
        val result = ObserveTripMembersUseCase(Trips(trip), Members(listOf(active, left)))(tripId).first()!!
        assertEquals(trip, result.trip)
        assertEquals(listOf(active), result.activeMembers)
    }

    @Test
    fun missingTripIsNull() = runBlocking {
        assertNull(ObserveTripMembersUseCase(Trips(null), Members(emptyList()))(tripId).first())
    }

    private class Trips(private val trip: Trip?) : TripRepository {
        override fun observeTrip(tripId: TripId): Flow<Trip?> = flowOf(trip)

        override fun observeTrips(): Flow<List<Trip>> = TODO()
        override suspend fun createTrip(tripId: TripId, draft: TripDraft): Trip = TODO()
        override suspend fun updateTrip(tripId: TripId, draft: TripDraft): List<String> = TODO()
        override suspend fun deleteTrip(tripId: TripId) = TODO()
        override suspend fun setFavorite(tripId: TripId, favorite: Boolean) = TODO()
        override suspend fun startTrip(tripId: TripId) = TODO()
        override suspend fun endTrip(tripId: TripId) = TODO()
        override suspend fun reopenTrip(tripId: TripId) = TODO()
        override suspend fun archiveTrip(tripId: TripId) = TODO()
        override suspend fun unarchiveTrip(tripId: TripId) = TODO()
        override suspend fun setChatEnabled(tripId: TripId, enabled: Boolean) = TODO()
        override suspend fun leaveTrip(tripId: TripId) = TODO()
        override suspend fun transferOwner(tripId: TripId, to: MemberId) = TODO()
        override fun observeFxRates(tripId: TripId): Flow<List<FxRate>> = TODO()
        override suspend fun updateFxRate(tripId: TripId, currency: CurrencyCode, rate: String) = TODO()
        override suspend fun getFxReference(currency: CurrencyCode, base: CurrencyCode): FxReference? = TODO()
    }

    private class Members(private val members: List<Member>) : MemberRepository {
        override fun observeMembers(tripId: TripId): Flow<List<Member>> = flowOf(members)

        override fun observeJoinRequests(tripId: TripId): Flow<List<JoinRequest>> = TODO()
        override suspend fun getJoinLink(tripId: TripId): String = TODO()
        override suspend fun addPlaceholder(tripId: TripId, memberId: MemberId, name: String) = TODO()
        override suspend fun renameMember(tripId: TripId, memberId: MemberId, name: String) = TODO()
        override suspend fun removeMember(tripId: TripId, memberId: MemberId) = TODO()
        override suspend fun mergePlaceholder(tripId: TripId, placeholderId: MemberId, into: MemberId) = TODO()
        override suspend fun unassignMember(tripId: TripId, memberId: MemberId) = TODO()
        override suspend fun approveJoinRequest(requestId: JoinRequestId) = TODO()
        override suspend fun rejectJoinRequest(requestId: JoinRequestId) = TODO()
    }
}
