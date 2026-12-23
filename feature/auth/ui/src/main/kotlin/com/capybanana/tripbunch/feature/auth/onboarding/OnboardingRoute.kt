package com.capybanana.tripbunch.feature.auth.onboarding

import com.capybanana.tripbunch.feature.auth.navigation.AuthDeps
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Alignment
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
import com.capybanana.tripbunch.feature.auth.onboarding.components.OnboardingPreviewData
import kotlinx.coroutines.launch
import com.capybanana.tripbunch.feature.auth.R as AuthR

/** SCR-001 entry: the welcome carousel ([guestOnly] = false) or the guest name step pushed from SCR-002 (true). */
@Composable
internal fun OnboardingRoute(
    inviteToken: String?,
    guestOnly: Boolean,
    deps: AuthDeps,
    onFinished: () -> Unit,
    onBack: () -> Unit,
    onAuthenticated: (inviteToken: String?) -> Unit,
) {
    val viewModel = viewModel {
        OnboardingViewModel(inviteToken, guestOnly, deps.signInAsGuest, deps.markOnboardingSeen, deps.connectivity)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                OnboardingUiEffect.Finished -> onFinished()
                OnboardingUiEffect.Back -> onBack()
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
            PageDots(page, PAGE_COUNT, Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp))
            val last = page == PAGE_COUNT - 1
            // Intro only (2026-12-07): the last page hands over to SCR-002; sign-in and "Dùng thử" live there.
            TripButton(
                stringResource(if (last) R.string.onb_get_started else R.string.onb_continue),
                { onIntent(if (last) OnboardingIntent.GetStartedClicked else OnboardingIntent.NextClicked) },
                Modifier.fillMaxWidth(),
                size = TripButtonSize.Medium,
            )
            // Same height on every page so the button does not jump; "Bỏ qua" is pointless on the last page.
            if (last) Spacer(Modifier.heightIn(min = 48.dp)) else FooterTextButton(stringResource(R.string.onb_skip), TripTheme.colors.onOnboarding) {
                onIntent(OnboardingIntent.SkipClicked)
            }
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
private fun GuestNamePreview() = TripPreview { OnboardingScreen(OnboardingPreviewData.guestName, {}) }

@TripPreviews
@Composable
private fun GuestOfflinePreview() = TripPreview { OnboardingScreen(OnboardingPreviewData.guestName.copy(isOnline = false), {}) }
