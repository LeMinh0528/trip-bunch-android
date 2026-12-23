package com.capybanana.tripbunch.feature.trips.settings

import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.feature.trips.navigation.TripSettingsDestination
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.feature.trips.navigation.TripsDeps
import com.capybanana.tripbunch.designsystem.format.MoneyFormat
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import com.capybanana.tripbunch.designsystem.component.IconTile
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ContentTray
import com.capybanana.tripbunch.designsystem.component.ErrorState
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.GroupedSection
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.SettingsRow
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripRow
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.StatusChip
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.trips.common.dateDestinationLine
import com.capybanana.tripbunch.feature.trips.common.chipTone
import com.capybanana.tripbunch.feature.trips.common.labelRes
import com.capybanana.tripbunch.feature.trips.settings.components.PreviewData
import com.capybanana.tripbunch.feature.trips.settings.components.SettingsDialogs
import com.capybanana.tripbunch.feature.trips.settings.components.SettingsSheets
import com.capybanana.tripbunch.feature.trips.settings.components.showSettingsRule
import kotlinx.coroutines.launch
import com.capybanana.tripbunch.trip.domain.model.FxRate
import com.capybanana.tripbunch.trip.domain.model.Trip
import java.util.Locale

@Composable
internal fun TripSettingsRoute(
    destination: TripSettingsDestination,
    deps: TripsDeps,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onTripGone: () -> Unit,
    onOpenMyBalance: () -> Unit,
) {
    val viewModel = viewModel {
        TripSettingsViewModel(
            tripId = TripId(destination.tripId),
            tripRepository = deps.tripRepository,
            syncRepository = deps.syncRepository,
            observeTripMoney = deps.observeTripMoney,
            startTrip = deps.startTrip,
            endTrip = deps.endTrip,
            reopenTrip = deps.reopenTrip,
            archiveTrip = deps.archiveTrip,
            unarchiveTrip = deps.unarchiveTrip,
            deleteTrip = deps.deleteTrip,
            leaveTrip = deps.leaveTrip,
            transferOwner = deps.transferOwner,
            updateFxRate = deps.updateFxRate,
            setTripChat = deps.setTripChat,
            connectivity = deps.connectivity,
            clock = deps.clock,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val locale = appLocale()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                TripSettingsUiEffect.Back -> onBack()
                TripSettingsUiEffect.OpenEdit -> onEdit()
                TripSettingsUiEffect.TripGone -> onTripGone()
                TripSettingsUiEffect.OpenMyBalance -> onOpenMyBalance()
                is TripSettingsUiEffect.Message -> snackbar.showActionMessage(context.getString(effect.text))
                is TripSettingsUiEffect.Error -> {
                    val retry = snackbar.showActionMessage(effect.message.resolve(context, locale), effect.retry?.let { context.getString(R.string.action_retry) })
                    if (retry) effect.retry?.let(viewModel::onIntent)
                }
                // launch: a rule bar with a button stays up; TripGone / navigation must not queue behind it.
                is TripSettingsUiEffect.Rule -> launch {
                    snackbar.showSettingsRule(effect.rule, state.trip?.title.orEmpty(), context, locale)?.let(viewModel::onIntent)
                }
            }
        }
    }
    TripSettingsScreen(state, viewModel::onIntent, snackbar)
}

@Composable
internal fun TripSettingsScreen(state: TripSettingsUiState, onIntent: (TripSettingsIntent) -> Unit, snackbar: SnackbarHostState = remember { SnackbarHostState() }) {
    val trip = state.trip
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TripTopBar(
                title = stringResource(R.string.trd_menu_settings),
                onNavigate = { onIntent(TripSettingsIntent.Back) },
                actions = {
                    if (trip != null && trip.isOwner && !trip.isArchived) {
                        TripButton(
                            stringResource(R.string.tse_edit_trip),
                            { onIntent(TripSettingsIntent.Edit) },
                            icon = TripIcons.Edit,
                            style = TripButtonStyle.Ghost,
                            size = TripButtonSize.Small,
                        )
                    }
                },
            )
            ContentTray(Modifier.weight(1f)) {
                Column(Modifier.fillMaxSize()) {
                    when {
                        state.isLoading -> LoadingState()
                        trip == null -> ErrorState(
                            title = stringResource(R.string.trf_err_not_found_title),
                            body = stringResource(R.string.trf_err_not_found_body),
                            illustration = R.drawable.illo_link_expired,
                            secondaryAction = StateAction(stringResource(R.string.action_back), { onIntent(TripSettingsIntent.Back) }),
                        )
                        else -> Column(
                            Modifier.verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
                        ) {
                            InfoCard(trip, state)
                            if (!state.isOnline) OfflineNote(stringResource(R.string.tse_need_network))
                            LifecycleSection(state, onIntent)
                            FxSection(trip, state, onIntent)
                            if (trip.isOwner && !trip.isArchived) ChatSection(state, onIntent)
                            ManageSection(trip, state, onIntent)
                        }
                    }
                }
            }
        }
        TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
    if (trip != null) {
        state.dialog?.let { SettingsDialogs(it, trip.title, onIntent) }
        state.sheet?.let { SettingsSheets(it, trip.baseCurrency, state.frequentCurrencies, state.transferCandidates, state.isBusy, onIntent) }
    }
}

