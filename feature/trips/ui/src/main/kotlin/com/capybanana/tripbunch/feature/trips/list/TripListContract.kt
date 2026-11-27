package com.capybanana.tripbunch.feature.trips.list

import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.trip.domain.model.TripStatusLabel
import kotlinx.datetime.LocalDate

internal enum class TripListSegment { ALL, FAVORITES, ARCHIVED }

/** A trip plus what the card needs that depends on "today" in the trip time zone. */
internal data class TripListItem(
    val trip: Trip,
    val today: LocalDate,
    val status: TripStatusLabel,
) {
    /** Member id to name for the card's avatar stack (`member_preview`, ≤ 3; "+n" from `member_count`). */
    val people: List<Pair<String, String>> get() = trip.memberPreview.map { it.memberId.value to it.displayName }
    val placeholders: Set<String> get() = trip.memberPreview.filter { it.isPlaceholder }.mapTo(HashSet()) { it.memberId.value }
}

internal data class TripListUiState(
    val isLoading: Boolean = true,
    val isGuest: Boolean = false,
    val segment: TripListSegment = TripListSegment.ALL,
    val ongoing: List<TripListItem> = emptyList(),
    val upcoming: List<TripListItem> = emptyList(),
    val past: List<TripListItem> = emptyList(),
    val favorites: List<TripListItem> = emptyList(),
    val archived: List<TripListItem> = emptyList(),
    val isMenuOpen: Boolean = false,
) {
    /** No trip at all: the "Tất cả" tab shows the create / join empty state and no FAB. */
    val hasNoTrips: Boolean get() = ongoing.isEmpty() && upcoming.isEmpty() && past.isEmpty() && archived.isEmpty()
    val showFab: Boolean get() = !isLoading && !(segment == TripListSegment.ALL && hasNoTrips)
}

internal sealed interface TripListIntent {
    data class SelectSegment(val segment: TripListSegment) : TripListIntent
    data class OpenTrip(val tripId: TripId) : TripListIntent
    data class ToggleFavorite(val trip: Trip) : TripListIntent
    data class UndoUnfavorite(val tripId: TripId) : TripListIntent
    data object OpenMenu : TripListIntent
    data object CloseMenu : TripListIntent
    data object CreateTrip : TripListIntent
    data object JoinByScan : TripListIntent
    data object JoinByLink : TripListIntent
    data object OpenCalendar : TripListIntent
    data object UpgradeAccount : TripListIntent
}

internal sealed interface TripListEffect {
    data class OpenTrip(val tripId: TripId) : TripListEffect
    data object OpenCreate : TripListEffect
    data object OpenJoinScan : TripListEffect
    data object OpenJoinLink : TripListEffect
    data object OpenCalendar : TripListEffect
    data object OpenUpgrade : TripListEffect
    data class Unfavorited(val tripId: TripId) : TripListEffect
}
