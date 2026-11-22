package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Signature card: caption ("Bạn đang được nợ") over the hero balance, signed and coloured, chevron to the breakdown.
 * [leading] shows the member avatar on SCR-014.
 */
@Composable
fun BalanceCard(
    label: String,
    balance: Money,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    HighlightPanel(modifier.semantics(mergeDescendants = true) { }, onClick = onClick) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f)) {
                Text(label, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
                BalanceText(balance, style = TripTheme.typography.amountHero)
            }
            if (onClick != null) Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted)
        }
    }
}

@TripPreviews
@Composable
private fun BalanceCardPreview() = TripPreview {
    BalanceCard("Bạn đang được nợ", Money(350_000, CurrencyCode.VND), onClick = {})
}
