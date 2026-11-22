package com.capybanana.tripbunch.feature.sync.status

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.sync.navigation.SyncDeps
import com.capybanana.tripbunch.feature.sync.status.components.PreviewData
import com.capybanana.tripbunch.feature.sync.status.components.TripSyncCard

@Composable
internal fun SyncStatusRoute(
    focusTripId: String?,
    deps: SyncDeps,
    onBack: () -> Unit,
    onEditRejected: (tripId: String, entity: SyncEntity, entityId: String) -> Unit,
) {
    val viewModel = viewModel {
        SyncStatusViewModel(deps.syncRepository, deps.tripRepository, deps.discardPendingChange, deps.connectivity, focusTripId)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                SyncStatusEffect.NavigateBack -> onBack()
                is SyncStatusEffect.OpenEditor -> onEditRejected(effect.tripId, effect.entity, effect.entityId)
                is SyncStatusEffect.DiscardFailed -> snackbar.showActionMessage(context.getString(R.string.err_local_write_failed))
            }
        }
    }
    SyncStatusScreen(state, viewModel::onIntent, snackbar)
}

@Composable
internal fun SyncStatusScreen(
    state: SyncStatusUiState,
    onIntent: (SyncStatusIntent) -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        containerColor = TripTheme.colors.background,
        snackbarHost = { TripSnackbarHost(snackbar) },
        topBar = {
            TripTopBar(
                title = stringResource(R.string.syn_title),
                subtitle = if (state.isOnline) null else stringResource(R.string.syn_offline),
                onNavigate = { onIntent(SyncStatusIntent.Back) },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.isLoading -> LoadingState()
                state.isEmpty -> EmptyState(icon = TripIcons.CheckDouble, title = stringResource(R.string.syn_empty))
                else -> TripBlocks(state, onIntent)
            }
        }
    }
    state.confirmDiscard?.let {
        ConfirmDialog(
            title = stringResource(R.string.syn_discard_confirm_title),
            text = stringResource(R.string.syn_discard_confirm_body),
            confirmText = stringResource(R.string.syn_discard),
            onConfirm = { onIntent(SyncStatusIntent.ConfirmDiscard) },
            onDismiss = { onIntent(SyncStatusIntent.DismissDiscard) },
            destructive = true,
        )
    }
}

@Composable
private fun TripBlocks(state: SyncStatusUiState, onIntent: (SyncStatusIntent) -> Unit) {
    val listState = rememberLazyListState()
    var focused by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.trips) {
        // Opened from a trip badge: scroll to that trip once (SCR-025 §1.1).
        val index = state.trips.indexOfFirst { it.sync.tripId.value == state.focusTripId }
        if (!focused && index >= 0) listState.animateScrollToItem(index)
        focused = true
    }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(TripTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        items(state.trips, key = { it.sync.tripId.value }) { trip ->
            TripSyncCard(
                trip = trip,
                isOnline = state.isOnline,
                onEdit = { onIntent(SyncStatusIntent.Edit(it)) },
                onDiscard = { onIntent(SyncStatusIntent.RequestDiscard(it)) },
            )
        }
    }
}

@TripPreviews
@Composable
private fun ContentPreview() = TripPreview { SyncStatusScreen(PreviewData.content, {}) }

@TripPreviews
@Composable
private fun OfflinePreview() = TripPreview { SyncStatusScreen(PreviewData.content.copy(isOnline = false), {}) }

@TripPreviews
@Composable
private fun OrphanPreview() = TripPreview { SyncStatusScreen(PreviewData.orphan, {}) }

@TripPreviews
@Composable
private fun EmptyPreview() = TripPreview { SyncStatusScreen(SyncStatusUiState(isLoading = false), {}) }

@TripPreviews
@Composable
private fun LoadingPreview() = TripPreview { SyncStatusScreen(SyncStatusUiState(), {}) }

@TripPreviews
@Composable
private fun ConfirmDiscardPreview() = TripPreview {
    SyncStatusScreen(PreviewData.content.copy(confirmDiscard = PreviewData.rejected), {})
}
