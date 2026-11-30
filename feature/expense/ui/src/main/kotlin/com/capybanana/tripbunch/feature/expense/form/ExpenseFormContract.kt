package com.capybanana.tripbunch.feature.expense.form

import java.util.Locale
import com.capybanana.tripbunch.core.model.frequentCurrencies
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.expense.domain.ExpensePreview
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.designsystem.text.UiText
import com.capybanana.tripbunch.trip.domain.model.Member
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

/** "Chia đều" | "Một người" | "Tuỳ chỉnh" (SRS-SCR-011-FR-04). "Một người" is stored as EQUAL with one member. */
internal enum class SplitMode { EQUAL, ONE, CUSTOM }

/** "Số tiền" | "Phần trăm" | "Số phần" (SRS-SCR-011-FR-05). */
internal enum class CustomMode { EXACT, PERCENT, SHARES }

/** Where the rate came from: trip rate, daily reference, typed (FR-EXP-06). */
internal enum class FxSource { TRIP, REFERENCE, MANUAL }

/** Live status bar under custom splits; amber while unbalanced, green when it adds up. */
internal sealed interface RemainStatus {
    val isBalanced: Boolean

    /** [remaining] < 0 means over-allocated. */
    data class Amount(val allocated: Money, val remaining: Money) : RemainStatus {
        override val isBalanced get() = remaining.isZero
    }

    data class Percent(val remainingHundredths: Long, val total: Money) : RemainStatus {
        override val isBalanced get() = remainingHundredths == 0L
    }

    /** [totalShares] in units of 0.5; [perShare] null when no share was given. */
    data class Shares(val totalHalves: Long, val perShare: Money?) : RemainStatus {
        override val isBalanced get() = totalHalves > 0
    }
}

internal data class ExpenseFormUiState(
    val loading: Boolean = true,
    /** "Thường dùng" of the currency picker (FR-16): trip base first. */
    val frequentCurrencies: List<CurrencyCode> = emptyList(),
    /** E7: expense deleted, no permission, or trip locked. */
    val unavailable: Boolean = false,
    val isEdit: Boolean = false,
    val kind: ExpenseKind = ExpenseKind.EXPENSE,
    val title: String = "",
    val titleTouched: Boolean = false,
    val amountText: String = "",
    val amountMinor: Long = 0,
    val currency: CurrencyCode = CurrencyCode.VND,
    val base: CurrencyCode = CurrencyCode.VND,
    val fxText: String = "",
    val fxSource: FxSource = FxSource.MANUAL,
    val fxReferenceDate: LocalDate? = null,
    val category: Category = Category.DEFAULT,
    val spentDate: LocalDate? = null,
    val spentTime: LocalTime? = null,
    val timeZone: TimeZone = TimeZone.UTC,
    val members: List<Member> = emptyList(),
    val payerId: MemberId? = null,
    val receiverId: MemberId? = null,
    val splitMode: SplitMode = SplitMode.EQUAL,
    val customMode: CustomMode = CustomMode.EXACT,
    val participants: Set<MemberId> = emptySet(),
    val onePersonId: MemberId? = null,
    val customInputs: Map<MemberId, String> = emptyMap(),
    val note: String = "",
    val preview: ExpensePreview? = null,
    val remain: RemainStatus? = null,
    val saving: Boolean = false,
    /** Anything typed or picked since the form opened; × / Back then asks first (SCR-011, wireframe 05). */
    val dirty: Boolean = false,
    val showDiscard: Boolean = false,
) {
    val isTransfer: Boolean get() = kind == ExpenseKind.TRANSFER
    val isForeign: Boolean get() = currency != base
    val titleError: Boolean get() = titleTouched && title.isBlank()
    val amountError: Boolean get() = amountText.isNotBlank() && amountMinor <= 0
    val samePersonError: Boolean get() = isTransfer && payerId != null && payerId == receiverId

    val canSave: Boolean
        get() = !saving && title.isNotBlank() && preview is ExpensePreview.Ok && !samePersonError &&
            (remain?.isBalanced ?: true)
}

internal sealed interface ExpenseFormIntent {
    /** App language (sent by the Route; never captured at construction): parses and formats typed amounts. */
    data class LocaleChanged(val locale: Locale) : ExpenseFormIntent
    data class SetKind(val kind: ExpenseKind) : ExpenseFormIntent
    data class SetTitle(val text: String) : ExpenseFormIntent
    data class SetAmount(val text: String) : ExpenseFormIntent
    data class SelectCurrency(val currency: CurrencyCode) : ExpenseFormIntent
    data class SetFx(val text: String) : ExpenseFormIntent
    /** The rate field lost focus: blank / invalid / zero → back to the rate it had when editing began. */
    data object FxEditEnded : ExpenseFormIntent
    data class SelectCategory(val category: Category) : ExpenseFormIntent
    data class SetDate(val date: LocalDate) : ExpenseFormIntent
    data class SetTime(val time: LocalTime) : ExpenseFormIntent
    data class SelectPayer(val memberId: MemberId) : ExpenseFormIntent
    data class SelectReceiver(val memberId: MemberId) : ExpenseFormIntent
    data class SetSplitMode(val mode: SplitMode) : ExpenseFormIntent
    data class SetCustomMode(val mode: CustomMode) : ExpenseFormIntent
    data class ToggleParticipant(val memberId: MemberId) : ExpenseFormIntent
    data class SelectOnePerson(val memberId: MemberId) : ExpenseFormIntent
    data class SetCustomInput(val memberId: MemberId, val text: String) : ExpenseFormIntent
    data class SetNote(val text: String) : ExpenseFormIntent
    data object Save : ExpenseFormIntent
    data object Close : ExpenseFormIntent
    data object KeepEditing : ExpenseFormIntent
    data object Discard : ExpenseFormIntent
}

internal sealed interface ExpenseFormUiEffect {
    data object Saved : ExpenseFormUiEffect
    data object Closed : ExpenseFormUiEffect
    data class ShowError(val text: UiText) : ExpenseFormUiEffect
}
