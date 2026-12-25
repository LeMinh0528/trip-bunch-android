package com.capybanana.tripbunch.app.di.feature

import com.capybanana.tripbunch.app.di.AppData
import com.capybanana.tripbunch.feature.itinerary.navigation.ItineraryDeps
import com.capybanana.tripbunch.itinerary.data.itineraryRepository
import com.capybanana.tripbunch.itinerary.domain.AddTripDayUseCase
import com.capybanana.tripbunch.itinerary.domain.CreatePlaceUseCase
import com.capybanana.tripbunch.itinerary.domain.DeletePlaceUseCase
import com.capybanana.tripbunch.itinerary.domain.MovePlacesUseCase
import com.capybanana.tripbunch.itinerary.domain.ObserveItineraryUseCase
import com.capybanana.tripbunch.itinerary.domain.ObserveWishlistUseCase
import com.capybanana.tripbunch.itinerary.domain.SetPlaceLocationUseCase
import com.capybanana.tripbunch.itinerary.domain.TogglePlaceVoteUseCase
import com.capybanana.tripbunch.itinerary.domain.UpdatePlaceUseCase

/** ItineraryDeps for :feature:itinerary:ui, built from the shared [AppData]. */
internal fun itineraryDeps(data: AppData): ItineraryDeps = with(data) {
    ItineraryDeps(
        itineraryRepository = itineraryRepository,
        observeTripMembers = observeTripMembers,
        observeItinerary = ObserveItineraryUseCase(itineraryRepository, tripRepository, memberRepository, clock),
        observeWishlist = ObserveWishlistUseCase(itineraryRepository, tripRepository),
        createPlace = CreatePlaceUseCase(itineraryRepository),
        updatePlace = UpdatePlaceUseCase(itineraryRepository),
        deletePlace = DeletePlaceUseCase(itineraryRepository),
        setPlaceLocation = SetPlaceLocationUseCase(itineraryRepository),
        toggleVote = TogglePlaceVoteUseCase(itineraryRepository),
        movePlaces = MovePlacesUseCase(itineraryRepository),
        addTripDay = AddTripDayUseCase(itineraryRepository),
        connectivity = connectivity,
    )
}
