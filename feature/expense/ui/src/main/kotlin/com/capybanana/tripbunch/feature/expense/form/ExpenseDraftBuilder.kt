package com.capybanana.tripbunch.feature.expense.form

import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.money.Decimal
import com.capybanana.tripbunch.core.money.MemberAmount
import com.capybanana.tripbunch.core.money.SplitRule
import com.capybanana.tripbunch.designsystem.format.MoneyFormat
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.expense.domain.model.ExpenseDraft
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toInstant
import java.util.Locale

/**
 * Form fields → domain [ExpenseDraft] (the domain computes and validates it) and the custom-split status bar.
 * Typed text is parsed here because only the UI knows the app locale; all maths stays in :core:money.
 */
internal class ExpenseDraftBuilder(private val locale: Locale) {

    fun build(s: ExpenseFormUiState, existing: Expense?): ExpenseDraft? {
        val spentAt = LocalDateTime(s.spentDate ?: return null, s.spentTime ?: return null).toInstant(s.timeZone)
        val payer = s.payerId ?: return null
        val fx = s.fxText.trim().replace(',', '.').ifEmpty { null }.takeIf { s.isForeign }
        val note = s.note.trim().ifEmpty { null }
        if (s.kind == ExpenseKind.TRANSFER) {
            val receiver = s.receiverId ?: return null
            return ExpenseDraft.transfer(s.title, s.amountMinor, s.currency, fx, spentAt, payer, receiver, note)
        }
        // ponytail: one payer in the form; an edited multi-payer expense keeps its payers while payer and amount are unchanged.
        val payers = existing
            ?.takeIf { it.payers.size > 1 && it.amount.amount == s.amountMinor && it.amount.currency == s.currency && it.payers.first().memberId == payer }
            ?.payers?.map { MemberAmount(it.memberId, it.amount) }
            ?: listOf(MemberAmount(payer, s.amountMinor))
        return ExpenseDraft(
            kind = ExpenseKind.EXPENSE,
            title = s.title,
            amount = s.amountMinor,
            currency = s.currency,
            fxRate = fx,
            category = s.category,
            spentAt = spentAt,
            payers = payers,
            split = rule(s),
            note = note,
        )
    }

    private fun rule(s: ExpenseFormUiState): SplitRule = when (s.splitMode) {
        SplitMode.EQUAL -> SplitRule.Equal(s.participants.toList())
        SplitMode.ONE -> SplitRule.Equal(listOfNotNull(s.onePersonId))
        SplitMode.CUSTOM -> when (s.customMode) {
            CustomMode.EXACT -> SplitRule.Exact(s.members.associate { it.id to (exact(s, it.id) ?: 0L) })
            CustomMode.PERCENT -> SplitRule.Percent(s.members.associate { it.id to (decimal(s, it.id) ?: ZERO) })
            CustomMode.SHARES -> SplitRule.Shares(s.members.associate { it.id to (decimal(s, it.id) ?: ZERO) })
        }
    }

    fun remain(s: ExpenseFormUiState): RemainStatus? {
        if (s.isTransfer || s.splitMode != SplitMode.CUSTOM) return null
        val ids = s.members.map { it.id }
        return when (s.customMode) {
            CustomMode.EXACT -> {
                val allocated = ids.sumOf { exact(s, it) ?: 0L }
                RemainStatus.Amount(Money(allocated, s.currency), Money(s.amountMinor - allocated, s.currency))
            }
            CustomMode.PERCENT -> {
                val hundredths = ids.sumOf { id -> decimal(s, id)?.takeIf { it.scale <= 2 }?.rescale(2) ?: 0L }
                RemainStatus.Percent(HUNDRED_PERCENT - hundredths, Money(s.amountMinor, s.currency))
            }
            CustomMode.SHARES -> {
                val halves = ids.sumOf { id -> decimal(s, id)?.takeIf { it.scale <= 1 }?.rescale(1)?.div(5) ?: 0L }
                val perShare = if (halves > 0) Money(s.amountMinor * 2 / halves, s.currency) else null
                RemainStatus.Shares(halves, perShare)
            }
        }
    }

    private fun exact(s: ExpenseFormUiState, id: MemberId): Long? =
        s.customInputs[id]?.takeIf { it.isNotBlank() }?.let { MoneyFormat.parse(it, s.currency, locale) }

    private fun decimal(s: ExpenseFormUiState, id: MemberId): Decimal? =
        s.customInputs[id]?.takeIf { it.isNotBlank() }?.let(Decimal::parse)

    private companion object {
        val ZERO = Decimal(0, 0)
        const val HUNDRED_PERCENT = 100_00L
    }
}
