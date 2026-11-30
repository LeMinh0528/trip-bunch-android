package com.capybanana.tripbunch.feature.auth.onboarding

import com.capybanana.tripbunch.feature.auth.common.AuthFailure
import com.capybanana.tripbunch.user.domain.model.DisplayNameRules

internal enum class OnboardingStep { Welcome, GuestName }

internal data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.Welcome,
    /** Opened from a join link / QR without a session (FR-MEM-03): shows the invite card. */
    val hasInvite: Boolean = false,
    /** Welcome carousel page 0..[PAGE_COUNT]−1 (SRS-SCR-001-FR-13); kept when coming back from the guest step / SCR-002. */
    val page: Int = 0,
    val displayName: String = "",
    val isOnline: Boolean = true,
    val isSubmitting: Boolean = false,
) {
    val isNameValid: Boolean get() = DisplayNameRules.normalize(displayName) != null
    val canContinue: Boolean get() = isNameValid && isOnline && !isSubmitting
}

internal const val PAGE_COUNT = 3

internal sealed interface OnboardingIntent {
    data class PageChanged(val page: Int) : OnboardingIntent
    data object NextClicked : OnboardingIntent
    data object SkipClicked : OnboardingIntent
    data object SignInClicked : OnboardingIntent
    data object TryGuestClicked : OnboardingIntent
    data class NameChanged(val value: String) : OnboardingIntent
    data object ContinueClicked : OnboardingIntent
    data object BackClicked : OnboardingIntent
}

internal sealed interface OnboardingUiEffect {
    data class OpenSignIn(val inviteToken: String?) : OnboardingUiEffect
    data class Authenticated(val inviteToken: String?) : OnboardingUiEffect

    /** E3 above "Tiếp tục" (09-errors SCR-001); the typed name stays. "Thử lại" = tap Tiếp tục again. */
    data class GuestFailed(val failure: AuthFailure) : OnboardingUiEffect
}
