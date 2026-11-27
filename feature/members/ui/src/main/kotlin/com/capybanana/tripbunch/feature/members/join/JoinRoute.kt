package com.capybanana.tripbunch.feature.members.join

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.ErrorState
import com.capybanana.tripbunch.designsystem.component.FooterBar
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.StateIllustration
import com.capybanana.tripbunch.designsystem.component.TagTone
import com.capybanana.tripbunch.designsystem.component.TopBarNavigation
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripDialog
import com.capybanana.tripbunch.designsystem.component.TripScaffold
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.members.join.components.HandoffIllustration
import com.capybanana.tripbunch.feature.members.join.components.JoinStep
import com.capybanana.tripbunch.feature.members.join.components.JoinSteps
import com.capybanana.tripbunch.feature.members.join.components.JoinTripCard
import com.capybanana.tripbunch.feature.members.join.components.PreviewData
import com.capybanana.tripbunch.feature.members.join.components.StepState
import com.capybanana.tripbunch.feature.members.navigation.MembersDeps
import com.capybanana.tripbunch.trip.domain.TripRules
import kotlinx.datetime.TimeZone

@Composable
internal fun JoinRoute(
    token: String,
    deps: MembersDeps,
    onJoined: (tripId: String) -> Unit,
    onClose: () -> Unit,
    onScanAnother: () -> Unit,
) {
    val viewModel = viewModel(key = "join-$token") { JoinViewModel(token, deps) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    // 1.0.0 has no push: coming back to the app re-checks the request (SRS-SCR-016-FR-09).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(JoinIntent.Refresh) }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is JoinEffect.Joined -> onJoined(effect.tripId)
                is JoinEffect.Snackbar -> {
                    val retry = effect.retry
                    if (snackbar.showActionMessage(effect.message.resolve(context), retry?.let { context.getString(R.string.join_retry) }) && retry != null) {
                        viewModel.onIntent(retry)
                    }
                }
            }
        }
    }
    JoinScreen(state, viewModel::onIntent, onClose, onScanAnother, snackbar)
}

@Composable
internal fun JoinScreen(
    state: JoinUiState,
    onIntent: (JoinIntent) -> Unit,
    onClose: () -> Unit,
    onScanAnother: () -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    TripScaffold(
        topBar = { TripTopBar(stringResource(R.string.join_title), onClose, navigation = TopBarNavigation.Close) },
        snackbarHost = { TripSnackbarHost(snackbar) },
        bottomBar = { Footer(state, onIntent, onClose, onScanAnother) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        ) {
            when (state.phase) {
                JoinPhase.LOADING -> LoadingState()
                JoinPhase.LOAD_ERROR -> ErrorState(
                    title = stringResource(R.string.join_err_load_title),
                    body = state.loadError?.resolve(LocalContext.current) ?: stringResource(R.string.join_error_offline),
                    onRetry = { onIntent(JoinIntent.Retry) },
                )
                JoinPhase.INVALID -> EmptyState(
                    illustration = R.drawable.illo_link_expired,
                    title = stringResource(R.string.join_error_link_invalid),
                    body = stringResource(R.string.join_error_link_invalid_body),
                    // Wireframe `.empty`: vertically centred in the tray.
                    modifier = Modifier.padding(top = INVALID_TOP),
                )
                JoinPhase.CHOOSE -> {
                    state.preview?.let { JoinTripCard(it) }
                    ChooseName(state, onIntent)
                }
                JoinPhase.PENDING -> {
                    state.preview?.let { JoinTripCard(it) }
                    Pending(state)
                }
                JoinPhase.REJECTED -> {
                    state.preview?.let { JoinTripCard(it) }
                    Rejected(state)
                }
            }
        }
    }
    state.takenName?.let { name ->
        TripDialog(
            title = stringResource(R.string.join_error_placeholder_taken, name),
            text = stringResource(R.string.join_err_placeholder_taken_body),
            icon = TripIcons.Scale,
            onDismiss = { onIntent(JoinIntent.DismissDialog) },
            confirm = StateAction(stringResource(R.string.action_ok), { onIntent(JoinIntent.DismissDialog) }),
        )
    }
}

@Composable
private fun ColumnScope.ChooseName(state: JoinUiState, onIntent: (JoinIntent) -> Unit) {
    val placeholders = state.preview?.unclaimedPlaceholders.orEmpty()
    Text(
        stringResource(R.string.join_who_are_you),
        style = TripTheme.typography.titleSmall,
        color = TripTheme.colors.onSurface,
        modifier = Modifier.padding(top = TripTheme.spacing.sm),
    )
    if (placeholders.isNotEmpty()) {
        GroupedList(placeholders) { member ->
            RadioRow(
                selected = state.selected == member.id,
                onClick = { onIntent(JoinIntent.Select(member.id)) },
                title = member.displayName,
                leading = { MemberAvatar(member.displayName, member.id.value) },
            )
        }
    }
    SectionHeader(stringResource(R.string.join_not_in_list))
    TripTextField(
        value = state.newName,
        onValueChange = { if (it.length <= TripRules.MEMBER_NAME_MAX) onIntent(JoinIntent.NewNameChanged(it)) },
        placeholder = stringResource(R.string.join_new_name),
        leadingIcon = TripIcons.UserPlus,
        error = state.nameError?.resolve(LocalContext.current),
    )
}

