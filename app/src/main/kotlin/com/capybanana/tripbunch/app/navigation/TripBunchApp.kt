package com.capybanana.tripbunch.app.navigation

import androidx.compose.runtime.getValue
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import com.capybanana.tripbunch.feature.chat.navigation.ChatDestination
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.capybanana.tripbunch.app.di.AppContainer
import com.capybanana.tripbunch.core.model.ThemePreference
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.app.R as AppR
import com.capybanana.tripbunch.designsystem.component.clearFocusOnTap
import com.capybanana.tripbunch.designsystem.component.LocalNavBarScrollState
import com.capybanana.tripbunch.designsystem.component.TripNavItem
import com.capybanana.tripbunch.designsystem.component.TripNavigationBar
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.showTripMessage
import com.capybanana.tripbunch.designsystem.component.rememberNavBarScrollState
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripBunchTheme
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.isReducedMotion
import com.capybanana.tripbunch.designsystem.theme.isTouchExplorationOn
import com.capybanana.tripbunch.feature.auth.navigation.OnboardingDestination
import com.capybanana.tripbunch.feature.auth.navigation.SignInDestination
import com.capybanana.tripbunch.feature.auth.session.SessionAlertHost
import com.capybanana.tripbunch.user.domain.SessionAlert
import kotlinx.coroutines.flow.combine
import com.capybanana.tripbunch.feature.members.navigation.JoinTripDestination
import com.capybanana.tripbunch.feature.settings.navigation.SettingsDestination
import com.capybanana.tripbunch.feature.stats.navigation.SpendingOverviewDestination
import com.capybanana.tripbunch.feature.trips.navigation.TripListDestination
import com.capybanana.tripbunch.feature.update.navigation.ForceUpdateDestination
import com.capybanana.tripbunch.feature.update.navigation.updateGraph
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

private enum class SessionState { Loading, SignedOut, SignedIn, Expired }

/** The three root tabs, each keeping its own back stack (MOBILE §3). */
private val RootTabs = listOf(TripListDestination, SpendingOverviewDestination, SettingsDestination)

/** Push / back slide distance (DESIGN "Chuyển động": "trượt 30dp"; not a token). */
private val PUSH_SHIFT = 30.dp

private fun NavDestination.isChat(): Boolean = hasRoute(ChatDestination::class)

private fun NavDestination.isRootTab(): Boolean = hierarchy.any { node -> RootTabs.any { tab -> node.hasRoute(tab::class) } }

