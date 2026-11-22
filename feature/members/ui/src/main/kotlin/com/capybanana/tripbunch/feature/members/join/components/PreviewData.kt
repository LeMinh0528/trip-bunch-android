package com.capybanana.tripbunch.feature.members.join.components

import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.feature.members.join.JoinPhase
import com.capybanana.tripbunch.feature.members.join.JoinUiState
import com.capybanana.tripbunch.trip.domain.model.JoinPreview
import com.capybanana.tripbunch.trip.domain.model.JoinRequestStatus
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.MyJoinRequest
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate

internal object PreviewData {
    private fun placeholder(id: String, name: String) =
        Member(MemberId(id), TripId("t"), name, MemberRole.PARTICIPANT, isPlaceholder = true, isClaimed = false, isMe = false)

    val preview = JoinPreview(
        token = "k3P9xQ2mZ7vT1bW4nR8yLq",
        tripTitle = "Đà Lạt cuối tuần",
        icon = TripIcon.PLANE,
        color = TripColor.BLUE,
        startDate = LocalDate(2026, 12, 12),
        endDate = LocalDate(2026, 12, 14),
        ownerName = "Minh",
        unclaimedPlaceholders = listOf(placeholder("lan", "Lan"), placeholder("phuc", "Phúc")),
        takenNames = listOf("Minh", "Lan", "Phúc"),
        myRequest = null,
        alreadyMemberTripId = null,
    )

    val request = MyJoinRequest(JoinRequestId("r"), JoinRequestStatus.PENDING, MemberId("lan"), "Lan", Clock.System.now())

    val choose = JoinUiState(phase = JoinPhase.CHOOSE, preview = preview, selected = MemberId("lan"))
    val newName = choose.copy(selected = null, newName = "Khoa")
    val pending = choose.copy(phase = JoinPhase.PENDING, request = request)
    val rejected = choose.copy(phase = JoinPhase.REJECTED, request = request.copy(status = JoinRequestStatus.REJECTED))
    val invalid = JoinUiState(phase = JoinPhase.INVALID)
    val offline = JoinUiState(phase = JoinPhase.LOAD_ERROR, isOnline = false)
}
