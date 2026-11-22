package com.capybanana.tripbunch.settlement.domain.model

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.SettlementId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.trip.domain.model.Member
import kotlinx.datetime.Instant

enum class SettlementStatus { PENDING, PAID, CANCELLED }

/** Official plan row created when the trip ends (Owner "Kết thúc hành trình"). Amount is in base currency. */
data class Settlement(
    val id: SettlementId,
    val tripId: TripId,
    val planRound: Int,
    val from: MemberId,
    val to: MemberId,
    val amount: Money,
    val status: SettlementStatus,
    val paidAt: Instant?,
    val version: Int,
)

/** §6.4.1 per member, base currency. balance > 0 ⇒ is owed. */
data class MemberBalance(
    val member: Member,
    val paid: Money,
    val share: Money,
    /** Paid settlements: sent − received. */
    val settledNet: Money,
    val balance: Money,
)

enum class PlanMode {
    /** Trip not ended: computed on the fly, not stored ("tạm tính"). */
    PROVISIONAL,

    /** Settling: stored rows, Mark complete allowed. */
    OFFICIAL,

    /** Settled or archived: view only. */
    READONLY,
}

data class PlanRow(
    val from: Member,
    val to: Member,
    val amount: Money,
    /** Null in provisional mode. */
    val settlementId: SettlementId?,
    val status: SettlementStatus?,
    val canMarkPaid: Boolean,
    val canUnmark: Boolean,
)

data class SettlementPlan(val mode: PlanMode, val rows: List<PlanRow>) {
    val paidCount: Int get() = rows.count { it.status == SettlementStatus.PAID }
}

/** SCR-014 line: one expense the member is part of. */
data class BreakdownItem(
    val expenseId: ExpenseId,
    val title: String,
    val category: Category?,
    val kind: ExpenseKind,
    val spentAt: Instant,
    val payerName: String?,
    val paid: Money,
    val share: Money,
)

data class BreakdownSettlement(val counterpart: Member, val amount: Money, val isOutgoing: Boolean, val paidAt: Instant?)

data class BalanceBreakdown(
    val balance: MemberBalance,
    val items: List<BreakdownItem>,
    val settlements: List<BreakdownSettlement>,
)

sealed interface ReportJob {
    data object Generating : ReportJob
    data class Ready(val url: String, val expiresAt: Instant) : ReportJob
    data object Failed : ReportJob
}
