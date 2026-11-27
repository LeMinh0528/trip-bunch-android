package com.capybanana.tripbunch.feature.itinerary.placeform

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.feature.itinerary.common.minuteOfDay
import com.capybanana.tripbunch.feature.itinerary.common.minuteToTime
import com.capybanana.tripbunch.itinerary.domain.TimelineCalculator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.capybanana.tripbunch.designsystem.component.ContentTray
import com.capybanana.tripbunch.designsystem.component.DiscardDialog
import com.capybanana.tripbunch.designsystem.component.FieldLabel
import com.capybanana.tripbunch.designsystem.component.FooterBar
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.SegmentedControl
import com.capybanana.tripbunch.designsystem.component.SelectField
import com.capybanana.tripbunch.designsystem.component.TopBarIconButton
import com.capybanana.tripbunch.designsystem.component.TopBarNavigation
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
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
            ContentTray(Modifier.weight(1f), bottomInset = false) {
                Column(Modifier.fillMaxSize()) {
                    if (state.isLoading) {
                        LoadingState()
                    } else {
                        Column(
                            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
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
            }
        }
        TripSnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
    PlaceFormSheets(state, onIntent)
    BackHandler(enabled = state.sheet == null) { onIntent(PlaceFormIntent.Close) }
    if (state.showDiscard) {
        DiscardDialog(
            title = stringResource(if (state.isEdit) R.string.form_discard_title_edit else R.string.psr_discard_title),
            onKeepEditing = { onIntent(PlaceFormIntent.KeepEditing) },
            onDiscard = { onIntent(PlaceFormIntent.Discard) },
        )
    }
}

/** Top-bar subtitle "Ngày 2 ▾" / "Wishlist"; tappable only for the Owner. */
@Composable
private fun TargetLabel(state: PlaceFormUiState, onClick: () -> Unit) {
    val text = state.targetDay?.let { dayWithDate(it) } ?: stringResource(R.string.psr_target_wishlist)
    Row(
        Modifier.then(if (state.canChooseTarget) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
        if (state.canChooseTarget) Icon(TripIcons.ChevronDown, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant)
    }
}

@Composable
private fun PlaceFields(state: PlaceFormUiState, onIntent: (PlaceFormIntent) -> Unit) {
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
    TripTextField(
        value = state.address,
        onValueChange = { onIntent(PlaceFormIntent.AddressChanged(it)) },
        label = stringResource(R.string.psr_field_address),
        placeholder = stringResource(R.string.psr_field_address_placeholder),
        singleLine = false,
    )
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

/**
 * Wireframe `.group.timeset`: "Giờ bắt đầu" and "Thời lượng" in one card, always shown (Wishlist too). Each row is
 * a button that opens its wheel sheet; the value chip turns primary container while that sheet is open.
 */
@Composable
private fun TimeCard(state: PlaceFormUiState, onIntent: (PlaceFormIntent) -> Unit) {
    val shape = RoundedCornerShape(TripTheme.radius.textField)
    val start = state.startTime
    val duration = state.durationMin ?: TimelineCalculator.DEFAULT_DURATION_MIN
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(TripTheme.colors.surfaceContainerLowest)
            .border(1.dp, TripTheme.colors.outlineVariant, shape),
    ) {
        TimeRow(
            icon = TripIcons.Clock,
            label = stringResource(R.string.psr_field_start_time),
            value = start?.formatTime() ?: stringResource(R.string.psr_time_unset),
            isSet = start != null,
            isOpen = state.sheet == PlaceFormSheet.StartTime,
            onClick = { onIntent(PlaceFormIntent.OpenSheet(PlaceFormSheet.StartTime)) },
        )
        ListDivider(Modifier.padding(horizontal = TripTheme.spacing.lg))
        TimeRow(
            icon = TripIcons.Hourglass,
            label = stringResource(R.string.psr_field_duration),
            subtitle = start?.let { stringResource(R.string.psr_time_ends_at, minuteToTime(it.minuteOfDay() + duration).formatTime()) },
            value = durationText(duration),
            isSet = true,
            isOpen = state.sheet == PlaceFormSheet.Duration,
            onClick = { onIntent(PlaceFormIntent.OpenSheet(PlaceFormSheet.Duration)) },
        )
    }
}

@Composable
private fun TimeRow(
    icon: ImageVector,
    label: String,
    value: String,
    isSet: Boolean,
    isOpen: Boolean,
    onClick: () -> Unit,
    subtitle: String? = null,
) {
    val colors = TripTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = TripTheme.sizes.listItemOneLine)
            // Label + value read as one button ("Giờ bắt đầu, 12:00").
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = TripTheme.spacing.lg, vertical = TripTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant)
        Column(Modifier.weight(1f)) {
            Text(label, style = TripTheme.typography.bodyMedium, color = colors.onSurface)
            subtitle?.let { Text(it, style = TripTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
        }
        // Wireframe `.tchip`: 8dp pill, 16/500 tabular, min 64dp; "Chưa đặt" regular and muted.
        Text(
            value,
            style = TripTheme.typography.bodyLarge.copy(
                fontWeight = if (isSet) FontWeight.Medium else FontWeight.Normal,
                fontFeatureSettings = "tnum",
                textAlign = TextAlign.Center,
            ),
            color = when {
                isOpen -> colors.onPrimaryContainer
                isSet -> colors.onSurface
                else -> colors.onSurfaceVariant
            },
            maxLines = 1,
            modifier = Modifier
                .clip(RoundedCornerShape(TripTheme.radius.sm))
                .background(if (isOpen) colors.primaryContainer else colors.surfaceContainerHigh)
                .widthIn(min = TIME_CHIP_MIN)
                .padding(horizontal = TripTheme.spacing.md, vertical = 6.dp),
        )
    }
}

private val TIME_CHIP_MIN = 64.dp

/** Wireframe `.addline`: dashed outline, 12dp corners, 10dp padding, 16dp "+" and 13/500 on-primary-container. */
@Composable
private fun AddLineButton(text: String, onClick: () -> Unit) {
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
private fun BudgetItemFields(state: PlaceFormUiState, onIntent: (PlaceFormIntent) -> Unit) {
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

@Composable
private fun nameError(errors: Set<PlaceDraftError>): String? = when {
    PlaceDraftError.NAME_REQUIRED in errors -> stringResource(R.string.psr_error_name_required)
    PlaceDraftError.NAME_TOO_LONG in errors -> stringResource(R.string.psr_error_name_required)
    else -> null
}

/** Sticky white footer with the primary action; disabled with the reason when the trip is locked. */
@Composable
private fun SaveFooter(state: PlaceFormUiState, onSave: () -> Unit) {
    FooterBar {
        if (state.isLocked) HelpText(stringResource(R.string.psr_locked_hint))
        TripButton(
            text = stringResource(R.string.psr_save),
            onClick = onSave,
            enabled = !state.isLocked,
            loading = state.isSaving,
            size = TripButtonSize.Medium,
            modifier = Modifier.fillMaxWidth().padding(top = TripTheme.spacing.xs),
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
