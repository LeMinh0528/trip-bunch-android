package com.capybanana.tripbunch.feature.members.join

import com.capybanana.tripbunch.feature.members.join.components.Rejected
import com.capybanana.tripbunch.feature.members.join.components.Pending
import com.capybanana.tripbunch.feature.members.join.components.INVALID_TOP
import com.capybanana.tripbunch.feature.members.join.components.ChooseName
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.ErrorState
import com.capybanana.tripbunch.designsystem.component.FooterBar
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.TopBarNavigation
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripScaffold
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripSnackbarKind
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.component.showTripMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.members.join.components.JoinTripCard
import com.capybanana.tripbunch.feature.members.join.components.PreviewData
import com.capybanana.tripbunch.feature.members.navigation.MembersDeps
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun JoinRoute(
    token: String,
    deps: MembersDeps,
    onJoined: (tripId: String) -> Unit,
    onClose: () -> Unit,
    onScanAnother: () -> Unit,
) {
    val viewModel = viewModel(key = "join-$token") {
        JoinViewModel(token, deps.joinRepository, deps.sendJoinRequest, deps.cancelJoinRequest, deps.inviteLinks, deps.connectivity)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val locale = appLocale()
    // 1.0.0 has no push: coming back to the app re-checks the request (SRS-SCR-016-FR-09), and so does a 5 s poll
    // while it waits on screen — the requester is not a member yet, so realtime cannot tell it (JOIN_FLOW §8).
    // ponytail: polling until push lands (JOIN_FLOW J2); then keep only ON_RESUME / pull-to-refresh.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onIntent(JoinIntent.Refresh) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(state.phase == JoinPhase.PENDING) {
        if (state.phase != JoinPhase.PENDING) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(5_000)
                viewModel.onIntent(JoinIntent.Refresh)
            }
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is JoinUiEffect.Joined -> onJoined(effect.tripId)
                is JoinUiEffect.Snackbar -> {
                    val retry = effect.retry
                    if (snackbar.showActionMessage(effect.message.resolve(context, locale), retry?.let { context.getString(R.string.join_retry) }) && retry != null) {
                        viewModel.onIntent(retry)
                    }
                }
                is JoinUiEffect.PlaceholderTaken -> launch {
                    snackbar.showTripMessage(
                        context.getString(R.string.join_err_placeholder_taken_body),
                        TripSnackbarKind.Rule,
                        title = context.getString(R.string.join_error_placeholder_taken, effect.name),
                        icon = TripIcons.Scale,
                    )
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
                    body = state.loadError?.resolve() ?: stringResource(R.string.join_error_offline),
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
