package com.capybanana.tripbunch.trip.domain

import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.Flow
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.UuidV7
import com.capybanana.tripbunch.trip.domain.model.MyJoinRequest
import kotlinx.coroutines.flow.first

class AddPlaceholderUseCase(private val repository: MemberRepository) {
    suspend operator fun invoke(tripId: TripId, name: String) {
        val existing = repository.observeMembers(tripId).first().filter { it.isActive }.map { it.displayName }
        if (TripRules.validateMemberName(name, existing) != null) throw AppException(ErrorCode.VALIDATION_FAILED)
        repository.addPlaceholder(tripId, MemberId(UuidV7.generate()), name.trim())
    }
}

class RenameMemberUseCase(private val repository: MemberRepository) {
    suspend operator fun invoke(tripId: TripId, memberId: MemberId, name: String) {
        val others = repository.observeMembers(tripId).first().filter { it.isActive && it.id != memberId }.map { it.displayName }
        if (TripRules.validateMemberName(name, others) != null) throw AppException(ErrorCode.VALIDATION_FAILED)
        repository.renameMember(tripId, memberId, name.trim())
    }
}

class RemoveMemberUseCase(private val repository: MemberRepository) {
    /** Server answers 409 MEMBER_HAS_BALANCE when the member still owes / is owed (E4). */
    suspend operator fun invoke(tripId: TripId, memberId: MemberId) = repository.removeMember(tripId, memberId)
}

class MergePlaceholderUseCase(private val repository: MemberRepository) {
    suspend operator fun invoke(tripId: TripId, placeholderId: MemberId, into: MemberId) =
        repository.mergePlaceholder(tripId, placeholderId, into)
}

class UnassignMemberUseCase(private val repository: MemberRepository) {
    suspend operator fun invoke(tripId: TripId, memberId: MemberId) = repository.unassignMember(tripId, memberId)
}

class ApproveJoinRequestUseCase(private val repository: MemberRepository) {
    suspend operator fun invoke(requestId: JoinRequestId) = repository.approveJoinRequest(requestId)
}

class RejectJoinRequestUseCase(private val repository: MemberRepository) {
    suspend operator fun invoke(requestId: JoinRequestId) = repository.rejectJoinRequest(requestId)
}

class SendJoinRequestUseCase(private val repository: JoinRepository) {
    /** Exactly one of [claimMemberId] / [newName]; a new name must not clash with [takenNames] (FR-MEM-04). */
    suspend operator fun invoke(
        token: String,
        claimMemberId: MemberId?,
        newName: String?,
        takenNames: Collection<String>,
    ): MyJoinRequest {
        val name = newName?.takeIf { it.isNotBlank() }
        if ((claimMemberId == null) == (name == null)) throw AppException(ErrorCode.VALIDATION_FAILED)
        if (name != null && TripRules.validateMemberName(name, takenNames) != null) {
            throw AppException(ErrorCode.VALIDATION_FAILED)
        }
        return repository.sendRequest(token, claimMemberId, name?.trim())
    }
}

class CancelJoinRequestUseCase(private val repository: JoinRepository) {
    suspend operator fun invoke(requestId: JoinRequestId) = repository.cancelRequest(requestId)
}

/** A trip with every member row (left members included, for names on old expenses / history). */
data class TripMembers(val trip: Trip, val members: List<Member>) {
    val activeMembers: List<Member> get() = members.filter { it.isActive }
}

/** Read model for screens that show a trip together with its members. Null while the trip is missing (deleted, left). */
class ObserveTripMembersUseCase(private val trips: TripRepository, private val members: MemberRepository) {
    operator fun invoke(tripId: TripId): Flow<TripMembers?> =
        combine(trips.observeTrip(tripId), members.observeMembers(tripId)) { trip, list -> trip?.let { TripMembers(it, list) } }
}
