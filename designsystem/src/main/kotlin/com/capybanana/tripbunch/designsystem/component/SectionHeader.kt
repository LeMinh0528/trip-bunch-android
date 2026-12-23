package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Group heading above a list / card (design-01 `.k`: ink 16/22 bold −0.01em, 8dp above, nothing below — the
 * parent's 8dp gap separates it from the card) ("Từng người", "Cách chia"), with an optional right side.
 */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: (@Composable RowScope.() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(top = TripTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = TripTheme.typography.titleMonth.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em),
            color = TripTheme.colors.onSurface,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing?.invoke(this)
    }
}

/** Right side of [SectionHeader] ("Còn lại", "2 chuyến"): design-01 second `.k` = Label Small, on-surface-variant. */
@Composable
fun SectionHeaderValue(text: String) {
    Text(text, style = TripTheme.typography.labelSmall, color = TripTheme.colors.onSurfaceVariant)
}

@TripPreviews
@Composable
private fun SectionHeaderPreview() = TripPreview {
    SectionHeader("Từng người") { SectionHeaderValue("Còn lại") }
}
