package com.capybanana.tripbunch.trip.data

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.network.generated.models.JoinRequestStatus
import com.capybanana.tripbunch.core.network.generated.models.MemberUpdate
import com.capybanana.tripbunch.core.network.generated.models.PlaceholderCreate
import com.capybanana.tripbunch.core.network.generated.models.PlaceholderMerge
import com.capybanana.tripbunch.core.sync.RemoteEvent
import com.capybanana.tripbunch.trip.domain.MemberRepository
import com.capybanana.tripbunch.trip.domain.model.JoinRequest
import com.capybanana.tripbunch.trip.domain.model.Member
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update

/** Members from Room (offline readable, filled by delta pull); every member write is online-only (§9.2). */
internal class RoomMemberRepository(private val store: TripStore) : MemberRepository {
    private val api = store.membersApi
    private val dao = store.dao

    override fun observeMembers(tripId: TripId): Flow<List<Member>> =
        combine(dao.observeMembers(tripId.value), store.me) { rows, me -> rows.map { it.toDomain(me) }.filter { it.isActive } }
            .onStart { store.engine.requestSync() }

    /** Pending requests, Owner only, not mirrored in Room: a participant (403) or offline just sees none. */
    override fun observeJoinRequests(tripId: TripId): Flow<List<JoinRequest>> =
        store.joinRequests.onStart { quietly { refreshRequests(tripId) } }.map { it[tripId].orEmpty() }

    /** `trips.join_url` (FR-MEM-19): fetched once, then shared offline. */
    override suspend fun getJoinLink(tripId: TripId): String {
        dao.trip(tripId.value)?.joinUrl?.let { return it }
        val url = store.network.call { store.joinApi.getJoinLink(tripId.uuid()) }.url.toString()
        dao.setJoinUrl(tripId.value, url)
        return url
    }

    override suspend fun addPlaceholder(tripId: TripId, memberId: MemberId, name: String) {
        store.network.call { api.addPlaceholder(tripId.uuid(), PlaceholderCreate(uuidOf(memberId.value), name.trim())) }
        afterChange(tripId)
    }

    /** Placeholder name (Owner) or my nickname: both are `nickname` of MemberUpdate, with the local member version. */
    override suspend fun renameMember(tripId: TripId, memberId: MemberId, name: String) {
        val version = dao.member(memberId.value)?.version ?: throw AppException(ErrorCode.NOT_FOUND)
        store.network.call { api.updateMember(tripId.uuid(), uuidOf(memberId.value), MemberUpdate(version, name.trim())) }
        afterChange(tripId)
    }

    override suspend fun removeMember(tripId: TripId, memberId: MemberId) {
        store.network.call { api.removeMember(tripId.uuid(), uuidOf(memberId.value)) }
        afterChange(tripId)
    }

    override suspend fun mergePlaceholder(tripId: TripId, placeholderId: MemberId, into: MemberId) {
        store.network.call {
            api.mergePlaceholder(tripId.uuid(), uuidOf(placeholderId.value), PlaceholderMerge(uuidOf(into.value)))
        }
        afterChange(tripId)
        store.engine.requestSync() // the merge rewrote expenses and settlements (BR-EXP-03, BR-SET-04)
    }

    override suspend fun unassignMember(tripId: TripId, memberId: MemberId) {
        store.network.call { api.unassignMember(tripId.uuid(), uuidOf(memberId.value)) }
        afterChange(tripId)
    }

    override suspend fun approveJoinRequest(requestId: JoinRequestId) {
        val tripId = tripOf(requestId)
        store.network.call { store.joinApi.approveJoinRequest(uuidOf(requestId.value)) }
        drop(tripId, requestId)
        afterChange(tripId)
    }

    override suspend fun rejectJoinRequest(requestId: JoinRequestId) {
        val tripId = tripOf(requestId)
        store.network.call { store.joinApi.rejectJoinRequest(uuidOf(requestId.value)) }
        drop(tripId, requestId)
    }

    /** Realtime said a request of my trip changed: reload the pending list (Members tab, badge), banner a new one. */
    suspend fun joinRequestChanged(tripId: String, requestId: String) {
        val trip = TripId(tripId)
        val id = JoinRequestId(requestId)
        val known = store.joinRequests.value[trip].orEmpty().any { it.id == id }
        quietly { refreshRequests(trip) }
        if (known) return
        val request = store.joinRequests.value[trip]?.firstOrNull { it.id == id } ?: return
        val title = store.dao.trip(tripId)?.title ?: return
        store.engine.emit(RemoteEvent.JoinRequested(tripId, title, request.requesterName, request.claimName, request.newDisplayName))
    }

    private suspend fun refreshRequests(tripId: TripId) {
        val items = store.network.call { store.joinApi.listJoinRequests(tripId.uuid(), JoinRequestStatus.PENDING) }.items
        store.joinRequests.update { it + (tripId to items.map { r -> r.toDomain() }) }
    }

    /** Members and the trip's member_count / member_preview both changed: write the server's copies into Room. */
    private suspend fun afterChange(tripId: TripId) {
        refreshMembers(store, tripId)
        quietly { store.putServerTrip(store.network.call { store.tripsApi.getTrip(tripId.uuid()) }, own = true) }
    }

    private fun tripOf(requestId: JoinRequestId): TripId =
        store.joinRequests.value.entries.firstOrNull { (_, list) -> list.any { it.id == requestId } }?.key
            ?: throw AppException(ErrorCode.INVALID_TRANSITION)

    private fun drop(tripId: TripId, requestId: JoinRequestId) =
        store.joinRequests.update { all -> all + (tripId to all[tripId].orEmpty().filterNot { it.id == requestId }) }
}

/** Background refresh of an observed Flow: failures keep what is shown (the screen still opens offline). */
internal suspend fun quietly(block: suspend () -> Unit) {
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // Shown data stays; the next observer retries.
    }
}
