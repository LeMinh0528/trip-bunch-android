package com.capybanana.tripbunch.feature.trips.detail

import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.feature.trips.navigation.TripDetailDestination
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.feature.trips.navigation.TripsDeps
import com.capybanana.tripbunch.designsystem.format.appLocale
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.IconTileTone
import com.capybanana.tripbunch.designsystem.component.ContentTray
import com.capybanana.tripbunch.designsystem.component.ErrorState
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.tripFade
import com.capybanana.tripbunch.feature.trips.common.shareText
import com.capybanana.tripbunch.feature.trips.detail.components.CreatedDialog
import com.capybanana.tripbunch.feature.trips.detail.components.InviteSheet
import com.capybanana.tripbunch.feature.trips.detail.components.PreviewData
import com.capybanana.tripbunch.feature.trips.detail.components.TripHeroHeader

@Composable
internal fun TripDetailRoute(
    destination: TripDetailDestination,
    deps: TripsDeps,
    /** [onInvite] opens this screen's "Mời bạn bè" sheet (the members tab asks for it). */
    tabContent: @Composable (tab: Int, onInvite: () -> Unit) -> Unit,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSyncStatus: () -> Unit,
    onOpenQr: () -> Unit,
) {
    val viewModel = viewModel(key = destination.tripId) {
        TripDetailViewModel(
            TripId(destination.tripId), destination.tab, destination.justCreated, deps.tripRepository, deps.memberRepository,
            deps.syncRepository, deps.setFavorite, deps.endTrip, deps.connectivity, deps.clock,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val locale = appLocale()
    val clipboard = LocalClipboardManager.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                TripDetailUiEffect.Back -> onBack()
                TripDetailUiEffect.OpenEdit -> onEdit()
                TripDetailUiEffect.OpenHistory -> onOpenHistory()
                TripDetailUiEffect.OpenSettings -> onOpenSettings()
                TripDetailUiEffect.OpenSyncStatus -> onOpenSyncStatus()
                TripDetailUiEffect.OpenQr -> onOpenQr()
                is TripDetailUiEffect.ShareLink ->
                    context.shareText(context.getString(R.string.inv_message, effect.tripTitle, effect.url), context.getString(R.string.inv_share))
                is TripDetailUiEffect.CopyLink -> {
                    clipboard.setText(AnnotatedString(effect.url))
                    snackbar.showActionMessage(context.getString(R.string.inv_copied))
                }
                is TripDetailUiEffect.Message -> snackbar.showActionMessage(context.getString(effect.text))
                is TripDetailUiEffect.Error -> snackbar.showActionMessage(effect.message.resolve(context, locale))
            }
        }
    }
    TripDetailScreen(state, viewModel::onIntent, { tab -> tabContent(tab) { viewModel.onIntent(TripDetailIntent.Share) } }, snackbar)
}

@Composable
internal fun TripDetailScreen(
    state: TripDetailUiState,
    onIntent: (TripDetailIntent) -> Unit,
    tabContent: @Composable (tab: Int) -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    val trip = state.trip
    Box(Modifier.fillMaxSize()) {
        when {
            state.isLoading -> LoadingState()
            trip == null -> LoadError(state.loadError, onIntent)
            else -> Column(Modifier.fillMaxSize()) {
                TripHeroHeader(state, onIntent)
                // Archived notice and past-end prompt live inside the Chi phí tab content (wireframe 04/05, SCR-010).
                ContentTray(Modifier.weight(1f)) {
                    // Contour lines at the bottom-right, behind every tab (tinted: works in both themes).
                    Image(
                        painterResource(R.drawable.illo_tray_topo),
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.BottomEnd),
                        colorFilter = ColorFilter.tint(TripTheme.colors.primary),
                    )
                    Crossfade(targetState = state.selectedTab, animationSpec = tripFade(), label = "trip-tab") { tab -> tabContent(tab) }
                }
            }
        }
        TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
    TripDetailOverlays(state, onIntent)
}

@Composable
private fun LoadError(error: TripLoadError?, onIntent: (TripDetailIntent) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TripTopBar(title = "", onNavigate = { onIntent(TripDetailIntent.Back) })
        ContentTray(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize()) {
                if (error == TripLoadError.OFFLINE) {
                    // Retry happens by itself: the screen reloads as soon as the network or the data comes back.
                    ErrorState(
                        title = stringResource(R.string.trd_err_load_title),
                        body = stringResource(R.string.trd_err_load_offline),
                        illustration = R.drawable.illo_offline,
                    )
                } else {
                    ErrorState(
                        title = stringResource(R.string.trf_err_not_found_title),
                        body = stringResource(R.string.trf_err_not_found_body),
                        illustration = R.drawable.illo_link_expired,
                        secondaryAction = StateAction(stringResource(R.string.action_back), { onIntent(TripDetailIntent.Back) }),
                    )
                }
            }
        }
    }
}

@Composable
private fun TripDetailOverlays(state: TripDetailUiState, onIntent: (TripDetailIntent) -> Unit) {
    val trip = state.trip ?: return
    if (state.showInvite) {
        InviteSheet(
            tripTitle = trip.title,
            joinUrl = state.joinUrl,
            onSendLink = { onIntent(TripDetailIntent.SendLink) },
            onShowQr = { onIntent(TripDetailIntent.ShowQr) },
            onCopy = { onIntent(TripDetailIntent.CopyLink) },
            onDismiss = { onIntent(TripDetailIntent.DismissInvite) },
        )
    }
    if (state.showCreatedDialog) {
        CreatedDialog(onShare = { onIntent(TripDetailIntent.InviteFromCreated) }, onLater = { onIntent(TripDetailIntent.DismissCreated) })
    }
    if (state.showEndConfirm) {
        val unsynced = state.pendingSyncCount.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.ext_end_confirm_unsynced, it, it) }
        ConfirmDialog(
            title = stringResource(R.string.ext_end_confirm_title),
            text = listOfNotNull(stringResource(R.string.ext_end_confirm_body), unsynced).joinToString("\n\n"),
            confirmText = stringResource(R.string.ext_end_confirm),
            onConfirm = { onIntent(TripDetailIntent.ConfirmEnd) },
            onDismiss = { onIntent(TripDetailIntent.DismissEnd) },
            icon = TripIcons.Flag,
            iconTone = IconTileTone.Neutral, // wireframe `.dic.brand`
        )
    }
}

@TripPreviews
@Composable
private fun TripDetailOwnerPreview() = TripPreview { TripDetailScreen(PreviewData.owner, {}, {}) }

@TripPreviews
@Composable
private fun TripDetailArchivedPreview() = TripPreview { TripDetailScreen(PreviewData.archivedParticipant, {}, {}) }

@TripPreviews
@Composable
private fun TripDetailOfflineErrorPreview() = TripPreview { TripDetailScreen(PreviewData.offlineError, {}, {}) }

@TripPreviews
@Composable
private fun TripDetailCreatedPreview() = TripPreview { TripDetailScreen(PreviewData.owner.copy(showCreatedDialog = true), {}, {}) }

@TripPreviews
@Composable
private fun TripDetailLoadingPreview() = TripPreview { TripDetailScreen(PreviewData.owner.copy(isLoading = true), {}, {}) }
