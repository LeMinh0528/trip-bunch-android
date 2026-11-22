package com.capybanana.tripbunch.feature.auth.signin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ErrorBox
import com.capybanana.tripbunch.designsystem.component.GoogleSignInButton
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.TopBarIconButton
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.auth.common.AppLogo
import com.capybanana.tripbunch.feature.auth.common.GoogleIdTokenProvider
import com.capybanana.tripbunch.feature.auth.signin.components.SignInPreviewData
import com.capybanana.tripbunch.feature.auth.signin.components.TransferGuestDialog

/** SCR-002 entry: Google sign-in, or guest upgrade (same screen, different title / API). */
@Composable
internal fun SignInRoute(viewModel: SignInViewModel, onBack: () -> Unit, onDone: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SignInUiEffect.RequestGoogleToken ->
                    viewModel.onIntent(SignInIntent.GoogleTokenReceived(GoogleIdTokenProvider.requestIdToken(context)))
                SignInUiEffect.Done -> onDone()
            }
        }
    }
    SignInScreen(state, viewModel::onIntent, onBack)
}

@Composable
internal fun SignInScreen(state: SignInUiState, onIntent: (SignInIntent) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(TripTheme.colors.background).windowInsetsPadding(WindowInsets.safeDrawing)) {
        TopBarIconButton(TripIcons.Back, stringResource(R.string.action_back), onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(TripTheme.spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md, Alignment.CenterVertically),
        ) {
            AppLogo()
            Text(
                stringResource(if (state.isUpgrade) R.string.auth_title_upgrade else R.string.auth_title_sign_in),
                style = TripTheme.typography.title,
                color = TripTheme.colors.onSurface,
                modifier = Modifier.semantics { heading() },
            )
        }
        Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
            state.failure?.let { failure ->
                val title = when (state.failedStage) {
                    SignInStage.SignIn -> R.string.auth_error_generic
                    SignInStage.Upgrade -> R.string.auth_err_upgrade_title
                    SignInStage.Transfer -> R.string.auth_err_transfer_title
                }
                ErrorBox(stringResource(title), stringResource(failure.signInReason))
            }
            if (!state.isOnline) OfflineNote(stringResource(R.string.auth_error_offline))
            GoogleSignInButton(
                text = stringResource(if (state.failure != null) R.string.auth_retry_google else R.string.auth_google),
                onClick = { onIntent(SignInIntent.GoogleClicked) },
                modifier = Modifier.fillMaxWidth().semantics { if (state.isAuthenticating) liveRegion = LiveRegionMode.Polite },
                enabled = state.isOnline,
                loading = state.isAuthenticating,
            )
            Text(
                stringResource(R.string.auth_privacy_note),
                style = TripTheme.typography.caption,
                color = TripTheme.colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    state.transferTarget?.let { account ->
        TransferGuestDialog(
            account = account,
            onConfirm = { onIntent(SignInIntent.ConfirmTransfer) },
            onDismiss = { onIntent(SignInIntent.CancelTransfer) },
        )
    }
}

@TripPreviews
@Composable
private fun SignInPreview() = TripPreview { SignInScreen(SignInPreviewData.signIn, {}, {}) }

@TripPreviews
@Composable
private fun SignInOfflinePreview() = TripPreview { SignInScreen(SignInPreviewData.signIn.copy(isOnline = false), {}, {}) }

@TripPreviews
@Composable
private fun SignInErrorPreview() = TripPreview { SignInScreen(SignInPreviewData.error, {}, {}) }

@TripPreviews
@Composable
private fun UpgradeTransferPreview() = TripPreview { SignInScreen(SignInPreviewData.transfer, {}, {}) }
