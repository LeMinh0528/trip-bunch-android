package com.capybanana.tripbunch.feature.stats.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.capybanana.tripbunch.expense.domain.ExpenseRepository
import com.capybanana.tripbunch.feature.stats.overview.SpendingOverviewRoute as SpendingOverviewEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock
import kotlinx.serialization.Serializable

/** Root of the "Thống kê" tab (SCR-026). */
@Serializable
data object SpendingOverviewRoute

/** What :app hands to this feature (constructor injection, ADR-014 §2.4). */
class StatsDeps(
    val expenseRepository: ExpenseRepository,
    val connectivity: Flow<Boolean>,
    val clock: Clock,
)

fun NavGraphBuilder.statsGraph(deps: StatsDeps, onOpenTripStats: (tripId: String) -> Unit) {
    composable<SpendingOverviewRoute> {
        SpendingOverviewEntry(deps = deps, onOpenTripStats = onOpenTripStats)
    }
}
