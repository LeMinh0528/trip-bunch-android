package com.capybanana.tripbunch.expense.data

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.expense.domain.ExpenseRepository
import com.capybanana.tripbunch.expense.domain.model.CategoryTotal
import com.capybanana.tripbunch.expense.domain.model.DayTotal
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.expense.domain.model.ExpenseRevision
import com.capybanana.tripbunch.expense.domain.model.ExpenseStats
import com.capybanana.tripbunch.expense.domain.model.MemberTotal
import com.capybanana.tripbunch.expense.domain.model.RevisionChange
import com.capybanana.tripbunch.expense.domain.model.RevisionField
import com.capybanana.tripbunch.expense.domain.model.SpendingOverview
import com.capybanana.tripbunch.expense.domain.model.StatsPeriod
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.Clock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes

/**
 * ponytail: in-memory `expenses` (+ payers/splits); server-only reads (stats, revisions, /me/stats) are
 * computed or canned here. Replace with Room + outbox for writes and the generated API client for reads.
 */
internal class InMemoryExpenseRepository(private val clock: Clock, debugSamples: Boolean = false) : ExpenseRepository {

    private val expenses = MutableStateFlow(ExpenseSeed.expenses(clock) + if (debugSamples) ExpenseSeed.longTrips(clock) else emptyList())

    // TODO(api): listExpenses (+ Room `expenses` Flow)
    override fun observeExpenses(tripId: TripId): Flow<List<Expense>> =
        expenses.map { all -> all.filter { it.tripId == tripId }.sortedByDescending { it.spentAt } }

    // TODO(api): getExpense
    override fun observeExpense(expenseId: ExpenseId): Flow<Expense?> =
        expenses.map { all -> all.firstOrNull { it.id == expenseId } }

    // TODO(api): createExpense (outbox entity expense)
    override suspend fun createExpense(expense: Expense) {
        delay(LOCAL_WRITE_DELAY)
        expenses.update { it + expense.copy(version = 1) }
    }

    // TODO(api): updateExpense (outbox entity expense, base_version for 409 VERSION_CONFLICT)
    override suspend fun updateExpense(expense: Expense) {
        delay(LOCAL_WRITE_DELAY)
        if (expenses.value.none { it.id == expense.id }) throw AppException(ErrorCode.NOT_FOUND)
        expenses.update { all -> all.map { if (it.id == expense.id) expense.copy(version = it.version + 1) else it } }
    }

    // TODO(api): deleteExpense (outbox entity expense)
    override suspend fun deleteExpense(expenseId: ExpenseId) {
        delay(LOCAL_WRITE_DELAY)
        expenses.update { all -> all.filterNot { it.id == expenseId } }
    }

    // TODO(api): listExpenseRevisions
    override suspend fun getRevisions(expenseId: ExpenseId): List<ExpenseRevision> {
        delay(READ_DELAY)
        val expense = expenses.value.firstOrNull { it.id == expenseId } ?: return emptyList()
        if (expense.version <= 1 && expenseId.value != "exp-dl-dinner") return emptyList()
        return listOf(
            ExpenseRevision(
                version = 2,
                actorName = "Minh",
                createdAt = expense.spentAt + 15.minutes,
                changes = listOf(RevisionChange(RevisionField.AMOUNT, "700.000đ", "800.000đ")),
            ),
        )
    }

    // TODO(api): getExpenseStats — server value; computed locally only because there is no server yet.
    override suspend fun getStats(tripId: TripId): ExpenseStats {
        delay(READ_DELAY)
        val list = expenses.value.filter { it.tripId == tripId && it.kind == ExpenseKind.EXPENSE }
        val base = list.firstOrNull()?.amountBase?.currency ?: CurrencyCode.VND
        val total = list.sumOf { it.amountBase.amount }
        fun percent(part: Long) = if (total == 0L) 0 else ((part * 100 + total / 2) / total).toInt()
        val zone = TimeZone.of("Asia/Ho_Chi_Minh")
        val members = list.flatMap { e -> e.payers.map { it.memberId } }.distinct()
        return ExpenseStats(
            totalSpent = Money(total, base),
            estimatedBudget = if (tripId.value == "trip-dalat") Money(4_200_000, base) else null,
            expenseCount = list.size,
            memberCount = list.flatMap { e -> e.splits.map { it.memberId } }.distinct().size,
            byCategory = list.groupBy { it.category }.mapNotNull { (cat, items) ->
                cat?.let { c -> items.sumOf { it.amountBase.amount }.let { CategoryTotal(c, Money(it, base), percent(it)) } }
            }.sortedByDescending { it.amount.amount },
            byDay = list.groupBy { it.spentAt.toLocalDateTime(zone).date }
                .map { (date, items) -> DayTotal(date, Money(items.sumOf { it.amountBase.amount }, base)) }
                .sortedBy { it.date },
            byMember = members.map { m ->
                MemberTotal(m, memberName(m), Money(list.sumOf { it.paidBaseBy(m) }, base))
            }.sortedByDescending { it.amount.amount },
        )
    }

    // TODO(api): getMyStats
    override suspend fun getSpendingOverview(period: StatsPeriod, anchor: LocalDate, weekStart: DayOfWeek): SpendingOverview {
        delay(READ_DELAY)
        return SpendingSample.overview(period, anchor, weekStart, clock)
    }

    /** The server resolves names; the placeholder derives them from the seeded member ids ("dl-minh" → "Minh"). */
    private fun memberName(id: MemberId): String =
        NAMES[id.value.substringAfter('-')] ?: id.value

    private companion object {
        const val LOCAL_WRITE_DELAY = 100L
        const val READ_DELAY = 500L
        val NAMES = mapOf("minh" to "Minh", "lan" to "Lan", "phuc" to "Phúc", "huy" to "Huy", "trang" to "Trang")
    }
}

/** [debugSamples]: debug builds only, expenses of the long sample trips (see [ExpenseSeed.longTrips]). */
fun expenseRepository(clock: Clock = Clock.System, debugSamples: Boolean = false): ExpenseRepository = InMemoryExpenseRepository(clock, debugSamples)
