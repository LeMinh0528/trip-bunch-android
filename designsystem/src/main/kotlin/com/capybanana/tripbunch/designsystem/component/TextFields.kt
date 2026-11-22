package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Text field (DESIGN "Inputs"): white, hairline, 12dp radius; focus = teal border; error = red border,
 * red-soft fill and the message right under it (E1). Label above is optional; helper / counter below.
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
    textStyle: TextStyle = TripTheme.typography.body,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val errorText = error
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        label?.let { FieldLabel(it, trailing = labelTrailing) }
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
                FieldFrame(focused = focused, isError = error != null, enabled = enabled) {
                    leadingIcon?.let { Icon(it, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted, modifier = Modifier.size(FIELD_ICON)) }
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(placeholder, style = textStyle, color = TripTheme.colors.onSurfaceMuted)
                        }
                        inner()
                    }
                    when {
                        trailing != null -> trailing()
                        focused && value.isNotEmpty() && enabled && !readOnly -> ClearButton { onValueChange("") }
                    }
                }
            },
        )
        when {
            error != null -> ErrorText(error)
            helper != null || counter != null -> HelpText(helper, counter)
        }
    }
}

/** The bordered box shared by text fields, select fields and the amount field. */
@Composable
internal fun FieldFrame(
    focused: Boolean,
    isError: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = TripTheme.colors
    val shape = RoundedCornerShape(TripTheme.radius.md)
    val borderColor = when {
        isError -> colors.negative
        focused -> colors.primary
        else -> colors.outline
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = FIELD_HEIGHT)
            .clip(shape)
            .background(if (isError) colors.negativeContainer else colors.surface)
            .border(if (focused || isError) 1.5.dp else 1.dp, borderColor, shape)
            .then(if (enabled) Modifier else Modifier.alpha(DISABLED_FIELD_ALPHA))
            .padding(horizontal = TripTheme.spacing.md, vertical = TripTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        content = content,
    )
}

@Composable
private fun ClearButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(FIELD_ICON + TripTheme.spacing.md)) {
        Icon(TripIcons.Clear, contentDescription = stringResource(R.string.ds_clear_text), tint = TripTheme.colors.onSurfaceMuted)
    }
}

/** Field label above an input (13 / 600, ink) with optional "Tuỳ chọn" on the right. */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = TripTheme.typography.label, color = TripTheme.colors.onSurface, modifier = Modifier.weight(1f))
        trailing?.let { Text(it, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted) }
    }
}

/** Info line under a field: hint on the left, counter ("6 / 100") on the right. */
@Composable
fun HelpText(text: String?, counter: String? = null, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        if (text != null) {
            Icon(TripIcons.Info, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted, modifier = Modifier.size(14.dp).padding(top = 2.dp))
            Text(text, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted, modifier = Modifier.weight(1f))
        } else {
            Box(Modifier.weight(1f))
        }
        counter?.let { Text(it, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted) }
    }
}

/** Red message right under the faulty field (E1). */
@Composable
fun ErrorText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = TripTheme.typography.caption, color = TripTheme.colors.negative, modifier = modifier)
}

internal val FIELD_HEIGHT = 48.dp
internal val FIELD_ICON = 20.dp
private const val DISABLED_FIELD_ALPHA = 0.5f

@TripPreviews
@Composable
private fun TextFieldsPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
        TripTextField("", {}, label = "Tiêu đề", placeholder = "Tên nơi muốn đến")
        TripTextField("Đà Lạt", {}, label = "Điểm đến", labelTrailing = "Tuỳ chọn", helper = "Hiện trên thẻ trip.", counter = "6 / 100")
        TripTextField("Lan", {}, error = "Tên này đã có trong nhóm", leadingIcon = TripIcons.UserPlus)
        TripTextField("", {}, placeholder = "Ghi chú", singleLine = false, minLines = 3)
    }
}
