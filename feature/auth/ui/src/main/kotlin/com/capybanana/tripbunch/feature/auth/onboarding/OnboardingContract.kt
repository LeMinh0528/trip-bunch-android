package com.capybanana.tripbunch.feature.auth.onboarding

import com.capybanana.tripbunch.feature.auth.common.AuthFailure
import com.capybanana.tripbunch.user.domain.model.DisplayNameRules

internal enum class OnboardingStep { Welcome, GuestName }

internal data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.Welcome,
    /** Welcome carousel page 0..[PAGE_COUNT]−1 (SRS-SCR-001-FR-13). */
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
    /** Last page "Bắt đầu": onboarding is done for this install → SCR-002 (2026-12-07). */
    data object GetStartedClicked : OnboardingIntent
    data class NameChanged(val value: String) : OnboardingIntent
    data object ContinueClicked : OnboardingIntent
    data object BackClicked : OnboardingIntent
}

internal sealed interface OnboardingUiEffect {
    data object Finished : OnboardingUiEffect
    data class Authenticated(val inviteToken: String?) : OnboardingUiEffect

    /** Back on the guest step opened from SCR-002: return there. */
    data object Back : OnboardingUiEffect

    /** E3 above "Tiếp tục" (09-errors SCR-001); the typed name stays. "Thử lại" = tap Tiếp tục again. */
    data class GuestFailed(val failure: AuthFailure) : OnboardingUiEffect
}
