package com.capybanana.tripbunch.core.money

import com.capybanana.tripbunch.core.model.MemberId

data class MemberAmount(val memberId: MemberId, val amount: Long)

/** Split input per method (Data Contracts §5.4.1). Members are always processed in member_id order. */
sealed interface SplitRule {
    data class Equal(val members: List<MemberId>) : SplitRule

    /** Minor units per member, Σ must equal the expense amount. */
    data class Exact(val amounts: Map<MemberId, Long>) : SplitRule

    /** Percent per member, at most 2 decimals, Σ = 100. */
    data class Percent(val percents: Map<MemberId, Decimal>) : SplitRule

    /** Shares per member, step 0.5, Σ > 0. */
    data class Shares(val shares: Map<MemberId, Decimal>) : SplitRule
}

sealed interface SplitError {
    data object NoParticipants : SplitError
    data class ExactSumMismatch(val allocated: Long, val expected: Long) : SplitError

    /** [totalHundredths] = Σ percent × 100, e.g. 9500 for 95%. */
    data class PercentSumMismatch(val totalHundredths: Long) : SplitError
    data object PercentTooPrecise : SplitError
    data object SharesZero : SplitError
    data object SharesInvalidStep : SplitError
}

sealed interface SplitResult {
    data class Ok(val shares: List<MemberAmount>) : SplitResult
    data class Invalid(val error: SplitError) : SplitResult
}

/** Splits [amount] (minor units of the expense currency) by [rule]. Zero shares are allowed. */
fun computeSplits(amount: Long, rule: SplitRule): SplitResult {
    require(amount >= 0) { "amount must be >= 0" }
    return when (rule) {
        is SplitRule.Equal -> splitEqual(amount, rule.members.distinct().sorted())
        is SplitRule.Exact -> splitExact(amount, rule.amounts)
        is SplitRule.Percent -> splitPercent(amount, rule.percents)
        is SplitRule.Shares -> splitShares(amount, rule.shares)
    }
}

private fun splitEqual(amount: Long, members: List<MemberId>): SplitResult {
    if (members.isEmpty()) return SplitResult.Invalid(SplitError.NoParticipants)
    val n = members.size.toLong()
    val quotient = amount / n
    val remainder = amount - quotient * n
    return SplitResult.Ok(members.mapIndexed { i, m -> MemberAmount(m, quotient + if (i < remainder) 1 else 0) })
}

private fun splitExact(amount: Long, amounts: Map<MemberId, Long>): SplitResult {
    if (amounts.isEmpty()) return SplitResult.Invalid(SplitError.NoParticipants)
    val sum = amounts.values.fold(0L) { acc, v -> Math.addExact(acc, v) }
    if (sum != amount || amounts.values.any { it < 0 }) {
        return SplitResult.Invalid(SplitError.ExactSumMismatch(allocated = sum, expected = amount))
    }
    return SplitResult.Ok(amounts.toSortedMap().map { (m, v) -> MemberAmount(m, v) })
}

private fun splitPercent(amount: Long, percents: Map<MemberId, Decimal>): SplitResult {
    if (percents.isEmpty()) return SplitResult.Invalid(SplitError.NoParticipants)
    if (percents.values.any { it.scale > 2 }) return SplitResult.Invalid(SplitError.PercentTooPrecise)
    val sorted = percents.toSortedMap()
    val hundredths = sorted.values.map { it.rescale(2) }
    val total = hundredths.sum()
    if (total != 100_00L) return SplitResult.Invalid(SplitError.PercentSumMismatch(total))
    val parts = allocateLargestRemainder(amount, hundredths)
    return SplitResult.Ok(sorted.keys.zip(parts) { m, v -> MemberAmount(m, v) })
}

private fun splitShares(amount: Long, shares: Map<MemberId, Decimal>): SplitResult {
    if (shares.isEmpty()) return SplitResult.Invalid(SplitError.NoParticipants)
    val sorted = shares.toSortedMap()
    val halves = sorted.values.map { share ->
        if (share.scale > 1) return SplitResult.Invalid(SplitError.SharesInvalidStep)
        val tenths = share.rescale(1)
        if (tenths % 5 != 0L) return SplitResult.Invalid(SplitError.SharesInvalidStep)
        tenths / 5
    }
    if (halves.all { it == 0L }) return SplitResult.Invalid(SplitError.SharesZero)
    val parts = allocateLargestRemainder(amount, halves)
    return SplitResult.Ok(sorted.keys.zip(parts) { m, v -> MemberAmount(m, v) })
}
