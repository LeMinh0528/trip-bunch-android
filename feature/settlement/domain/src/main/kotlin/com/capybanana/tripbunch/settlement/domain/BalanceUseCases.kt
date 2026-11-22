package com.capybanana.tripbunch.settlement.domain

import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.core.money.LedgerLine
import com.capybanana.tripbunch.core.money.PaidSettlement
import com.capybanana.tripbunch.core.money.computeBalances
import com.capybanana.tripbunch.core.money.minimizeTransfers
import com.capybanana.tripbunch.expense.domain.ExpenseRepository
import com.capybanana.tripbunch.expense.domain.ExpenseSummary
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.settlement.domain.model.BalanceBreakdown
import com.capybanana.tripbunch.settlement.domain.model.BreakdownItem
import com.capybanana.tripbunch.settlement.domain.model.BreakdownSettlement
import com.capybanana.tripbunch.settlement.domain.model.MemberBalance
import com.capybanana.tripbunch.settlement.domain.model.PlanMode
import com.capybanana.tripbunch.settlement.domain.model.PlanRow
import com.capybanana.tripbunch.settlement.domain.model.Settlement
import com.capybanana.tripbunch.settlement.domain.model.SettlementPlan
import com.capybanana.tripbunch.settlement.domain.model.SettlementStatus
import com.capybanana.tripbunch.trip.domain.MemberRepository
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull

/** SCR-010 money header: totals, my balance, per-member balances and the plan (FR-EXP-24, FR-SET-01/04/10). */
data class TripMoney(
    val trip: Trip,
    val members: List<Member>,
    val summary: ExpenseSummary,
    val balances: List<MemberBalance>,
    val plan: SettlementPlan,
    /** Any expense or settlement at all; false shows the empty state. */
    val hasActivity: Boolean,
) {
    val mine: MemberBalance? get() = balances.firstOrNull { it.member.isMe }
}

/**
 * Offline balances (MOBILE §2.2) from local expenses and paid settlements via :core:money.
 * Rejected offline changes never reached the server, so they are left out of the ledger.
 */
class ObserveTripMoneyUseCase(
    private val trips: TripRepository,
    private val members: MemberRepository,
    private val expenses: ExpenseRepository,
    private val settlements: SettlementRepository,
) {
    operator fun invoke(tripId: TripId): Flow<TripMoney> = combine(
        trips.observeTrip(tripId).filterNotNull(),
        members.observeMembers(tripId),
        expenses.observeExpenses(tripId),
        settlements.observeSettlements(tripId),
    ) { trip, memberList, expenseList, settlementList ->
        val accepted = expenseList.filter { it.syncStatus != SyncStatus.REJECTED }
        val balances = balancesOf(trip, memberList, accepted, settlementList)
        TripMoney(
            trip = trip,
            members = memberList,
            summary = ExpenseSummary.of(accepted, trip.baseCurrency, memberList.count { it.isActive }),
            balances = balances,
            plan = planOf(trip, memberList, balances, settlementList),
            hasActivity = expenseList.isNotEmpty() || settlementList.isNotEmpty(),
        )
    }
}

