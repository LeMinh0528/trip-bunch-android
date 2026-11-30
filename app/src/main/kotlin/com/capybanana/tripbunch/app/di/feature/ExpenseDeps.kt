package com.capybanana.tripbunch.app.di.feature

import com.capybanana.tripbunch.app.di.AppData
import com.capybanana.tripbunch.core.sync.syncRepository
import com.capybanana.tripbunch.expense.data.expenseRepository
import com.capybanana.tripbunch.expense.domain.DeleteExpenseUseCase
import com.capybanana.tripbunch.expense.domain.ObserveExpenseFeedUseCase
import com.capybanana.tripbunch.expense.domain.ResolveDefaultFxRateUseCase
import com.capybanana.tripbunch.expense.domain.SaveExpenseUseCase
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDeps
import com.capybanana.tripbunch.itinerary.data.itineraryRepository
import com.capybanana.tripbunch.itinerary.domain.ObservePlannedBudgetUseCase
import com.capybanana.tripbunch.settlement.data.settlementRepository
import com.capybanana.tripbunch.settlement.domain.BuildExpenseCsvUseCase
import com.capybanana.tripbunch.settlement.domain.GenerateTripReportUseCase
import com.capybanana.tripbunch.settlement.domain.MarkSettlementPaidUseCase
import com.capybanana.tripbunch.settlement.domain.ObserveBalanceBreakdownUseCase
import com.capybanana.tripbunch.settlement.domain.UnmarkSettlementPaidUseCase

/** ExpenseDeps for :feature:expense:ui, built from the shared [AppData]. */
internal fun expenseDeps(data: AppData): ExpenseDeps = with(data) {
    ExpenseDeps(
        tripRepository = tripRepository,
        expenseRepository = expenseRepository,
        syncRepository = syncRepository,
        observeTripMembers = observeTripMembers,
        observeTripMoney = observeTripMoney,
        observePlannedBudget = ObservePlannedBudgetUseCase(itineraryRepository, tripRepository, memberRepository),
        observeExpenseFeed = ObserveExpenseFeedUseCase(expenseRepository, tripRepository),
        previewSplit = previewSplit,
        saveExpense = SaveExpenseUseCase(expenseRepository, previewSplit),
        resolveDefaultFxRate = ResolveDefaultFxRateUseCase(tripRepository),
        deleteExpense = DeleteExpenseUseCase(expenseRepository),
        observeBalanceBreakdown = ObserveBalanceBreakdownUseCase(tripRepository, memberRepository, expenseRepository, settlementRepository),
        markSettlementPaid = MarkSettlementPaidUseCase(settlementRepository),
        unmarkSettlementPaid = UnmarkSettlementPaidUseCase(settlementRepository),
        generateTripReport = GenerateTripReportUseCase(settlementRepository),
        buildExpenseCsv = BuildExpenseCsvUseCase(observeTripMoney, expenseRepository),
        endTrip = endTrip,
        connectivity = connectivity,
        clock = clock,
    )
}
