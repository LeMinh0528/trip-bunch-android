package com.capybanana.tripbunch.expense.domain.model

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.money.MemberAmount
import com.capybanana.tripbunch.core.money.SplitRule
import kotlinx.datetime.Instant

/**
 * Form state that the domain can compute and validate (SCR-011). [amount] is in minor units of [currency];
 * [fxRate] is required when [currency] differs from the trip base currency.
 */
data class ExpenseDraft(
    val kind: ExpenseKind,
    val title: String,
    val amount: Long,
    val currency: CurrencyCode,
    val fxRate: String?,
    val category: Category,
    val spentAt: Instant,
    /** Expense: payer lines. Transfer: exactly one line = the giver. */
    val payers: List<MemberAmount>,
    /** Expense: split rule. Transfer: Equal with exactly one member = the receiver. */
    val split: SplitRule,
    val note: String?,
) {
    val splitMethod: SplitMethod
        get() = when (split) {
            is SplitRule.Equal -> SplitMethod.EQUAL
            is SplitRule.Exact -> SplitMethod.EXACT
            is SplitRule.Percent -> SplitMethod.PERCENT
            is SplitRule.Shares -> SplitMethod.SHARES
        }

    companion object {
        fun transfer(
            title: String,
            amount: Long,
            currency: CurrencyCode,
            fxRate: String?,
            spentAt: Instant,
            from: MemberId,
            to: MemberId,
            note: String?,
        ) = ExpenseDraft(
            kind = ExpenseKind.TRANSFER,
            title = title,
            amount = amount,
            currency = currency,
            fxRate = fxRate,
            category = Category.OTHER,
            spentAt = spentAt,
            payers = listOf(MemberAmount(from, amount)),
            split = SplitRule.Equal(listOf(to)),
            note = note,
        )
    }
}
