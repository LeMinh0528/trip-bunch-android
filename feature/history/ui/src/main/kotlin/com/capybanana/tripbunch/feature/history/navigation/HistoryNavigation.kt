package com.capybanana.tripbunch.feature.history.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.capybanana.tripbunch.feature.history.list.HistoryRoute
import com.capybanana.tripbunch.history.domain.LoadHistoryPageUseCase
import com.capybanana.tripbunch.trip.domain.ObserveTripMembersUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** SCR-020, opened from the trip "⋯" menu. */
@Serializable data class HistoryDestination(val tripId: String)

class HistoryDeps(
    val observeTripMembers: ObserveTripMembersUseCase,
    val loadHistoryPage: LoadHistoryPageUseCase,
    val connectivity: Flow<Boolean>,
)

fun NavGraphBuilder.historyGraph(
    navController: NavController,
    deps: HistoryDeps,
    onOpenExpense: (tripId: String, expenseId: String) -> Unit,
    onOpenPlace: (tripId: String, placeId: String) -> Unit,
    onOpenMembers: (tripId: String) -> Unit,
    onOpenSettlements: (tripId: String) -> Unit,
) {
    composable<HistoryDestination> { entry ->
        val tripId = entry.toRoute<HistoryDestination>().tripId
        HistoryRoute(
            tripId = tripId,
            deps = deps,
            onBack = { navController.popBackStack() },
            onOpenExpense = { onOpenExpense(tripId, it) },
            onOpenPlace = { onOpenPlace(tripId, it) },
            onOpenMembers = { onOpenMembers(tripId) },
            onOpenSettlements = { onOpenSettlements(tripId) },
        )
    }
}
