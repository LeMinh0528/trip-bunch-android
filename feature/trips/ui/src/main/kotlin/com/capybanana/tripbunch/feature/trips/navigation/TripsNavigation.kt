package com.capybanana.tripbunch.feature.trips.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.sync.SyncRepository
import com.capybanana.tripbunch.settlement.domain.ObserveTripMoneyUseCase
import com.capybanana.tripbunch.trip.domain.ArchiveTripUseCase
import com.capybanana.tripbunch.trip.domain.CreateTripUseCase
import com.capybanana.tripbunch.trip.domain.DeleteTripUseCase
import com.capybanana.tripbunch.trip.domain.EndTripUseCase
import com.capybanana.tripbunch.trip.domain.LeaveTripUseCase
import com.capybanana.tripbunch.trip.domain.MemberRepository
import com.capybanana.tripbunch.trip.domain.ObserveTripListUseCase
import com.capybanana.tripbunch.trip.domain.ReopenTripUseCase
import com.capybanana.tripbunch.trip.domain.SetTripChatUseCase
import com.capybanana.tripbunch.trip.domain.SetTripFavoriteUseCase
import com.capybanana.tripbunch.trip.domain.StartTripUseCase
import com.capybanana.tripbunch.trip.domain.TransferOwnerUseCase
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.UnarchiveTripUseCase
import com.capybanana.tripbunch.trip.domain.UpdateFxRateUseCase
import com.capybanana.tripbunch.itinerary.domain.PreviewDateChangeUseCase
import com.capybanana.tripbunch.itinerary.domain.UpdateTripUseCase
import com.capybanana.tripbunch.user.domain.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock
import kotlinx.serialization.Serializable
import com.capybanana.tripbunch.feature.trips.calendar.TripCalendarRoute
import com.capybanana.tripbunch.feature.trips.detail.TripDetailRoute
import com.capybanana.tripbunch.feature.trips.form.TripFormRoute
import com.capybanana.tripbunch.feature.trips.list.TripArchiveRoute
import com.capybanana.tripbunch.feature.trips.list.TripListRoute
import com.capybanana.tripbunch.feature.trips.qr.TripQrRoute
import com.capybanana.tripbunch.feature.trips.settings.TripSettingsRoute

@Serializable data object TripListDestination

@Serializable data object TripCalendarDestination

/** SCR-003a Đã lưu trữ (child of the list). */
@Serializable data object TripArchiveDestination

/** [editDates]: open the date sheet right away ("Đặt ngày đi" from the day picker). */
@Serializable data class TripFormDestination(val tripId: String? = null, val editDates: Boolean = false)

@Serializable data class TripDetailDestination(val tripId: String, val tab: Int = TripDetailTabs.ITINERARY, val justCreated: Boolean = false)

@Serializable data class TripSettingsDestination(val tripId: String)

@Serializable data class TripQrDestination(val tripId: String)

/** Keys SCR-019 sets on the SCR-028 back stack entry as it closes (wired in :app). */
object TripDetailResults {
    /** true: chat was shut by the Owner while open → snackbar `cht_closed`. */
    const val CHAT_CLOSED = "chat_closed"

    /** A [TripDetailTabs] value to switch to (header member block → Members tab). */
    const val SELECT_TAB = "select_tab"
}

/** Keys other screens set on the SCR-003 back stack entry before returning to it. */
object TripListResults {
    /** Title of a trip I was removed from (or that was deleted) while it was open → snackbar `trd_removed`. */
    const val REMOVED_FROM_TRIP = "removed_from_trip"
}

