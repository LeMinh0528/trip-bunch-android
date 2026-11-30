package com.capybanana.tripbunch.itinerary.domain

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.TripRules
import com.capybanana.tripbunch.trip.domain.model.DateChangeImpact
import com.capybanana.tripbunch.trip.domain.model.TripDraft
import kotlinx.datetime.LocalDate

/**
 * SCR-004 edit: saves the trip. The server moves places off days the new dates dropped (FR-MAP-01) and returns them
 * (`moved_to_wishlist`); the result is their names. Lives in the itinerary domain because it touches both.
 */
class UpdateTripUseCase(private val trips: TripRepository) {
    suspend operator fun invoke(tripId: TripId, draft: TripDraft): List<String> {
        if (TripRules.validate(draft).isNotEmpty()) throw AppException(ErrorCode.VALIDATION_FAILED)
        return trips.updateTrip(tripId, draft.copy(title = draft.title.trim()))
    }
}

/** SCR-004, before saving new dates: how many days / places the change would drop. */
class PreviewDateChangeUseCase(private val itinerary: ItineraryRepository) {
    suspend operator fun invoke(tripId: TripId, start: LocalDate?, end: LocalDate?): DateChangeImpact =
        itinerary.previewDateChange(tripId, start, end)
}
