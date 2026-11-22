package com.capybanana.tripbunch.feature.expense.stats.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BarChart
import com.capybanana.tripbunch.designsystem.component.BarEntry
import com.capybanana.tripbunch.designsystem.component.BlockError
import com.capybanana.tripbunch.designsystem.component.CategoryMeterRow
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.KeyValueRow
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.Meter
import com.capybanana.tripbunch.designsystem.component.MoneyText
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.TripBanner
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.expense.domain.model.ExpenseStats
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.feature.expense.common.SEP
import com.capybanana.tripbunch.feature.expense.stats.ChartState
import com.capybanana.tripbunch.feature.expense.stats.PdfState

/** Total spent vs planned budget (FR-EXP-22). Device numbers: works offline. */
@Composable
internal fun TotalCard(totalSpent: Money, budget: Money?) {
    Panel {
        KeyValueRow(stringResource(R.string.ext_total_spent)) { MoneyText(totalSpent, style = TripTheme.typography.amount) }
        budget?.let {
            Text(
                stringResource(R.string.sta_estimated_budget) + SEP + it.format(),
                style = TripTheme.typography.caption,
                color = TripTheme.colors.onSurfaceMuted,
            )
            Meter(totalSpent.amount, it.amount, over = totalSpent.amount > it.amount)
        }
    }
}

/** Server breakdowns: by category, by day (trip time zone), by member. Offline → E2, failure → E6. */
@Composable
internal fun ChartBlock(chart: ChartState, onRetry: () -> Unit) {
    when (chart) {
        ChartState.Loading -> LoadingState()
        ChartState.Offline -> Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
            OfflineNote(stringResource(R.string.sta_need_network))
            TripButton(stringResource(R.string.action_retry), onRetry, style = TripButtonStyle.Ghost, icon = TripIcons.Retry)
        }
        ChartState.Error -> BlockError(stringResource(R.string.sta_err_chart), body = stringResource(R.string.err_block_server_body), onRetry = onRetry)
        is ChartState.Loaded -> StatsBreakdown(chart.stats)
    }
}

@Composable
private fun StatsBreakdown(stats: ExpenseStats) {
    val locale = appLocale()
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        if (stats.byCategory.isNotEmpty()) {
            SectionHeader(stringResource(R.string.sta_by_category))
            Panel { stats.byCategory.forEach { CategoryMeterRow(it.category, it.amount, it.percent) } }
        }
        if (stats.byDay.isNotEmpty()) {
            SectionHeader(stringResource(R.string.sta_by_day))
            val entries = stats.byDay.map { day ->
                val label = TripDateFormat.dayMonth(day.date, locale)
                BarEntry(day.amount.amount, label, label + SEP + day.amount.format())
            }
            Panel { BarChart(entries, description = stringResource(R.string.sta_by_day)) }
        }
        if (stats.byMember.isNotEmpty()) {
            SectionHeader(stringResource(R.string.sta_by_member))
            GroupedList(stats.byMember) { m -> KeyValueRow(m.displayName) { MoneyText(m.amount) } }
        }
    }
}

/** "Xuất PDF" (online, server job) and "Xuất CSV" (on device, works offline) — FR-SET-30, FR-EXP-23. */
@Composable
internal fun ExportBlock(pdf: PdfState, isOnline: Boolean, onPdf: () -> Unit, onPdfOffline: () -> Unit, onOpenPdf: (String) -> Unit, onCsv: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            TripButton(
                stringResource(R.string.sta_export_pdf),
                onClick = if (isOnline) onPdf else onPdfOffline,
                style = TripButtonStyle.Secondary,
                icon = TripIcons.Download,
                loading = pdf == PdfState.Generating,
                modifier = Modifier.weight(1f),
            )
            TripButton(
                stringResource(R.string.sta_export_csv),
                onClick = onCsv,
                style = TripButtonStyle.Secondary,
                icon = TripIcons.Spreadsheet,
                modifier = Modifier.weight(1f),
            )
        }
        if (!isOnline) OfflineNote(stringResource(R.string.sta_pdf_need_network))
        when (pdf) {
            PdfState.Generating -> OfflineNote(stringResource(R.string.sta_pdf_generating))
            is PdfState.Ready -> TripBanner(
                text = stringResource(R.string.sta_pdf_ready),
                icon = TripIcons.Check,
                action = stringResource(R.string.sta_pdf_open),
                onClick = { onOpenPdf(pdf.url) },
            )
            PdfState.Idle -> Unit
        }
    }
}

@TripPreviews
@Composable
private fun StatsSectionsPreview() = TripPreview {
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        TotalCard(PreviewData.vnd(6_400_000), PreviewData.vnd(4_200_000))
        ChartBlock(ChartState.Offline) {}
        ExportBlock(PdfState.Ready("https://example.com"), isOnline = true, {}, {}, {}, {})
    }
}
