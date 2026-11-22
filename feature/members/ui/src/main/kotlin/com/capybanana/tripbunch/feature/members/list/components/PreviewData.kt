package com.capybanana.tripbunch.feature.members.list.components

import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.feature.members.list.MemberAction
import com.capybanana.tripbunch.feature.members.list.MemberItem
import com.capybanana.tripbunch.feature.members.list.MembersUiState
import com.capybanana.tripbunch.feature.members.list.RequestItem
import kotlinx.datetime.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

internal object PreviewData {
    const val JOIN_URL = "https://tripbunchapp.com/i/k3P9xQ2mZ7vT1bW4nR8yLq"

    private val owner = MemberItem(MemberId("m-minh"), "Minh", MemberRole.OWNER, false, false, isMe = true, listOf(MemberAction.NICKNAME))

    val members = listOf(
        owner,
        MemberItem(MemberId("m-hung"), "Hùng", MemberRole.PARTICIPANT, false, true, false, listOf(MemberAction.UNASSIGN, MemberAction.REMOVE)),
        MemberItem(
            MemberId("m-lan"), "Lan Nguyễn Thị Thanh Hương có tên rất dài", MemberRole.PARTICIPANT, true, false, false,
            listOf(MemberAction.RENAME, MemberAction.MERGE, MemberAction.REMOVE),
        ),
        MemberItem(MemberId("m-phuc"), "Phúc", MemberRole.PARTICIPANT, true, false, false, listOf(MemberAction.RENAME, MemberAction.MERGE, MemberAction.REMOVE)),
    )

    val requests = listOf(
        RequestItem(JoinRequestId("r1"), "Thảo Nguyễn", "Lan", null, Clock.System.now() - 5.minutes, sharesPlaceholder = true),
        RequestItem(JoinRequestId("r2"), "Khoa Trần", null, "Khoa", Clock.System.now() - 1.hours, sharesPlaceholder = false),
    )

    val ownerContent = MembersUiState(isLoading = false, tripTitle = "Đà Lạt cuối tuần", joinUrl = JOIN_URL, isOwner = true, members = members, requests = requests)
    val alone = ownerContent.copy(members = listOf(owner), requests = emptyList())
    val participant = ownerContent.copy(isOwner = false, requests = null, members = members.map { it.copy(actions = emptyList()) })
    val offline = ownerContent.copy(isOnline = false, requests = null)
    val archived = ownerContent.copy(isArchived = true)
}
