package com.capybanana.tripbunch.feature.itinerary.map

import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.TripDay

/** Chip row of SCR-038. */
internal sealed interface MapFilter {
    data object All : MapFilter

    /** [index] into [TripMapUiState.days]. */
    data class Day(val index: Int) : MapFilter
    data object Wishlist : MapFilter
}

/**
 * One place of the map. [dayIndex] into the days (null = Wishlist); [number] = its badge on the hour axis (timed day
 * places only, same numbering as SCR-005).
 */
internal data class MapPin(val place: Place, val dayIndex: Int?, val number: Int?)

internal data class TripMapUiState(
    val isLoading: Boolean = true,
    val tripTitle: String = "",
    val days: List<TripDay> = emptyList(),
    /** Every place with a location, day places (by day, then hour-axis order) then the Wishlist. */
    val pins: List<MapPin> = emptyList(),
    /** `kind = place` without a location ("N điểm chưa có vị trí"). */
    val unlocated: List<MapPin> = emptyList(),
    /** Places the user may edit, so may drop a pin on (ItineraryPermissions.canEdit). */
    val editable: Set<PlaceId> = emptySet(),
    val filter: MapFilter = MapFilter.All,
    val selected: PlaceId? = null,
    val showUnlocated: Boolean = false,
) {
    val visible: List<MapPin> get() = pins.filter { it.matches(filter) }
    val selectedPin: MapPin? get() = visible.firstOrNull { it.place.id == selected }
}

internal fun MapPin.matches(filter: MapFilter): Boolean = when (filter) {
    MapFilter.All -> true
    is MapFilter.Day -> dayIndex == filter.index
    MapFilter.Wishlist -> dayIndex == null
}

internal sealed interface TripMapIntent {
    data class SelectFilter(val filter: MapFilter) : TripMapIntent

    /** Pin or card tapped; null = tap on the map clears the selection. */
    data class SelectPin(val placeId: PlaceId?) : TripMapIntent
    data object ShowUnlocated : TripMapIntent
    data object HideUnlocated : TripMapIntent
    data class OpenPlace(val placeId: PlaceId) : TripMapIntent
    data class DropPin(val place: Place) : TripMapIntent
    data object Back : TripMapIntent
}

internal sealed interface TripMapUiEffect {
    data class OpenPlace(val placeId: PlaceId) : TripMapUiEffect
    data class DropPin(val place: Place) : TripMapUiEffect
    data object Back : TripMapUiEffect
}
