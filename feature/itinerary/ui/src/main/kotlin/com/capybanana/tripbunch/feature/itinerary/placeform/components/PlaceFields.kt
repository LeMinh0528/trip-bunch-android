package com.capybanana.tripbunch.feature.itinerary.placeform.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.CategoryField
import com.capybanana.tripbunch.designsystem.component.FieldLabel
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormIntent
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormSheet
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormUiState
import com.capybanana.tripbunch.feature.itinerary.placeform.components.CostLineEditor
import com.capybanana.tripbunch.itinerary.domain.PlaceDraftError
import com.capybanana.tripbunch.itinerary.domain.PlaceRules

@Composable
internal fun PlaceFields(state: PlaceFormUiState, onIntent: (PlaceFormIntent) -> Unit) {
    val errors = state.errors
    TripTextField(
        value = state.name,
        onValueChange = { onIntent(PlaceFormIntent.NameChanged(it)) },
        label = stringResource(R.string.psr_field_title),
        placeholder = stringResource(R.string.psr_field_title_placeholder),
        error = nameError(errors),
    )
    TripTextField(
        value = state.note,
        onValueChange = { onIntent(PlaceFormIntent.NoteChanged(it)) },
        label = stringResource(R.string.psr_field_note),
        placeholder = stringResource(R.string.psr_field_note_placeholder),
        singleLine = false,
        minLines = 3,
    )
    TripTextField(
        value = state.url,
        onValueChange = { onIntent(PlaceFormIntent.UrlChanged(it)) },
        label = stringResource(R.string.psr_field_url),
        placeholder = stringResource(R.string.psr_field_url_placeholder),
        error = if (PlaceDraftError.URL_INVALID in errors) stringResource(R.string.psr_error_url) else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
    )
    CategoryField(
        selected = state.category,
        onSelect = { onIntent(PlaceFormIntent.CategorySelected(it)) },
        onSeeAll = { onIntent(PlaceFormIntent.OpenSheet(PlaceFormSheet.Category)) },
        label = stringResource(R.string.psr_field_category),
    )
    var addressFocused by remember { mutableStateOf(false) }
    TripTextField(
        value = state.address,
        onValueChange = { onIntent(PlaceFormIntent.AddressChanged(it)) },
        modifier = Modifier.onFocusChanged { focus ->
            if (addressFocused && !focus.hasFocus) onIntent(PlaceFormIntent.AddressFocusLost)
            addressFocused = focus.hasFocus
        },
        label = stringResource(R.string.psr_field_address),
        placeholder = stringResource(R.string.psr_field_address_placeholder),
        singleLine = false,
    )
    LocationPreview(state, onIntent)
    TimeCard(state, onIntent)
    FieldLabel(stringResource(R.string.psr_field_cost), trailing = stringResource(R.string.psr_field_optional))
    if (state.isWishlistTarget) HelpText(stringResource(R.string.psr_cost_wishlist_hint))
    state.costs.forEach { line ->
        CostLineEditor(
            line = line,
            showError = state.showErrors,
            onLabelChange = { onIntent(PlaceFormIntent.CostLabelChanged(line.key, it)) },
            onAmountChange = { text, minor -> onIntent(PlaceFormIntent.CostAmountChanged(line.key, text, minor)) },
            onCurrencyClick = { onIntent(PlaceFormIntent.OpenSheet(PlaceFormSheet.Currency(line.key))) },
            onTypeChange = { onIntent(PlaceFormIntent.CostTypeChanged(line.key, it)) },
            onRemove = { onIntent(PlaceFormIntent.RemoveCost(line.key)) },
        )
    }
    if (state.costs.size < PlaceRules.MAX_COSTS) {
        AddLineButton(stringResource(R.string.psr_cost_add_line), onClick = { onIntent(PlaceFormIntent.AddCost) })
    }
}

/** Wireframe `.addline`: dashed outline, 12dp corners, 10dp padding, 16dp "+" and 13/500 on-primary-container. */
@Composable
internal fun AddLineButton(text: String, onClick: () -> Unit) {
    val outline = TripTheme.colors.outline
    val radius = TripTheme.radius.md
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius))
            .drawBehind {
                drawRoundRect(
                    outline,
                    cornerRadius = CornerRadius(radius.toPx()),
                    style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(TripIcons.Plus, contentDescription = null, tint = TripTheme.colors.onPrimaryContainer, modifier = Modifier.size(16.dp))
        Text(text, style = TripTheme.typography.labelLarge.copy(fontSize = 14.sp, letterSpacing = 0.sp), color = TripTheme.colors.onPrimaryContainer)
    }
}

@Composable
internal fun nameError(errors: Set<PlaceDraftError>): String? = when {
    PlaceDraftError.NAME_REQUIRED in errors -> stringResource(R.string.psr_error_name_required)
    PlaceDraftError.NAME_TOO_LONG in errors -> stringResource(R.string.psr_error_name_required)
    else -> null
}
