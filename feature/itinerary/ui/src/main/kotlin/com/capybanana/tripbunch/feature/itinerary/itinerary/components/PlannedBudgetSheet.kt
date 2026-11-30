package com.capybanana.tripbunch.feature.itinerary.itinerary.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.DayBlock
import com.capybanana.tripbunch.designsystem.component.FullScreenSheet
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.MoneyText
import com.capybanana.tripbunch.designsystem.component.SheetHeadTotal
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.common.joinDot
import com.capybanana.tripbunch.itinerary.domain.BudgetLine
import com.capybanana.tripbunch.itinerary.domain.DayBudget
import com.capybanana.tripbunch.itinerary.domain.PlaceBudget
import com.capybanana.tripbunch.itinerary.domain.PlannedBudget
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind

/**
 * "Khoản dự kiến" (FR-MAP-23) from SCR-005: planned lines of places that sit in a day + budget items, grouped by day.
 * [days] / [undated] are already narrowed by the ViewModel (one day from its money chip, or the whole trip).
 * Tap a line → its place / budget item. The SCR-010 variant (expense feature) records lines instead; same layout.
 */
@Composable
internal fun PlannedBudgetSheet(
    budget: PlannedBudget,
    days: List<DayBudget>,
    undated: List<PlaceBudget>,
    onOpenLine: (Place) -> Unit,
    onDismiss: () -> Unit,
) {
    val locale = appLocale()
    // Collapsible day blocks (DESIGN "Khối theo ngày"); the first day starts open. UI-only state.
    var open by rememberSaveable(days.firstOrNull()?.day?.id?.value) { mutableStateOf(setOf(0)) }
    FullScreenSheet(
        title = stringResource(R.string.ext_budget_sheet_title),
        subtitle = pluralStringResource(R.plurals.ext_budget_lines, budget.lineCount, budget.lineCount),
        onClose = onDismiss,
        trailing = { SheetHeadTotal(budget.total.format()) },
    ) {
        if (budget.missingFxCurrencies.isNotEmpty()) HelpText(stringResource(R.string.iti_budget_missing_fx))
        days.forEachIndexed { index, dayBudget ->
            val day = dayBudget.day
            val lines = dayBudget.places.flatMap { pb -> pb.lines.map { pb.place to it } }
            val expanded = index in open
            val date = "${TripDateFormat.weekdayShort(day.date, locale)} ${TripDateFormat.dayMonth(day.date, locale)}"
            val title = stringResource(R.string.iti_day_label, day.index)
            val spoken = pluralStringResource(R.plurals.ext_budget_day_a11y, lines.size, lines.size, title, date, dayBudget.total.format()) + ", " +
                stringResource(if (expanded) R.string.ext_budget_day_expanded else R.string.ext_budget_day_collapsed)
            DayBlock(
                title = title,
                subtitle = pluralStringResource(R.plurals.ext_budget_day_meta, lines.size, lines.size, date),
                total = dayBudget.total.format(),
                expanded = expanded,
                onToggle = { open = if (expanded) open - index else open + index },
                modifier = Modifier.semantics { contentDescription = spoken },
            ) {
                lines.forEachIndexed { i, (place, line) ->
                    if (i > 0) ListDivider()
                    BudgetLineRow(place, line, budget.activeMembers, onClick = { onOpenLine(place) })
                }
            }
        }
        // Budget items of a trip without dates: no day block.
        undated.flatMap { pb -> pb.lines.map { pb.place to it } }.forEach { (place, line) ->
            BudgetLineRow(place, line, budget.activeMembers, onClick = { onOpenLine(place) })
        }
    }
}

@Composable
private fun BudgetLineRow(place: Place, line: BudgetLine, activeMembers: Int, onClick: () -> Unit) {
    val source = if (place.kind == PlaceKind.BUDGET_ITEM) stringResource(R.string.psr_mode_budget_item) else place.name
    val subtitle = when (line.cost.type) {
        CostType.PER_PERSON -> joinDot(source, stringResource(R.string.iti_budget_line_times, line.cost.amount.format(), activeMembers.toString()))
        CostType.TOTAL -> source
    }
    ListRow(
        title = line.cost.label ?: place.name,
        subtitle = subtitle,
        titleStyle = TripTheme.typography.titleSmall,
        onClick = onClick,
        trailing = { MoneyText(line.lineTotalBase ?: line.lineTotal, style = TripTheme.typography.moneyStrong) },
    )
}
