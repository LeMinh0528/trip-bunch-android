package com.capybanana.tripbunch.app.di.feature

import com.capybanana.tripbunch.app.di.AppData
import com.capybanana.tripbunch.core.sync.syncRepository
import com.capybanana.tripbunch.feature.trips.navigation.TripsDeps
import com.capybanana.tripbunch.itinerary.data.itineraryRepository
import com.capybanana.tripbunch.itinerary.domain.PreviewDateChangeUseCase
import com.capybanana.tripbunch.itinerary.domain.UpdateTripUseCase
import com.capybanana.tripbunch.trip.domain.ArchiveTripUseCase
import com.capybanana.tripbunch.trip.domain.CreateTripUseCase
import com.capybanana.tripbunch.trip.domain.DeleteTripUseCase
import com.capybanana.tripbunch.trip.domain.LeaveTripUseCase
import com.capybanana.tripbunch.trip.domain.ObserveTripListUseCase
import com.capybanana.tripbunch.trip.domain.ReopenTripUseCase
import com.capybanana.tripbunch.trip.domain.SetTripChatUseCase
import com.capybanana.tripbunch.trip.domain.SetTripFavoriteUseCase
import com.capybanana.tripbunch.trip.domain.StartTripUseCase
import com.capybanana.tripbunch.trip.domain.TransferOwnerUseCase
import com.capybanana.tripbunch.trip.domain.UnarchiveTripUseCase
import com.capybanana.tripbunch.trip.domain.UpdateFxRateUseCase
import com.capybanana.tripbunch.user.data.userRepository

/** TripsDeps for :feature:trips:ui, built from the shared [AppData]. */
internal fun tripsDeps(data: AppData): TripsDeps = with(data) {
    TripsDeps(
        tripRepository = tripRepository,
        memberRepository = memberRepository,
        userRepository = userRepository,
        syncRepository = syncRepository,
        observeTripList = ObserveTripListUseCase(tripRepository, clock),
        createTrip = CreateTripUseCase(tripRepository),
        updateTrip = UpdateTripUseCase(tripRepository),
        previewDateChange = PreviewDateChangeUseCase(itineraryRepository),
        deleteTrip = DeleteTripUseCase(tripRepository),
        setFavorite = SetTripFavoriteUseCase(tripRepository),
        startTrip = StartTripUseCase(tripRepository),
        endTrip = endTrip,
        reopenTrip = ReopenTripUseCase(tripRepository),
        archiveTrip = ArchiveTripUseCase(tripRepository),
        unarchiveTrip = UnarchiveTripUseCase(tripRepository),
        leaveTrip = LeaveTripUseCase(tripRepository),
        transferOwner = TransferOwnerUseCase(tripRepository),
        updateFxRate = UpdateFxRateUseCase(tripRepository),
        setTripChat = SetTripChatUseCase(tripRepository),
        observeTripMoney = observeTripMoney,
        observeUnreadChat = chatRepository::observeHasUnread,
        connectivity = connectivity,
        clock = clock,
    )
}
