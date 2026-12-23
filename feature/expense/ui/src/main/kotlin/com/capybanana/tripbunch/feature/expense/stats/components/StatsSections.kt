package com.capybanana.tripbunch.feature.expense.stats.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import com.capybanana.tripbunch.designsystem.theme.labelRes
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BarChart
import com.capybanana.tripbunch.designsystem.component.BarEntry
import com.capybanana.tripbunch.designsystem.component.BlockError
import com.capybanana.tripbunch.designsystem.component.AvatarSize
import com.capybanana.tripbunch.designsystem.component.KeyValueRow
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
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
import com.capybanana.tripbunch.expense.domain.DailySpending
import com.capybanana.tripbunch.expense.domain.model.ExpenseStats
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.feature.expense.common.SEP
import com.capybanana.tripbunch.feature.expense.stats.ChartState
import com.capybanana.tripbunch.feature.expense.stats.PdfState

/** Total spent vs planned budget (FR-EXP-22). Device numbers: works offline. */
@Composable
internal fun TotalCard(totalSpent: Money, budget: Money?) {
    Panel {
        KeyValueRow(stringResource(R.string.ext_total_spent)) { MoneyText(totalSpent, style = TripTheme.typography.amountLarge) }
        budget?.let {
            Text(
                stringResource(R.string.sta_estimated_budget, it.format()),
                style = TripTheme.typography.bodySmall,
                color = TripTheme.colors.onSurfaceVariant,
            )
            Meter(totalSpent.amount, it.amount, over = totalSpent.amount > it.amount)
        }
    }
}

/** Server breakdowns: by category, by day (trip time zone), by member. Offline → E2, failure → E6. */
@Composable
internal fun ChartBlock(
    chart: ChartState,
    daily: DailySpending?,
    selectedDay: Int?,
    onSelectDay: (Int) -> Unit,
    onRetry: () -> Unit,
) {
    when (chart) {
        ChartState.Loading -> LoadingState()
        ChartState.Offline -> Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
            OfflineNote(stringResource(R.string.sta_need_network))
            TripButton(stringResource(R.string.action_retry), onRetry, style = TripButtonStyle.Ghost, icon = TripIcons.Retry)
        }
        ChartState.Error -> BlockError(stringResource(R.string.sta_err_chart), body = stringResource(R.string.err_block_server_body), onRetry = onRetry)
        is ChartState.Loaded -> StatsBreakdown(chart.stats, daily, selectedDay, onSelectDay)
    }
}

/** Wireframe round 27: each block's title outside, its rows inside one card (like SCR-026). */
@Composable
private fun StatsBreakdown(stats: ExpenseStats, daily: DailySpending?, selectedDay: Int?, onSelectDay: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        if (stats.byCategory.isNotEmpty()) {
            SectionHeader(stringResource(R.string.sta_by_category))
            ShareCard {
                stats.byCategory.forEach { ShareRow(stringResource(it.category.labelRes()), it.amount, it.percent) }
            }
        }
        if (daily != null) {
            SectionHeader(stringResource(R.string.sta_by_day))
            DayCard(daily, selectedDay, onSelectDay)
        }
        if (stats.byMember.isNotEmpty()) {
            // Same rows as Theo danh mục with the member's avatar, highest first; any group size (the card grows).
            SectionHeader(stringResource(R.string.sta_by_member))
            val members = stats.byMember.sortedByDescending { it.amount.amount }
            val percents = wholePercents(members.map { it.amount.amount })
            ShareCard {
                members.forEachIndexed { i, m ->
                    ShareRow(m.displayName, m.amount, percents[i]) { MemberAvatar(m.displayName, m.memberId.value, size = AvatarSize.Small) }
                }
            }
        }
    }
}

@Composable
private fun ShareCard(content: @Composable () -> Unit) {
    Panel { Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) { content() } }
}

/** One breakdown line: [leading], name, "amount · n%" muted, then the proportion bar. */
@Composable
private fun ShareRow(name: String, amount: Money, percent: Int, leading: (@Composable () -> Unit)? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            leading?.invoke()
            Text(name, style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(amount.format() + SEP + "$percent%", style = TripTheme.typography.moneySmall, color = TripTheme.colors.onSurfaceVariant)
        }
        Meter(percent.toLong(), 100)
    }
}

/** Shares of [amounts] as whole percents that add up to exactly 100 (largest remainder); all zero → zeros. */
private fun wholePercents(amounts: List<Long>): List<Int> {
    val total = amounts.sum()
    if (total <= 0L) return amounts.map { 0 }
    val exact = amounts.map { it * 100.0 / total }
    val floors = exact.map { it.toInt() }.toMutableList()
    exact.indices.sortedByDescending { exact[it] - floors[it] }.take(100 - floors.sum()).forEach { floors[it]++ }
    return floors
}

/**
 * One bar per trip day. ≤ 7 days: every axis label; 8–31: all bars fit, gap 3, sparse labels (first, last, every 4 / 7 days);
 * > 31: 6dp bars scrolling sideways. Under it "{n} ngày · trung bình {amount}/ngày" (average from [DailySpending]).
 */
@Composable
private fun DayCard(daily: DailySpending, selectedDay: Int?, onSelectDay: (Int) -> Unit) {
    val days = daily.days
    val locale = appLocale()
    val n = days.size
    val step = if (n <= 14) 4 else 7
    val entries = days.mapIndexed { index, day ->
        val date = TripDateFormat.dayMonth(day.date, locale)
        val amount = day.amount.format()
        // Sparse axis: first, last, every [step]; BarChart skips one that would touch the last.
        val labelled = n <= 7 || index == n - 1 || index % step == 0
        BarEntry(
            day.amount.amount,
            date.takeIf { labelled },
            date + SEP + amount,
            a11yLabel = if (day.amount.isZero) stringResource(R.string.sta_day_a11y_none, (index + 1).toString(), date)
            else stringResource(R.string.sta_day_a11y, (index + 1).toString(), date, amount),
        )
    }
    Panel {
        BarChart(
            entries = entries,
            description = null,
            selectedIndex = selectedDay?.takeIf { it < n },
            onSelect = onSelectDay,
            gap = if (n <= 7) TripTheme.spacing.xs else 3.dp,
            barWidth = if (n > 31) 6.dp else null,
        )
        Text(
            pluralStringResource(R.plurals.sta_day_avg, n, n.toString(), daily.average.format()),
            style = TripTheme.typography.bodySmall,
            color = TripTheme.colors.onSurfaceVariant,
            modifier = Modifier.padding(top = TripTheme.spacing.sm),
        )
    }
}

/** "Xuất PDF" (online, server job) and "Xuất CSV" (on device, works offline) — FR-SET-30, FR-EXP-23. Lives in the sticky footer (FR-11). */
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
                compact = true,
                modifier = Modifier.weight(1f),
            )
            TripButton(
                stringResource(R.string.sta_export_csv),
                onClick = onCsv,
                style = TripButtonStyle.Secondary,
                icon = TripIcons.Spreadsheet,
                compact = true,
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
        ChartBlock(ChartState.Offline, null, null, {}) {}
        ExportBlock(PdfState.Ready("https://example.com"), isOnline = true, {}, {}, {}, {})
    }
}
