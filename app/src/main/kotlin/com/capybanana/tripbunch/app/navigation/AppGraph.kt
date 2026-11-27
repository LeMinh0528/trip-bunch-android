package com.capybanana.tripbunch.app.navigation

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.navigation
import com.capybanana.tripbunch.app.di.AppContainer
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.feature.auth.navigation.OnboardingRoute
import com.capybanana.tripbunch.feature.auth.navigation.SignInRoute
import com.capybanana.tripbunch.feature.auth.navigation.authGraph
import com.capybanana.tripbunch.feature.expense.navigation.BalanceBreakdownRoute
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDetailRoute
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseFormRoute
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseStatsRoute
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseTab
import com.capybanana.tripbunch.feature.expense.navigation.expenseGraph
import com.capybanana.tripbunch.feature.history.navigation.HistoryRoute
import com.capybanana.tripbunch.feature.history.navigation.historyGraph
import com.capybanana.tripbunch.feature.itinerary.navigation.ItineraryTab
import com.capybanana.tripbunch.feature.itinerary.navigation.PlaceDetailRoute
import com.capybanana.tripbunch.feature.itinerary.navigation.PlaceFormRoute
import com.capybanana.tripbunch.feature.itinerary.navigation.itineraryGraph
import com.capybanana.tripbunch.feature.members.navigation.JoinLinkRoute
import com.capybanana.tripbunch.feature.members.navigation.JoinScanRoute
import com.capybanana.tripbunch.feature.members.navigation.JoinTripRoute
import com.capybanana.tripbunch.feature.members.navigation.MembersTab
import com.capybanana.tripbunch.feature.members.navigation.membersGraph
import com.capybanana.tripbunch.feature.settings.navigation.settingsGraph
import com.capybanana.tripbunch.feature.stats.navigation.statsGraph
import com.capybanana.tripbunch.feature.sync.navigation.SyncStatusRoute
import com.capybanana.tripbunch.feature.sync.navigation.syncGraph
import com.capybanana.tripbunch.feature.trips.navigation.TripDetailRoute
import com.capybanana.tripbunch.feature.trips.navigation.TripDetailTabs
import com.capybanana.tripbunch.feature.trips.navigation.TripFormRoute
import com.capybanana.tripbunch.feature.trips.navigation.TripListRoute
import com.capybanana.tripbunch.feature.trips.navigation.tripsGraph
import kotlinx.serialization.Serializable

/** Everything behind a session. Start = Home; Stats and Settings are sibling roots with their own stacks. */
@Serializable
data object MainGraph

/**
 * Wires the feature graphs together. Features never depend on each other: every cross-feature jump
 * is a callback resolved here (CODING_RULES §2.1).
 */
/** Home tab root on top of nothing (join flows may start from any tab; only one tab lives in the back stack). */
private fun NavHostController.resetToHome() = navigate(TripListRoute) { popUpTo<MainGraph>() }

internal fun NavGraphBuilder.appGraph(navController: NavHostController, c: AppContainer) {
    authGraph(navController, c.authDeps, onAuthenticated = { token ->
        navController.navigate(MainGraph) { popUpTo(navController.graph.id) { inclusive = true } }
        token?.let { navController.navigate(JoinTripRoute(it)) }
    })

    navigation<MainGraph>(startDestination = TripListRoute) {
        tripsGraph(
            navController = navController,
            deps = c.tripsDeps,
            itineraryTab = { tripId ->
                ItineraryTab(tripId, c.itineraryDeps, navController, onEditTripDates = { navController.navigate(TripFormRoute(it)) })
            },
            expenseTab = { tripId ->
                ExpenseTab(tripId, c.expenseDeps, navController, onOpenSyncStatus = { navController.navigate(SyncStatusRoute(it)) })
            },
            membersTab = { tripId, onInvite ->
                MembersTab(
                    tripId = tripId,
                    deps = c.membersDeps,
                    onOpenBalance = { trip, member -> navController.navigate(BalanceBreakdownRoute(trip, member)) },
                    onInvite = onInvite,
                )
            },
            onOpenJoinScan = { navController.navigate(JoinScanRoute) },
            onOpenJoinLink = { navController.navigate(JoinLinkRoute) },
            onUpgradeAccount = { navController.navigate(SignInRoute(upgrade = true)) },
            onOpenHistory = { navController.navigate(HistoryRoute(it)) },
            onOpenSyncStatus = { navController.navigate(SyncStatusRoute(it)) },
        )
        itineraryGraph(navController, c.itineraryDeps, onEditTripDates = { navController.navigate(TripFormRoute(it, editDates = true)) })
        expenseGraph(navController, c.expenseDeps)
        membersGraph(
            navController = navController,
            deps = c.membersDeps,
            onJoined = { tripId ->
                navController.resetToHome()
                navController.navigate(TripDetailRoute(tripId))
            },
            onGoHome = { navController.resetToHome() },
        )
        historyGraph(
            navController = navController,
            deps = c.historyDeps,
            onOpenExpense = { trip, expense -> navController.navigate(ExpenseDetailRoute(trip, expense)) },
            onOpenPlace = { trip, place -> navController.navigate(PlaceDetailRoute(trip, place)) },
            onOpenMembers = { navController.navigate(TripDetailRoute(it, TripDetailTabs.MEMBERS)) },
            onOpenSettlements = { navController.navigate(TripDetailRoute(it, TripDetailTabs.EXPENSE)) },
        )
        statsGraph(c.statsDeps, onOpenTripStats = { navController.navigate(ExpenseStatsRoute(it)) })
        settingsGraph(
            navController = navController,
            deps = c.settingsDeps,
            onUpgradeAccount = { navController.navigate(SignInRoute(upgrade = true)) },
            onSignedOut = { navController.navigate(OnboardingRoute()) { popUpTo(navController.graph.id) { inclusive = true } } },
            onLanguageChanged = { tag -> AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag)) },
        )
        syncGraph(navController, c.syncDeps, onEditRejected = { tripId, entity, entityId ->
            when (entity) {
                SyncEntity.EXPENSE -> navController.navigate(ExpenseFormRoute(tripId, expenseId = entityId))
                SyncEntity.PLACE -> navController.navigate(PlaceFormRoute(tripId, placeId = entityId))
                // Votes and favourites have no form: SCR-025 only offers "Huỷ" for them.
                SyncEntity.PLACE_VOTE, SyncEntity.TRIP_FAVORITE -> Unit
            }
        })
    }
}
