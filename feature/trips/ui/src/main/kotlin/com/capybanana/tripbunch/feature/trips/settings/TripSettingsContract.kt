package com.capybanana.tripbunch.feature.trips.settings

import androidx.annotation.StringRes
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.feature.trips.common.ErrorMessage
import com.capybanana.tripbunch.trip.domain.model.FxRate
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.datetime.LocalDate

internal sealed interface SettingsDialog {
    data class ConfirmEnd(val pendingExpenses: Int) : SettingsDialog
    data object ConfirmArchive : SettingsDialog
    data object ConfirmDelete : SettingsDialog
    data object ConfirmLeave : SettingsDialog
    data object OwnerMustTransfer : SettingsDialog
    data class LeaveBlocked(val balance: Money) : SettingsDialog

    /** 409 INVALID_TRANSITION: state already reloaded, explain (E4). */
    data object TripChanged : SettingsDialog

    /** 403 FORBIDDEN_ROLE: I am no longer Owner; the screen turns read-only by itself. */
    data object NotOwner : SettingsDialog

    /** Reopen on an archived trip (409 TRIP_LOCKED). */
    data object ReopenArchived : SettingsDialog
}

internal sealed interface SettingsSheet {
    data object PickCurrency : SettingsSheet
    data class FxEditor(val currency: CurrencyCode, val rateText: String, val reference: String?, val invalid: Boolean = false) : SettingsSheet
    data object TransferOwner : SettingsSheet
}

internal data class TripSettingsUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val trip: Trip? = null,
    val today: LocalDate? = null,
    /** Active real members other than me: who can receive the Owner role. */
    val transferCandidates: List<Member> = emptyList(),
    val fxRates: List<FxRate> = emptyList(),
    val myBalance: Money? = null,
    val hasUnsettledBalance: Boolean = false,
    val pendingExpenseCount: Int = 0,
    val isOnline: Boolean = true,
    val isBusy: Boolean = false,
    val dialog: SettingsDialog? = null,
    val sheet: SettingsSheet? = null,
) {
    val isOwner: Boolean get() = trip?.isOwner == true
    val canAct: Boolean get() = isOnline && !isBusy

    /** Valid transitions per Domain Requirements §2.2; none when archived or not Owner (FR-01). */
    val canStart: Boolean get() = canTransition(TripStatus.PLANNING)
    val canEnd: Boolean get() = canTransition(TripStatus.PLANNING, TripStatus.ONGOING)
    val canReopen: Boolean get() = canTransition(TripStatus.SETTLING, TripStatus.SETTLED)

    private fun canTransition(vararg from: TripStatus): Boolean {
        val t = trip ?: return false
        return t.isOwner && !t.isArchived && t.status in from
    }
}

internal sealed interface TripSettingsIntent {
    data object Back : TripSettingsIntent
    data object Edit : TripSettingsIntent
    data object Start : TripSettingsIntent
    data object End : TripSettingsIntent
    data object ConfirmEnd : TripSettingsIntent
    data object Reopen : TripSettingsIntent
    data object Archive : TripSettingsIntent
    data object ConfirmArchive : TripSettingsIntent
    data object Unarchive : TripSettingsIntent
    data object Delete : TripSettingsIntent
    data object ConfirmDelete : TripSettingsIntent
    data object Leave : TripSettingsIntent
    data object ConfirmLeave : TripSettingsIntent
    data object ViewMyBalance : TripSettingsIntent
    data object OpenTransfer : TripSettingsIntent
    data class Transfer(val to: MemberId) : TripSettingsIntent
    data object AddCurrency : TripSettingsIntent
    data class CurrencyPicked(val currency: CurrencyCode) : TripSettingsIntent
    data class EditFx(val currency: CurrencyCode) : TripSettingsIntent
    data class FxTextChanged(val text: String) : TripSettingsIntent
    data object SaveFx : TripSettingsIntent
    data object DismissDialog : TripSettingsIntent
    data object DismissSheet : TripSettingsIntent
}

internal sealed interface TripSettingsEffect {
    data object Back : TripSettingsEffect
    data object OpenEdit : TripSettingsEffect

    /** After delete / leave: back to the trip list. */
    data object TripGone : TripSettingsEffect
    data object OpenMyBalance : TripSettingsEffect
    data class Error(val message: ErrorMessage, val retry: TripSettingsIntent?) : TripSettingsEffect
    data class Message(@StringRes val text: Int) : TripSettingsEffect
}