private val INVALID_TOP = 80.dp

@Composable
private fun ColumnScope.Pending(state: JoinUiState) {
    val preview = state.preview ?: return
    val request = state.request ?: return
    // Wireframe `.hero-wait`: 16dp block fading secondary container → surface, 20/14/18 padding, 6dp gaps.
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TripTheme.radius.lg))
            .background(Brush.verticalGradient(listOf(TripTheme.colors.secondaryContainer, TripTheme.colors.surfaceContainerLowest)))
            .padding(start = 14.dp, end = 14.dp, top = 20.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HandoffIllustration()
        Text(stringResource(R.string.join_pending, preview.ownerName), style = TripTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 26.sp), color = TripTheme.colors.onSurface)
        TripTag(stringResource(R.string.join_you_chose, request.displayName), icon = TripIcons.User, tone = TagTone.Warning)
    }
    JoinSteps(
        listOf(
            // Sent time follows the device zone: it is not trip data (CODING_RULES §6.1).
            JoinStep(stringResource(R.string.join_step_sent, request.createdAt.formatTime(TimeZone.currentSystemDefault())), "", StepState.DONE),
            JoinStep(
                stringResource(R.string.join_step_waiting, preview.ownerName),
                stringResource(R.string.join_step_waiting_hint, preview.ownerName),
                StepState.CURRENT,
            ),
            JoinStep(stringResource(R.string.join_step_enter), stringResource(R.string.join_step_enter_hint), StepState.TODO),
        ),
    )
}

@Composable
private fun ColumnScope.Rejected(state: JoinUiState) {
    val preview = state.preview ?: return
    Column(
        Modifier.fillMaxWidth().padding(vertical = TripTheme.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        StateIllustration(R.drawable.illo_request_declined)
        Text(stringResource(R.string.join_rejected), style = TripTheme.typography.titleCard, color = TripTheme.colors.onSurface)
        val name = state.request?.displayName.orEmpty()
        Text(
            if (state.request?.isPlaceholderTaken == true) {
                stringResource(R.string.join_rejected_taken_body, name)
            } else {
                stringResource(R.string.join_rejected_body, preview.ownerName, name)
            },
            style = TripTheme.typography.bodyMedium,
            color = TripTheme.colors.onSurfaceVariant,
        )
    }
}

/** Bottom actions per phase (forms keep the primary action in a sticky footer). */
@Composable
private fun Footer(state: JoinUiState, onIntent: (JoinIntent) -> Unit, onClose: () -> Unit, onScanAnother: () -> Unit) {
    FooterBar {
        val full = Modifier.fillMaxWidth()
        when (state.phase) {
            JoinPhase.CHOOSE -> {
                if (!state.isOnline) OfflineNote(stringResource(R.string.join_send_need_network))
                TripButton(stringResource(R.string.join_cta), { onIntent(JoinIntent.Send) }, full, enabled = state.canSend, loading = state.isSending)
            }
            JoinPhase.PENDING -> {
                if (!state.isOnline) OfflineNote(stringResource(R.string.join_cancel_need_network))
                TripButton(
                    stringResource(R.string.join_cancel_request),
                    { onIntent(JoinIntent.Cancel) },
                    full,
                    style = TripButtonStyle.Ghost,
                    enabled = state.isOnline,
                    loading = state.isSending,
                )
            }
            JoinPhase.REJECTED -> {
                TripButton(stringResource(R.string.join_resend), { onIntent(JoinIntent.Resend) }, full)
                TripButton(stringResource(R.string.join_close), onClose, full, style = TripButtonStyle.Ghost)
            }
            JoinPhase.INVALID -> {
                TripButton(stringResource(R.string.join_go_home), onClose, full)
                TripButton(stringResource(R.string.join_scan_another), onScanAnother, full, style = TripButtonStyle.Ghost, icon = TripIcons.ScanQr)
            }
            JoinPhase.LOADING, JoinPhase.LOAD_ERROR -> Unit
        }
    }
}

@TripPreviews
@Composable
private fun JoinChoosePreview() = TripPreview { JoinScreen(PreviewData.choose, {}, {}, {}) }

@TripPreviews
@Composable
private fun JoinNewNamePreview() = TripPreview { JoinScreen(PreviewData.newName, {}, {}, {}) }

@TripPreviews
@Composable
private fun JoinPendingPreview() = TripPreview { JoinScreen(PreviewData.pending, {}, {}, {}) }

@TripPreviews
@Composable
private fun JoinRejectedPreview() = TripPreview { JoinScreen(PreviewData.rejected, {}, {}, {}) }

@TripPreviews
@Composable
private fun JoinInvalidPreview() = TripPreview { JoinScreen(PreviewData.invalid, {}, {}, {}) }

@TripPreviews
@Composable
private fun JoinOfflinePreview() = TripPreview { JoinScreen(PreviewData.offline, {}, {}, {}) }
