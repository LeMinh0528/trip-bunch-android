package com.capybanana.tripbunch.feature.members.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import com.capybanana.tripbunch.feature.members.join.JoinRoute
import com.capybanana.tripbunch.feature.members.link.PasteLinkRoute
import com.capybanana.tripbunch.feature.members.list.MembersRoute
import com.capybanana.tripbunch.feature.members.scan.ScanRoute
import com.capybanana.tripbunch.trip.domain.AddPlaceholderUseCase
import com.capybanana.tripbunch.trip.domain.ApproveJoinRequestUseCase
import com.capybanana.tripbunch.trip.domain.CancelJoinRequestUseCase
import com.capybanana.tripbunch.trip.domain.InviteLinkParser
import com.capybanana.tripbunch.trip.domain.JoinRepository
import com.capybanana.tripbunch.trip.domain.MemberRepository
import com.capybanana.tripbunch.trip.domain.ObserveTripMembersUseCase
import com.capybanana.tripbunch.trip.domain.MergePlaceholderUseCase
import com.capybanana.tripbunch.trip.domain.RejectJoinRequestUseCase
import com.capybanana.tripbunch.trip.domain.RemoveMemberUseCase
import com.capybanana.tripbunch.trip.domain.RenameMemberUseCase
import com.capybanana.tripbunch.trip.domain.SendJoinRequestUseCase
import com.capybanana.tripbunch.trip.domain.UnassignMemberUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** SCR-031 scan mode. */
@Serializable data object JoinScanDestination

/** SCR-031 link mode. */
@Serializable data object JoinLinkDestination

/** SCR-016; also the App Link `{web base url}/i/{token}` of the current environment. */
@Serializable data class JoinTripDestination(val token: String)

/** Everything the members feature needs, wired by hand in :app. */
class MembersDeps(
    val observeTripMembers: ObserveTripMembersUseCase,
    val memberRepository: MemberRepository,
    val joinRepository: JoinRepository,
    val addPlaceholder: AddPlaceholderUseCase,
    val renameMember: RenameMemberUseCase,
    val removeMember: RemoveMemberUseCase,
    val mergePlaceholder: MergePlaceholderUseCase,
    val unassignMember: UnassignMemberUseCase,
    val approveJoinRequest: ApproveJoinRequestUseCase,
    val rejectJoinRequest: RejectJoinRequestUseCase,
    val sendJoinRequest: SendJoinRequestUseCase,
    val cancelJoinRequest: CancelJoinRequestUseCase,
    val connectivity: Flow<Boolean>,
    val inviteLinks: InviteLinkParser,
)

/** Join flow routes. Switching scan ↔ link and opening SCR-016 replaces the current entry, so Back goes Home. */
fun NavGraphBuilder.membersGraph(
    navController: NavController,
    deps: MembersDeps,
    onJoined: (tripId: String) -> Unit,
    onGoHome: () -> Unit,
) {
    composable<JoinScanDestination> {
        ScanRoute(
            deps = deps,
            onClose = { navController.popBackStack() },
            onOpenLink = { navController.navigate(JoinLinkDestination) { popUpTo<JoinScanDestination> { inclusive = true } } },
            onOpenJoin = { token -> navController.navigate(JoinTripDestination(token)) { popUpTo<JoinScanDestination> { inclusive = true } } },
        )
    }
    composable<JoinLinkDestination> {
        PasteLinkRoute(
            deps = deps,
            onBack = { navController.popBackStack() },
            onOpenScan = { navController.navigate(JoinScanDestination) { popUpTo<JoinLinkDestination> { inclusive = true } } },
            onOpenJoin = { token -> navController.navigate(JoinTripDestination(token)) { popUpTo<JoinLinkDestination> { inclusive = true } } },
        )
    }
    composable<JoinTripDestination>(
        deepLinks = listOf(navDeepLink<JoinTripDestination>(basePath = "${deps.inviteLinks.webBaseUrl}/i")),
    ) { entry ->
        JoinRoute(
            token = entry.toRoute<JoinTripDestination>().token,
            deps = deps,
            onJoined = onJoined,
            onClose = onGoHome,
            onScanAnother = { navController.navigate(JoinScanDestination) { popUpTo<JoinTripDestination> { inclusive = true } } },
        )
    }
}

/** Content of the "Thành viên" tab inside SCR-028. */
@Composable
fun MembersTab(
    tripId: String,
    deps: MembersDeps,
    onOpenBalance: (tripId: String, memberId: String) -> Unit,
    onInvite: () -> Unit,
) {
    MembersRoute(tripId = tripId, deps = deps, onOpenBalance = onOpenBalance, onInvite = onInvite)
}
