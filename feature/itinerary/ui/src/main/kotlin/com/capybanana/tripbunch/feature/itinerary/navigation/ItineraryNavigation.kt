package com.capybanana.tripbunch.feature.itinerary.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.feature.itinerary.itinerary.ItineraryRoute
import com.capybanana.tripbunch.feature.itinerary.itinerary.ItineraryViewModel
import com.capybanana.tripbunch.feature.itinerary.placedetail.PlaceDetailViewModel
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormViewModel
import com.capybanana.tripbunch.feature.itinerary.wishlist.WishlistViewModel
import com.capybanana.tripbunch.itinerary.domain.AddTripDayUseCase
import com.capybanana.tripbunch.itinerary.domain.CreatePlaceUseCase
import com.capybanana.tripbunch.itinerary.domain.DeletePlaceUseCase
import com.capybanana.tripbunch.itinerary.domain.ItineraryRepository
import com.capybanana.tripbunch.itinerary.domain.MovePlacesUseCase
import com.capybanana.tripbunch.itinerary.domain.ObserveItineraryUseCase
import com.capybanana.tripbunch.itinerary.domain.ObserveWishlistUseCase
import com.capybanana.tripbunch.itinerary.domain.TogglePlaceVoteUseCase
import com.capybanana.tripbunch.itinerary.domain.UpdatePlaceUseCase
import com.capybanana.tripbunch.itinerary.domain.UpdateTripDayUseCase
import com.capybanana.tripbunch.trip.domain.MemberRepository
import com.capybanana.tripbunch.trip.domain.TripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock
import kotlinx.serialization.Serializable
import com.capybanana.tripbunch.feature.itinerary.placedetail.PlaceDetailRoute as PlaceDetailEntry
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormRoute as PlaceFormEntry
import com.capybanana.tripbunch.feature.itinerary.wishlist.WishlistRoute as WishlistEntry

/** SCR-006. */
@Serializable
data class PlaceDetailRoute(val tripId: String, val placeId: String)

/** SCR-007: add to a day (optionally at [startMinute]), add to the Wishlist ([dayId] null), or edit [placeId]. */
@Serializable
data class PlaceFormRoute(
    val tripId: String,
    val dayId: String? = null,
    val startMinute: Int? = null,
    val placeId: String? = null,
    val budgetItem: Boolean = false,
)

/** SCR-029. */
@Serializable
data class WishlistRoute(val tripId: String)

/** Everything the itinerary screens need, built by hand in :app (ADR-014 §2.4). */
class ItineraryDeps(
    val tripRepository: TripRepository,
    val memberRepository: MemberRepository,
    val itineraryRepository: ItineraryRepository,
    val observeItinerary: ObserveItineraryUseCase,
    val observeWishlist: ObserveWishlistUseCase,
    val createPlace: CreatePlaceUseCase,
    val updatePlace: UpdatePlaceUseCase,
    val deletePlace: DeletePlaceUseCase,
    val toggleVote: TogglePlaceVoteUseCase,
    val movePlaces: MovePlacesUseCase,
    val addTripDay: AddTripDayUseCase,
    val updateTripDay: UpdateTripDayUseCase,
    val connectivity: Flow<Boolean>,
    val clock: Clock,
)

/** [onEditTripDates]: SCR-004 with its date sheet open ("Đặt ngày đi" in the day picker of a trip without dates). */
fun NavGraphBuilder.itineraryGraph(navController: NavController, deps: ItineraryDeps, onEditTripDates: (tripId: String) -> Unit) {
    composable<PlaceDetailRoute> { entry ->
        val route = entry.toRoute<PlaceDetailRoute>()
        PlaceDetailEntry(
            viewModel = viewModel(key = route.placeId) { PlaceDetailViewModel(TripId(route.tripId), PlaceId(route.placeId), deps) },
            onBack = { navController.popBackStack() },
            onEdit = { navController.navigate(PlaceFormRoute(route.tripId, placeId = route.placeId)) },
            onEditTripDates = { onEditTripDates(route.tripId) },
        )
    }
    composable<PlaceFormRoute> { entry ->
        val route = entry.toRoute<PlaceFormRoute>()
        PlaceFormEntry(
            viewModel = viewModel {
                PlaceFormViewModel(
                    tripId = TripId(route.tripId),
                    dayId = route.dayId?.let(::DayId),
                    startMinute = route.startMinute,
                    placeId = route.placeId?.let(::PlaceId),
                    budgetItem = route.budgetItem,
                    deps = deps,
                )
            },
            onClose = { navController.popBackStack() },
        )
    }
    composable<WishlistRoute> { entry ->
        val route = entry.toRoute<WishlistRoute>()
        WishlistEntry(
            viewModel = viewModel { WishlistViewModel(TripId(route.tripId), deps) },
            onBack = { navController.popBackStack() },
            onOpenPlace = { navController.navigate(PlaceDetailRoute(route.tripId, it.value)) },
            onAdd = { navController.navigate(PlaceFormRoute(route.tripId)) },
            onEditTripDates = { onEditTripDates(route.tripId) },
        )
    }
}

/** Content of the "Lịch trình" tab inside SCR-028 (renders its own FAB). */
@Composable
fun ItineraryTab(tripId: String, deps: ItineraryDeps, navController: NavController, onEditTripDates: (tripId: String) -> Unit) {
    ItineraryRoute(
        viewModel = viewModel(key = "itinerary-$tripId") { ItineraryViewModel(TripId(tripId), deps) },
        onOpenPlace = { navController.navigate(PlaceDetailRoute(tripId, it.value)) },
        onAddPlace = { dayId, startMinute, budgetItem ->
            navController.navigate(PlaceFormRoute(tripId, dayId?.value, startMinute, budgetItem = budgetItem))
        },
        onEditPlace = { navController.navigate(PlaceFormRoute(tripId, placeId = it.value)) },
        onOpenWishlist = { navController.navigate(WishlistRoute(tripId)) },
        onEditTripDates = { onEditTripDates(tripId) },
    )
}
