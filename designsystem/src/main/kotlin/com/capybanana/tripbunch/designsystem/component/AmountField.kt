package com.capybanana.tripbunch.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Big amount input + currency picker ("25.00 | USD ▾"). [text] is what the user typed; the screen parses it with
 * `MoneyFormat.parse` into minor units. [onCurrencyClick] null = currency locked (base currency with expenses).
 */
@Composable
fun AmountField(
    text: String,
    onTextChange: (String) -> Unit,
    currency: CurrencyCode,
    onCurrencyClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "0",
    error: String? = null,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val currencyLabel = stringResource(R.string.ds_currency_sheet_title)
    val amountField = @Composable { fieldModifier: Modifier ->
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                enabled = enabled,
                singleLine = true,
                textStyle = TripTheme.typography.amount.copy(color = TripTheme.colors.onSurface),
                cursorBrush = SolidColor(TripTheme.colors.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                interactionSource = interaction,
                modifier = fieldModifier,
                decorationBox = { inner ->
                    FieldFrame(focused = focused, isError = error != null, enabled = enabled, label = label) {
                        Box {
                            if (text.isEmpty()) Text(placeholder, style = TripTheme.typography.amount, color = TripTheme.colors.onSurfaceVariant)
                            inner()
                        }
                    }
                },
            )
    }
    val currencyField = @Composable { fieldModifier: Modifier ->
            FieldFrame(
                focused = false,
                isError = false,
                enabled = enabled && onCurrencyClick != null,
                modifier = fieldModifier
                    .clickable(enabled = enabled && onCurrencyClick != null, role = Role.Button) { onCurrencyClick?.invoke() }
                    .semantics { contentDescription = "$currencyLabel, ${currency.code}" },
                trailing = if (onCurrencyClick != null) {
                    @Composable { FieldIcon(TripIcons.ChevronDown) }
                } else {
                    null
                },
            ) {
                Text(currency.code, style = TripTheme.typography.titleMedium, color = TripTheme.colors.onSurface)
            }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        if (TripTheme.isLargeFont) {
            // 200% font (11-adapt §B): Số tiền and Tiền tệ stack, each full width.
            Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
                amountField(Modifier.fillMaxWidth())
                currencyField(Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
                amountField(Modifier.weight(1f))
                currencyField(Modifier.width(CURRENCY_WIDTH).fillMaxHeight())
            }
        }
        error?.let { ErrorText(it) }
    }
}

private val CURRENCY_WIDTH = 96.dp

@TripPreviews
@Composable
private fun AmountFieldPreview() = TripPreview {
    Column(Modifier.fillMaxWidth().padding(TripTheme.spacing.lg)) {
        AmountField("25.00", {}, CurrencyCode.USD, onCurrencyClick = {}, label = "Số tiền")
        AmountField("1.500.000.000", {}, CurrencyCode.VND, onCurrencyClick = null, error = "Nhập số tiền")
    }
}
