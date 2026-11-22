package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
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

/** Field that opens a picker (currency, date, time, day). Looks like a text field with a trailing chevron. */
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
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        label?.let { FieldLabel(it) }
        FieldFrame(
            focused = false,
            isError = error != null,
            enabled = enabled,
            modifier = Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        ) {
            leadingIcon?.let { Icon(it, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted, modifier = Modifier.size(FIELD_ICON)) }
            Text(
                text = value ?: placeholder.orEmpty(),
                style = TripTheme.typography.body,
                color = if (value != null) TripTheme.colors.onSurface else TripTheme.colors.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            trailingIcon?.let { Icon(it, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted, modifier = Modifier.size(FIELD_ICON)) }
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
