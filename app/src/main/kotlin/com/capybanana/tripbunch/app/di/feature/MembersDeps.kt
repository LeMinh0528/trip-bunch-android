package com.capybanana.tripbunch.app.di.feature

import com.capybanana.tripbunch.app.di.AppData
import com.capybanana.tripbunch.feature.members.navigation.MembersDeps
import com.capybanana.tripbunch.trip.domain.AddPlaceholderUseCase
import com.capybanana.tripbunch.trip.domain.ApproveJoinRequestUseCase
import com.capybanana.tripbunch.trip.domain.CancelJoinRequestUseCase
import com.capybanana.tripbunch.trip.domain.MergePlaceholderUseCase
import com.capybanana.tripbunch.trip.domain.RejectJoinRequestUseCase
import com.capybanana.tripbunch.trip.domain.RemoveMemberUseCase
import com.capybanana.tripbunch.trip.domain.RenameMemberUseCase
import com.capybanana.tripbunch.trip.domain.SendJoinRequestUseCase
import com.capybanana.tripbunch.trip.domain.UnassignMemberUseCase

/** MembersDeps for :feature:members:ui, built from the shared [AppData]. */
internal fun membersDeps(data: AppData): MembersDeps = with(data) {
    MembersDeps(
        observeTripMembers = observeTripMembers,
        memberRepository = memberRepository,
        joinRepository = joinRepository,
        addPlaceholder = AddPlaceholderUseCase(memberRepository),
        renameMember = RenameMemberUseCase(memberRepository),
        removeMember = RemoveMemberUseCase(memberRepository),
        mergePlaceholder = MergePlaceholderUseCase(memberRepository),
        unassignMember = UnassignMemberUseCase(memberRepository),
        approveJoinRequest = ApproveJoinRequestUseCase(memberRepository),
        rejectJoinRequest = RejectJoinRequestUseCase(memberRepository),
        sendJoinRequest = SendJoinRequestUseCase(joinRepository),
        cancelJoinRequest = CancelJoinRequestUseCase(joinRepository),
        connectivity = connectivity,
        inviteLinks = inviteLinks,
    )
}
