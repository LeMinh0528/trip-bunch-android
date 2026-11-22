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

/** Sentence-case muted label above a panel ("Từng người", "Cách chia"), with an optional right side. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: (@Composable RowScope.() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(top = TripTheme.spacing.sm, bottom = TripTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = TripTheme.typography.label,
            color = TripTheme.colors.onSurfaceMuted,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing?.invoke(this)
    }
}

/** Right side of [SectionHeader] as plain muted text ("Còn lại", "2 trip"). */
@Composable
fun SectionHeaderValue(text: String) {
    Text(text, style = TripTheme.typography.label, color = TripTheme.colors.onSurfaceMuted)
}

@TripPreviews
@Composable
private fun SectionHeaderPreview() = TripPreview {
    SectionHeader("Từng người") { SectionHeaderValue("Còn lại") }
}
