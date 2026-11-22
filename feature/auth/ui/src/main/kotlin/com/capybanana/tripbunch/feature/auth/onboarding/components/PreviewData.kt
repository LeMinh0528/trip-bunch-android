package com.capybanana.tripbunch.feature.auth.onboarding.components

import com.capybanana.tripbunch.feature.auth.common.AuthFailure
import com.capybanana.tripbunch.feature.auth.onboarding.OnboardingStep
import com.capybanana.tripbunch.feature.auth.onboarding.OnboardingUiState

internal object OnboardingPreviewData {
    val welcome = OnboardingUiState()
    val guestName = OnboardingUiState(step = OnboardingStep.GuestName, displayName = "Nguyễn Thị Minh Khai Hồ Xuân Hương")
    val guestError = guestName.copy(displayName = "Minh", failure = AuthFailure.NETWORK)
}
