package com.capybanana.tripbunch.app.di.feature

import com.capybanana.tripbunch.app.di.AppData
import com.capybanana.tripbunch.feature.auth.navigation.AuthDeps
import com.capybanana.tripbunch.user.data.userRepository
import com.capybanana.tripbunch.user.domain.SignInAsGuestUseCase
import com.capybanana.tripbunch.user.domain.SignInWithGoogleUseCase
import com.capybanana.tripbunch.user.domain.UpgradeGuestUseCase

/** AuthDeps for :feature:auth:ui, built from the shared [AppData]. */
internal fun authDeps(data: AppData): AuthDeps = with(data) {
    AuthDeps(
        signInAsGuest = SignInAsGuestUseCase(userRepository),
        signInWithGoogle = SignInWithGoogleUseCase(userRepository),
        upgradeGuest = UpgradeGuestUseCase(userRepository),
        connectivity = connectivity,
        markOnboardingSeen = preferences::markOnboardingSeen,
    )
}
