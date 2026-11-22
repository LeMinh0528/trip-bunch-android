package com.capybanana.tripbunch.feature.itinerary.placeform

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.CategoryField
import com.capybanana.tripbunch.designsystem.component.FieldLabel
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.SegmentedControl
import com.capybanana.tripbunch.designsystem.component.SelectField
import com.capybanana.tripbunch.designsystem.component.TopBarIconButton
import com.capybanana.tripbunch.designsystem.component.TopBarNavigation
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.common.dayWithDate
import com.capybanana.tripbunch.feature.itinerary.common.durationText
import com.capybanana.tripbunch.feature.itinerary.placeform.components.CostLineEditor
import com.capybanana.tripbunch.feature.itinerary.placeform.components.PreviewData
import com.capybanana.tripbunch.itinerary.domain.PlaceDraftError
import com.capybanana.tripbunch.itinerary.domain.PlaceRules
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind

@Composable
internal fun PlaceFormRoute(viewModel: PlaceFormViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                PlaceFormUiEffect.Close -> onClose()
                is PlaceFormUiEffect.Message -> snackbar.showActionMessage(context.getString(effect.text))
            }
        }
    }
    PlaceFormScreen(state, viewModel::onIntent, snackbar)
}

@Composable
internal fun PlaceFormScreen(
    state: PlaceFormUiState,
    onIntent: (PlaceFormIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val budget = state.kind == PlaceKind.BUDGET_ITEM
    val title = when {
        state.isEdit && budget -> R.string.psr_title_edit_budget
        state.isEdit -> R.string.psr_title_edit
        else -> R.string.psr_title
    }
    Box(Modifier.fillMaxSize().imePadding()) {
        Column(Modifier.fillMaxSize()) {
            TripTopBar(
                title = stringResource(title),
                onNavigate = { onIntent(PlaceFormIntent.Close) },
                navigation = TopBarNavigation.Close,
                subtitleContent = { if (!state.isLoading) TargetLabel(state, onClick = { onIntent(PlaceFormIntent.OpenSheet(PlaceFormSheet.Target)) }) },
                actions = {
                    if (state.isEdit && budget) {
                        TopBarIconButton(TripIcons.Delete, stringResource(R.string.psr_delete_budget_item), { onIntent(PlaceFormIntent.RequestDelete) })
                    }
                },
            )
            if (state.isLoading) {
                LoadingState()
            } else {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
                ) {
                    if (state.canChooseKind) {
                        SegmentedControl(
                            options = listOf(stringResource(R.string.psr_mode_item), stringResource(R.string.psr_mode_budget_item)),
                            selectedIndex = state.kind.ordinal,
                            onSelect = { onIntent(PlaceFormIntent.SelectKind(PlaceKind.entries[it])) },
                        )
                    }
                    if (budget) BudgetItemFields(state, onIntent) else PlaceFields(state, onIntent)
                }
                SaveFooter(state, onSave = { onIntent(PlaceFormIntent.Save) })
            }
        }
        TripSnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
    PlaceFormSheets(state, onIntent)
}

/** Top-bar subtitle "Ngày 2 ▾" / "Wishlist"; tappable only for the Owner. */
@Composable
private fun TargetLabel(state: PlaceFormUiState, onClick: () -> Unit) {
    val text = state.targetDay?.let { dayWithDate(it) } ?: stringResource(R.string.psr_target_wishlist)
    Row(
        Modifier.then(if (state.canChooseTarget) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
        if (state.canChooseTarget) Icon(TripIcons.ChevronDown, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted)
    }
}

@Composable
private fun PlaceFields(state: PlaceFormUiState, onIntent: (PlaceFormIntent) -> Unit) {
    val errors = state.errors
    TripTextField(
        value = state.name,
        onValueChange = { onIntent(PlaceFormIntent.NameChanged(it)) },
        label = stringResource(R.string.psr_field_title),
        error = nameError(errors),
    )
    TripTextField(
        value = state.note,
        onValueChange = { onIntent(PlaceFormIntent.NoteChanged(it)) },
        label = stringResource(R.string.psr_field_note),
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
    TripTextField(value = state.address, onValueChange = { onIntent(PlaceFormIntent.AddressChanged(it)) }, label = stringResource(R.string.psr_field_address))
    Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        if (!state.isWishlistTarget) {
            SelectField(
                value = state.startTime?.formatTime(),
                placeholder = stringResource(R.string.psr_duration_none),
                onClick = { onIntent(PlaceFormIntent.OpenSheet(PlaceFormSheet.StartTime)) },
                label = stringResource(R.string.psr_field_start_time),
                modifier = Modifier.weight(1f),
            )
        }
        SelectField(
            value = state.durationMin?.let { durationText(it) },
            placeholder = stringResource(R.string.psr_duration_none),
            onClick = { onIntent(PlaceFormIntent.OpenSheet(PlaceFormSheet.Duration)) },
            label = stringResource(if (state.isWishlistTarget) R.string.psr_field_duration_suggested else R.string.psr_field_duration),
            error = if (PlaceDraftError.DURATION_INVALID in errors) stringResource(R.string.psr_error_duration) else null,
            modifier = Modifier.weight(1f),
        )
    }
    FieldLabel(stringResource(R.string.psr_field_cost))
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
        TripButton(
            text = stringResource(R.string.psr_cost_add_line),
            onClick = { onIntent(PlaceFormIntent.AddCost) },
            style = TripButtonStyle.Ghost,
            icon = TripIcons.Plus,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun BudgetItemFields(state: PlaceFormUiState, onIntent: (PlaceFormIntent) -> Unit) {
    TripTextField(
        value = state.name,
        onValueChange = { onIntent(PlaceFormIntent.NameChanged(it)) },
        label = stringResource(R.string.psr_field_title),
        placeholder = stringResource(R.string.psr_budget_item_hint),
        error = nameError(state.errors),
    )
    FieldLabel(stringResource(R.string.psr_field_cost))
    CostLineEditor(
        line = state.budgetCost,
        showError = state.showErrors,
        showLabel = false,
        onLabelChange = {},
        onAmountChange = { text, minor -> onIntent(PlaceFormIntent.CostAmountChanged(BUDGET_KEY, text, minor)) },
        onCurrencyClick = { onIntent(PlaceFormIntent.OpenSheet(PlaceFormSheet.Currency(BUDGET_KEY))) },
        onTypeChange = { onIntent(PlaceFormIntent.CostTypeChanged(BUDGET_KEY, it)) },
    )
}

@Composable
private fun nameError(errors: Set<PlaceDraftError>): String? = when {
    PlaceDraftError.NAME_REQUIRED in errors -> stringResource(R.string.psr_error_name_required)
    PlaceDraftError.NAME_TOO_LONG in errors -> stringResource(R.string.psr_error_name_required)
    else -> null
}

/** Sticky white footer with the primary action; disabled with the reason when the trip is locked. */
@Composable
private fun SaveFooter(state: PlaceFormUiState, onSave: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(TripTheme.spacing.lg).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
    ) {
        if (state.isLocked) HelpText(stringResource(R.string.psr_locked_hint))
        TripButton(
            text = stringResource(R.string.psr_save),
            onClick = onSave,
            enabled = !state.isLocked,
            loading = state.isSaving,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@TripPreviews
@Composable
private fun PlaceFormOwnerPreview() = TripPreview { PlaceFormScreen(PreviewData.ownerPlace, {}) }

@TripPreviews
@Composable
private fun PlaceFormBudgetPreview() = TripPreview { PlaceFormScreen(PreviewData.ownerBudgetItem, {}) }

@TripPreviews
@Composable
private fun PlaceFormParticipantPreview() = TripPreview { PlaceFormScreen(PreviewData.participantWishlist, {}) }

@TripPreviews
@Composable
private fun PlaceFormLockedPreview() = TripPreview { PlaceFormScreen(PreviewData.locked, {}) }
