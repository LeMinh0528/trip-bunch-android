package com.capybanana.tripbunch.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.capybanana.tripbunch.designsystem.component.TripNavItem
import com.capybanana.tripbunch.designsystem.component.TripNavigationBar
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

@Composable
fun TripBunchApp(container: AppContainer, pendingInvite: StateFlow<String?>, onInviteConsumed: () -> Unit) {
    val theme by container.preferences.theme.collectAsStateWithLifecycle(ThemePreference.SYSTEM)
    val updateRequired by container.preferences.isUpdateRequired.collectAsStateWithLifecycle(false)
    val dark = when (theme) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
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
        TripNavItem(stringResource(R.string.nav_home), TripIcons.Home),
        TripNavItem(stringResource(R.string.nav_stats), TripIcons.Stats),
        TripNavItem(stringResource(R.string.nav_settings), TripIcons.Settings),
    )

    Scaffold(
        containerColor = TripTheme.colors.background,
        // Screens draw under the status bar themselves (band / white bar); bottom inset is handled here.
        contentWindowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
        bottomBar = {
            if (selectedTab >= 0) {
                TripNavigationBar(navItems, selectedTab, onSelect = { navController.navigateToTab(RootTabs[it]) })
            }
        },
    ) { padding ->
        val reducedMotion = isReducedMotion()
        val duration = TripTheme.motion.medium
        NavHost(
            navController = navController,
            startDestination = start,
            modifier = Modifier.padding(padding),
            enterTransition = {
                if (reducedMotion) fadeIn(tween(duration)) else slideIntoContainer(SlideDirection.Start, tween(duration))
            },
            exitTransition = { if (reducedMotion) fadeOut(tween(duration)) else ExitTransition.None },
            popEnterTransition = { if (reducedMotion) fadeIn(tween(duration)) else EnterTransition.None },
            popExitTransition = {
                if (reducedMotion) fadeOut(tween(duration)) else slideOutOfContainer(SlideDirection.End, tween(duration))
            },
        ) {
            appGraph(navController, container)
        }
    }
}

/** Switch root tab: save the current tab's stack, restore the target's (Now-in-Android pattern). */
private fun NavHostController.navigateToTab(route: Any) = navigate(route) {
    popUpTo<TripListRoute> { saveState = true }
    launchSingleTop = true
    restoreState = true
}
