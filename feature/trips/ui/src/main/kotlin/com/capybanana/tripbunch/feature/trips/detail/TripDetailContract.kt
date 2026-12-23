package com.capybanana.tripbunch.feature.trips.detail

import com.capybanana.tripbunch.designsystem.text.UiText
import androidx.annotation.StringRes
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
    /** Red dot on the chat button: the trip chat has messages newer than the last time this user opened it. */
    val hasUnreadChat: Boolean = false,
    val isOnline: Boolean = true,
    val joinUrl: String? = null,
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
    data object OpenHistory : TripDetailIntent
    data object OpenSettings : TripDetailIntent
    data object OpenSyncStatus : TripDetailIntent
    data object OpenChat : TripDetailIntent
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

    /** E7 "Thử lại": pull again (the screen also reloads by itself when the data arrives). */
    data object RetryLoad : TripDetailIntent
}

internal sealed interface TripDetailUiEffect {
    data object Back : TripDetailUiEffect
    data object OpenEdit : TripDetailUiEffect
    data object OpenHistory : TripDetailUiEffect
    data object OpenSettings : TripDetailUiEffect
    data object OpenSyncStatus : TripDetailUiEffect
    data object OpenChat : TripDetailUiEffect
    data object OpenQr : TripDetailUiEffect
    data class ShareLink(val tripTitle: String, val url: String) : TripDetailUiEffect
    data class CopyLink(val url: String) : TripDetailUiEffect
    data class Message(@StringRes val text: Int) : TripDetailUiEffect
    /** E3; [retry] re-sends the failed action ("Thử lại"). */
    data class Error(val message: UiText, val retry: TripDetailIntent? = null) : TripDetailUiEffect

    /** 409 INVALID_TRANSITION: amber E4 "Chuyến đi vừa được cập nhật" + [body]. */
    data class TripChanged(val body: UiText) : TripDetailUiEffect

    /** Removed from the trip / trip deleted while open (TRD-04): back to Home + `trd_removed`. */
    data class Removed(val tripTitle: String) : TripDetailUiEffect
}
