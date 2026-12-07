package com.capybanana.tripbunch.feature.auth.signin

import com.capybanana.tripbunch.feature.auth.navigation.SignInDestination
import com.capybanana.tripbunch.feature.auth.navigation.AuthDeps
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.getValue
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.GoogleSignInButton
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.TopBarIconButton
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripSnackbarKind
import com.capybanana.tripbunch.designsystem.component.showTripMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.auth.common.GoogleIdTokenProvider
import com.capybanana.tripbunch.feature.auth.common.GoogleSignInException
import com.capybanana.tripbunch.feature.auth.common.OnboardingContentX
import com.capybanana.tripbunch.feature.auth.common.OnboardingFooter
import com.capybanana.tripbunch.feature.auth.common.OnboardingLogo
import com.capybanana.tripbunch.feature.auth.common.WaveBottomShape
import com.capybanana.tripbunch.feature.auth.common.WhiteStatusBarIcons
import com.capybanana.tripbunch.feature.auth.common.onboardingBody
import com.capybanana.tripbunch.feature.auth.common.onboardingBodyColor
import com.capybanana.tripbunch.feature.auth.common.onboardingTitle
import com.capybanana.tripbunch.feature.auth.signin.components.SignInPreviewData
import kotlinx.coroutines.launch
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.font.FontWeight
import com.capybanana.tripbunch.feature.auth.onboarding.components.InviteCard
import com.capybanana.tripbunch.feature.auth.R as AuthR

/** SCR-002 entry: Google sign-in, or guest upgrade (same screen, different title / API). */
@Composable
internal fun SignInRoute(
    destination: SignInDestination,
    deps: AuthDeps,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onOpenGuest: () -> Unit,
) {
    val viewModel = viewModel {
        SignInViewModel(destination.upgrade, destination.inviteToken != null, deps.signInWithGoogle, deps.upgradeGuest, deps.connectivity)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SignInUiEffect.RequestGoogleToken -> viewModel.onIntent(
                    try {
                        SignInIntent.GoogleTokenReceived(GoogleIdTokenProvider.requestIdToken(context))
                    } catch (e: GoogleSignInException) {
                        SignInIntent.GoogleFailed
                    },
                )
                SignInUiEffect.Done -> onDone()
                SignInUiEffect.OpenGuest -> onOpenGuest()
                // launch: the bar waits for its timeout / tap; Google effects must not queue behind it.
                is SignInUiEffect.ShowError -> launch {
                    val title = if (effect.upgrade) R.string.auth_err_upgrade_title else R.string.auth_error_generic
                    val retry = snackbar.showTripMessage(
                        context.getString(effect.failure.signInReason),
                        TripSnackbarKind.Error,
                        title = context.getString(title),
                        actionLabel = context.getString(R.string.action_retry),
                    )
                    if (retry) viewModel.onIntent(SignInIntent.GoogleClicked)
                }
            }
        }
    }
    SignInScreen(state, viewModel::onIntent, onBack, snackbar)
}

@Composable
internal fun SignInScreen(
    state: SignInUiState,
    onIntent: (SignInIntent) -> Unit,
    onBack: () -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    val colors = TripTheme.colors
    WhiteStatusBarIcons(enabled = true)
    Column(Modifier.fillMaxSize().background(colors.onboardingBackground)) {
        // E3 snackbar sits right above the footer (wireframe `.snack.top-foot`), over the scrolling content.
        Box(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                // Hero photo under the status bar and the clear top bar; wave bottom edge cut by code (tokens `assets.onboarding`).
                Box {
                    Image(
                        painterResource(AuthR.drawable.onb_sign_in_hero),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxWidth().aspectRatio(HERO_RATIO).clip(WaveBottomShape),
                    )
                    Box(Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = TripTheme.sizes.topAppBar).padding(4.dp)) {
                        if (state.isUpgrade) {
                            TopBarIconButton(TripIcons.Back, stringResource(R.string.action_back), onBack, Modifier.align(Alignment.CenterStart), tint = Color.White)
                        }
                        OnboardingLogo(onPhoto = true, modifier = Modifier.align(Alignment.Center))
                    }
                }
                Column(
                    Modifier.padding(start = OnboardingContentX, end = OnboardingContentX, top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.hasInvite) InviteCard(Modifier.padding(bottom = 8.dp))
                    Text(
                        stringResource(if (state.isUpgrade) R.string.auth_title_upgrade else R.string.auth_title_sign_in),
                        style = onboardingTitle,
                        color = colors.onOnboarding,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(if (state.isUpgrade) R.string.auth_subtitle_upgrade else R.string.auth_subtitle_sign_in),
                        style = onboardingBody,
                        color = onboardingBodyColor,
                    )
                    Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Perk(TripIcons.Smartphone, stringResource(R.string.auth_perk_devices))
                        Perk(TripIcons.Shield, stringResource(R.string.auth_perk_keep_data))
                    }
                }
            }
            TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
        OnboardingFooter(spacing = 12.dp) {
            if (!state.isOnline) OfflineNote(stringResource(R.string.auth_error_offline))
            GoogleSignInButton(
                text = stringResource(R.string.auth_google),
                onClick = { onIntent(SignInIntent.GoogleClicked) },
                modifier = Modifier.fillMaxWidth().semantics { if (state.isAuthenticating) liveRegion = LiveRegionMode.Polite },
                enabled = state.isOnline,
                loading = state.isAuthenticating,
                height = TripTheme.sizes.buttonMedium,
            )
            // Guest entry (moved from SCR-001's last page): plain sign-in only, never when upgrading.
            if (!state.isUpgrade) {
                TextButton(
                    onClick = { onIntent(SignInIntent.TryGuestClicked) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.primary),
                ) {
                    Text(stringResource(R.string.onb_try_guest), style = TripTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium), maxLines = 1)
                }
            }
            Text(
                stringResource(R.string.auth_privacy_note),
                style = TripTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Read-only benefit line: tonal tile 36, radius 10 (secondaryContainer 70% over the background). */
@Composable
private fun Perk(icon: ImageVector, text: String) {
    val colors = TripTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                .background(lerp(colors.onboardingBackground, colors.secondaryContainer, 0.7f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(20.dp))
        }
        Text(text, style = TripTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp), color = colors.onOnboarding)
    }
}

/** Hero crop 616:644, anchored to the top. */
private const val HERO_RATIO = 616f / 644f

@TripPreviews
@Composable
private fun UpgradePreview() = TripPreview { SignInScreen(SignInPreviewData.signIn.copy(isUpgrade = true), {}, {}) }

@TripPreviews
@Composable
private fun SignInPreview() = TripPreview { SignInScreen(SignInPreviewData.signIn, {}, {}) }

@TripPreviews
@Composable
private fun SignInOfflinePreview() = TripPreview { SignInScreen(SignInPreviewData.signIn.copy(isOnline = false), {}, {}) }
