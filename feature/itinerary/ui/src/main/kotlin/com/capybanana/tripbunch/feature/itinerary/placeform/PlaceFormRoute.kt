package com.capybanana.tripbunch.feature.itinerary.placeform

import com.capybanana.tripbunch.feature.itinerary.placeform.components.BudgetItemFields
import com.capybanana.tripbunch.feature.itinerary.placeform.components.PlaceFields
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.TripId
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.feature.itinerary.map.PlaceGeocoder
import com.capybanana.tripbunch.feature.itinerary.map.parseLatLng
import com.capybanana.tripbunch.feature.itinerary.map.toArg
import com.capybanana.tripbunch.feature.itinerary.navigation.ItineraryDeps
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import com.capybanana.tripbunch.feature.itinerary.navigation.PlaceFormDestination
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ContentTray
import com.capybanana.tripbunch.designsystem.component.DiscardDialog
import com.capybanana.tripbunch.designsystem.component.FooterBar
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.SegmentedControl
import com.capybanana.tripbunch.designsystem.component.TopBarIconButton
import com.capybanana.tripbunch.designsystem.component.TopBarNavigation
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.common.dayWithDate
import com.capybanana.tripbunch.feature.itinerary.placeform.components.PreviewData
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind

@Composable
internal fun PlaceFormRoute(
    destination: PlaceFormDestination,
    deps: ItineraryDeps,
    onClose: () -> Unit,
    /** "lat,lng" left by the pin picker; [onPickedLocationUsed] clears it. */
    pickedLocation: StateFlow<String?>,
    onPickedLocationUsed: () -> Unit,
    onPickLocation: (title: String, start: String?) -> Unit,
) {
    val appContext = LocalContext.current.applicationContext
    val viewModel = viewModel {
        val geocoder = PlaceGeocoder(appContext)
        PlaceFormViewModel(
            tripId = TripId(destination.tripId),
            dayId = destination.dayId?.let(::DayId),
            startMinute = destination.startMinute,
            placeId = destination.placeId?.let(::PlaceId),
            budgetItem = destination.budgetItem,
            observeTripMembers = deps.observeTripMembers,
            itineraryRepository = deps.itineraryRepository,
            createPlace = deps.createPlace,
            updatePlace = deps.updatePlace,
            deletePlace = deps.deletePlace,
            geocode = geocoder::locate,
            connectivity = deps.connectivity,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                PlaceFormUiEffect.Close -> onClose()
                is PlaceFormUiEffect.PickLocation -> onPickLocation(effect.title, effect.start?.toArg())
                is PlaceFormUiEffect.Message -> snackbar.showActionMessage(context.getString(effect.text))
            }
        }
    }
    LaunchedEffect(viewModel, pickedLocation) {
        pickedLocation.filterNotNull().collect { picked ->
            parseLatLng(picked)?.let { viewModel.onIntent(PlaceFormIntent.LocationPicked(it)) }
            onPickedLocationUsed()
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

/** Sticky white footer with the primary action; disabled with the reason when the trip is locked. */
@Composable
private fun SaveFooter(state: PlaceFormUiState, onSave: () -> Unit) {
    FooterBar {
        if (state.isLocked) HelpText(stringResource(R.string.psr_locked_hint))
        TripButton(
            text = stringResource(R.string.psr_save),
            onClick = onSave,
            // Budget item: dimmed until it has a name and an amount (SCR-007).
            enabled = !state.isLocked && (state.kind != PlaceKind.BUDGET_ITEM || (state.name.isNotBlank() && state.budgetCost.isValid)),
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
