package com.capybanana.tripbunch.feature.trips.form

import com.capybanana.tripbunch.feature.trips.form.components.DateChangeDialog
import com.capybanana.tripbunch.feature.trips.form.components.MovedToWishlistDialog
import com.capybanana.tripbunch.feature.trips.form.components.FormSheets
import com.capybanana.tripbunch.feature.trips.navigation.TripFormDestination
import com.capybanana.tripbunch.feature.trips.common.deviceWeekStart
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.feature.trips.navigation.TripsDeps
import androidx.compose.runtime.getValue
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ContentTray
import com.capybanana.tripbunch.designsystem.component.DiscardDialog
import com.capybanana.tripbunch.designsystem.component.ErrorState
import com.capybanana.tripbunch.designsystem.component.FieldLabel
import com.capybanana.tripbunch.designsystem.component.FooterBar
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.SelectField
import com.capybanana.tripbunch.designsystem.component.SoftPanel
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TopBarNavigation
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.format.MoneyFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.trips.form.components.IconPickerRow
import com.capybanana.tripbunch.feature.trips.form.components.MembersSection
import com.capybanana.tripbunch.feature.trips.form.components.PreviewData
import com.capybanana.tripbunch.feature.trips.form.components.TripDatesFields
import com.capybanana.tripbunch.feature.trips.form.components.TripDetailsSection
import com.capybanana.tripbunch.trip.domain.TripRules

@Composable
internal fun TripFormRoute(destination: TripFormDestination, deps: TripsDeps, onCreated: (TripId) -> Unit, onClose: () -> Unit) {
    val viewModel = viewModel {
        TripFormViewModel(
            destination.tripId?.let(::TripId), deps.tripRepository, deps.userRepository, deps.createTrip, deps.updateTrip,
            deps.previewDateChange, deps.connectivity, deps.clock, deviceWeekStart(), destination.editDates,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val locale = appLocale()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is TripFormUiEffect.Created -> onCreated(effect.tripId)
                TripFormUiEffect.Close -> onClose()
                is TripFormUiEffect.Error -> snackbar.showActionMessage(effect.message.resolve(context, locale))
                TripFormUiEffect.BaseCurrencyLocked -> snackbar.showActionMessage(context.getString(R.string.trf_err_base_currency_locked))
            }
        }
    }
    TripFormScreen(state, viewModel::onIntent, snackbar)
}

@Composable
internal fun TripFormScreen(state: TripFormUiState, onIntent: (TripFormIntent) -> Unit, snackbar: SnackbarHostState = remember { SnackbarHostState() }) {
    Column(Modifier.fillMaxSize().imePadding()) {
        TripTopBar(
            title = stringResource(if (state.isEdit) R.string.trf_title_edit else R.string.trf_title_create),
            onNavigate = { onIntent(TripFormIntent.Close) },
            navigation = TopBarNavigation.Close,
        )
        ContentTray(Modifier.weight(1f), bottomInset = false) {
            Column(Modifier.fillMaxSize()) {
                when {
                    state.isLoading -> LoadingState()
                    state.notFound -> ErrorState(
                        title = stringResource(R.string.trf_err_not_found_title),
                        body = stringResource(R.string.trf_err_not_found_body),
                        illustration = R.drawable.illo_link_expired,
                        secondaryAction = StateAction(stringResource(R.string.action_back), { onIntent(TripFormIntent.Close) }),
                    )
                    else -> {
                        // Snackbar floats over the bottom of the form, just above the footer: it never pushes the button up.
                        Box(Modifier.weight(1f)) {
                            Column(
                                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
                                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
                            ) {
                                RequiredFields(state, onIntent)
                                if (!state.isEdit) {
                                    MembersSection(
                                        ownerName = state.ownerName,
                                        placeholders = state.placeholders,
                                        input = state.memberInput,
                                        error = state.memberError,
                                        onInputChange = { onIntent(TripFormIntent.MemberInputChanged(it)) },
                                        onAdd = { onIntent(TripFormIntent.AddMember) },
                                        onRemove = { onIntent(TripFormIntent.RemoveMember(it)) },
                                    )
                                }
                                DetailsToggle(state.detailsExpanded, onClick = { onIntent(TripFormIntent.ToggleDetails) })
                                AnimatedVisibility(state.detailsExpanded) {
                                    TripDetailsSection(
                                        title = state.title,
                                        icon = state.icon,
                                        color = state.color,
                                        startDate = state.startDate,
                                        endDate = state.endDate,
                                        destination = state.destination,
                                        timeZone = state.timeZone,
                                        today = state.today,
                                        enabled = !state.readOnly,
                                        onPickTimeZone = if (state.isEdit) null else ({ onIntent(TripFormIntent.OpenSheet(TripFormSheet.TIME_ZONE)) }),
                                        onColorSelect = { onIntent(TripFormIntent.ColorSelected(it)) },
                                        onDestinationChange = { onIntent(TripFormIntent.DestinationChanged(it)) },
                                    )
                                }
                            }
                            TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
                        }
                        if (!state.readOnly) SaveFooter(state, onIntent)
                    }
                }
            }
        }
    }
    FormSheets(state, onIntent)
    // Back = the × (FR-20); an open sheet handles Back itself first.
    BackHandler(enabled = state.sheet == null) { onIntent(TripFormIntent.Close) }
    if (state.showDiscard) {
        DiscardDialog(
            title = stringResource(if (state.isEdit) R.string.form_discard_title_edit else R.string.trf_discard_title),
            onKeepEditing = { onIntent(TripFormIntent.KeepEditing) },
            onDiscard = { onIntent(TripFormIntent.Discard) },
        )
    }
    state.dateChange?.let { DateChangeDialog(it, onIntent) }
    if (state.movedToWishlist.isNotEmpty()) MovedToWishlistDialog(state.movedToWishlist, onIntent)
}

