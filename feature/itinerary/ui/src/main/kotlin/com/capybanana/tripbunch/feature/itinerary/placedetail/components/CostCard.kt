package com.capybanana.tripbunch.feature.itinerary.placedetail.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

/**
 * "Chi phí dự kiến": one line per cost, the sum on top when all lines share a currency, and
 * "= x cho n người" when some lines are per person. Wishlist items add the "not in budget" hint.
 */
@Composable
internal fun CostCard(costs: List<EstimatedCost>, activeMembers: Int, inWishlist: Boolean, modifier: Modifier = Modifier) {
    val currency = costs.map { it.amount.currency }.distinct().singleOrNull()
    Panel(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.psr_field_cost), style = TripTheme.typography.bodyStrong, modifier = Modifier.weight(1f))
            if (currency != null && costs.size > 1) {
                Text(
                    "${stringResource(R.string.plc_cost_sum)} ${Money(costs.sumOf { it.amount.amount }, currency).format()}",
                    style = TripTheme.typography.moneyStrong,
                )
            }
        }
        costs.forEach { cost ->
            Row(Modifier.padding(top = TripTheme.spacing.xs)) {
                Text(cost.label.orEmpty(), style = TripTheme.typography.body, modifier = Modifier.weight(1f))
                Text(costText(cost), style = TripTheme.typography.money, color = TripTheme.colors.onSurfaceMuted)
            }
        }
        if (currency != null && costs.any { it.type == CostType.PER_PERSON } && activeMembers > 0) {
            val total = Money(costs.sumOf { PlannedBudgetCalculator.lineTotal(it, activeMembers).amount }, currency)
            Text(
                stringResource(R.string.plc_cost_line_per_person_total, total.format(), activeMembers),
                style = TripTheme.typography.caption,
                color = TripTheme.colors.onSurfaceMuted,
            )
        }
        if (inWishlist) Text(stringResource(R.string.plc_cost_wishlist_hint), style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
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
