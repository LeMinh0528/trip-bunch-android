package com.capybanana.tripbunch.feature.auth.onboarding

import com.capybanana.tripbunch.feature.auth.navigation.OnboardingDestination
import com.capybanana.tripbunch.feature.auth.navigation.AuthDeps
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.getValue
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripSnackbarKind
import com.capybanana.tripbunch.designsystem.component.showTripMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.auth.common.LogoPadding
import com.capybanana.tripbunch.feature.auth.common.OnboardingContentX
import com.capybanana.tripbunch.feature.auth.common.OnboardingFooter
import com.capybanana.tripbunch.feature.auth.common.OnboardingInsetImage
import com.capybanana.tripbunch.feature.auth.common.OnboardingLogo
import com.capybanana.tripbunch.feature.auth.common.PageDots
import com.capybanana.tripbunch.feature.auth.common.WhiteStatusBarIcons
import com.capybanana.tripbunch.feature.auth.common.onboardingBody
import com.capybanana.tripbunch.feature.auth.common.onboardingBodyColor
import com.capybanana.tripbunch.feature.auth.common.onboardingTitle
import com.capybanana.tripbunch.feature.auth.common.trim
import com.capybanana.tripbunch.feature.auth.onboarding.components.GuestNameStep
import com.capybanana.tripbunch.feature.auth.onboarding.components.InviteCard
import com.capybanana.tripbunch.feature.auth.onboarding.components.OnboardingPreviewData
import kotlinx.coroutines.launch
import com.capybanana.tripbunch.feature.auth.R as AuthR

/** SCR-001 entry: welcome carousel (or the invite page) and the guest name step. */
@Composable
internal fun OnboardingRoute(
    destination: OnboardingDestination,
    deps: AuthDeps,
    onOpenSignIn: (inviteToken: String?) -> Unit,
    onAuthenticated: (inviteToken: String?) -> Unit,
) {
    val viewModel = viewModel { OnboardingViewModel(destination.inviteToken, deps.signInAsGuest, deps.connectivity) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is OnboardingUiEffect.OpenSignIn -> onOpenSignIn(effect.inviteToken)
                is OnboardingUiEffect.Authenticated -> onAuthenticated(effect.inviteToken)
                is OnboardingUiEffect.GuestFailed -> launch {
                    val retry = snackbar.showTripMessage(
                        context.getString(effect.failure.guestReason),
                        TripSnackbarKind.Error,
                        title = context.getString(R.string.onb_err_guest_title),
                        actionLabel = context.getString(R.string.action_retry),
                        icon = TripIcons.WifiOff,
                    )
                    if (retry) viewModel.onIntent(OnboardingIntent.ContinueClicked)
                }
            }
        }
    }
    // The bar belongs to the guest step: leaving it drops the message.
    LaunchedEffect(state.step) { if (state.step != OnboardingStep.GuestName) snackbar.currentSnackbarData?.dismiss() }
    BackHandler(enabled = state.step == OnboardingStep.GuestName) { viewModel.onIntent(OnboardingIntent.BackClicked) }
    OnboardingScreen(state, viewModel::onIntent, snackbar)
}

@Composable
internal fun OnboardingScreen(
    state: OnboardingUiState,
    onIntent: (OnboardingIntent) -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    when {
        state.step == OnboardingStep.GuestName ->
            Box(Modifier.fillMaxSize().background(TripTheme.colors.surface).windowInsetsPadding(WindowInsets.safeDrawing)) {
                GuestNameStep(state, onIntent, snackbar)
            }
        state.hasInvite -> InvitePage(onIntent)
        else -> WelcomeCarousel(state.page, onIntent)
    }
}

private class WelcomePage(@DrawableRes val image: Int, @StringRes val title: Int, @StringRes val body: Int)

private val pages = listOf(
    WelcomePage(AuthR.drawable.onb_itinerary, R.string.onb_p1_title, R.string.onb_p1_body),
    WelcomePage(AuthR.drawable.onb_split_expenses, R.string.onb_p2_title, R.string.onb_p2_body),
    WelcomePage(AuthR.drawable.onb_memories, R.string.onb_p3_title, R.string.onb_p3_body),
)

/**
 * 3 pages, no wrap-around; "Bỏ qua" jumps to the last page (SRS-SCR-001-FR-13). The ViewModel owns the page; only a
 * settled page is reported back, so a Skip animation crossing page 2 is not cut short.
 */
@Composable
private fun WelcomeCarousel(page: Int, onIntent: (OnboardingIntent) -> Unit) {
    val pager = rememberPagerState(initialPage = page) { PAGE_COUNT }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { onIntent(OnboardingIntent.PageChanged(it)) } }
    LaunchedEffect(page) { if (pager.currentPage != page) pager.animateScrollToPage(page) }
    WhiteStatusBarIcons(enabled = pager.currentPage == 0)

    Column(Modifier.fillMaxSize().background(TripTheme.colors.onboardingBackground)) {
        HorizontalPager(pager, Modifier.weight(1f)) { index -> WelcomePageContent(index) }
        OnboardingFooter {
            PageDots(page, PAGE_COUNT, Modifier.padding(start = 8.dp, bottom = 16.dp))
            val last = page == PAGE_COUNT - 1
            TripButton(
                stringResource(if (last) R.string.onb_sign_in else R.string.onb_continue),
                { onIntent(if (last) OnboardingIntent.SignInClicked else OnboardingIntent.NextClicked) },
                Modifier.fillMaxWidth(),
                size = TripButtonSize.Medium,
            )
            FooterTextButton(
                stringResource(if (last) R.string.onb_try_guest else R.string.onb_skip),
                color = if (last) TripTheme.colors.primary else TripTheme.colors.onOnboarding,
            ) { onIntent(if (last) OnboardingIntent.TryGuestClicked else OnboardingIntent.SkipClicked) }
        }
    }
}

