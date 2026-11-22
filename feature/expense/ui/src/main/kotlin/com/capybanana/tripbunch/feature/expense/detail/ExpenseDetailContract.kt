package com.capybanana.tripbunch.feature.expense.detail

import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.expense.domain.model.ExpenseRevision
import com.capybanana.tripbunch.feature.expense.common.UiText
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.Trip

/** "Lịch sử sửa" block: online-only, fails on its own (E6) without hiding the rest. */
internal sealed interface RevisionsState {
    data object Loading : RevisionsState
    data object Offline : RevisionsState
    data object Error : RevisionsState
    data class Loaded(val revisions: List<ExpenseRevision>) : RevisionsState
}

internal data class ExpenseDetailUiState(
    val loading: Boolean = true,
    /** E7: the expense is gone (deleted elsewhere or before opening). */
    val deleted: Boolean = false,
    val expense: Expense? = null,
    val trip: Trip? = null,
    val members: List<Member> = emptyList(),
    val revisions: RevisionsState = RevisionsState.Loading,
    val deleting: Boolean = false,
) {
    /** FR-EXP-08/09: creator only (Owner once the creator left), and only while expenses are not locked. */
    val canEdit: Boolean
        get() {
            val e = expense ?: return false
            val t = trip ?: return false
            if (t.lockState.expensesLocked) return false
            return e.createdBy == t.myMemberId || (t.isOwner && members.none { it.id == e.createdBy && it.isActive })
        }

    fun nameOf(id: MemberId): String = members.firstOrNull { it.id == id }?.displayName.orEmpty()
}

internal sealed interface ExpenseDetailIntent {
    data object Edit : ExpenseDetailIntent
    data object Delete : ExpenseDetailIntent
    data object RetryRevisions : ExpenseDetailIntent
    data object Back : ExpenseDetailIntent
}

internal sealed interface ExpenseDetailUiEffect {
    data object Deleted : ExpenseDetailUiEffect
    data class ShowError(val text: UiText) : ExpenseDetailUiEffect
}
