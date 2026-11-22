package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** Generic ≥48dp row: optional leading, title + optional subtitle, optional trailing. */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleStyle: TextStyle = TripTheme.typography.body,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = TripTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, style = titleStyle, color = titleStyle.color.takeOrElse { TripTheme.colors.onSurface }, maxLines = 2, overflow = TextOverflow.Ellipsis)
            subtitle?.let { Text(it, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted) }
        }
        trailing?.invoke(this)
    }
}

/** Settings-style row: icon tile, label, value, chevron. [danger] paints label and icon in the negative role. */
@Composable
fun SettingsRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    subtitle: String? = null,
    danger: Boolean = false,
    enabled: Boolean = true,
) {
    ListRow(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        titleStyle = TripTheme.typography.body.copy(color = if (danger) TripTheme.colors.negative else TripTheme.colors.onSurface),
        leading = { IconTile(icon, tone = if (danger) IconTileTone.Danger else IconTileTone.Neutral) },
        trailing = {
            value?.let { Text(it, style = TripTheme.typography.body, color = TripTheme.colors.onSurfaceMuted, maxLines = 1) }
            Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted)
        },
    )
}

/** "Tổng chi ……… 6.400.000đ". Value is a slot so it can be [MoneyText] / [BalanceText]. */
@Composable
fun KeyValueRow(label: String, modifier: Modifier = Modifier, strong: Boolean = false, value: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            label,
            style = if (strong) TripTheme.typography.bodyStrong else TripTheme.typography.body,
            color = if (strong) TripTheme.colors.onSurface else TripTheme.colors.onSurfaceMuted,
            modifier = Modifier.weight(1f, fill = false),
        )
        value()
    }
}

/** Single-choice row (radio left). The whole row is the touch target. */
@Composable
fun RadioRow(
    selected: Boolean,
    onClick: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = TripTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
            colors = RadioButtonDefaults.colors(selectedColor = TripTheme.colors.primary),
            modifier = Modifier.size(CONTROL),
        )
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, style = if (selected) TripTheme.typography.bodyStrong else TripTheme.typography.body, color = TripTheme.colors.onSurface)
            subtitle?.let { Text(it, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted) }
        }
        trailing?.invoke(this)
    }
}

/** Multi-choice row (checkbox left), e.g. participants of an equal split. */
@Composable
fun CheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(vertical = TripTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = CheckboxDefaults.colors(checkedColor = TripTheme.colors.primary, checkmarkColor = TripTheme.colors.onPrimary),
            modifier = Modifier.size(CONTROL),
        )
        leading?.invoke()
        Text(title, style = TripTheme.typography.body, color = TripTheme.colors.onSurface, modifier = Modifier.weight(1f))
        trailing?.invoke(this)
    }
}

internal val ROW_HEIGHT = 48.dp
private val CONTROL = 20.dp

@TripPreviews
@Composable
private fun ListRowsPreview() = TripPreview {
    GroupedSection {
        SettingsRow(TripIcons.Languages, "Ngôn ngữ", {}, value = "Tiếng Việt")
        ListDivider()
        SettingsRow(TripIcons.Delete, "Xoá tài khoản", {}, danger = true)
        ListDivider()
        RadioRow(selected = true, onClick = {}, title = "Ngày 2 · T7 13/12", subtitle = "Langbiang · 5 điểm")
        ListDivider()
        CheckboxRow(checked = true, onCheckedChange = {}, title = "Phúc")
    }
}
