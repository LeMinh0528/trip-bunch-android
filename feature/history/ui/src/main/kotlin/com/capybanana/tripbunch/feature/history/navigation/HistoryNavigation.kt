package com.capybanana.tripbunch.feature.history.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.capybanana.tripbunch.feature.history.list.TripHistoryRoute
import com.capybanana.tripbunch.history.domain.LoadHistoryPageUseCase
import com.capybanana.tripbunch.trip.domain.MemberRepository
import com.capybanana.tripbunch.trip.domain.TripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** SCR-020, opened from the trip "⋯" menu. */
@Serializable data class HistoryRoute(val tripId: String)

class HistoryDeps(
    val tripRepository: TripRepository,
    val memberRepository: MemberRepository,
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
    composable<HistoryRoute> { entry ->
        val tripId = entry.toRoute<HistoryRoute>().tripId
        TripHistoryRoute(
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
