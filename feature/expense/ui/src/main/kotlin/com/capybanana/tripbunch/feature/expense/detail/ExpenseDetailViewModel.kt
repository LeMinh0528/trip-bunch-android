package com.capybanana.tripbunch.feature.expense.detail

import com.capybanana.tripbunch.expense.domain.ExpensePermissions
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.text.UiText
import com.capybanana.tripbunch.expense.domain.DeleteExpenseUseCase
import com.capybanana.tripbunch.expense.domain.ExpenseRepository
import com.capybanana.tripbunch.trip.domain.ObserveTripMembersUseCase
import kotlinx.coroutines.CancellationException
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

internal class ExpenseDetailViewModel(
    private val tripId: TripId,
    private val expenseId: ExpenseId,
    private val expenseRepository: ExpenseRepository,
    observeTripMembers: ObserveTripMembersUseCase,
    private val deleteExpense: DeleteExpenseUseCase,
    connectivity: Flow<Boolean>,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ExpenseDetailUiState())
    val state: StateFlow<ExpenseDetailUiState> = mutableState.asStateFlow()
    private val effects = Channel<ExpenseDetailUiEffect>(Channel.BUFFERED)
    val effect: Flow<ExpenseDetailUiEffect> = effects.receiveAsFlow()
    private val retryRevisions = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            combine(expenseRepository.observeExpense(expenseId), observeTripMembers(tripId)) { expense, tripMembers ->
                Triple(expense, tripMembers?.trip, tripMembers?.members.orEmpty())
            }
                .collect { (expense, trip, members) ->
                    mutableState.update {
                        // Our own delete navigates away; do not flash the "deleted" error meanwhile.
                        if (expense == null && it.deleting) it else it.copy(
                            loading = false,
                            deleted = expense == null,
                            expense = expense,
                            trip = trip,
                            members = members,
                            canEdit = expense != null && trip != null && ExpensePermissions.of(trip).canEdit(expense, trip, members),
                        )
                    }
                }
        }
        viewModelScope.launch {
            combine(connectivity, retryRevisions) { online, _ -> online }.collectLatest { online -> loadRevisions(online) }
        }
    }

    private suspend fun loadRevisions(online: Boolean) {
        if (!online) {
            if (mutableState.value.revisions !is RevisionsState.Loaded) mutableState.update { it.copy(revisions = RevisionsState.Offline) }
            return
        }
        mutableState.update { it.copy(revisions = RevisionsState.Loading) }
        val result = try {
            RevisionsState.Loaded(expenseRepository.getRevisions(expenseId))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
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
                deleteExpense(expenseId)
                effects.send(ExpenseDetailUiEffect.Deleted)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update { it.copy(deleting = false) }
                effects.send(ExpenseDetailUiEffect.ShowError(UiText(R.string.err_local_write_failed)))
            }
        }
    }
}
