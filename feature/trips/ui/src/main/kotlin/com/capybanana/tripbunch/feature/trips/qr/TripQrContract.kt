package com.capybanana.tripbunch.feature.trips.qr

import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.datetime.LocalDate

internal data class TripQrUiState(
    val trip: Trip? = null,
    val today: LocalDate? = null,
    val joinUrl: String? = null,
    /** No cached link and no network: nothing to encode (inv_need_network). */
    val linkUnavailable: Boolean = false,
)

internal sealed interface TripQrIntent {
    data object Share : TripQrIntent
    data object Close : TripQrIntent
}

internal sealed interface TripQrUiEffect {
    data class Share(val tripTitle: String, val url: String) : TripQrUiEffect
    data object Close : TripQrUiEffect
}
