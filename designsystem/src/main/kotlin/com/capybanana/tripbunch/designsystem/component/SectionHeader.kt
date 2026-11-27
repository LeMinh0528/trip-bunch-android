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
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Group heading above a list / card (wireframe `.k`: Title Small, primary, 8dp above, nothing below — the parent's
 * 8dp gap separates it from the card) ("Từng người", "Cách chia"), with an optional right side.
 */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: (@Composable RowScope.() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(top = TripTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = TripTheme.typography.titleSmall,
            color = TripTheme.colors.primary,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing?.invoke(this)
    }
}

/** Right side of [SectionHeader] ("Còn lại", "2 chuyến"): wireframe draws it as a second `.k` (Title Small, primary). */
@Composable
fun SectionHeaderValue(text: String) {
    Text(text, style = TripTheme.typography.titleSmall, color = TripTheme.colors.primary)
}

@TripPreviews
@Composable
private fun SectionHeaderPreview() = TripPreview {
    SectionHeader("Từng người") { SectionHeaderValue("Còn lại") }
}
