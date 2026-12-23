package com.capybanana.tripbunch.feature.itinerary.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import com.capybanana.tripbunch.core.model.DayId
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.capybanana.tripbunch.feature.itinerary.itinerary.ItineraryRoute
import com.capybanana.tripbunch.feature.itinerary.placedetail.PlaceDetailRoute
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormRoute
import com.capybanana.tripbunch.feature.itinerary.wishlist.WishlistRoute
import com.capybanana.tripbunch.itinerary.domain.AddTripDayUseCase
import com.capybanana.tripbunch.itinerary.domain.CreatePlaceUseCase
import com.capybanana.tripbunch.itinerary.domain.DeletePlaceUseCase
import com.capybanana.tripbunch.itinerary.domain.ItineraryRepository
import com.capybanana.tripbunch.itinerary.domain.MovePlacesUseCase
import com.capybanana.tripbunch.itinerary.domain.ObserveItineraryUseCase
import com.capybanana.tripbunch.itinerary.domain.ObserveWishlistUseCase
import com.capybanana.tripbunch.itinerary.domain.TogglePlaceVoteUseCase
import com.capybanana.tripbunch.itinerary.domain.UpdatePlaceUseCase
import com.capybanana.tripbunch.trip.domain.ObserveTripMembersUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** SCR-006. */
@Serializable
data class PlaceDetailDestination(val tripId: String, val placeId: String)

/** SCR-007: add to a day (optionally at [startMinute]), add to the Wishlist ([dayId] null), or edit [placeId]. */
@Serializable
data class PlaceFormDestination(
    val tripId: String,
    val dayId: String? = null,
    val startMinute: Int? = null,
    val placeId: String? = null,
    val budgetItem: Boolean = false,
)

/** SCR-029; with [dayId] (+ [startMinute]) from an empty timeline slot: pick one item for that day / time. */
@Serializable
data class WishlistDestination(val tripId: String, val dayId: String? = null, val startMinute: Int? = null)

/** Everything the itinerary screens need, built by hand in :app (ADR-014 §2.4). Routes pick what each ViewModel uses. */
class ItineraryDeps(
    val itineraryRepository: ItineraryRepository,
    val observeTripMembers: ObserveTripMembersUseCase,
    val observeItinerary: ObserveItineraryUseCase,
    val observeWishlist: ObserveWishlistUseCase,
    val createPlace: CreatePlaceUseCase,
    val updatePlace: UpdatePlaceUseCase,
    val deletePlace: DeletePlaceUseCase,
    val toggleVote: TogglePlaceVoteUseCase,
    val movePlaces: MovePlacesUseCase,
    val addTripDay: AddTripDayUseCase,
    val connectivity: Flow<Boolean>,
)

/** [onEditTripDates]: SCR-004 with its date sheet open ("Đặt ngày đi" in the day picker of a trip without dates). */
fun NavGraphBuilder.itineraryGraph(navController: NavController, deps: ItineraryDeps, onEditTripDates: (tripId: String) -> Unit) {
    composable<PlaceDetailDestination> { entry ->
        val destination = entry.toRoute<PlaceDetailDestination>()
        PlaceDetailRoute(
            destination = destination,
            deps = deps,
            onBack = { navController.popBackStack() },
            onEdit = { navController.navigate(PlaceFormDestination(destination.tripId, placeId = destination.placeId)) },
            onEditTripDates = { onEditTripDates(destination.tripId) },
            onViewDay = { navController.showItineraryDay(it) },
        )
    }
    composable<PlaceFormDestination> { entry ->
        PlaceFormRoute(destination = entry.toRoute(), deps = deps, onClose = { navController.popBackStack() })
    }
    composable<WishlistDestination> { entry ->
        val destination = entry.toRoute<WishlistDestination>()
        WishlistRoute(
            destination = destination,
            deps = deps,
            onBack = { navController.popBackStack() },
            onOpenPlace = { navController.navigate(PlaceDetailDestination(destination.tripId, it.value)) },
            onAdd = { navController.navigate(PlaceFormDestination(destination.tripId)) },
            onEditTripDates = { onEditTripDates(destination.tripId) },
            onViewDay = { navController.showItineraryDay(it) },
        )
    }
}

/** Key on the SCR-028 entry: the day "Xem" asks the itinerary tab to show. */
private const val SHOW_DAY = "itinerary_show_day"

/** "Xem" after moving items into a day: back to the trip's itinerary tab, on that day in "Theo ngày". */
private fun NavController.showItineraryDay(dayId: DayId) {
    while (currentDestination?.run { hasRoute<PlaceDetailDestination>() || hasRoute<WishlistDestination>() } == true && popBackStack()) Unit
    currentBackStackEntry?.savedStateHandle?.set(SHOW_DAY, dayId.value)
}

/** Content of the "Lịch trình" tab inside SCR-028 (renders its own FAB). */
@Composable
fun ItineraryTab(tripId: String, deps: ItineraryDeps, navController: NavController, onEditTripDates: (tripId: String) -> Unit) {
    // The tab lives in the SCR-028 entry; [showItineraryDay] leaves the day to show on it.
    val results = (LocalViewModelStoreOwner.current as? NavBackStackEntry)?.savedStateHandle
    ItineraryRoute(
        tripId = tripId,
        deps = deps,
        shownDay = results?.getStateFlow<String?>(SHOW_DAY, null),
        onDayShown = { results?.set(SHOW_DAY, null) },
        onOpenPlace = { navController.navigate(PlaceDetailDestination(tripId, it.value)) },
        onAddPlace = { dayId, startMinute, budgetItem ->
            navController.navigate(PlaceFormDestination(tripId, dayId?.value, startMinute, budgetItem = budgetItem))
        },
        onEditPlace = { navController.navigate(PlaceFormDestination(tripId, placeId = it.value)) },
        onOpenWishlist = { dayId, startMinute -> navController.navigate(WishlistDestination(tripId, dayId?.value, startMinute)) },
        onEditTripDates = { onEditTripDates(tripId) },
    )
}
