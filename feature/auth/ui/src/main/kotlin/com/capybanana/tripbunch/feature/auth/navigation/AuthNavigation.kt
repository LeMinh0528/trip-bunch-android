package com.capybanana.tripbunch.feature.auth.navigation

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.capybanana.tripbunch.feature.auth.onboarding.OnboardingViewModel
import com.capybanana.tripbunch.feature.auth.signin.SignInViewModel
import com.capybanana.tripbunch.user.domain.SignInAsGuestUseCase
import com.capybanana.tripbunch.user.domain.SignInWithGoogleUseCase
import com.capybanana.tripbunch.user.domain.UpgradeGuestUseCase
import com.capybanana.tripbunch.user.domain.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import com.capybanana.tripbunch.feature.auth.onboarding.OnboardingRoute as OnboardingEntry
import com.capybanana.tripbunch.feature.auth.signin.SignInRoute as SignInEntry

/** SCR-001. [inviteToken] is kept through guest / sign-in and handed back to SCR-016 (FR-MEM-03). */
@Serializable
data class OnboardingRoute(val inviteToken: String? = null)

/** SCR-002. [upgrade] = guest → Google account, keeping all data (FR-USER-13). */
@Serializable
data class SignInRoute(val upgrade: Boolean = false, val inviteToken: String? = null)

class AuthDeps(
    val signInAsGuest: SignInAsGuestUseCase,
    val signInWithGoogle: SignInWithGoogleUseCase,
    val upgradeGuest: UpgradeGuestUseCase,
    val userRepository: UserRepository,
    val connectivity: Flow<Boolean>,
)

/**
 * [onAuthenticated]: a new session exists (guest or Google) → :app opens SCR-016 with the token, else Home.
 * Upgrade mode pops itself on success (the session stays the same user).
 */
fun NavGraphBuilder.authGraph(navController: NavController, deps: AuthDeps, onAuthenticated: (inviteToken: String?) -> Unit) {
    composable<OnboardingRoute> { entry ->
        val route = entry.toRoute<OnboardingRoute>()
        OnboardingEntry(
            viewModel = viewModel { OnboardingViewModel(route.inviteToken, deps.signInAsGuest, deps.connectivity) },
            onOpenSignIn = { token -> navController.navigate(SignInRoute(upgrade = false, inviteToken = token)) },
            onAuthenticated = onAuthenticated,
        )
    }
    composable<SignInRoute> { entry ->
        val route = entry.toRoute<SignInRoute>()
        SignInEntry(
            viewModel = viewModel { SignInViewModel(route.upgrade, deps.signInWithGoogle, deps.upgradeGuest, deps.connectivity) },
            onBack = { navController.popBackStack() },
            onDone = { if (route.upgrade) navController.popBackStack() else onAuthenticated(route.inviteToken) },
        )
    }
}
