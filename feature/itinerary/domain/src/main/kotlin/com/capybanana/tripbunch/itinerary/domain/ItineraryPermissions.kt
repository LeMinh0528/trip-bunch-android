package com.capybanana.tripbunch.itinerary.domain

import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.trip.domain.model.Trip

/** BR-MAP-01 + lock state (Domain Requirements §2.2). Server re-checks every write. */
data class ItineraryPermissions(
    /** Owner adds / schedules / moves day items. */
    val canEditItinerary: Boolean,
    /** Settling trips keep notes editable only. */
    val canEditNotesOnly: Boolean,
    /** Anyone active adds to the wishlist while not locked. */
    val canAddToWishlist: Boolean,
    val canVote: Boolean,
) {
    fun canEdit(place: Place, trip: Trip): Boolean = when {
        place.isInWishlist -> canAddToWishlist && (trip.isOwner || place.createdBy == trip.myMemberId)
        else -> canEditItinerary
    }

    companion object {
        fun of(trip: Trip): ItineraryPermissions {
            val lock = trip.lockState
            val open = !lock.itineraryLocked && trip.status != TripStatus.SETTLING
            return ItineraryPermissions(
                canEditItinerary = trip.isOwner && open,
                canEditNotesOnly = trip.isOwner && lock.itineraryNotesOnly,
                canAddToWishlist = open,
                canVote = open,
            )
        }
    }
}
