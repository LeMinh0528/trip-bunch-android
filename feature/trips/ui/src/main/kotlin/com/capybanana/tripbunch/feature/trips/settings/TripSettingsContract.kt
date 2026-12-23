package com.capybanana.tripbunch.feature.trips.settings

import com.capybanana.tripbunch.core.model.frequentCurrencies
import com.capybanana.tripbunch.designsystem.text.UiText
import androidx.annotation.StringRes
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.trip.domain.model.FxRate
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.datetime.LocalDate

/** Confirmations before an action (they ask for a choice, so they stay dialogs). */
internal sealed interface SettingsDialog {
    data class ConfirmEnd(val pendingExpenses: Int) : SettingsDialog
    /** Archive warnings: unsettled balances, and chat messages that will be deleted (SCR-022 FR-26). */
    data class ConfirmArchive(val balance: Boolean, val chat: Boolean) : SettingsDialog
    data object ConfirmDelete : SettingsDialog
    data object ConfirmLeave : SettingsDialog
}

/** E4 refusals of SCR-022, shown as rule snackbars (wireframe `.snack.rule`); copy / glyph / way out in the Route. */
internal sealed interface SettingsRule {
    /** Owner taps Leave: hand the role over first ("Chuyển quyền Trưởng nhóm"). */
    data object OwnerMustTransfer : SettingsRule
    data class LeaveBlocked(val balance: Money) : SettingsRule

    /** 409 INVALID_TRANSITION: state already reloaded, explain (who did it, when the server says). */
    data class TripChanged(val body: UiText) : SettingsRule

    /** 403 FORBIDDEN_ROLE: I am no longer Owner; the screen turns read-only by itself. */
    data object NotOwner : SettingsRule

    /** Reopen on an archived trip (409 TRIP_LOCKED): "Bỏ lưu trữ". */
    data object ReopenArchived : SettingsRule
}

internal sealed interface SettingsSheet {
    data object PickCurrency : SettingsSheet
    data class FxEditor(val currency: CurrencyCode, val rateText: String, val reference: String?, val invalid: Boolean = false) : SettingsSheet
    data object TransferOwner : SettingsSheet
}

internal data class TripSettingsUiState(
    val isLoading: Boolean = true,
    /** "Thường dùng" of the currency picker (FR-16). */
    val frequentCurrencies: List<CurrencyCode> = frequentCurrencies(),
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
    /** The chat switch value being sent (TSE-14); null = show the trip's own value (reverts on failure). */
    val pendingChat: Boolean? = null,
) {
    val chatChecked: Boolean get() = pendingChat ?: (trip?.chatEnabled == true)

    val isOwner: Boolean get() = trip?.isOwner == true
    val canAct: Boolean get() = isOnline && !isBusy

    val canStart: Boolean get() = trip?.canStart == true
    val canEnd: Boolean get() = trip?.canEnd == true
    val canReopen: Boolean get() = trip?.canReopen == true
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
    data class SetChat(val enabled: Boolean) : TripSettingsIntent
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

internal sealed interface TripSettingsUiEffect {
    data object Back : TripSettingsUiEffect
    data object OpenEdit : TripSettingsUiEffect

    /** After delete / leave: back to the trip list. */
    data object TripGone : TripSettingsUiEffect
    data object OpenMyBalance : TripSettingsUiEffect
    data class Error(val message: UiText, val retry: TripSettingsIntent?) : TripSettingsUiEffect
    data class Message(@StringRes val text: Int) : TripSettingsUiEffect
    data class Rule(val rule: SettingsRule) : TripSettingsUiEffect
}
