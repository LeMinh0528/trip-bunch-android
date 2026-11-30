package com.capybanana.tripbunch.feature.expense.tab.components

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.DayBlock
import com.capybanana.tripbunch.designsystem.component.FullScreenSheet
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.ListRowKind
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.component.Meter
import com.capybanana.tripbunch.designsystem.component.MoneyText
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.SheetHeadTotal
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.itinerary.domain.BudgetLine
import com.capybanana.tripbunch.itinerary.domain.PlannedBudget
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import kotlinx.datetime.LocalDate
import com.capybanana.tripbunch.designsystem.theme.TripComponents


/** "Ngân sách dự kiến": planned vs spent with a meter; amber when over (FR-MAP-21, SRS-SCR-010-FR-22). */
@Composable
internal fun PlannedBudgetCard(budget: PlannedBudget, spent: Money, onClick: () -> Unit) {
    val over = budget.overBy(spent)
    Panel(onClick = onClick) {
        val muted = TripTheme.colors.onSurfaceVariant
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.ext_budget_card), style = TripTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(pluralStringResource(R.plurals.ext_budget_lines, budget.lineCount, budget.lineCount), style = TripTheme.typography.bodySmall, color = muted)
            Icon(TripIcons.ChevronRight, contentDescription = null, tint = muted, modifier = Modifier.size(TripComponents.ListRow.inlineIcon))
        }
        // "Đã chi **6.400.000đ** / 4.200.000đ" (ext_budget_spent_of), 12/16 muted with the spent amount in ink, 500.
        val amount = spent.format()
        val label = stringResource(R.string.ext_budget_spent_of, amount, budget.total.format())
        val start = label.indexOf(amount)
        Text(
            buildAnnotatedString {
                append(label)
                if (start >= 0) addStyle(SpanStyle(color = TripTheme.colors.onSurface, fontWeight = FontWeight.Medium), start, start + amount.length)
            },
            style = TripTheme.typography.moneySmall,
            color = muted,
        )
        Meter(spent.amount, budget.total.amount, over = over != null)
        if (over != null) {
            Text(
                stringResource(R.string.ext_budget_over, over.format()),
                style = TripTheme.typography.bodySmall,
                color = TripTheme.colors.warning,
            )
        }
        if (budget.missingFxCurrencies.isNotEmpty()) {
            Text(stringResource(R.string.iti_budget_missing_fx), style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
        }
    }
}

/**
 * "Khoản dự kiến" (FR-MAP-23, wireframe 05): head = title, "{n} ngày · {n} khoản", bold total on the right; one
 * collapsible day block per day. Opens on [openDate] (today while the trip is ongoing) or the first day.
 * "Ghi chi" prefills SCR-011; hidden when the user cannot add expenses. The SCR-005 variant (itinerary feature) opens
 * the line's place instead and can show a single day; kept separate because rows, head and opening day differ.
 */
@Composable
internal fun PlannedBudgetSheet(
    budget: PlannedBudget,
    canRecord: Boolean,
    openDate: LocalDate?,
    onRecord: (Place, BudgetLine) -> Unit,
    onDismiss: () -> Unit,
) {
    val locale = appLocale()
    val initial = budget.days.indexOfFirst { it.day.date == openDate }.takeIf { it >= 0 } ?: 0
    var open by rememberSaveable { mutableStateOf(setOf(initial)) }
    FullScreenSheet(
        title = stringResource(R.string.ext_budget_sheet_title),
        subtitle = pluralStringResource(
            R.plurals.ext_budget_sheet_summary, budget.days.size, budget.days.size,
            pluralStringResource(R.plurals.ext_budget_sheet_summary_n, budget.lineCount, budget.lineCount),
        ),
        onClose = onDismiss,
        trailing = { SheetHeadTotal(budget.total.format(), label = stringResource(R.string.csv_row_total)) },
    ) {
        if (budget.missingFxCurrencies.isNotEmpty()) HelpText(stringResource(R.string.iti_budget_missing_fx))
        budget.days.forEachIndexed { index, day ->
            val lines = day.lineCount
            val expanded = index in open
            val date = TripDateFormat.weekdayShort(day.day.date, locale) + " " + TripDateFormat.dayMonth(day.day.date, locale)
            val title = stringResource(R.string.iti_day_label, day.day.index)
            val spoken = pluralStringResource(R.plurals.ext_budget_day_a11y, lines, lines, title, date, day.total.format()) + ", " +
                stringResource(if (expanded) R.string.ext_budget_day_expanded else R.string.ext_budget_day_collapsed)
            DayBlock(
                title = title,
                subtitle = pluralStringResource(R.plurals.ext_budget_day_meta, lines, lines, date),
                total = day.total.format(),
                expanded = expanded,
                onToggle = { open = if (expanded) open - index else open + index },
                modifier = Modifier.semantics { contentDescription = spoken },
            ) {
                // Wireframe `.dayblock .list`: lines split by outline-variant dividers.
                val rows = day.places.flatMap { pb -> pb.lines.map { pb.place to it } }
                rows.forEachIndexed { i, (place, line) ->
                    if (i > 0) ListDivider()
                    PlannedLineRow(place, line, budget.activeMembers, canRecord, onRecord)
                }
            }
        }
        // Budget items of a trip without dates: no day block.
        budget.undated.flatMap { pb -> pb.lines.map { pb.place to it } }.forEach { (place, line) ->
            PlannedLineRow(place, line, budget.activeMembers, canRecord, onRecord)
        }
    }
}

@Composable
private fun PlannedLineRow(place: Place, line: BudgetLine, memberCount: Int, canRecord: Boolean, onRecord: (Place, BudgetLine) -> Unit) {
    val origin = if (place.kind == PlaceKind.BUDGET_ITEM) stringResource(R.string.psr_mode_budget_item) else place.name
    val detail = when (line.cost.type) {
        CostType.PER_PERSON -> stringResource(R.string.ext_budget_line_per_person, origin, line.cost.amount.format(), memberCount.toString())
        CostType.TOTAL -> origin
    }
    ListRow(
        title = line.cost.label ?: place.name,
        subtitle = detail,
        kind = ListRowKind.List,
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
