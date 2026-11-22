package com.capybanana.tripbunch.feature.auth.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.auth.common.AppLogo
import com.capybanana.tripbunch.feature.auth.onboarding.components.GuestNameStep
import com.capybanana.tripbunch.feature.auth.onboarding.components.InviteCard
import com.capybanana.tripbunch.feature.auth.onboarding.components.OnboardingPreviewData

/** SCR-001 entry: welcome (+ invite card) and the guest name step. */
@Composable
internal fun OnboardingRoute(
    viewModel: OnboardingViewModel,
    onOpenSignIn: (inviteToken: String?) -> Unit,
    onAuthenticated: (inviteToken: String?) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is OnboardingUiEffect.OpenSignIn -> onOpenSignIn(effect.inviteToken)
                is OnboardingUiEffect.Authenticated -> onAuthenticated(effect.inviteToken)
            }
        }
    }
    BackHandler(enabled = state.step == OnboardingStep.GuestName) { viewModel.onIntent(OnboardingIntent.BackClicked) }
    OnboardingScreen(state, viewModel::onIntent)
}

@Composable
internal fun OnboardingScreen(state: OnboardingUiState, onIntent: (OnboardingIntent) -> Unit) {
    Box(Modifier.fillMaxSize().background(TripTheme.colors.background).windowInsetsPadding(WindowInsets.safeDrawing)) {
        when (state.step) {
            OnboardingStep.Welcome -> WelcomeStep(state.hasInvite, onIntent)
            OnboardingStep.GuestName -> GuestNameStep(state, onIntent)
        }
    }
}

@Composable
private fun WelcomeStep(hasInvite: Boolean, onIntent: (OnboardingIntent) -> Unit) {
    Column(Modifier.fillMaxSize().padding(TripTheme.spacing.lg)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md, Alignment.CenterVertically),
        ) {
            AppLogo()
            Text(stringResource(R.string.app_name), style = TripTheme.typography.amount, color = TripTheme.colors.onSurface)
            Text(
                stringResource(R.string.onb_tagline),
                style = TripTheme.typography.body,
                color = TripTheme.colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
            )
            if (hasInvite) InviteCard(Modifier.padding(top = TripTheme.spacing.lg))
        }
        Column(Modifier.navigationBarsPadding().imePadding(), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            TripButton(stringResource(R.string.onb_sign_in), { onIntent(OnboardingIntent.SignInClicked) }, Modifier.fillMaxWidth())
            TripButton(
                stringResource(R.string.onb_try_guest),
                { onIntent(OnboardingIntent.TryGuestClicked) },
                Modifier.fillMaxWidth(),
                style = TripButtonStyle.Ghost,
            )
        }
    }
}

@TripPreviews
@Composable
private fun WelcomePreview() = TripPreview { OnboardingScreen(OnboardingPreviewData.welcome, {}) }

@TripPreviews
@Composable
private fun WelcomeInvitePreview() = TripPreview { OnboardingScreen(OnboardingPreviewData.welcome.copy(hasInvite = true), {}) }

@TripPreviews
@Composable
private fun GuestNamePreview() = TripPreview { OnboardingScreen(OnboardingPreviewData.guestName, {}) }

@TripPreviews
@Composable
private fun GuestOfflinePreview() = TripPreview { OnboardingScreen(OnboardingPreviewData.guestName.copy(isOnline = false), {}) }

@TripPreviews
@Composable
private fun GuestErrorPreview() = TripPreview { OnboardingScreen(OnboardingPreviewData.guestError, {}) }
