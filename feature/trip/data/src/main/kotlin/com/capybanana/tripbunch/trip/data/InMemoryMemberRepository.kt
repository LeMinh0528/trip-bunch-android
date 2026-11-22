package com.capybanana.tripbunch.trip.data

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.UuidV7
import com.capybanana.tripbunch.trip.domain.MemberRepository
import com.capybanana.tripbunch.trip.domain.model.JoinRequest
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.MemberNames
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal class InMemoryMemberRepository(private val store: TripStore) : MemberRepository {

    // TODO(api): listMembers (+ Room `trip_members` Flow)
    override fun observeMembers(tripId: TripId): Flow<List<Member>> =
        store.members.map { list -> list.filter { it.tripId == tripId && it.isActive } }

    // TODO(api): listJoinRequests (status=pending, Owner, online only)
    override fun observeJoinRequests(tripId: TripId): Flow<List<JoinRequest>> =
        store.joinRequests.map { list -> list.filter { it.tripId == tripId } }

    // TODO(api): getJoinLink
    override suspend fun getJoinLink(tripId: TripId): String =
        store.trip(tripId)?.joinUrl ?: throw AppException(ErrorCode.NOT_FOUND)

    // TODO(api): addPlaceholder
    override suspend fun addPlaceholder(tripId: TripId, memberId: MemberId, name: String) {
        delay(TripStore.WRITE_DELAY)
        ensureNameFree(tripId, name, except = null)
        store.members.update { it + Member(memberId, tripId, name, MemberRole.PARTICIPANT, true, false, isMe = false) }
    }

    // TODO(api): updateMember
    override suspend fun renameMember(tripId: TripId, memberId: MemberId, name: String) {
        delay(TripStore.WRITE_DELAY)
        ensureNameFree(tripId, name, except = memberId)
        store.members.update { list -> list.map { if (it.id == memberId) it.copy(displayName = name) else it } }
    }

    // TODO(api): removeMember — server answers 409 MEMBER_HAS_BALANCE when the balance is not 0.
    override suspend fun removeMember(tripId: TripId, memberId: MemberId) {
        delay(TripStore.WRITE_DELAY)
        store.members.update { list -> list.filterNot { it.id == memberId } }
    }

    // TODO(api): mergePlaceholder
    override suspend fun mergePlaceholder(tripId: TripId, placeholderId: MemberId, into: MemberId) {
        delay(TripStore.WRITE_DELAY)
        store.members.update { list -> list.filterNot { it.id == placeholderId } }
    }

    // TODO(api): unassignMember
    override suspend fun unassignMember(tripId: TripId, memberId: MemberId) {
        delay(TripStore.WRITE_DELAY)
        store.members.update { list ->
            list.map { if (it.id == memberId) it.copy(isPlaceholder = true, isClaimed = false) else it }
        }
    }

    // TODO(api): approveJoinRequest
    override suspend fun approveJoinRequest(requestId: JoinRequestId) {
        delay(TripStore.WRITE_DELAY)
        val request = takeRequest(requestId)
        val claimed = request.claimMemberId
        if (claimed != null) {
            store.members.update { list ->
                list.map { if (it.id == claimed) it.copy(isPlaceholder = false, isClaimed = true) else it }
            }
        } else {
            val name = request.newDisplayName ?: request.requesterName
            ensureNameFree(request.tripId, name, except = null)
            store.members.update {
                it + Member(MemberId(UuidV7.generate()), request.tripId, name, MemberRole.PARTICIPANT, false, false, isMe = false)
            }
        }
    }

    // TODO(api): rejectJoinRequest
    override suspend fun rejectJoinRequest(requestId: JoinRequestId) {
        delay(TripStore.WRITE_DELAY)
        takeRequest(requestId)
    }

    private fun takeRequest(requestId: JoinRequestId): JoinRequest {
        val request = store.joinRequests.value.firstOrNull { it.id == requestId }
            ?: throw AppException(ErrorCode.INVALID_TRANSITION)
        store.joinRequests.update { list -> list.filterNot { it.id == requestId } }
        return request
    }

    private fun ensureNameFree(tripId: TripId, name: String, except: MemberId?) {
        val others = store.membersOf(tripId).filter { it.isActive && it.id != except }.map { it.displayName }
        if (MemberNames.isTaken(name, others)) {
            throw AppException(ErrorCode.VALIDATION_FAILED, details = mapOf("field" to "display_name"))
        }
    }
}
