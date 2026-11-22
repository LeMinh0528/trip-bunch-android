package com.capybanana.tripbunch.feature.expense.tab.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.FullScreenSheet
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.Meter
import com.capybanana.tripbunch.designsystem.component.MoneyText
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.SectionHeaderValue
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.format.formatDayMonth
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.feature.expense.common.SEP
import com.capybanana.tripbunch.itinerary.domain.BudgetLine
import com.capybanana.tripbunch.itinerary.domain.PlannedBudget
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind

/** "Ngân sách dự kiến": planned vs spent with a meter; amber when over (FR-MAP-21, SRS-SCR-010-FR-22). */
@Composable
internal fun PlannedBudgetCard(budget: PlannedBudget, spent: Money, onClick: () -> Unit) {
    val over = spent.amount - budget.total.amount
    Panel(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.ext_budget_card), style = TripTheme.typography.bodyStrong, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.ext_budget_lines, budget.lineCount), style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
            Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted)
        }
        Text(
            stringResource(R.string.ext_budget_spent_of, spent.format(), budget.total.format()),
            style = TripTheme.typography.money,
            color = TripTheme.colors.onSurfaceMuted,
        )
        Meter(spent.amount, budget.total.amount, over = over > 0)
        if (over > 0) {
            Text(
                stringResource(R.string.ext_budget_over, Money(over, spent.currency).format()),
                style = TripTheme.typography.caption,
                color = TripTheme.colors.onWarningContainer,
            )
        }
        if (budget.missingFxCurrencies.isNotEmpty()) {
            Text(stringResource(R.string.iti_budget_missing_fx), style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
        }
    }
}

/**
 * "Khoản dự kiến": every planned cost of places that sit in a day, grouped by day (FR-MAP-23).
 * "Ghi chi" prefills SCR-011; hidden when the user cannot add expenses.
 */
@Composable
internal fun PlannedBudgetSheet(
    budget: PlannedBudget,
    memberCount: Int,
    canRecord: Boolean,
    onRecord: (Place, BudgetLine) -> Unit,
    onDismiss: () -> Unit,
) {
    FullScreenSheet(
        title = stringResource(R.string.ext_budget_sheet_title),
        subtitle = budget.total.format() + SEP + stringResource(R.string.ext_budget_lines, budget.lineCount),
        onClose = onDismiss,
    ) {
        budget.days.forEach { day ->
            SectionHeader(stringResource(R.string.iti_day_label, day.day.index) + SEP + day.day.date.formatDayMonth()) {
                SectionHeaderValue(day.total.format())
            }
            day.places.forEach { placeBudget ->
                placeBudget.lines.forEach { line ->
                    PlannedLineRow(placeBudget.place, line, memberCount, canRecord, onRecord)
                }
            }
        }
    }
}

@Composable
private fun PlannedLineRow(place: Place, line: BudgetLine, memberCount: Int, canRecord: Boolean, onRecord: (Place, BudgetLine) -> Unit) {
    val origin = if (place.kind == PlaceKind.BUDGET_ITEM) stringResource(R.string.psr_mode_budget_item) else place.name
    val detail = when (line.cost.type) {
        CostType.PER_PERSON -> origin + SEP + stringResource(R.string.ext_budget_unit_times, line.cost.amount.format(), memberCount)
        CostType.TOTAL -> origin
    }
    ListRow(
        title = line.cost.label ?: place.name,
        subtitle = detail,
        titleStyle = TripTheme.typography.bodyStrong,
        trailing = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
                MoneyText(line.lineTotal, style = TripTheme.typography.moneyStrong)
                if (canRecord) {
                    TripButton(
                        stringResource(R.string.ext_budget_record),
                        onClick = { onRecord(place, line) },
                        style = TripButtonStyle.Ghost,
                        size = TripButtonSize.Small,
                    )
                }
            }
        },
    )
}


@TripPreviews
@Composable
private fun PlannedBudgetCardPreview() = TripPreview {
    Column(Modifier.fillMaxWidth()) {
        PlannedBudgetCard(PreviewData.budget, PreviewData.vnd(640_000), onClick = {})
    }
}
