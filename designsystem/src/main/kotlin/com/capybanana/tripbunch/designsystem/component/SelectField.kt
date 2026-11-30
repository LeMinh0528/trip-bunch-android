package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** Field that opens a picker (currency, date, time, day): a [TripTextField]-looking box with the label inside. */
@Composable
fun SelectField(
    value: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = TripIcons.ChevronDown,
    error: String? = null,
    enabled: Boolean = true,
    compact: Boolean = false,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        FieldFrame(
            focused = false,
            isError = error != null,
            enabled = enabled,
            label = label,
            compact = compact,
            modifier = Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            leading = leadingIcon?.let { icon -> @Composable { FieldIcon(icon) } },
            // FieldFrame keeps only xs at the end (sized for a 48dp icon button); a bare chevron / lock needs the full lg.
            trailing = trailingIcon?.let { icon -> @Composable { FieldIcon(icon, Modifier.padding(end = TripTheme.spacing.lg - TripTheme.spacing.xs)) } },
        ) {
            Text(
                text = value ?: placeholder.orEmpty(),
                style = if (compact) TripTheme.typography.bodyMedium else TripTheme.typography.bodyLarge,
                color = if (value != null) TripTheme.colors.onSurface else TripTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        error?.let { ErrorText(it) }
    }
}

@TripPreviews
@Composable
private fun SelectFieldPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
        SelectField("VND · Đồng Việt Nam", {}, label = "Tiền tệ chính")
        SelectField(null, {}, label = "Ngày bắt đầu", placeholder = "dd/mm/yyyy", leadingIcon = TripIcons.Calendar, trailingIcon = null)
    }
}
