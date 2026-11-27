package com.capybanana.tripbunch.app.navigation

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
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
import com.capybanana.tripbunch.app.di.AppContainer
import com.capybanana.tripbunch.core.model.ThemePreference
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.clearFocusOnTap
import com.capybanana.tripbunch.designsystem.component.LocalNavBarScrollState
import com.capybanana.tripbunch.designsystem.component.TripNavItem
import com.capybanana.tripbunch.designsystem.component.TripNavigationBar
import com.capybanana.tripbunch.designsystem.component.rememberNavBarScrollState
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripBunchTheme
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.isReducedMotion
import com.capybanana.tripbunch.feature.auth.navigation.OnboardingRoute
import com.capybanana.tripbunch.feature.members.navigation.JoinTripRoute
import com.capybanana.tripbunch.feature.settings.navigation.SettingsRoute
import com.capybanana.tripbunch.feature.stats.navigation.SpendingOverviewRoute
import com.capybanana.tripbunch.feature.trips.navigation.TripListRoute
import com.capybanana.tripbunch.feature.update.navigation.ForceUpdateRoute
import com.capybanana.tripbunch.feature.update.navigation.updateGraph
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

private enum class SessionState { Loading, SignedOut, SignedIn }

/** The three root tabs, each keeping its own back stack (MOBILE §3). */
private val RootTabs = listOf(TripListRoute, SpendingOverviewRoute, SettingsRoute)

/** Push / back slide distance (DESIGN "Chuyển động": "trượt 30dp"; not a token). */
private val PUSH_SHIFT = 30.dp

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
            NavHost(rememberNavController(), startDestination = ForceUpdateRoute) { updateGraph(container.updateDeps) }
        } else {
            SessionHost(container, pendingInvite, onInviteConsumed)
        }
    }
}

/** TalkBack (touch exploration) on, live. */
@Composable
private fun isTouchExplorationOn(): Boolean {
    val manager = LocalContext.current.getSystemService(AccessibilityManager::class.java)
    var on by remember { mutableStateOf(manager.isTouchExplorationEnabled) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { on = it }
        manager.addTouchExplorationStateChangeListener(listener)
        onDispose { manager.removeTouchExplorationStateChangeListener(listener) }
    }
    return on
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionHost(container: AppContainer, pendingInvite: StateFlow<String?>, onInviteConsumed: () -> Unit) {
    val sessionFlow = remember(container) {
        container.userRepository.observeCurrentUser().map { if (it == null) SessionState.SignedOut else SessionState.SignedIn }
    }
    val session by sessionFlow.collectAsStateWithLifecycle(SessionState.Loading)
    if (session == SessionState.Loading) {
        LoadingState()
        return
    }
    val navController = rememberNavController()
    // Start destination is fixed at first composition; later session changes navigate explicitly.
    val start: Any = remember { if (session == SessionState.SignedIn) MainGraph else OnboardingRoute() }

    val invite by pendingInvite.collectAsStateWithLifecycle()
    LaunchedEffect(invite, session) {
        val token = invite ?: return@LaunchedEffect
        if (session == SessionState.SignedIn) {
            navController.navigate(JoinTripRoute(token))
        } else {
            navController.navigate(OnboardingRoute(token)) { popUpTo(navController.graph.id) { inclusive = true } }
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
        NavHost(
            navController = navController,
            startDestination = start,
            modifier = Modifier.fillMaxSize().nestedScroll(navBar.connection),
            // Switching between the 3 root tabs is a sibling swap, not a push: fade through, no slide.
            enterTransition = { if (initialState.destination.isRootTab() && targetState.destination.isRootTab()) tabIn else enter(shift) },
            exitTransition = { if (initialState.destination.isRootTab() && targetState.destination.isRootTab()) tabOut else exit(-shift) },
            popEnterTransition = { if (initialState.destination.isRootTab() && targetState.destination.isRootTab()) tabIn else enter(-shift) },
            popExitTransition = { if (initialState.destination.isRootTab() && targetState.destination.isRootTab()) tabOut else exit(shift) },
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
