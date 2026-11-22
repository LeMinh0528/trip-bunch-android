package com.capybanana.tripbunch.feature.expense.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.feature.expense.common.UiText
import com.capybanana.tripbunch.feature.expense.common.errorCode
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDeps
import com.capybanana.tripbunch.settlement.domain.model.ReportJob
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

/** SCR-013. Opens in every trip state, archived included (FR-EXP-24). */
internal class ExpenseStatsViewModel(tripIdValue: String, private val deps: ExpenseDeps) : ViewModel() {
    private val tripId = TripId(tripIdValue)
    private val mutableState = MutableStateFlow(ExpenseStatsUiState())
    val state: StateFlow<ExpenseStatsUiState> = mutableState.asStateFlow()
    private val effects = Channel<ExpenseStatsUiEffect>(Channel.BUFFERED)
    val effect: Flow<ExpenseStatsUiEffect> = effects.receiveAsFlow()
    private val retryChart = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            combine(deps.observeTripMoney(tripId), deps.observePlannedBudget(tripId)) { money, budget -> money to budget }
                .collect { (money, budget) ->
                    mutableState.update { it.copy(loading = false, money = money, budget = budget.takeIf { b -> b.lineCount > 0 }) }
                }
        }
        viewModelScope.launch {
            combine(deps.connectivity, retryChart) { online, _ -> online }.collectLatest { online ->
                mutableState.update { it.copy(isOnline = online) }
                loadChart(online)
            }
        }
    }

    private suspend fun loadChart(online: Boolean) {
        if (!online) {
            if (mutableState.value.chart !is ChartState.Loaded) mutableState.update { it.copy(chart = ChartState.Offline) }
            return
        }
        mutableState.update { it.copy(chart = ChartState.Loading) }
        val chart = try {
            ChartState.Loaded(deps.expenseRepository.getStats(tripId))
        } catch (e: Exception) {
            e.errorCode()
            ChartState.Error
        }
        mutableState.update { it.copy(chart = chart) }
    }

    fun onIntent(intent: ExpenseStatsIntent) {
        when (intent) {
            ExpenseStatsIntent.RetryChart -> retryChart.update { it + 1 }
            ExpenseStatsIntent.ExportPdf -> exportPdf()
            is ExpenseStatsIntent.ExportCsv -> exportCsv(intent)
            is ExpenseStatsIntent.ExplainOffline -> send(ExpenseStatsUiEffect.ShowMessage(intent.reason))
            ExpenseStatsIntent.Back, is ExpenseStatsIntent.OpenPdf, ExpenseStatsIntent.RequestCsv -> Unit
        }
    }

    private fun exportPdf() {
        if (mutableState.value.pdf == PdfState.Generating) return
        viewModelScope.launch {
            try {
                deps.generateTripReport(tripId).collect { job ->
                    when (job) {
                        ReportJob.Generating -> mutableState.update { it.copy(pdf = PdfState.Generating) }
                        is ReportJob.Ready -> mutableState.update { it.copy(pdf = PdfState.Ready(job.url)) }
                        ReportJob.Failed -> {
                            mutableState.update { it.copy(pdf = PdfState.Idle) }
                            send(ExpenseStatsUiEffect.ShowError(UiText(R.string.sta_pdf_failed), ErrorCode.SERVER, ExpenseStatsIntent.ExportPdf))
                        }
                    }
                }
            } catch (e: Exception) {
                val code = e.errorCode()
                mutableState.update { it.copy(pdf = PdfState.Idle) }
                send(ExpenseStatsUiEffect.ShowError(UiText(R.string.sta_pdf_failed), code, ExpenseStatsIntent.ExportPdf))
            }
        }
    }

    private fun exportCsv(intent: ExpenseStatsIntent.ExportCsv) {
        viewModelScope.launch {
            try {
                val csv = deps.buildExpenseCsv(tripId, intent.labels)
                send(ExpenseStatsUiEffect.ShareCsv(intent.fileName, csv.content, csv.unsyncedCount))
            } catch (e: Exception) {
                e.errorCode()
                send(ExpenseStatsUiEffect.ShowMessage(UiText(R.string.csv_err_write)))
            }
        }
    }

    private fun send(effect: ExpenseStatsUiEffect) {
        viewModelScope.launch { effects.send(effect) }
    }
}
