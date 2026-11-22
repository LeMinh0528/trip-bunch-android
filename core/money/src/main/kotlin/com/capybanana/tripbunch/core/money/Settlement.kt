package com.capybanana.tripbunch.core.money

import com.capybanana.tripbunch.core.model.MemberId
import java.util.PriorityQueue

/** One member's side of one expense, in base currency (payer part, split part). */
data class LedgerLine(val memberId: MemberId, val paidBase: Long, val shareBase: Long)

data class PaidSettlement(val from: MemberId, val to: MemberId, val amount: Long)

/** §6.4.1: balance = paid − share + settled out − settled in. balance > 0 → is owed, < 0 → owes. */
data class BalanceTotals(val paid: Long, val share: Long, val settledNet: Long) {
    val balance: Long get() = paid - share + settledNet
}

fun computeBalances(
    members: Collection<MemberId>,
    ledger: List<LedgerLine>,
    paidSettlements: List<PaidSettlement>,
): Map<MemberId, BalanceTotals> {
    val paid = HashMap<MemberId, Long>()
    val share = HashMap<MemberId, Long>()
    val settled = HashMap<MemberId, Long>()
    for (line in ledger) {
        paid.merge(line.memberId, line.paidBase) { a, b -> Math.addExact(a, b) }
        share.merge(line.memberId, line.shareBase) { a, b -> Math.addExact(a, b) }
    }
    for (s in paidSettlements) {
        settled.merge(s.from, s.amount) { a, b -> Math.addExact(a, b) }
        settled.merge(s.to, -s.amount) { a, b -> Math.addExact(a, b) }
    }
    val everyone = (members + paid.keys + share.keys + settled.keys).toSortedSet()
    return everyone.associateWith { m -> BalanceTotals(paid[m] ?: 0, share[m] ?: 0, settled[m] ?: 0) }
}

data class Transfer(val from: MemberId, val to: MemberId, val amount: Long)

private data class Party(val memberId: MemberId, val amount: Long)

/**
 * §6.4.2 greedy minimise: largest debtor pays largest creditor, ties by member_id ascending.
 * Deterministic so the offline preview matches the server; at most n − 1 transfers.
 */
fun minimizeTransfers(balances: Map<MemberId, Long>): List<Transfer> {
    val order = compareByDescending<Party> { it.amount }.thenBy { it.memberId }
    val creditors = PriorityQueue(order)
    val debtors = PriorityQueue(order)
    balances.forEach { (m, b) ->
        if (b > 0) creditors += Party(m, b)
        if (b < 0) debtors += Party(m, -b)
    }
    val transfers = mutableListOf<Transfer>()
    while (creditors.isNotEmpty() && debtors.isNotEmpty()) {
        val c = creditors.poll()
        val d = debtors.poll()
        val x = minOf(c.amount, d.amount)
        transfers += Transfer(from = d.memberId, to = c.memberId, amount = x)
        if (c.amount > x) creditors += c.copy(amount = c.amount - x)
        if (d.amount > x) debtors += d.copy(amount = d.amount - x)
    }
    return transfers
}
