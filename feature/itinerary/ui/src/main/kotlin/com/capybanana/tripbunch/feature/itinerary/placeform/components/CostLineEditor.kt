package com.capybanana.tripbunch.feature.itinerary.placeform.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AmountField
import com.capybanana.tripbunch.designsystem.component.ErrorText
import com.capybanana.tripbunch.designsystem.component.SegmentPlacement
import com.capybanana.tripbunch.designsystem.component.SegmentedControl
import com.capybanana.tripbunch.designsystem.component.TopBarIconButton
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.format.MoneyFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.placeform.CostLineInput
import com.capybanana.tripbunch.itinerary.domain.model.CostType

/**
 * One planned cost (SCR-007 "Chi phí dự kiến"): label + delete, amount + currency, Tổng / Theo đầu người.
 * [showLabel] = false for a budget item, which has exactly one unlabeled cost.
 */
@Composable
internal fun CostLineEditor(
    line: CostLineInput,
    showError: Boolean,
    onLabelChange: (String) -> Unit,
    onAmountChange: (text: String, minor: Long?) -> Unit,
    onCurrencyClick: () -> Unit,
    onTypeChange: (CostType) -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    onRemove: (() -> Unit)? = null,
    /** Budget item (wireframe): no card frame, amount field labelled "Chi phí dự kiến", tray segmented. */
    amountLabel: String? = null,
) {
    val framed = amountLabel == null
    val locale = appLocale()
    val shape = RoundedCornerShape(TripTheme.radius.md)
    Column(
        modifier
            .fillMaxWidth()
            .then(
                if (framed) {
                    // Wireframe `.cline`: white, 1dp outline-variant ring, 12dp corners and padding, 8dp gaps.
                    Modifier.clip(shape)
                        .background(TripTheme.colors.surfaceContainerLowest)
                        .border(1.dp, TripTheme.colors.outlineVariant, shape)
                        .padding(TripTheme.spacing.md)
                } else {
                    Modifier
                },
            ),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        if (showLabel) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TripTextField(
                    value = line.label,
                    onValueChange = onLabelChange,
                    placeholder = stringResource(R.string.psr_cost_line_label),
                    modifier = Modifier.weight(1f),
                )
                onRemove?.let { TopBarIconButton(TripIcons.Delete, stringResource(R.string.psr_cost_remove_line), it) }
            }
        }
        AmountField(
            // Edit mode starts with a stored amount and no typed text: show it formatted.
            text = line.amountText.ifEmpty { line.amountMinor?.let { MoneyFormat.formatNumber(it, line.currency, locale) }.orEmpty() },
            onTextChange = { onAmountChange(it, MoneyFormat.parse(it, line.currency, locale)) },
            currency = line.currency,
            onCurrencyClick = onCurrencyClick,
            label = amountLabel,
        )
        SegmentedControl(
            options = listOf(stringResource(R.string.psr_cost_type_total), stringResource(R.string.psr_cost_type_per_person)),
            selectedIndex = line.type.ordinal,
            onSelect = { onTypeChange(CostType.entries[it]) },
            placement = if (framed) SegmentPlacement.Card else SegmentPlacement.Tray,
            small = framed,
        )
        if (showError && (!line.isValid || (showLabel && line.label.isBlank()))) ErrorText(stringResource(R.string.psr_error_cost_line))
    }
}

@TripPreviews
@Composable
private fun CostLineEditorPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        CostLineEditor(
            CostLineInput(1, "Vé vào cổng", "30.000", 30_000, CurrencyCode.VND, CostType.PER_PERSON),
            showError = false, onLabelChange = {}, onAmountChange = { _, _ -> }, onCurrencyClick = {}, onTypeChange = {}, onRemove = {},
        )
        CostLineEditor(
            CostLineInput(2, "", "", null, CurrencyCode.USD),
            showError = true, onLabelChange = {}, onAmountChange = { _, _ -> }, onCurrencyClick = {}, onTypeChange = {}, onRemove = {},
        )
    }
}
