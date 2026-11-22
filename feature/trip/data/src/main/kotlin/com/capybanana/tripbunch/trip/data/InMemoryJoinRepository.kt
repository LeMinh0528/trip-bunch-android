package com.capybanana.tripbunch.trip.data

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.UuidV7
import com.capybanana.tripbunch.trip.domain.JoinRepository
import com.capybanana.tripbunch.trip.domain.model.JoinPreview
import com.capybanana.tripbunch.trip.domain.model.JoinRequestStatus
import com.capybanana.tripbunch.trip.domain.model.MyJoinRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update

/**
 * Placeholder join flow: every well-formed token previews "Đà Lạt cuối tuần" as seen by an invitee;
 * a token starting with "expired" simulates 410 JOIN_LINK_INVALID.
 */
internal class InMemoryJoinRepository(private val store: TripStore) : JoinRepository {

    // TODO(api): previewJoin
    override suspend fun preview(token: String): JoinPreview {
        delay(TripStore.WRITE_DELAY)
        if (token.startsWith("expired")) throw AppException(ErrorCode.JOIN_LINK_INVALID)
        val trip = store.trip(TripId("trip-dalat")) ?: throw AppException(ErrorCode.JOIN_LINK_INVALID)
        val members = store.membersOf(trip.id).filter { it.isActive }
        return JoinPreview(
            token = token,
            tripTitle = trip.title,
            icon = trip.icon,
            color = trip.color,
            startDate = trip.startDate,
            endDate = trip.endDate,
            ownerName = members.firstOrNull { it.isOwner }?.displayName.orEmpty(),
            unclaimedPlaceholders = members.filter { it.isPlaceholder },
            takenNames = members.map { it.displayName },
            myRequest = store.myJoinRequests.value[token],
            alreadyMemberTripId = null,
        )
    }

    // TODO(api): createJoinRequest
    override suspend fun sendRequest(token: String, claimMemberId: MemberId?, displayName: String?): MyJoinRequest {
        delay(TripStore.WRITE_DELAY)
        val claimedName = claimMemberId?.let { id -> store.members.value.firstOrNull { it.id == id }?.displayName }
        val request = MyJoinRequest(
            id = JoinRequestId(UuidV7.generate()),
            status = JoinRequestStatus.PENDING,
            claimMemberId = claimMemberId,
            displayName = displayName ?: claimedName.orEmpty(),
            createdAt = store.clock.now(),
        )
        store.myJoinRequests.update { it + (token to request) }
        return request
    }

    // TODO(api): cancelJoinRequest
    override suspend fun cancelRequest(requestId: JoinRequestId) {
        delay(TripStore.WRITE_DELAY)
        store.myJoinRequests.update { all -> all.filterValues { it.id != requestId } }
    }
}
