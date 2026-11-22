package com.capybanana.tripbunch.expense.domain

import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.expense.domain.model.ExpenseRevision
import com.capybanana.tripbunch.expense.domain.model.ExpenseStats
import com.capybanana.tripbunch.expense.domain.model.SpendingOverview
import com.capybanana.tripbunch.expense.domain.model.StatsPeriod
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** Expenses are offline-first (outbox); revisions and stats are online-only server reads. */
interface ExpenseRepository {
    /** Non-deleted expenses and transfers of a trip, newest first. */
    fun observeExpenses(tripId: TripId): Flow<List<Expense>>

    fun observeExpense(expenseId: ExpenseId): Flow<Expense?>

    suspend fun createExpense(expense: Expense)

    /** Server answers 409 VERSION_CONFLICT when someone else saved first; the local row is replaced by the latest. */
    suspend fun updateExpense(expense: Expense)

    suspend fun deleteExpense(expenseId: ExpenseId)

    suspend fun getRevisions(expenseId: ExpenseId): List<ExpenseRevision>

    suspend fun getStats(tripId: TripId): ExpenseStats

    /** Last viewed periods are cached (≤ 12) so they work offline. */
    suspend fun getSpendingOverview(period: StatsPeriod, anchor: LocalDate, weekStart: DayOfWeek): SpendingOverview
}