@Composable
private fun InfoCard(trip: Trip, state: TripSettingsUiState) {
    Panel {
        TripRow(
            title = trip.title,
            icon = trip.icon,
            color = trip.color,
            lines = listOfNotNull(state.today?.let { trip.dateDestinationLine(it) }),
            trailing = { state.today?.let { trip.statusLabel(it).let { status -> StatusChip(stringResource(status.labelRes()), status.chipTone()) } } },
        )
        Text("${trip.baseCurrency.code} · ${trip.timeZone.id}", style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
        if (trip.description.isNotBlank()) {
            ListDivider()
            Text(trip.description, style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun LifecycleSection(state: TripSettingsUiState, onIntent: (TripSettingsIntent) -> Unit) {
    if (!state.canStart && !state.canEnd && !state.canReopen) return
    SectionHeader(stringResource(R.string.gap_tse_lifecycle))
    GroupedSection {
        if (state.canStart) SettingsRow(TripIcons.Play, stringResource(R.string.tse_start), { onIntent(TripSettingsIntent.Start) }, enabled = state.canAct)
        if (state.canStart && state.canEnd) ListDivider()
        if (state.canEnd) SettingsRow(TripIcons.Flag, stringResource(R.string.tse_end), { onIntent(TripSettingsIntent.End) }, enabled = state.canAct)
        if (state.canReopen) SettingsRow(TripIcons.Retry, stringResource(R.string.tse_reopen), { onIntent(TripSettingsIntent.Reopen) }, enabled = state.canAct)
    }
}

@Composable
private fun FxSection(trip: Trip, state: TripSettingsUiState, onIntent: (TripSettingsIntent) -> Unit) {
    val canEditFx = trip.isOwner && !trip.isArchived
    SectionHeader(stringResource(R.string.tse_fx_rates)) {
        if (canEditFx) {
            TripButton(
                stringResource(R.string.gap_tse_add_currency),
                { onIntent(TripSettingsIntent.AddCurrency) },
                icon = TripIcons.Plus,
                style = TripButtonStyle.Ghost,
                size = TripButtonSize.Small,
                enabled = state.canAct,
            )
        }
    }
    if (state.fxRates.isEmpty()) return
    val locale = appLocale()
    GroupedList(state.fxRates) { rate ->
        FxRow(rate, trip.baseCurrency, locale, onClick = if (canEditFx && state.canAct) ({ onIntent(TripSettingsIntent.EditFx(rate.currency)) }) else null)
    }
}

@Composable
private fun FxRow(rate: FxRate, base: CurrencyCode, locale: Locale, onClick: (() -> Unit)?) {
    ListRow(
        title = "1 ${rate.currency.code}",
        onClick = onClick,
        trailing = {
            Column(horizontalAlignment = Alignment.End) {
                Text(MoneyFormat.formatRate(rate.rate, base, locale), style = TripTheme.typography.money, color = TripTheme.colors.onSurface)
                rate.referenceRate?.let {
                    Text(
                        stringResource(R.string.gap_tse_fx_reference, MoneyFormat.formatRate(it, base, locale)),
                        style = TripTheme.typography.bodySmall,
                        color = TripTheme.colors.onSurfaceVariant,
                        textAlign = TextAlign.End,
                    )
                }
            }
        },
    )
}

/** SCR-022 §7: Owner only, hidden when archived; needs the network (disabled offline, `tse_need_network` above). */
@Composable
private fun ChatSection(state: TripSettingsUiState, onIntent: (TripSettingsIntent) -> Unit) {
    SectionHeader(stringResource(R.string.tse_section_chat))
    GroupedSection {
        ListRow(
            title = stringResource(R.string.tse_chat_toggle),
            leading = { IconTile(TripIcons.Chat) },
            trailing = {
                Switch(
                    checked = state.chatChecked,
                    onCheckedChange = { onIntent(TripSettingsIntent.SetChat(it)) },
                    enabled = state.canAct,
                )
            },
        )
    }
}

@Composable
private fun ManageSection(trip: Trip, state: TripSettingsUiState, onIntent: (TripSettingsIntent) -> Unit) {
    val enabled = state.canAct
    GroupedSection(Modifier.padding(top = TripTheme.spacing.sm)) {
        if (trip.isOwner) {
            if (trip.isArchived) {
                SettingsRow(TripIcons.Archive, stringResource(R.string.tse_unarchive), { onIntent(TripSettingsIntent.Unarchive) }, enabled = enabled)
            } else {
                SettingsRow(TripIcons.Archive, stringResource(R.string.tse_archive), { onIntent(TripSettingsIntent.Archive) }, enabled = enabled)
            }
            ListDivider()
            SettingsRow(TripIcons.UserCog, stringResource(R.string.tse_transfer_owner), { onIntent(TripSettingsIntent.OpenTransfer) }, enabled = enabled)
            ListDivider()
        }
        SettingsRow(TripIcons.LogOut, stringResource(R.string.tse_leave), { onIntent(TripSettingsIntent.Leave) }, enabled = enabled)
        if (trip.isOwner) {
            ListDivider()
            SettingsRow(TripIcons.Delete, stringResource(R.string.tse_delete), { onIntent(TripSettingsIntent.Delete) }, enabled = enabled) // wireframe: neutral row (danger styling only in the confirm dialog)
        }
    }
}

@TripPreviews
@Composable
private fun TripSettingsOwnerPreview() = TripPreview { TripSettingsScreen(PreviewData.owner, {}) }

@TripPreviews
@Composable
private fun TripSettingsParticipantOfflinePreview() = TripPreview { TripSettingsScreen(PreviewData.participantOffline, {}) }

@TripPreviews
@Composable
private fun TripSettingsArchivedPreview() = TripPreview { TripSettingsScreen(PreviewData.archived, {}) }

@TripPreviews
@Composable
private fun TripSettingsLoadingPreview() = TripPreview { TripSettingsScreen(TripSettingsUiState(), {}) }
