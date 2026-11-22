package com.capybanana.tripbunch.core.money

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId

data class ShareLine(val memberId: MemberId, val amount: Long, val amountBase: Long)

data class ExpenseAmounts(val amountBase: Long, val payers: List<ShareLine>, val splits: List<ShareLine>)

sealed interface ExpenseCalcResult {
    data class Ok(val amounts: ExpenseAmounts) : ExpenseCalcResult
    data class PayerSumMismatch(val payerSum: Long, val amount: Long) : ExpenseCalcResult
    data class InvalidSplit(val error: SplitError) : ExpenseCalcResult
}

/**
 * Full computation for one expense (§5.4.1 + §5.4.2): splits in the expense currency, then amount_base,
 * then payers and splits re-allocated in base proportionally to their amounts (largest remainder).
 * Guarantees INV-EXP-1/2 when it returns [ExpenseCalcResult.Ok].
 */
fun computeExpense(
    amount: Long,
    currency: CurrencyCode,
    base: CurrencyCode,
    fxRate: Decimal,
    payers: List<MemberAmount>,
    rule: SplitRule,
): ExpenseCalcResult {
    val sortedPayers = payers.sortedBy { it.memberId }
    val payerSum = sortedPayers.fold(0L) { acc, p -> Math.addExact(acc, p.amount) }
    if (payerSum != amount || sortedPayers.isEmpty()) return ExpenseCalcResult.PayerSumMismatch(payerSum, amount)

    val splits = when (val result = computeSplits(amount, rule)) {
        is SplitResult.Ok -> result.shares
        is SplitResult.Invalid -> return ExpenseCalcResult.InvalidSplit(result.error)
    }
    val amountBase = convertToBase(amount, currency, base, fxRate)
    return ExpenseCalcResult.Ok(
        ExpenseAmounts(
            amountBase = amountBase,
            payers = withBase(sortedPayers, amountBase),
            splits = withBase(splits, amountBase),
        ),
    )
}

private fun withBase(lines: List<MemberAmount>, amountBase: Long): List<ShareLine> {
    if (lines.all { it.amount == 0L }) return lines.map { ShareLine(it.memberId, 0, 0) }
    val bases = allocateLargestRemainder(amountBase, lines.map { it.amount })
    return lines.zip(bases) { line, b -> ShareLine(line.memberId, line.amount, b) }
}