/** Tab order of SCR-028: Lịch trình · Chuẩn bị · Chi phí · Thành viên (Chuẩn bị 2nd since 2026-12-25). */
object TripDetailTabs {
    const val ITINERARY = 0
    const val PREP = 1
    const val EXPENSE = 2
    const val MEMBERS = 3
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
    val previewDateChange: PreviewDateChangeUseCase,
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
    val setTripChat: SetTripChatUseCase,
    val observeTripMoney: ObserveTripMoneyUseCase,
    /** Chat red dot of a trip (chat feature, wired in :app). */
    val observeUnreadChat: (TripId) -> Flow<Boolean>,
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
    prepTab: @Composable (tripId: String) -> Unit,
    /** [onInvite] opens the trip detail's "Mời bạn bè" sheet. */
    membersTab: @Composable (tripId: String, onInvite: () -> Unit) -> Unit,
    onOpenJoinScan: () -> Unit,
    onOpenJoinLink: () -> Unit,
    onUpgradeAccount: () -> Unit,
    onOpenHistory: (tripId: String) -> Unit,
    onOpenSyncStatus: (tripId: String?) -> Unit,
    onOpenChat: (tripId: String) -> Unit,
) {
    composable<TripListDestination> { entry ->
        TripListRoute(
            deps = deps,
            onOpenTrip = { navController.navigate(TripDetailDestination(it.value)) },
            onCreateTrip = { navController.navigate(TripFormDestination()) },
            onJoinScan = onOpenJoinScan,
            onJoinLink = onOpenJoinLink,
            onOpenCalendar = { navController.navigate(TripCalendarDestination) },
            onOpenArchive = { navController.navigate(TripArchiveDestination) },
            onUpgradeAccount = onUpgradeAccount,
            results = entry.savedStateHandle,
        )
    }
    composable<TripCalendarDestination> {
        TripCalendarRoute(
            deps = deps,
            onOpenTrip = { navController.navigate(TripDetailDestination(it.value)) },
            onCreateTrip = { navController.navigate(TripFormDestination()) },
            onBack = { navController.popBackStack() },
        )
    }
    composable<TripArchiveDestination> {
        TripArchiveRoute(
            deps = deps,
            onOpenTrip = { navController.navigate(TripDetailDestination(it.value)) },
            // Targeted pop: the auto-back (archive emptied) must never pop the list if the user already left.
            onBack = { navController.popBackStack<TripArchiveDestination>(inclusive = true) },
        )
    }
    composable<TripFormDestination> { entry ->
        TripFormRoute(
            destination = entry.toRoute(),
            deps = deps,
            onCreated = { id ->
                navController.navigate(TripDetailDestination(id.value, justCreated = true)) {
                    popUpTo<TripFormDestination> { inclusive = true }
                }
            },
            onClose = { navController.popBackStack() },
        )
    }
    composable<TripDetailDestination> { entry ->
        val destination = entry.toRoute<TripDetailDestination>()
        TripDetailRoute(
            destination = destination,
            deps = deps,
            tabContent = { tab, onInvite ->
                when (tab) {
                    TripDetailTabs.ITINERARY -> itineraryTab(destination.tripId)
                    TripDetailTabs.PREP -> prepTab(destination.tripId)
                    TripDetailTabs.MEMBERS -> membersTab(destination.tripId, onInvite)
                    else -> expenseTab(destination.tripId)
                }
            },
            onBack = { navController.popBackStack() },
            onRemoved = { title ->
                if (navController.popBackStack<TripListDestination>(inclusive = false)) {
                    navController.currentBackStackEntry?.savedStateHandle?.set(TripListResults.REMOVED_FROM_TRIP, title)
                } else {
                    navController.popBackStack()
                }
            },
            onEdit = { navController.navigate(TripFormDestination(destination.tripId)) },
            onOpenHistory = { onOpenHistory(destination.tripId) },
            onOpenSettings = { navController.navigate(TripSettingsDestination(destination.tripId)) },
            onOpenSyncStatus = { onOpenSyncStatus(destination.tripId) },
            onOpenQr = { navController.navigate(TripQrDestination(destination.tripId)) },
            onOpenChat = { onOpenChat(destination.tripId) },
            results = entry.savedStateHandle,
        )
    }
    composable<TripSettingsDestination> { entry ->
        val destination = entry.toRoute<TripSettingsDestination>()
        TripSettingsRoute(
            destination = destination,
            deps = deps,
            onBack = { navController.popBackStack() },
            onEdit = { navController.navigate(TripFormDestination(destination.tripId)) },
            onTripGone = { navController.popBackStack<TripListDestination>(inclusive = false) },
            // "Xem số dư của bạn": back to the trip on its Chi phí tab, where the balance card opens SCR-014.
            onOpenMyBalance = {
                navController.navigate(TripDetailDestination(destination.tripId, TripDetailTabs.EXPENSE)) {
                    popUpTo<TripDetailDestination> { inclusive = true }
                }
            },
        )
    }
    composable<TripQrDestination> { entry ->
        TripQrRoute(destination = entry.toRoute(), deps = deps, onClose = { navController.popBackStack() })
    }
}

