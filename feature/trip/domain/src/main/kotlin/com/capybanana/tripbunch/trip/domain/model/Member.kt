package com.capybanana.tripbunch.trip.domain.model

import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/** A trip member. [displayName] is already resolved by the server (nickname → account → placeholder, BR-USER-01). */
data class Member(
    val id: MemberId,
    val tripId: TripId,
    val displayName: String,
    val role: MemberRole,
    /** Participant row without a user account. */
    val isPlaceholder: Boolean,
    /** A real user took over this placeholder (`claimed_at` set). */
    val isClaimed: Boolean,
    val isMe: Boolean,
    val leftAt: Instant? = null,
) {
    val isActive: Boolean get() = leftAt == null
    val isOwner: Boolean get() = role == MemberRole.OWNER
}

data class JoinRequest(
    val id: JoinRequestId,
    val tripId: TripId,
    val requesterName: String,
    /** Placeholder the requester claims, or null when asking to join with [newDisplayName]. */
    val claimMemberId: MemberId?,
    val claimName: String?,
    val newDisplayName: String?,
    val createdAt: Instant,
)

enum class JoinRequestStatus { PENDING, APPROVED, REJECTED, CANCELLED }

data class MyJoinRequest(
    val id: JoinRequestId,
    val status: JoinRequestStatus,
    val claimMemberId: MemberId?,
    val displayName: String,
    val createdAt: Instant,
    /** `reject_reason = placeholder_taken`: someone else got the claimed name (SCR-016 FR-13). */
    val isPlaceholderTaken: Boolean = false,
)

/** `GET /join/{token}` (SCR-016). */
data class JoinPreview(
    val token: String,
    val tripTitle: String,
    val icon: TripIcon,
    val color: TripColor,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val ownerName: String,
    /** Placeholders nobody claimed yet; only these are offered in "Bạn là ai trong nhóm?". */
    val unclaimedPlaceholders: List<Member>,
    /** Every active member name, to reject duplicates before sending (FR-MEM-04). */
    val takenNames: List<String>,
    val myRequest: MyJoinRequest?,
    val alreadyMemberTripId: TripId?,
)

/** FR-MEM-04: names are unique per trip, case-insensitive, after trim. */
object MemberNames {
    fun isTaken(name: String, existing: Collection<String>): Boolean {
        val key = name.trim().lowercase()
        return existing.any { it.trim().lowercase() == key }
    }
}
