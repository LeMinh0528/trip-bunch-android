package com.capybanana.tripbunch.expense.domain.model

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.RejectReason
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/** EXPENSE counts towards totals; TRANSFER (đóng quỹ, trả nợ) only moves money between two members. */
enum class ExpenseKind { EXPENSE, TRANSFER }

/** "Một người" is stored as EQUAL with a single participant (SCR-011). */
enum class SplitMethod { EQUAL, EXACT, PERCENT, SHARES }

/** A payer or split line: [amount] in the expense currency, [amountBase] in the trip base currency. */
data class ExpenseShare(
    val memberId: MemberId,
    val amount: Long,
    val amountBase: Long,
    /** Raw user input for percent / shares ("33.33", "1.5"); null for equal / exact. */
    val inputValue: String? = null,
)

data class Expense(
    val id: ExpenseId,
    val tripId: TripId,
    val kind: ExpenseKind,
    val title: String,
    val amount: Money,
    /** Decimal string; "1" when [amount] is already in base currency. */
    val fxRate: String,
    val amountBase: Money,
    /** Null for transfers. */
    val category: Category?,
    val spentAt: Instant,
    val splitMethod: SplitMethod,
    val payers: List<ExpenseShare>,
    val splits: List<ExpenseShare>,
    val note: String?,
    val createdBy: MemberId,
    val version: Int,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val rejectReason: RejectReason? = null,
) {
    fun paidBaseBy(member: MemberId): Long = payers.filter { it.memberId == member }.sumOf { it.amountBase }
    fun shareBaseOf(member: MemberId): Long = splits.filter { it.memberId == member }.sumOf { it.amountBase }
    fun involves(member: MemberId): Boolean = payers.any { it.memberId == member } || splits.any { it.memberId == member }
}

/** One edit in "Lịch sử sửa" (SCR-012), already diffed by the server snapshot pair. */
data class ExpenseRevision(val version: Int, val actorName: String, val createdAt: Instant, val changes: List<RevisionChange>)

enum class RevisionField { TITLE, AMOUNT, CATEGORY, SPENT_AT, PAYERS, SPLITS, NOTE }

data class RevisionChange(val field: RevisionField, val from: String, val to: String)

/** SCR-013 (server `/expense-stats`). Transfers excluded. */
data class ExpenseStats(
    val totalSpent: Money,
    val estimatedBudget: Money?,
    val expenseCount: Int,
    val memberCount: Int,
    val byCategory: List<CategoryTotal>,
    val byDay: List<DayTotal>,
    val byMember: List<MemberTotal>,
)

data class CategoryTotal(val category: Category, val amount: Money, val percent: Int)

data class DayTotal(val date: LocalDate, val amount: Money)

data class MemberTotal(val memberId: MemberId, val displayName: String, val amount: Money)

enum class StatsPeriod { WEEK, MONTH, YEAR }

/** SCR-026 (server `/me/stats`): what I paid / my share across my trips, grouped by base currency. */
data class SpendingOverview(
    val period: StatsPeriod,
    val start: LocalDate,
    val end: LocalDate,
    val canGoNext: Boolean,
    val travel: TravelStats,
    val currencies: List<CurrencySpending>,
    val fetchedAt: Instant,
) {
    val isEmpty: Boolean get() = travel.tripCount == 0
}

data class TravelStats(val tripCount: Int, val dayCount: Int, val destinationCount: Int, val favoriteCount: Int)

data class CurrencySpending(
    val currency: CurrencyCode,
    val myPaid: Money,
    val myShare: Money,
    val tripTotal: Money,
    /** One bucket per day (week/month) or per month (year). */
    val buckets: List<SpendingBucket>,
    val byCategory: List<CategoryTotal>,
    val trips: List<TripSpending>,
)

data class SpendingBucket(val start: LocalDate, val myPaid: Money)

data class TripSpending(
    val tripId: TripId,
    val title: String,
    val icon: TripIcon,
    val color: TripColor,
    val isFavorite: Boolean,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val destinationName: String?,
    val daysInPeriod: Int,
    val myPaid: Money,
    val myShare: Money,
)
