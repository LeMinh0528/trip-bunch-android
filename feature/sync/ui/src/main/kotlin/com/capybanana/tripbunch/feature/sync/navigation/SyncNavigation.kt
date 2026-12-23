package com.capybanana.tripbunch.feature.sync.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.capybanana.tripbunch.core.sync.DiscardPendingChangeUseCase
import com.capybanana.tripbunch.core.sync.ResendPendingChangeUseCase
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.core.sync.SyncRepository
import com.capybanana.tripbunch.feature.sync.status.SyncStatusRoute
import com.capybanana.tripbunch.trip.domain.TripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** SCR-025, app-wide and grouped by trip. [focusTripId] scrolls to that trip's block (entry from the SCR-028 badge). */
@Serializable
data class SyncStatusDestination(val focusTripId: String? = null)

class SyncDeps(
    val syncRepository: SyncRepository,
    val tripRepository: TripRepository,
    val discardPendingChange: DiscardPendingChangeUseCase,
    val resendPendingChange: ResendPendingChangeUseCase,
    val connectivity: Flow<Boolean>,
)

fun NavGraphBuilder.syncGraph(
    navController: NavController,
    deps: SyncDeps,
    onEditRejected: (tripId: String, entity: SyncEntity, entityId: String) -> Unit,
) {
    composable<SyncStatusDestination> { entry ->
        SyncStatusRoute(
            focusTripId = entry.toRoute<SyncStatusDestination>().focusTripId,
            deps = deps,
            onBack = { navController.popBackStack() },
            onEditRejected = onEditRejected,
        )
    }
}
