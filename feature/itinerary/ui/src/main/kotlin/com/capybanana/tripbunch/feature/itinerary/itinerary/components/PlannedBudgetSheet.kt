package com.capybanana.tripbunch.feature.itinerary.itinerary.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.FullScreenSheet
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.MoneyText
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.SectionHeaderValue
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.common.dayWithDate
import com.capybanana.tripbunch.feature.itinerary.common.joinDot
import com.capybanana.tripbunch.itinerary.domain.BudgetLine
import com.capybanana.tripbunch.itinerary.domain.PlannedBudget
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind

/**
 * "Khoản dự kiến" (FR-MAP-23): planned lines of places that sit in a day + budget items, grouped by day.
 * Opened from a day's money chip ([dayId] set) or for the whole trip. Tap a line → its place / budget item.
 */
@Composable
internal fun PlannedBudgetSheet(budget: PlannedBudget, dayId: DayId?, onOpenLine: (Place) -> Unit, onDismiss: () -> Unit) {
    val days = budget.days.filter { dayId == null || it.day.id == dayId }
    FullScreenSheet(
        title = stringResource(R.string.ext_budget_sheet_title),
        subtitle = joinDot(budget.total.format(), stringResource(R.string.ext_budget_lines, budget.lineCount)),
        onClose = onDismiss,
    ) {
        if (budget.missingFxCurrencies.isNotEmpty()) HelpText(stringResource(R.string.iti_budget_missing_fx))
        days.forEach { dayBudget ->
            SectionHeader(dayWithDate(dayBudget.day)) { SectionHeaderValue(dayBudget.total.format()) }
            val lines = dayBudget.places.flatMap { pb -> pb.lines.map { pb.place to it } }
            GroupedList(lines) { (place, line) -> BudgetLineRow(place, line, onClick = { onOpenLine(place) }) }
        }
    }
}

@Composable
private fun BudgetLineRow(place: Place, line: BudgetLine, onClick: () -> Unit) {
    val source = if (place.kind == PlaceKind.BUDGET_ITEM) stringResource(R.string.psr_mode_budget_item) else place.name
    val perPerson = line.cost.type == CostType.PER_PERSON && line.cost.amount.amount > 0
    val subtitle = if (perPerson) {
        val people = (line.lineTotal.amount / line.cost.amount.amount).toString()
        joinDot(source, stringResource(R.string.iti_budget_line_times, line.cost.amount.format(), people))
    } else {
        source
    }
    ListRow(
        title = line.cost.label ?: place.name,
        subtitle = subtitle,
        titleStyle = TripTheme.typography.bodyStrong,
        onClick = onClick,
        trailing = { MoneyText(line.lineTotalBase ?: line.lineTotal, style = TripTheme.typography.moneyStrong) },
    )
}
