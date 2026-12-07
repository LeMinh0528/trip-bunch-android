package com.capybanana.tripbunch.feature.auth.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.capybanana.tripbunch.user.domain.SignInAsGuestUseCase
import com.capybanana.tripbunch.user.domain.SignInWithGoogleUseCase
import com.capybanana.tripbunch.user.domain.UpgradeGuestUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import com.capybanana.tripbunch.feature.auth.onboarding.OnboardingRoute
import com.capybanana.tripbunch.feature.auth.signin.SignInRoute

/** SCR-001 welcome carousel: intro only, shown once per install, then SCR-002 (2026-12-07). */
@Serializable
data object OnboardingDestination

/**
 * SCR-002, the signed-out root (also after an expired Google session, error-states §4.1). [upgrade] = guest → Google
 * account, keeping all data (FR-USER-13; pushed, has Back).
 * [inviteToken] (join link / QR without a session) is kept through guest / sign-in and handed back to SCR-016 (FR-MEM-03).
 */
@Serializable
data class SignInDestination(val upgrade: Boolean = false, val inviteToken: String? = null)

/** Guest name step, pushed from SCR-002's "Dùng thử không cần tài khoản". */
@Serializable
data class GuestNameDestination(val inviteToken: String? = null)

class AuthDeps(
    val signInAsGuest: SignInAsGuestUseCase,
    val signInWithGoogle: SignInWithGoogleUseCase,
    val upgradeGuest: UpgradeGuestUseCase,
    val connectivity: Flow<Boolean>,
    val markOnboardingSeen: () -> Unit,
)

/**
 * [onAuthenticated]: a session exists (guest or Google) → :app opens SCR-016 with the token, else
 * Home. Upgrade mode pops itself on success (the session stays the same user).
 */
fun NavGraphBuilder.authGraph(navController: NavController, deps: AuthDeps, onAuthenticated: (inviteToken: String?) -> Unit) {
    composable<OnboardingDestination> {
        OnboardingRoute(
            inviteToken = null,
            guestOnly = false,
            deps = deps,
            // Replace the carousel: Back on SCR-002 leaves the app instead of reopening onboarding.
            onFinished = { navController.navigate(SignInDestination()) { popUpTo(navController.graph.id) { inclusive = true } } },
            onBack = { navController.popBackStack() },
            onAuthenticated = onAuthenticated,
        )
    }
    composable<GuestNameDestination> { entry ->
        OnboardingRoute(
            inviteToken = entry.toRoute<GuestNameDestination>().inviteToken,
            guestOnly = true,
            deps = deps,
            onFinished = {},
            onBack = { navController.popBackStack() },
            onAuthenticated = onAuthenticated,
        )
    }
    composable<SignInDestination> { entry ->
        val destination = entry.toRoute<SignInDestination>()
        SignInRoute(
            destination = destination,
            deps = deps,
            onBack = { navController.popBackStack() },
            onDone = { if (destination.upgrade) navController.popBackStack() else onAuthenticated(destination.inviteToken) },
            onOpenGuest = { navController.navigate(GuestNameDestination(destination.inviteToken)) },
        )
    }
}
