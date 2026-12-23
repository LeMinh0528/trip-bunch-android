package com.capybanana.tripbunch.feature.chat.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.capybanana.tripbunch.chat.domain.ChatRepository
import com.capybanana.tripbunch.chat.domain.LoadChatPageUseCase
import com.capybanana.tripbunch.chat.domain.SendChatMessageUseCase
import com.capybanana.tripbunch.feature.chat.conversation.ChatRoute
import com.capybanana.tripbunch.trip.domain.ObserveTripMembersUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** SCR-019, full screen over SCR-028 (slides up; :app owns the transition). */
@Serializable data class ChatDestination(val tripId: String)

class ChatDeps(
    val chatRepository: ChatRepository,
    val sendMessage: SendChatMessageUseCase,
    val loadPage: LoadChatPageUseCase,
    val observeTripMembers: ObserveTripMembersUseCase,
    val connectivity: Flow<Boolean>,
)

/**
 * [onClosedByOwner]: chat switched off / trip archived while open (CHT-14) — back to SCR-028 with `cht_closed`.
 * [onOpenMembers]: header member block (CHT-13) — close and show the Members tab.
 */
fun NavGraphBuilder.chatGraph(
    navController: NavController,
    deps: ChatDeps,
    onClosedByOwner: () -> Unit,
    onOpenMembers: (tripId: String) -> Unit,
    onOpenSyncStatus: (tripId: String) -> Unit,
) {
    composable<ChatDestination> { entry ->
        val tripId = entry.toRoute<ChatDestination>().tripId
        ChatRoute(
            tripId = tripId,
            deps = deps,
            onClose = { navController.popBackStack() },
            onClosedByOwner = onClosedByOwner,
            onOpenMembers = { onOpenMembers(tripId) },
            onOpenSyncStatus = { onOpenSyncStatus(tripId) },
        )
    }
}
