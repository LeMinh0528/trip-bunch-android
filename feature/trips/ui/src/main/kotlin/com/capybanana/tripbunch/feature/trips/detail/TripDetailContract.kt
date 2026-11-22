package com.capybanana.tripbunch.feature.trips.detail

import androidx.annotation.StringRes
import com.capybanana.tripbunch.feature.trips.common.ErrorMessage
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.trip.domain.model.TripStatusLabel
import kotlinx.datetime.LocalDate

internal enum class TripLoadError { OFFLINE, NOT_FOUND }

internal data class TripDetailUiState(
    val isLoading: Boolean = true,
    val loadError: TripLoadError? = null,
    val trip: Trip? = null,
    val today: LocalDate? = null,
    val selectedTab: Int,
    val pendingSyncCount: Int = 0,
    val syncPaused: Boolean = false,
    val pendingJoinCount: Int = 0,
    val isOnline: Boolean = true,
    val joinUrl: String? = null,
    val isMenuOpen: Boolean = false,
    val showInvite: Boolean = false,
    val showCreatedDialog: Boolean = false,
    val showEndConfirm: Boolean = false,
    /** "Để sau" on the past-end prompt hides it until tomorrow (in memory). */
    val pastEndPostponedOn: LocalDate? = null,
    val isEnding: Boolean = false,
) {
    val statusLabel: TripStatusLabel? get() = trip?.let { t -> today?.let { t.statusLabel(it) } }

    /** FR-TRIP-06: Owner, ongoing, today > end date, not postponed today. */
    val showPastEndPrompt: Boolean
        get() {
            val t = trip ?: return false
            val d = today ?: return false
            return t.isOwner && t.isPastEndDate(d) && pastEndPostponedOn != d
        }
}

internal sealed interface TripDetailIntent {
    data class SelectTab(val tab: Int) : TripDetailIntent
    data object Back : TripDetailIntent
    data object ToggleFavorite : TripDetailIntent
    data object Share : TripDetailIntent
    data object Edit : TripDetailIntent
    data object OpenMenu : TripDetailIntent
    data object CloseMenu : TripDetailIntent
    data object OpenHistory : TripDetailIntent
    data object OpenSettings : TripDetailIntent
    data object OpenSyncStatus : TripDetailIntent
    data object DismissInvite : TripDetailIntent
    data object SendLink : TripDetailIntent
    data object ShowQr : TripDetailIntent
    data object CopyLink : TripDetailIntent
    data object DismissCreated : TripDetailIntent
    data object InviteFromCreated : TripDetailIntent
    data object EndTrip : TripDetailIntent
    data object ConfirmEnd : TripDetailIntent
    data object DismissEnd : TripDetailIntent
    data object PostponeEnd : TripDetailIntent
}

internal sealed interface TripDetailEffect {
    data object Back : TripDetailEffect
    data object OpenEdit : TripDetailEffect
    data object OpenHistory : TripDetailEffect
    data object OpenSettings : TripDetailEffect
    data object OpenSyncStatus : TripDetailEffect
    data object OpenQr : TripDetailEffect
    data class ShareLink(val tripTitle: String, val url: String) : TripDetailEffect
    data class CopyLink(val url: String) : TripDetailEffect
    data class Message(@StringRes val text: Int) : TripDetailEffect
    data class Error(val message: ErrorMessage) : TripDetailEffect
}
