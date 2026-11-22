package com.capybanana.tripbunch.feature.expense.tab.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.KeyValueRow
import com.capybanana.tripbunch.designsystem.component.MoneyText
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.expense.domain.ExpenseSummary
import com.capybanana.tripbunch.feature.expense.common.PreviewData

/** FR-EXP-24 overview. Empty trips only show "Tổng chi 0đ". */
@Composable
internal fun SummaryCard(summary: ExpenseSummary, showDetails: Boolean) {
    Panel {
        KeyValueRow(stringResource(R.string.ext_total_spent)) { MoneyText(summary.totalSpent, style = TripTheme.typography.moneyStrong) }
        if (showDetails) {
            KeyValueRow(stringResource(R.string.ext_total_fund)) { MoneyText(summary.totalFund) }
            KeyValueRow(stringResource(R.string.ext_avg_per_person)) { MoneyText(summary.averagePerPerson) }
        }
    }
}

@TripPreviews
@Composable
private fun SummaryCardPreview() = TripPreview {
    SummaryCard(PreviewData.money().summary, showDetails = true)
}
