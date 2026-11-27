package com.capybanana.tripbunch.feature.trips.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.sync.SyncRepository
import com.capybanana.tripbunch.feature.trips.calendar.TripCalendarViewModel
import com.capybanana.tripbunch.feature.trips.detail.TripDetailIntent
import com.capybanana.tripbunch.feature.trips.detail.TripDetailViewModel
import com.capybanana.tripbunch.feature.trips.form.TripFormViewModel
import com.capybanana.tripbunch.feature.trips.list.TripListViewModel
import com.capybanana.tripbunch.feature.trips.qr.TripQrViewModel
import com.capybanana.tripbunch.feature.trips.settings.TripSettingsViewModel
import com.capybanana.tripbunch.settlement.domain.ObserveTripMoneyUseCase
import com.capybanana.tripbunch.trip.domain.ArchiveTripUseCase
import com.capybanana.tripbunch.trip.domain.CreateTripUseCase
import com.capybanana.tripbunch.trip.domain.DeleteTripUseCase
import com.capybanana.tripbunch.trip.domain.EndTripUseCase
import com.capybanana.tripbunch.trip.domain.LeaveTripUseCase
import com.capybanana.tripbunch.trip.domain.MemberRepository
import com.capybanana.tripbunch.trip.domain.ObserveTripListUseCase
import com.capybanana.tripbunch.trip.domain.ReopenTripUseCase
import com.capybanana.tripbunch.trip.domain.SetTripFavoriteUseCase
import com.capybanana.tripbunch.trip.domain.StartTripUseCase
import com.capybanana.tripbunch.trip.domain.TransferOwnerUseCase
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.UnarchiveTripUseCase
import com.capybanana.tripbunch.trip.domain.UpdateFxRateUseCase
import com.capybanana.tripbunch.trip.domain.UpdateTripUseCase
import com.capybanana.tripbunch.trip.domain.model.DateChangeImpact
import com.capybanana.tripbunch.user.domain.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import java.util.Calendar
import com.capybanana.tripbunch.feature.trips.calendar.TripCalendarRoute as TripCalendarEntry
import com.capybanana.tripbunch.feature.trips.detail.TripDetailRoute as TripDetailEntry
import com.capybanana.tripbunch.feature.trips.form.TripFormRoute as TripFormEntry
import com.capybanana.tripbunch.feature.trips.list.TripListRoute as TripListEntry
import com.capybanana.tripbunch.feature.trips.qr.TripQrRoute as TripQrEntry
import com.capybanana.tripbunch.feature.trips.settings.TripSettingsRoute as TripSettingsEntry

@Serializable data object TripListRoute

@Serializable data object TripCalendarRoute

/** [editDates]: open the date sheet right away ("Đặt ngày đi" from the day picker). */
@Serializable data class TripFormRoute(val tripId: String? = null, val editDates: Boolean = false)

@Serializable data class TripDetailRoute(val tripId: String, val tab: Int = TripDetailTabs.ITINERARY, val justCreated: Boolean = false)

@Serializable data class TripSettingsRoute(val tripId: String)

@Serializable data class TripQrRoute(val tripId: String)

object TripDetailTabs {
    const val ITINERARY = 0
    const val EXPENSE = 1
    const val MEMBERS = 2
}

/** Everything the trips feature needs, built by hand in :app (ADR-014 §2.4). */
class TripsDeps(
    val tripRepository: TripRepository,
    val memberRepository: MemberRepository,
    val userRepository: UserRepository,
    val syncRepository: SyncRepository,
    val observeTripList: ObserveTripListUseCase,
    val createTrip: CreateTripUseCase,
    val updateTrip: UpdateTripUseCase,
    /** SCR-004: what new dates would drop from the itinerary, asked before saving (itinerary feature, wired in :app). */
    val previewDateChange: suspend (TripId, LocalDate?, LocalDate?) -> DateChangeImpact,
    val deleteTrip: DeleteTripUseCase,
    val setFavorite: SetTripFavoriteUseCase,
    val startTrip: StartTripUseCase,
    val endTrip: EndTripUseCase,
    val reopenTrip: ReopenTripUseCase,
    val archiveTrip: ArchiveTripUseCase,
    val unarchiveTrip: UnarchiveTripUseCase,
    val leaveTrip: LeaveTripUseCase,
    val transferOwner: TransferOwnerUseCase,
    val updateFxRate: UpdateFxRateUseCase,
    val observeTripMoney: ObserveTripMoneyUseCase,
    val connectivity: Flow<Boolean>,
    val clock: Clock,
)

/**
 * SCR-003, SCR-004, SCR-027, SCR-028 (+ invite / QR) and SCR-022. Trip detail hosts the three tab slots,
 * which other features provide (they draw their own FAB). Cross-feature targets are callbacks.
 */