@Composable
private fun RequiredFields(state: TripFormUiState, onIntent: (TripFormIntent) -> Unit) {
    val editable = !state.readOnly
    TripTextField(
        value = state.title,
        onValueChange = { onIntent(TripFormIntent.TitleChanged(it)) },
        label = stringResource(R.string.trf_field_title),
        enabled = editable,
    )
    TripTextField(
        value = state.description,
        onValueChange = { onIntent(TripFormIntent.DescriptionChanged(it)) },
        label = stringResource(R.string.trf_field_message),
        placeholder = stringResource(R.string.trf_field_message_hint),
        counter = stringResource(R.string.gap_counter, state.description.length, TripRules.DESCRIPTION_MAX),
        singleLine = false,
        minLines = 3,
        enabled = editable,
    )
    // 2026-12-23: name and notes first, the icon row third.
    FieldLabel(stringResource(R.string.trf_field_icon))
    IconPickerRow(
        selected = state.icon,
        color = state.color,
        onSelect = { onIntent(TripFormIntent.IconSelected(it)) },
        onSeeAll = { onIntent(TripFormIntent.OpenSheet(TripFormSheet.ICON)) },
        enabled = editable,
    )
    TripDatesFields(
        startDate = state.startDate,
        endDate = state.endDate,
        enabled = editable && !state.datesLocked,
        onPickDates = { onIntent(TripFormIntent.OpenSheet(TripFormSheet.DATES)) },
    )
    val locale = appLocale()
    SelectField(
        value = "${state.baseCurrency.code} · ${MoneyFormat.displayName(state.baseCurrency, locale)}",
        onClick = { onIntent(TripFormIntent.OpenSheet(TripFormSheet.CURRENCY)) },
        label = stringResource(R.string.trf_field_currency),
        trailingIcon = if (state.baseCurrencyLocked) TripIcons.Lock else TripIcons.ChevronDown,
        enabled = editable,
    )
}

@Composable
private fun DetailsToggle(expanded: Boolean, onClick: () -> Unit) {
    SoftPanel(onClick = onClick) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.trf_more_details),
                style = TripTheme.typography.titleSmall,
                color = TripTheme.colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Icon(if (expanded) TripIcons.ChevronUp else TripIcons.ChevronDown, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant)
        }
        // Wireframe: the collapsed card names what is inside.
        if (!expanded) {
            Text(stringResource(R.string.trf_more_details_summary), style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun SaveFooter(state: TripFormUiState, onIntent: (TripFormIntent) -> Unit) {
    FooterBar {
        if (!state.isOnline) OfflineNote(stringResource(R.string.trf_error_offline))
        TripButton(
            text = stringResource(if (state.isEdit) R.string.trf_save else R.string.trl_create_trip),
            onClick = { onIntent(TripFormIntent.Save) },
            enabled = state.canSave,
            loading = state.isSaving,
            size = TripButtonSize.Medium,
            modifier = Modifier.fillMaxWidth().padding(top = TripTheme.spacing.xs),
        )
    }
}

@TripPreviews
@Composable
private fun TripFormCreatePreview() = TripPreview { TripFormScreen(PreviewData.create, {}) }

@TripPreviews
@Composable
private fun TripFormDetailsPreview() = TripPreview { TripFormScreen(PreviewData.createDetails, {}) }

@TripPreviews
@Composable
private fun TripFormEditPreview() = TripPreview { TripFormScreen(PreviewData.edit, {}) }

@TripPreviews
@Composable
private fun TripFormOfflinePreview() = TripPreview { TripFormScreen(PreviewData.offline, {}) }

@TripPreviews
@Composable
private fun TripFormReadOnlyPreview() = TripPreview { TripFormScreen(PreviewData.readOnly, {}) }

@TripPreviews
@Composable
private fun TripFormLoadingPreview() = TripPreview { TripFormScreen(TripFormUiState(isEdit = true, isLoading = true), {}) }
