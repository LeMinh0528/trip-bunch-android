package com.capybanana.tripbunch.feature.itinerary.placedetail.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.component.ListDivider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.itinerary.domain.PlannedBudgetCalculator
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.EstimatedCost
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * "Chi phí dự kiến": one line per cost, the sum on top when all lines share a currency, and
 * "= x cho n người" when some lines are per person. Wishlist items add the "not in budget" hint.
 */
@Composable
internal fun CostCard(costs: List<EstimatedCost>, activeMembers: Int, inWishlist: Boolean, modifier: Modifier = Modifier) {
    val currency = costs.map { it.amount.currency }.distinct().singleOrNull()
    // Wireframe `.card.costs`: "Chi phí dự kiến" + bold sum, then each line between dividers (6dp padding, value 12 muted).
    val sameType = costs.map { it.type }.distinct().singleOrNull()
    Panel(modifier) {
        Row(Modifier.padding(bottom = TripComponents.CostRow.paddingV), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.psr_field_cost), style = TripTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (currency != null && sameType != null && costs.size > 1) {
                val sum = Money(costs.sumOf { it.amount.amount }, currency).format()
                Text(
                    if (sameType == CostType.PER_PERSON) stringResource(R.string.iti_cost_per_person, sum) else sum,
                    style = TripTheme.typography.moneyStrong,
                )
            }
        }
        costs.forEach { cost ->
            ListDivider()
            Row(Modifier.padding(vertical = TripComponents.CostRow.paddingV), verticalAlignment = Alignment.CenterVertically) {
                Text(cost.label.orEmpty(), style = TripTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(costText(cost), style = TripTheme.typography.moneySmall, color = TripTheme.colors.onSurfaceVariant)
            }
        }
        if (currency != null && costs.any { it.type == CostType.PER_PERSON } && activeMembers > 0) {
            val total = Money(costs.sumOf { PlannedBudgetCalculator.lineTotal(it, activeMembers).amount }, currency)
            Text(
                pluralStringResource(R.plurals.plc_cost_group_total, activeMembers, activeMembers, total.format()),
                style = TripTheme.typography.bodySmall,
                color = TripTheme.colors.onSurfaceVariant,
            )
        }
        if (inWishlist) Text(stringResource(R.string.plc_cost_wishlist_hint), style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
    }
}


@Composable
internal fun costText(cost: EstimatedCost): String = when (cost.type) {
    CostType.TOTAL -> cost.amount.format()
    CostType.PER_PERSON -> stringResource(R.string.iti_cost_per_person, cost.amount.format())
}

@TripPreviews
@Composable
private fun CostCardPreview() = TripPreview {
    CostCard(PreviewData.place.estimatedCosts, activeMembers = 4, inWishlist = false)
}
