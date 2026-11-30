package com.capybanana.tripbunch.expense.domain

import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.Trip

/** FR-EXP-08/09 + lock state (Domain Requirements §2.2). Server re-checks every write. */
data class ExpensePermissions(
    /** Any active member records expenses while expenses are not locked (planning / ongoing, not archived). */
    val canAddExpense: Boolean,
) {
    /** Edit / delete: the creator, or the Owner once the creator is no longer an active member; never while locked. */
    fun canEdit(expense: Expense, trip: Trip, members: List<Member>): Boolean =
        canAddExpense && (
            expense.createdBy == trip.myMemberId ||
                (trip.isOwner && members.none { it.id == expense.createdBy && it.isActive })
            )

    companion object {
        fun of(trip: Trip): ExpensePermissions = ExpensePermissions(canAddExpense = !trip.lockState.expensesLocked)
    }
}
