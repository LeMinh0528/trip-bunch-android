package com.capybanana.tripbunch.app.navigation

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.navigation
import com.capybanana.tripbunch.app.di.AppContainer
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.feature.auth.navigation.SignInDestination
import com.capybanana.tripbunch.feature.prep.navigation.PrepTab
import com.capybanana.tripbunch.feature.auth.navigation.authGraph
import com.capybanana.tripbunch.feature.chat.navigation.ChatDestination
import com.capybanana.tripbunch.feature.chat.navigation.chatGraph
import com.capybanana.tripbunch.feature.expense.navigation.BalanceBreakdownDestination
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDetailDestination
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseFormDestination
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseStatsDestination
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseTab
import com.capybanana.tripbunch.feature.expense.navigation.expenseGraph
import com.capybanana.tripbunch.feature.history.navigation.HistoryDestination
import com.capybanana.tripbunch.feature.history.navigation.historyGraph
import com.capybanana.tripbunch.feature.itinerary.navigation.ItineraryTab
import com.capybanana.tripbunch.feature.itinerary.navigation.PlaceDetailDestination
import com.capybanana.tripbunch.feature.itinerary.navigation.PlaceFormDestination
import com.capybanana.tripbunch.feature.itinerary.navigation.itineraryGraph
import com.capybanana.tripbunch.feature.members.navigation.JoinLinkDestination
import com.capybanana.tripbunch.feature.members.navigation.JoinScanDestination
import com.capybanana.tripbunch.feature.members.navigation.JoinTripDestination
import com.capybanana.tripbunch.feature.members.navigation.MembersTab
import com.capybanana.tripbunch.feature.members.navigation.membersGraph
import com.capybanana.tripbunch.feature.settings.navigation.settingsGraph
import com.capybanana.tripbunch.feature.stats.navigation.statsGraph
import com.capybanana.tripbunch.feature.sync.navigation.SyncStatusDestination
import com.capybanana.tripbunch.feature.sync.navigation.syncGraph
import com.capybanana.tripbunch.feature.trips.navigation.TripDetailDestination
import com.capybanana.tripbunch.feature.trips.navigation.TripDetailResults
import com.capybanana.tripbunch.feature.trips.navigation.TripDetailTabs
import com.capybanana.tripbunch.feature.trips.navigation.TripFormDestination
import com.capybanana.tripbunch.feature.trips.navigation.TripListDestination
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
private fun NavHostController.resetToHome() = navigate(TripListDestination) { popUpTo<MainGraph>() }

internal fun NavGraphBuilder.appGraph(navController: NavHostController, c: AppContainer) {
    authGraph(navController, c.authDeps, onAuthenticated = { token ->
        navController.navigate(MainGraph) { popUpTo(navController.graph.id) { inclusive = true } }
        token?.let { navController.navigate(JoinTripDestination(it)) }
    })

    navigation<MainGraph>(startDestination = TripListDestination) {
        tripsGraph(
            navController = navController,
            deps = c.tripsDeps,
            itineraryTab = { tripId ->
                ItineraryTab(tripId, c.itineraryDeps, navController, onEditTripDates = { navController.navigate(TripFormDestination(it)) })
            },
            expenseTab = { tripId ->
                ExpenseTab(tripId, c.expenseDeps, navController, onOpenSyncStatus = { navController.navigate(SyncStatusDestination(it)) })
            },
            prepTab = { tripId -> PrepTab(tripId, c.prepDeps) },
            membersTab = { tripId, onInvite ->
                MembersTab(
                    tripId = tripId,
                    deps = c.membersDeps,
                    onOpenBalance = { trip, member -> navController.navigate(BalanceBreakdownDestination(trip, member)) },
                    onInvite = onInvite,
                )
            },
            onOpenJoinScan = { navController.navigate(JoinScanDestination) },
            onOpenJoinLink = { navController.navigate(JoinLinkDestination) },
            onUpgradeAccount = { navController.navigate(SignInDestination(upgrade = true)) },
            onOpenHistory = { navController.navigate(HistoryDestination(it)) },
            onOpenSyncStatus = { navController.navigate(SyncStatusDestination(it)) },
            onOpenChat = { navController.navigate(ChatDestination(it)) },
        )
        // SCR-019 over SCR-028: its results land on the trip detail entry below it (TripDetailResults).
        fun closeChat(key: String, value: Any) {
            navController.previousBackStackEntry?.savedStateHandle?.set(key, value)
            navController.popBackStack()
        }
        chatGraph(
            navController = navController,
            deps = c.chatDeps,
            onClosedByOwner = { closeChat(TripDetailResults.CHAT_CLOSED, true) },
            onOpenMembers = { closeChat(TripDetailResults.SELECT_TAB, TripDetailTabs.MEMBERS) },
            onOpenSyncStatus = { navController.navigate(SyncStatusDestination(it)) },
        )
        itineraryGraph(navController, c.itineraryDeps, onEditTripDates = { navController.navigate(TripFormDestination(it, editDates = true)) })
        expenseGraph(navController, c.expenseDeps)
        membersGraph(
            navController = navController,
            deps = c.membersDeps,
            onJoined = { tripId ->
                navController.resetToHome()
                navController.navigate(TripDetailDestination(tripId))
            },
            onGoHome = { navController.resetToHome() },
        )
        historyGraph(
            navController = navController,
            deps = c.historyDeps,
            onOpenExpense = { trip, expense -> navController.navigate(ExpenseDetailDestination(trip, expense)) },
            onOpenPlace = { trip, place -> navController.navigate(PlaceDetailDestination(trip, place)) },
            onOpenMembers = { navController.navigate(TripDetailDestination(it, TripDetailTabs.MEMBERS)) },
            onOpenSettlements = { navController.navigate(TripDetailDestination(it, TripDetailTabs.EXPENSE)) },
        )
        statsGraph(c.statsDeps, onOpenTripStats = { navController.navigate(ExpenseStatsDestination(it)) })
        settingsGraph(
            navController = navController,
            deps = c.settingsDeps,
            onUpgradeAccount = { navController.navigate(SignInDestination(upgrade = true)) },
            onSignedOut = { navController.navigate(SignInDestination()) { popUpTo(navController.graph.id) { inclusive = true } } },
            onLanguageChanged = { tag -> AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag)) },
        )
        syncGraph(navController, c.syncDeps, onEditRejected = { tripId, entity, entityId ->
            when (entity) {
                SyncEntity.EXPENSE -> navController.navigate(ExpenseFormDestination(tripId, expenseId = entityId))
                SyncEntity.PLACE -> navController.navigate(PlaceFormDestination(tripId, placeId = entityId))
                // Votes and favourites have no form: SCR-025 only offers "Huỷ" for them; a chat message is resent there.
                SyncEntity.PLACE_VOTE, SyncEntity.TRIP_FAVORITE, SyncEntity.CHAT_MESSAGE, SyncEntity.PREP_ITEM -> Unit
            }
        })
    }
}
