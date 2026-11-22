package com.capybanana.tripbunch.feature.expense.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.feature.expense.common.UiText
import com.capybanana.tripbunch.feature.expense.common.errorCode
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDeps
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDetailRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class ExpenseDetailViewModel(route: ExpenseDetailRoute, private val deps: ExpenseDeps) : ViewModel() {
    private val tripId = TripId(route.tripId)
    private val expenseId = ExpenseId(route.expenseId)
    private val mutableState = MutableStateFlow(ExpenseDetailUiState())
    val state: StateFlow<ExpenseDetailUiState> = mutableState.asStateFlow()
    private val effects = Channel<ExpenseDetailUiEffect>(Channel.BUFFERED)
    val effect: Flow<ExpenseDetailUiEffect> = effects.receiveAsFlow()
    private val retryRevisions = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            combine(
                deps.expenseRepository.observeExpense(expenseId),
                deps.tripRepository.observeTrip(tripId),
                deps.memberRepository.observeMembers(tripId),
            ) { expense, trip, members -> Triple(expense, trip, members) }
                .collect { (expense, trip, members) ->
                    mutableState.update {
                        // Our own delete navigates away; do not flash the "deleted" error meanwhile.
                        if (expense == null && it.deleting) it else it.copy(loading = false, deleted = expense == null, expense = expense, trip = trip, members = members)
                    }
                }
        }
        viewModelScope.launch {
            combine(deps.connectivity, retryRevisions) { online, _ -> online }.collectLatest { online -> loadRevisions(online) }
        }
    }

    private suspend fun loadRevisions(online: Boolean) {
        if (!online) {
            if (mutableState.value.revisions !is RevisionsState.Loaded) mutableState.update { it.copy(revisions = RevisionsState.Offline) }
            return
        }
        mutableState.update { it.copy(revisions = RevisionsState.Loading) }
        val result = try {
            RevisionsState.Loaded(deps.expenseRepository.getRevisions(expenseId))
        } catch (e: Exception) {
            e.errorCode()
            RevisionsState.Error
        }
        mutableState.update { it.copy(revisions = result) }
    }

    fun onIntent(intent: ExpenseDetailIntent) {
        when (intent) {
            ExpenseDetailIntent.Delete -> delete()
            ExpenseDetailIntent.RetryRevisions -> retryRevisions.update { it + 1 }
            ExpenseDetailIntent.Edit, ExpenseDetailIntent.Back -> Unit
        }
    }

    private fun delete() {
        if (mutableState.value.deleting || !mutableState.value.canEdit) return
        viewModelScope.launch {
            mutableState.update { it.copy(deleting = true) }
            try {
                deps.deleteExpense(expenseId)
                effects.send(ExpenseDetailUiEffect.Deleted)
            } catch (e: Exception) {
                e.errorCode()
                mutableState.update { it.copy(deleting = false) }
                effects.send(ExpenseDetailUiEffect.ShowError(UiText(R.string.err_local_write_failed)))
            }
        }
    }
}
