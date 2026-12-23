package com.capybanana.tripbunch.feature.trips.list

import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.trip.domain.model.TripStatusLabel
import kotlinx.datetime.LocalDate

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
    /** Phase sections, without the trips shown in [favorites]. */
    val ongoing: List<TripListItem> = emptyList(),
    val upcoming: List<TripListItem> = emptyList(),
    val past: List<TripListItem> = emptyList(),
    /** Non-archived favourites, most recently favourited first (pinned "Yêu thích" section). */
    val favorites: List<TripListItem> = emptyList(),
    /** Archive row at the end of the list → Archive screen (SCR-003a), newest archived first. */
    val archived: List<TripListItem> = emptyList(),
) {
    /** No non-archived trip: create / join empty state (+ the archive row if any), no FAB (SCR-003). */
    val hasNoTrips: Boolean get() = favorites.isEmpty() && ongoing.isEmpty() && upcoming.isEmpty() && past.isEmpty()
    val showFab: Boolean get() = !isLoading && !hasNoTrips
}

internal sealed interface TripListIntent {
    data class OpenTrip(val tripId: TripId) : TripListIntent
    data class ToggleFavorite(val trip: Trip) : TripListIntent
    data class UndoUnfavorite(val tripId: TripId) : TripListIntent
    data object CreateTrip : TripListIntent
    data object JoinByScan : TripListIntent
    data object JoinByLink : TripListIntent
    data object OpenCalendar : TripListIntent
    data object OpenArchive : TripListIntent
    data object UpgradeAccount : TripListIntent
}

internal sealed interface TripListUiEffect {
    data class OpenTrip(val tripId: TripId) : TripListUiEffect
    data object OpenCreate : TripListUiEffect
    data object OpenJoinScan : TripListUiEffect
    data object OpenJoinLink : TripListUiEffect
    data object OpenCalendar : TripListUiEffect
    data object OpenArchive : TripListUiEffect
    data object OpenUpgrade : TripListUiEffect
    data class Unfavorited(val tripId: TripId) : TripListUiEffect
}
