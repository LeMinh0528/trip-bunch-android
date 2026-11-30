package com.capybanana.tripbunch.trip.data

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.network.generated.models.JoinRequestCreate
import com.capybanana.tripbunch.trip.domain.JoinRepository
import com.capybanana.tripbunch.trip.domain.model.JoinPreview
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.MyJoinRequest
import kotlinx.datetime.toKotlinLocalDate

/** Invitee side of joining (SCR-016), online only. */
internal class NetworkJoinRepository(private val store: TripStore) : JoinRepository {
    private val api = store.joinApi

    override suspend fun preview(token: String): JoinPreview {
        val p = invite { store.network.call { api.previewJoin(token) } }
        val tripId = TripId(p.trip.id.toString())
        val placeholders = p.openPlaceholders.map {
            Member(MemberId(it.memberId.toString()), tripId, it.displayName, MemberRole.PARTICIPANT, isPlaceholder = true, isClaimed = false, isMe = false)
        }
        return JoinPreview(
            token = token,
            tripTitle = p.trip.title,
            icon = TripIcon.fromKey(p.trip.icon.value),
            color = TripColor.fromKey(p.trip.color.value),
            startDate = p.trip.startDate?.toKotlinLocalDate(),
            endDate = p.trip.endDate?.toKotlinLocalDate(),
            ownerName = p.ownerName,
            unclaimedPlaceholders = placeholders,
            // The preview lists only the Owner and open placeholders; the server still rejects any taken name (422).
            takenNames = listOf(p.ownerName) + placeholders.map { it.displayName },
            myRequest = p.myRequest?.toMine(),
            alreadyMemberTripId = tripId.takeIf { p.isMember },
        )
    }

    override suspend fun sendRequest(token: String, claimMemberId: MemberId?, displayName: String?): MyJoinRequest =
        invite {
            store.network.call {
                api.createJoinRequest(token, JoinRequestCreate(claimMemberId?.let { uuidOf(it.value) }, displayName?.trim()))
            }
        }.toMine()

    override suspend fun cancelRequest(requestId: JoinRequestId) {
        store.network.call { api.cancelJoinRequest(uuidOf(requestId.value)) }
    }

    /** An unknown token (404) means the same to the invitee as a dead link (410 JOIN_LINK_INVALID). */
    private suspend fun <T> invite(block: suspend () -> T): T = try {
        block()
    } catch (e: AppException) {
        throw if (e.code == ErrorCode.NOT_FOUND) AppException(ErrorCode.JOIN_LINK_INVALID) else e
    }
}