@Composable
fun TripBunchApp(container: AppContainer, pendingInvite: StateFlow<String?>, onInviteConsumed: () -> Unit) {
    // null until the stored value arrives: applying the SYSTEM placeholder would recreate the activity in a loop.
    val theme by container.preferences.theme.collectAsStateWithLifecycle<ThemePreference?>(null)
    val updateRequired by container.preferences.isUpdateRequired.collectAsStateWithLifecycle(false)
    val dark = when (theme) {
        null, ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    // The window (background, status-bar icons, MIUI dimming) follows the app setting, not only Compose.
    LaunchedEffect(theme) {
        AppCompatDelegate.setDefaultNightMode(
            when (theme ?: return@LaunchedEffect) {
                ThemePreference.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                ThemePreference.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                ThemePreference.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            },
        )
    }
    TripBunchTheme(darkTheme = dark) {
        if (updateRequired) {
            // 426 UPGRADE_REQUIRED: SCR-030 replaces the whole navigation, no way back (FR-USER-17).
            NavHost(rememberNavController(), startDestination = ForceUpdateDestination) { updateGraph(container.updateDeps) }
        } else {
            SessionHost(container, pendingInvite, onInviteConsumed)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionHost(container: AppContainer, pendingInvite: StateFlow<String?>, onInviteConsumed: () -> Unit) {
    val sessionFlow = remember(container) {
        combine(container.userRepository.observeCurrentUser(), container.userRepository.observeSessionAlert()) { user, alert ->
            when {
                user == null -> SessionState.SignedOut
                alert == SessionAlert.Expired -> SessionState.Expired
                else -> SessionState.SignedIn
            }
        }
    }
    val session by sessionFlow.collectAsStateWithLifecycle(SessionState.Loading)
    if (session == SessionState.Loading) {
        LaunchSplash()
        return
    }
    val navController = rememberNavController()
    val preferences = container.preferences
    // Start destination is fixed at first composition; later session changes navigate explicitly.
    // Signed out: SCR-001 only the first time on this install, SCR-002 afterwards (2026-12-07).
    // Expired = signed out for the UI: plain SCR-002, no special copy; the stored session only keeps the data owner
    // (same user signs in → data and outbox kept, anyone else → wiped by SyncEngine, error-states §4.1).
    val start: Any = remember {
        when (session) {
            SessionState.SignedIn -> MainGraph.also { preferences.markOnboardingSeen() }
            SessionState.Expired -> SignInDestination()
            else -> if (preferences.isOnboardingSeen) SignInDestination() else OnboardingDestination
        }
    }
    // Session expired while the app runs: replace everything with SCR-002 (data and outbox kept).
    LaunchedEffect(session) {
        if (session == SessionState.Expired && navController.currentBackStackEntry?.destination?.hasRoute<SignInDestination>() != true) {
            navController.navigate(SignInDestination()) { popUpTo(navController.graph.id) { inclusive = true } }
        }
    }

    val invite by pendingInvite.collectAsStateWithLifecycle()
    LaunchedEffect(invite, session) {
        val token = invite ?: return@LaunchedEffect
        when (session) {
            SessionState.SignedIn -> navController.navigate(JoinTripDestination(token))
            // Join link without a session: straight to SCR-002 with the invite card; onboarding is skipped for good.
            SessionState.SignedOut, SessionState.Expired -> {
                preferences.markOnboardingSeen()
                navController.navigate(SignInDestination(inviteToken = token)) { popUpTo(navController.graph.id) { inclusive = true } }
            }
            SessionState.Loading -> return@LaunchedEffect
        }
        onInviteConsumed()
    }

    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val selectedTab = RootTabs.indexOfFirst { tab -> destination?.hierarchy?.any { it.hasRoute(tab::class) } == true }
    val navItems = listOf(
        TripNavItem(stringResource(R.string.nav_home), TripIcons.Home, TripIcons.HomeFilled),
        TripNavItem(stringResource(R.string.nav_stats), TripIcons.Stats, TripIcons.StatsFilled),
        TripNavItem(stringResource(R.string.nav_settings), TripIcons.Settings, TripIcons.SettingsFilled),
    )

    // Hide on scroll (DESIGN "Navigation bar"): held while the keyboard is up; never with a screen reader; shown on tab change.
    val navBar = rememberNavBarScrollState()
    val screenReader = isTouchExplorationOn()
    navBar.frozen = WindowInsets.isImeVisible || screenReader
    LaunchedEffect(selectedTab, screenReader) { navBar.visible = true }

    // Edge to edge: every screen handles its own bottom inset (TripScaffold / FooterBar / ContentTray). Root tabs
    // scroll under the floating nav bar drawn on top here and keep navBarClearance() free (FAB, snackbar, list end).
    CompositionLocalProvider(LocalNavBarScrollState provides navBar) {
    Box(Modifier.fillMaxSize().background(TripTheme.colors.headerBand).clearFocusOnTap()) {
        val reducedMotion = isReducedMotion()
        val motion = TripTheme.motion
        val shift = with(LocalDensity.current) { PUSH_SHIFT.roundToPx() }
        val tabIn = fadeIn(tween(motion.short3, easing = motion.standard))
        val tabOut = fadeOut(tween(motion.short3, easing = motion.standard))
        // DESIGN "Chuyển động" push / back (Android): X axis, 30dp + fade, medium2 emphasized decelerate in,
        // short4 emphasized accelerate out; reduced motion keeps a 150ms fade only.
        fun enter(from: Int) = if (reducedMotion) tabIn else
            slideInHorizontally(tween(motion.medium2, easing = motion.emphasizedDecelerate)) { from } +
                fadeIn(tween(motion.medium2, easing = motion.emphasizedDecelerate))
        fun exit(to: Int) = if (reducedMotion) tabOut else
            slideOutHorizontally(tween(motion.short4, easing = motion.emphasizedAccelerate)) { to } +
                fadeOut(tween(motion.short4, easing = motion.emphasizedAccelerate))
        // SCR-019 is a full-screen sheet over SCR-028: slides up / down over it, the trip detail stays put underneath.
        val sheetIn = if (reducedMotion) tabIn else slideInVertically(tween(motion.medium2, easing = motion.emphasizedDecelerate)) { it }
        val sheetOut = if (reducedMotion) tabOut else slideOutVertically(tween(motion.short4, easing = motion.emphasizedAccelerate)) { it }
        NavHost(
            navController = navController,
            startDestination = start,
            modifier = Modifier.fillMaxSize().nestedScroll(navBar.connection),
            // Switching between the 3 root tabs is a sibling swap, not a push: fade through, no slide.
            enterTransition = {
                when {
                    targetState.destination.isChat() -> sheetIn
                    initialState.destination.isRootTab() && targetState.destination.isRootTab() -> tabIn
                    else -> enter(shift)
                }
            },
            exitTransition = {
                when {
                    targetState.destination.isChat() -> ExitTransition.KeepUntilTransitionsFinished
                    initialState.destination.isRootTab() && targetState.destination.isRootTab() -> tabOut
                    else -> exit(-shift)
                }
            },
            popEnterTransition = {
                when {
                    initialState.destination.isChat() -> EnterTransition.None
                    initialState.destination.isRootTab() && targetState.destination.isRootTab() -> tabIn
                    else -> enter(-shift)
                }
            },
            popExitTransition = {
                when {
                    initialState.destination.isChat() -> sheetOut
                    initialState.destination.isRootTab() && targetState.destination.isRootTab() -> tabOut
                    else -> exit(shift)
                }
            },
        ) {
            appGraph(navController, container)
        }
        if (selectedTab >= 0) {
            TripNavigationBar(
                navItems,
                selectedTab,
                onSelect = { navController.navigateToTab(RootTabs[it]) },
                Modifier.align(Alignment.BottomCenter),
                visible = navBar.visible,
                onScrimTap = navBar.scrimDismiss,
            )
        }
        // An offline change lost to a newer server copy (409, FR-SYNC-04): info snackbar, not an error.
        val conflicts = remember { SnackbarHostState() }
        val takenLatest = stringResource(R.string.sync_taken_latest)
        LaunchedEffect(Unit) { container.syncEngine.conflicts.collect { conflicts.showTripMessage(takenLatest, icon = TripIcons.Sync) } }
        TripSnackbarHost(conflicts, Modifier.align(Alignment.BottomCenter))

        // Other members' news from realtime / delta pull (14-notify), over every screen while signed in.
        InAppNotificationHost(
            events = container.syncEngine.events,
            enabled = session == SessionState.SignedIn,
            visibleChatTrip = backStack?.takeIf { it.destination.isChat() }?.toRoute<ChatDestination>()?.tripId,
            onOpen = navController::openRemoteEvent,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // Guest deleted by the 90-day cleanup (error-states §4.1): dialog over whatever screen is open.
        val goHome = { navController.navigate(MainGraph) { popUpTo(navController.graph.id) { inclusive = true } } }
        SessionAlertHost(
            container.userRepository,
            onGuestReset = { signIn ->
                goHome()
                if (signIn) navController.navigate(SignInDestination(upgrade = true))
            },
        )
    }
    }
}

/**
 * Switch root tab: the 3 tabs are one level (like iOS's TabView), not a stack. Pop everything above MainGraph (the
 * current tab and its sub-screens, saved), then restore the target's stack. Only one tab is ever in the back stack,
 * so Back on a tab root leaves the app instead of walking back through earlier tabs.
 */
private fun NavHostController.navigateToTab(route: Any) = navigate(route) {
    popUpTo<MainGraph> { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** Same picture as the launch splash (themes.xml Theme.TripBunch.Starting) while the session loads, so the hand-off is seamless. */
@Composable
private fun LaunchSplash() {
    Box(Modifier.fillMaxSize().background(colorResource(AppR.color.ic_launcher_background)), contentAlignment = Alignment.Center) {
        Image(painterResource(AppR.drawable.splash_icon), contentDescription = null, Modifier.requiredSize(240.dp))
    }
}
