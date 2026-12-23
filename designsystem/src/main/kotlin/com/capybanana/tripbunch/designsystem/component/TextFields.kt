package com.capybanana.tripbunch.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * Tap on empty space = clear focus (closes the keyboard). Taps that a child consumes (buttons, rows, text fields)
 * and drags (scroll) never reach it, so they work as before. Set on the app root and inside every sheet / dialog
 * (separate windows, own focus manager).
 */
fun Modifier.clearFocusOnTap(): Modifier = composed {
    val focusManager = LocalFocusManager.current
    pointerInput(focusManager) { detectTapGestures { focusManager.clearFocus() } }
}

/**
 * TripBunch text field (DESIGN "Inputs", not the M3 outlined one): white, 1dp outline-variant, 16dp corners, the
 * [label] (Label Medium) sits inside at the top-left above the Body Large value. Focus = 2dp primary border and
 * primary label; error = 2dp error border, error-container wash, error label and the message right under it (E1).
 * [compact] = two fields side by side (12dp padding, Body Medium).
 */
@Composable
fun TripTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    labelTrailing: String? = null,
    placeholder: String? = null,
    error: String? = null,
    helper: String? = null,
    counter: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    compact: Boolean = false,
    textStyle: TextStyle = if (compact) TripTheme.typography.bodyMedium else TripTheme.typography.bodyLarge,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val errorText = error
    val clear: @Composable () -> Unit = { ClearButton { onValueChange("") } }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            readOnly = readOnly,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = textStyle.copy(color = TripTheme.colors.onSurface),
            cursorBrush = SolidColor(TripTheme.colors.primary),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth().semantics { errorText?.let { error(it) } },
            decorationBox = { inner ->
                FieldFrame(
                    focused = focused,
                    isError = error != null,
                    enabled = enabled,
                    label = label,
                    labelTrailing = labelTrailing,
                    compact = compact,
                    leading = leadingIcon?.let { icon -> @Composable { FieldIcon(icon) } },
                    trailing = trailing ?: if (focused && value.isNotEmpty() && enabled && !readOnly) clear else null,
                ) {
                    Column {
                        Box {
                            if (value.isEmpty() && placeholder != null) {
                                Text(placeholder, style = textStyle, color = TripTheme.colors.onSurfaceVariant, maxLines = if (singleLine) 1 else Int.MAX_VALUE)
                            }
                            inner()
                        }
                        // Multi-line: the counter sits inside the box, bottom-right (wireframe 03 Lời nhắn, 2026-12-13).
                        if (!singleLine && counter != null) {
                            Text(
                                counter,
                                style = TripTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = TripTheme.colors.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.End).padding(top = TripTheme.spacing.xs),
                            )
                        }
                    }
                }
            },
        )
        when {
            error != null -> ErrorText(error)
            helper != null || (singleLine && counter != null) -> HelpText(helper, counter.takeIf { singleLine })
        }
    }
}

/**
 * The white box shared by text fields, select fields and the amount field: optional [label] inside (top-left),
 * [value] below it, optional [leading] / [trailing] slots centred vertically.
 */
@Composable
internal fun FieldFrame(
    focused: Boolean,
    isError: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    label: String? = null,
    labelTrailing: String? = null,
    compact: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    value: @Composable () -> Unit,
) {
    val colors = TripTheme.colors
    val shape = RoundedCornerShape(TripTheme.radius.textField)
    val strong = focused || isError
    val borderColor = when {
        isError -> colors.error
        focused -> colors.primary
        else -> colors.outlineVariant
    }
    val ground = if (isError) {
        colors.errorContainer.copy(alpha = if (colors.isDark) TripComponents.TextField.errorWashDark else TripComponents.TextField.errorWash).compositeOver(colors.surfaceContainerLowest)
    } else {
        colors.surfaceContainerLowest
    }
    val horizontal = if (compact) TripTheme.spacing.md else TripTheme.spacing.lg
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = if (label != null) TripComponents.TextField.labelledHeight else TripTheme.sizes.textField)
            .clip(shape)
            .background(ground)
            .border(if (strong) TripComponents.TextField.strongBorder else 1.dp, borderColor, shape)
            .then(if (enabled) Modifier else Modifier.alpha(TripTheme.stateLayer.disabledContent))
            .padding(start = horizontal, end = if (trailing != null) TripTheme.spacing.xs else horizontal),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) TripTheme.spacing.sm else TripTheme.spacing.md),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f).padding(vertical = TripTheme.spacing.sm)) {
            if (label != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        label,
                        style = TripTheme.typography.labelMedium,
                        color = when {
                            isError -> colors.error
                            focused -> colors.primary
                            else -> colors.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    labelTrailing?.let {
                        Text(
                            it,
                            style = TripTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(start = TripTheme.spacing.sm),
                        )
                    }
                }
                Box(Modifier.padding(top = TripComponents.TextField.labelGap)) { value() }
            } else {
                value()
            }
        }
        trailing?.invoke()
    }
}

@Composable
internal fun FieldIcon(icon: ImageVector, modifier: Modifier = Modifier) {
    Icon(icon, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = modifier.size(TripTheme.sizes.icon))
}

@Composable
private fun ClearButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(TripIcons.Clear, contentDescription = stringResource(R.string.ds_clear_text), tint = TripTheme.colors.onSurfaceVariant)
    }
}

/** Label above a non-text input group (icon picker, colour row, split list): Label Large, on-surface. */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = TripTheme.typography.labelLarge, color = TripTheme.colors.onSurface, modifier = Modifier.weight(1f))
        trailing?.let { Text(it, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant) }
    }
}

/** Info line under a field: 14dp info icon + hint on the left, counter ("6 / 100") on the right. */
@Composable
fun HelpText(text: String?, counter: String? = null, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(TripComponents.TextField.helpGap)) {
        if (text != null) {
            Icon(TripIcons.Info, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = Modifier.padding(top = 1.dp).size(TripComponents.TextField.helpIcon))
            Text(text, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant, modifier = Modifier.weight(1f))
        } else {
            Box(Modifier.weight(1f))
        }
        counter?.let { Text(it, style = TripTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = TripTheme.colors.onSurfaceVariant) }
    }
}

/** Error message right under the faulty field (E1), aligned with the field text. */
@Composable
fun ErrorText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = TripTheme.typography.bodySmall, color = TripTheme.colors.error, modifier = modifier.padding(start = TripTheme.spacing.lg))
}


@TripPreviews
@Composable
private fun TextFieldsPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
        TripTextField("", {}, label = "Tiêu đề", placeholder = "Tên nơi muốn đến")
        TripTextField("Đà Lạt", {}, label = "Điểm đến", labelTrailing = "Tuỳ chọn", helper = "Hiện trên thẻ chuyến đi.", counter = "6 / 100")
        TripTextField("Lan", {}, label = "Tên", error = "Tên này đã có trong nhóm", leadingIcon = TripIcons.UserPlus)
        TripTextField("", {}, placeholder = "Ghi chú", singleLine = false, minLines = 3)
    }
}