class ObserveBalanceBreakdownUseCase(
    private val trips: TripRepository,
    private val members: MemberRepository,
    private val expenses: ExpenseRepository,
    private val settlements: SettlementRepository,
) {
    /** Emits null when the member is not (or no longer) in the trip. */
    operator fun invoke(tripId: TripId, memberId: MemberId): Flow<BalanceBreakdown?> = combine(
        trips.observeTrip(tripId).filterNotNull(),
        members.observeMembers(tripId),
        expenses.observeExpenses(tripId),
        settlements.observeSettlements(tripId),
    ) { trip, memberList, expenseList, settlementList ->
        val accepted = expenseList.filter { it.syncStatus != SyncStatus.REJECTED }
        val balance = balancesOf(trip, memberList, accepted, settlementList).firstOrNull { it.member.id == memberId }
            ?: return@combine null
        val byId = memberList.associateBy { it.id }
        val base = trip.baseCurrency
        BalanceBreakdown(
            balance = balance,
            items = accepted.filter { it.involves(memberId) }.sortedBy { it.spentAt }.map { e ->
                BreakdownItem(
                    expenseId = e.id,
                    title = e.title,
                    category = e.category,
                    kind = e.kind,
                    spentAt = e.spentAt,
                    payerName = e.payers.firstOrNull()?.memberId?.let { byId[it]?.displayName },
                    paid = Money(e.paidBaseBy(memberId), base),
                    share = Money(e.shareBaseOf(memberId), base),
                )
            },
            settlements = settlementList
                .filter { it.status == SettlementStatus.PAID && (it.from == memberId || it.to == memberId) }
                .mapNotNull { s ->
                    val outgoing = s.from == memberId
                    val other = byId[if (outgoing) s.to else s.from] ?: return@mapNotNull null
                    BreakdownSettlement(other, s.amount, outgoing, s.paidAt)
                },
        )
    }
}

private fun balancesOf(trip: Trip, members: List<Member>, expenses: List<Expense>, settlements: List<Settlement>): List<MemberBalance> {
    val ledger = expenses.flatMap { e ->
        (e.payers.map { it.memberId } + e.splits.map { it.memberId }).distinct().map { m ->
            LedgerLine(m, e.paidBaseBy(m), e.shareBaseOf(m))
        }
    }
    val paid = settlements.filter { it.status == SettlementStatus.PAID }.map { PaidSettlement(it.from, it.to, it.amount.amount) }
    val totals = computeBalances(members.map { it.id }, ledger, paid)
    val base = trip.baseCurrency
    return members.map { member ->
        val t = totals[member.id]
        MemberBalance(
            member = member,
            paid = Money(t?.paid ?: 0, base),
            share = Money(t?.share ?: 0, base),
            settledNet = Money(t?.settledNet ?: 0, base),
            balance = Money(t?.balance ?: 0, base),
        )
    }
}

private fun planOf(trip: Trip, members: List<Member>, balances: List<MemberBalance>, settlements: List<Settlement>): SettlementPlan {
    val mode = when {
        trip.isArchived || trip.status == TripStatus.SETTLED -> PlanMode.READONLY
        trip.status == TripStatus.SETTLING -> PlanMode.OFFICIAL
        else -> PlanMode.PROVISIONAL
    }
    val byId = members.associateBy { it.id }
    val me = members.firstOrNull { it.isMe }
    // Mark complete: the payer themselves, or the Owner on behalf of a placeholder (SCR-010).
    fun canAct(from: Member) = from.isMe || (me?.isOwner == true && from.isPlaceholder)

    if (mode == PlanMode.PROVISIONAL) {
        val transfers = minimizeTransfers(balances.associate { it.member.id to it.balance.amount })
        return SettlementPlan(mode, transfers.mapNotNull { t ->
            val from = byId[t.from] ?: return@mapNotNull null
            val to = byId[t.to] ?: return@mapNotNull null
            PlanRow(from, to, Money(t.amount, trip.baseCurrency), null, null, canMarkPaid = false, canUnmark = false)
        })
    }
    return SettlementPlan(mode, settlements.filter { it.status != SettlementStatus.CANCELLED }.mapNotNull { s ->
        val from = byId[s.from] ?: return@mapNotNull null
        val to = byId[s.to] ?: return@mapNotNull null
        val actionable = mode == PlanMode.OFFICIAL && canAct(from)
        PlanRow(
            from = from,
            to = to,
            amount = s.amount,
            settlementId = s.id,
            status = s.status,
            canMarkPaid = actionable && s.status == SettlementStatus.PENDING,
            canUnmark = actionable && s.status == SettlementStatus.PAID,
        )
    })
}
