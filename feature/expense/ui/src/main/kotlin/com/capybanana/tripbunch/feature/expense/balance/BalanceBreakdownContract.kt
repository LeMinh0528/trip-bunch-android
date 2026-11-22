package com.capybanana.tripbunch.feature.expense.balance

import com.capybanana.tripbunch.settlement.domain.model.BalanceBreakdown
import kotlinx.datetime.TimeZone

internal data class BalanceBreakdownUiState(
    val loading: Boolean = true,
    /** Member no longer in the trip (E7). */
    val notFound: Boolean = false,
    val breakdown: BalanceBreakdown? = null,
    val timeZone: TimeZone = TimeZone.UTC,
)

internal sealed interface BalanceBreakdownIntent {
    data object Back : BalanceBreakdownIntent
    data class OpenExpense(val expenseId: String) : BalanceBreakdownIntent
}