fun NavGraphBuilder.tripsGraph(
    navController: NavController,
    deps: TripsDeps,
    itineraryTab: @Composable (tripId: String) -> Unit,
    expenseTab: @Composable (tripId: String) -> Unit,
    /** [onInvite] opens the trip detail's "Mời bạn bè" sheet. */
    membersTab: @Composable (tripId: String, onInvite: () -> Unit) -> Unit,
    onOpenJoinScan: () -> Unit,
    onOpenJoinLink: () -> Unit,
    onUpgradeAccount: () -> Unit,
    onOpenHistory: (tripId: String) -> Unit,
    onOpenSyncStatus: (tripId: String?) -> Unit,
) {
    composable<TripListRoute> {
        val vm = viewModel { TripListViewModel(deps.observeTripList, deps.userRepository, deps.setFavorite, deps.clock) }
        TripListEntry(
            viewModel = vm,
            onOpenTrip = { navController.navigate(TripDetailRoute(it.value)) },
            onCreateTrip = { navController.navigate(TripFormRoute()) },
            onJoinScan = onOpenJoinScan,
            onJoinLink = onOpenJoinLink,
            onOpenCalendar = { navController.navigate(TripCalendarRoute) },
            onUpgradeAccount = onUpgradeAccount,
        )
    }
    composable<TripCalendarRoute> {
        val vm = viewModel { TripCalendarViewModel(deps.tripRepository, deps.clock, deviceWeekStart()) }
        TripCalendarEntry(
            viewModel = vm,
            onOpenTrip = { navController.navigate(TripDetailRoute(it.value)) },
            onCreateTrip = { navController.navigate(TripFormRoute()) },
            onBack = { navController.popBackStack() },
        )
    }
    composable<TripFormRoute> { entry ->
        val route = entry.toRoute<TripFormRoute>()
        val vm = viewModel {
            TripFormViewModel(
                route.tripId?.let(::TripId), deps.tripRepository, deps.userRepository, deps.createTrip, deps.updateTrip,
                deps.previewDateChange, deps.connectivity, deps.clock, deviceWeekStart(), route.editDates,
            )
        }
        TripFormEntry(
            viewModel = vm,
            onCreated = { id ->
                navController.navigate(TripDetailRoute(id.value, justCreated = true)) {
                    popUpTo<TripFormRoute> { inclusive = true }
                }
            },
            onClose = { navController.popBackStack() },
        )
    }
    composable<TripDetailRoute> { entry ->
        val route = entry.toRoute<TripDetailRoute>()
        val vm = viewModel {
            TripDetailViewModel(
                TripId(route.tripId), route.tab, route.justCreated, deps.tripRepository, deps.memberRepository,
                deps.syncRepository, deps.setFavorite, deps.endTrip, deps.connectivity, deps.clock,
            )
        }
        TripDetailEntry(
            viewModel = vm,
            tabContent = { tab ->
                when (tab) {
                    TripDetailTabs.ITINERARY -> itineraryTab(route.tripId)
                    TripDetailTabs.MEMBERS -> membersTab(route.tripId) { vm.onIntent(TripDetailIntent.Share) }
                    else -> expenseTab(route.tripId)
                }
            },
            onBack = { navController.popBackStack() },
            onEdit = { navController.navigate(TripFormRoute(route.tripId)) },
            onOpenHistory = { onOpenHistory(route.tripId) },
            onOpenSettings = { navController.navigate(TripSettingsRoute(route.tripId)) },
            onOpenSyncStatus = { onOpenSyncStatus(route.tripId) },
            onOpenQr = { navController.navigate(TripQrRoute(route.tripId)) },
        )
    }
    composable<TripSettingsRoute> { entry ->
        val route = entry.toRoute<TripSettingsRoute>()
        val vm = viewModel { TripSettingsViewModel(TripId(route.tripId), deps) }
        TripSettingsEntry(
            viewModel = vm,
            onBack = { navController.popBackStack() },
            onEdit = { navController.navigate(TripFormRoute(route.tripId)) },
            onTripGone = { navController.popBackStack<TripListRoute>(inclusive = false) },
            // "Xem số dư của bạn": back to the trip on its Chi phí tab, where the balance card opens SCR-014.
            onOpenMyBalance = {
                navController.navigate(TripDetailRoute(route.tripId, TripDetailTabs.EXPENSE)) {
                    popUpTo<TripDetailRoute> { inclusive = true }
                }
            },
        )
    }
    composable<TripQrRoute> { entry ->
        val route = entry.toRoute<TripQrRoute>()
        val vm = viewModel { TripQrViewModel(TripId(route.tripId), deps.tripRepository, deps.memberRepository, deps.clock) }
        TripQrEntry(viewModel = vm, onClose = { navController.popBackStack() })
    }
}

/** First day of week from the device setting (CODING_RULES §6.1). */
private fun deviceWeekStart(): DayOfWeek {
    val day = Calendar.getInstance().firstDayOfWeek // SUNDAY = 1 … SATURDAY = 7
    return DayOfWeek(if (day == Calendar.SUNDAY) 7 else day - 1)
}
