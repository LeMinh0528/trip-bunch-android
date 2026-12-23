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
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** Row metrics of the two wireframe list kinds. */
enum class ListRowKind {
    /** `.group > .row`: 56dp min, 8dp vertical padding. */
    Group,

    /** `.list > .row` (balances, plan, expenses): no minimum, 12dp vertical padding (40dp avatar → 64dp). */
    List,
}

/** List item: optional leading, title (+ [titleExtra] inline, e.g. "(bạn)") + optional subtitle / [below], optional trailing. */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleStyle: TextStyle = TripTheme.typography.bodyMedium,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    kind: ListRowKind = ListRowKind.Group,
    titleExtra: String? = null,
    below: (@Composable () -> Unit)? = null,
) {
    // Wireframe `.group > .row` is 56dp min even with two lines (not M3's 72).
    val minHeight = if (kind == ListRowKind.List) 0.dp else TripTheme.sizes.listItemOneLine
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = if (kind == ListRowKind.List) TripTheme.spacing.md else TripTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            val ink = titleStyle.color.takeOrElse { TripTheme.colors.onSurface }
            if (titleExtra == null) {
                Text(title, style = titleStyle, color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            } else {
                // "Minh (bạn)": the extra is a muted 12/16 `.m` span.
                val muted = TripTheme.colors.onSurfaceVariant
                val small = TripTheme.typography.bodySmall
                Text(
                    buildAnnotatedString {
                        append(title)
                        append(' ')
                        withStyle(SpanStyle(color = muted, fontSize = small.fontSize, letterSpacing = small.letterSpacing)) { append(titleExtra) }
                    },
                    style = titleStyle,
                    color = ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            subtitle?.let { Text(it, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant) }
            below?.invoke()
        }
        trailing?.invoke(this)
    }
}

/** Settings-style row: 40dp round icon tile, label, value, 22dp chevron. [danger] = error container tile, error label. */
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
        titleStyle = if (danger) {
            TripTheme.typography.titleSmall.copy(color = TripTheme.colors.error)
        } else {
            TripTheme.typography.bodyMedium.copy(color = TripTheme.colors.onSurface)
        },
        leading = { IconTile(icon, tone = if (danger) IconTileTone.Danger else IconTileTone.Neutral) },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                value?.let { Text(it, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant, maxLines = 1) }
                Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = Modifier.size(CHEVRON))
            }
        },
    )
}

/**
 * "Tổng chi ……… 6.400.000đ" (wireframe `.row.between`): label Body Small on-surface-variant (`.m`), or Title Small
 * on-surface when [strong] (`.b`). No height of its own — inside a list group pass [minHeight] = 56dp. Value is a
 * slot so it can be [MoneyText] / [BalanceText].
 */
@Composable
fun KeyValueRow(
    label: String,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    minHeight: Dp = 0.dp,
    value: @Composable () -> Unit,
) {
    val labelText = @Composable { labelModifier: Modifier ->
        Text(
            label,
            style = if (strong) TripTheme.typography.titleSmall else TripTheme.typography.bodySmall,
            color = if (strong) TripTheme.colors.onSurface else TripTheme.colors.onSurfaceVariant,
            modifier = labelModifier,
        )
    }
    // 200% font (11-adapt §B): the value drops under the label, left-aligned; nothing is cut or shrunk.
    if (TripTheme.isLargeFont) {
        Column(modifier.fillMaxWidth().heightIn(min = minHeight), verticalArrangement = Arrangement.Center) {
            labelText(Modifier)
            value()
        }
        return
    }
    Row(
        modifier.fillMaxWidth().heightIn(min = minHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md, Alignment.End),
    ) {
        labelText(Modifier.weight(1f))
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
    kind: ListRowKind = ListRowKind.Group,
    /** Wireframe pickers (currency, time zone): radio at the end of the row instead of the start. */
    radioAtEnd: Boolean = false,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = if (kind == ListRowKind.List) 0.dp else TripTheme.sizes.listItemOneLine)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = if (kind == ListRowKind.List) TripTheme.spacing.md else TripTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        val radio: @Composable () -> Unit = {
            RadioButton(
                selected = selected,
                onClick = null,
                enabled = enabled,
                colors = RadioButtonDefaults.colors(selectedColor = TripTheme.colors.primary, unselectedColor = TripTheme.colors.onSurfaceVariant),
                modifier = Modifier.size(CONTROL),
            )
        }
        if (!radioAtEnd) radio()
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurface)
            subtitle?.let { Text(it, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant) }
        }
        trailing?.invoke(this)
        if (radioAtEnd) radio()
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
    kind: ListRowKind = ListRowKind.Group,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = if (kind == ListRowKind.List) 0.dp else TripTheme.sizes.listItemOneLine)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(vertical = if (kind == ListRowKind.List) TripTheme.spacing.md else TripTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = CheckboxDefaults.colors(
                checkedColor = TripTheme.colors.primary,
                uncheckedColor = TripTheme.colors.onSurfaceVariant,
                checkmarkColor = TripTheme.colors.onPrimary,
            ),
            modifier = Modifier.size(CONTROL),
        )
        leading?.invoke()
        Text(title, style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurface, modifier = Modifier.weight(1f))
        trailing?.invoke(this)
    }
}

internal val ROW_HEIGHT = 48.dp
private val CONTROL = 20.dp
private val CHEVRON = 22.dp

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
