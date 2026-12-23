package com.capybanana.tripbunch.feature.expense.stats

import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.expense.domain.DailySpending
import com.capybanana.tripbunch.expense.domain.model.ExpenseStats
import com.capybanana.tripbunch.designsystem.text.UiText
import com.capybanana.tripbunch.itinerary.domain.PlannedBudget
import com.capybanana.tripbunch.settlement.domain.CsvLabels
import com.capybanana.tripbunch.settlement.domain.TripMoney

/** Server stats block (online only, E2 / E6); totals above it come from the device. */
internal sealed interface ChartState {
    data object Loading : ChartState
    data object Offline : ChartState
    data object Error : ChartState
    data class Loaded(val stats: ExpenseStats) : ChartState
}

internal sealed interface PdfState {
    data object Idle : PdfState
    data object Generating : PdfState
    data class Ready(val url: String) : PdfState
}

internal data class ExpenseStatsUiState(
    val loading: Boolean = true,
    val money: TripMoney? = null,
    val budget: PlannedBudget? = null,
    val chart: ChartState = ChartState.Loading,
    /** "Theo ngày" bars + average, from [chart] and the trip dates. */
    val daily: DailySpending? = null,
    val pdf: PdfState = PdfState.Idle,
    val isOnline: Boolean = true,
)

internal sealed interface ExpenseStatsIntent {
    data object Back : ExpenseStatsIntent
    data object RetryChart : ExpenseStatsIntent
    data object ExportPdf : ExpenseStatsIntent
    data class OpenPdf(val url: String) : ExpenseStatsIntent
    data object RequestCsv : ExpenseStatsIntent
    data class ExportCsv(val labels: CsvLabels, val fileName: String) : ExpenseStatsIntent
    data class ExplainOffline(val reason: UiText) : ExpenseStatsIntent
}

internal sealed interface ExpenseStatsUiEffect {
    /** Info bar; with [retry] an E3 bar with "Thử lại" (CSV write failure). */
    data class ShowMessage(val text: UiText, val retry: ExpenseStatsIntent? = null) : ExpenseStatsUiEffect
    data class ShowError(val what: UiText, val code: ErrorCode, val retry: ExpenseStatsIntent) : ExpenseStatsUiEffect
    data class ShareCsv(val fileName: String, val content: String, val unsyncedCount: Int) : ExpenseStatsUiEffect
}