@Composable
private fun WelcomePageContent(index: Int) {
    val page = pages[index]
    val colors = TripTheme.colors
    // Page 2: butter accent 0–300dp from the top, fading into the cream by 470dp (`color.onboarding.derived.accentGradient`).
    val background = if (index == 1) {
        with(LocalDensity.current) {
            Brush.verticalGradient(
                0f to colors.onboardingBackgroundAccent,
                300.dp.toPx() / 470.dp.toPx() to colors.onboardingBackgroundAccent,
                1f to colors.onboardingBackground,
                endY = 470.dp.toPx(),
            )
        }
    } else {
        SolidColor(colors.onboardingBackground)
    }
    Column(Modifier.fillMaxSize().background(background).verticalScroll(rememberScrollState())) {
        if (index == 0) {
            // Full-bleed photo under the status bar; diagonal edge + itinerary card are part of the (transparent) image.
            Box {
                Image(
                    painterResource(page.image),
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth(),
                )
                OnboardingLogo(onPhoto = true, modifier = Modifier.statusBarsPadding().then(LogoPadding))
            }
        } else {
            OnboardingLogo(onPhoto = false, modifier = Modifier.statusBarsPadding().then(LogoPadding))
            OnboardingInsetImage(page.image)
        }
        PageCopy(page.title, page.body, comingSoon = index == 2)
    }
}

@Composable
private fun PageCopy(@StringRes title: Int, @StringRes body: Int, comingSoon: Boolean) {
    Column(
        Modifier.padding(start = OnboardingContentX, end = OnboardingContentX, top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (comingSoon) ComingSoonChip()
        Text(
            stringResource(title),
            style = onboardingTitle,
            color = TripTheme.colors.onOnboarding,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(body), style = onboardingBody, color = onboardingBodyColor)
    }
}

/** "Sắp ra mắt": green hue pill, 13/18 500 (photos are not built yet). */
@Composable
private fun ComingSoonChip() {
    val hue = TripTheme.hues.green
    Text(
        stringResource(R.string.onb_coming_soon),
        style = TripTheme.typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
        color = hue.content,
        modifier = Modifier.background(hue.container, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

/** Opened from a join link / QR without a session: one page, no dots, invite card over the photo (FR-09, FR-14). */
@Composable
private fun InvitePage(onIntent: (OnboardingIntent) -> Unit) {
    Column(Modifier.fillMaxSize().background(TripTheme.colors.onboardingBackground)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            OnboardingLogo(onPhoto = false, modifier = Modifier.statusBarsPadding().then(LogoPadding))
            OnboardingInsetImage(AuthR.drawable.onb_memories)
            InviteCard(Modifier.padding(horizontal = 20.dp).trim(top = 28.dp))
            Column(
                Modifier.padding(start = OnboardingContentX, end = OnboardingContentX, top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    stringResource(R.string.onb_invite_page_title),
                    style = onboardingTitle.copy(fontSize = 28.sp, lineHeight = 34.sp),
                    color = TripTheme.colors.onOnboarding,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(R.string.onb_invite_page_body), style = onboardingBody, color = onboardingBodyColor)
            }
        }
        OnboardingFooter {
            TripButton(stringResource(R.string.onb_sign_in), { onIntent(OnboardingIntent.SignInClicked) }, Modifier.fillMaxWidth(), size = TripButtonSize.Medium)
            FooterTextButton(stringResource(R.string.onb_try_guest), TripTheme.colors.primary) { onIntent(OnboardingIntent.TryGuestClicked) }
        }
    }
}

/** Text button under the main CTA: 48dp, title-medium 500; ink ("Bỏ qua") or primary ("Dùng thử…"). */
@Composable
private fun FooterTextButton(text: String, color: Color, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = color),
    ) {
        Text(text, style = TripTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium), maxLines = 1)
    }
}

@TripPreviews
@Composable
private fun WelcomePreview() = TripPreview { OnboardingScreen(OnboardingPreviewData.welcome, {}) }

@TripPreviews
@Composable
private fun WelcomeSplitPreview() = TripPreview { OnboardingScreen(OnboardingPreviewData.welcome.copy(page = 1), {}) }

@TripPreviews
@Composable
private fun WelcomeLastPreview() = TripPreview { OnboardingScreen(OnboardingPreviewData.welcome.copy(page = 2), {}) }

@TripPreviews
@Composable
private fun WelcomeInvitePreview() = TripPreview { OnboardingScreen(OnboardingPreviewData.welcome.copy(hasInvite = true), {}) }

@TripPreviews
@Composable
private fun GuestNamePreview() = TripPreview { OnboardingScreen(OnboardingPreviewData.guestName, {}) }

@TripPreviews
@Composable
private fun GuestOfflinePreview() = TripPreview { OnboardingScreen(OnboardingPreviewData.guestName.copy(isOnline = false), {}) }
