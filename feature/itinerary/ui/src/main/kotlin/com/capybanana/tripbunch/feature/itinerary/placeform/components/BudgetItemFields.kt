package com.capybanana.tripbunch.feature.itinerary.placeform.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.feature.itinerary.placeform.BUDGET_KEY
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormIntent
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormSheet
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormUiState
import com.capybanana.tripbunch.feature.itinerary.placeform.components.CostLineEditor
import com.capybanana.tripbunch.feature.itinerary.placeform.components.nameError

@Composable
internal fun BudgetItemFields(state: PlaceFormUiState, onIntent: (PlaceFormIntent) -> Unit) {
    HelpText(stringResource(R.string.psr_budget_item_info))
    TripTextField(
        value = state.name,
        onValueChange = { onIntent(PlaceFormIntent.NameChanged(it)) },
        label = stringResource(R.string.psr_budget_item_name),
        placeholder = stringResource(R.string.psr_budget_item_hint),
        error = nameError(state.errors),
    )
    CostLineEditor(
        amountLabel = stringResource(R.string.psr_field_cost),
        line = state.budgetCost,
        showError = state.showErrors,
        showLabel = false,
        onLabelChange = {},
        onAmountChange = { text, minor -> onIntent(PlaceFormIntent.CostAmountChanged(BUDGET_KEY, text, minor)) },
        onCurrencyClick = { onIntent(PlaceFormIntent.OpenSheet(PlaceFormSheet.Currency(BUDGET_KEY))) },
        onTypeChange = { onIntent(PlaceFormIntent.CostTypeChanged(BUDGET_KEY, it)) },
    )
}
