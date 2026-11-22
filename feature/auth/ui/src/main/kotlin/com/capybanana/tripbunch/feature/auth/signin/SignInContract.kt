package com.capybanana.tripbunch.feature.auth.signin

import com.capybanana.tripbunch.feature.auth.common.AuthFailure
import com.capybanana.tripbunch.user.domain.model.ExistingAccount

/** Which action failed decides the error-box title (sign-in / upgrade / transfer). */
internal enum class SignInStage { SignIn, Upgrade, Transfer }

internal data class SignInUiState(
    val isUpgrade: Boolean = false,
    val isOnline: Boolean = true,
    val isAuthenticating: Boolean = false,
    val failure: AuthFailure? = null,
    val failedStage: SignInStage = SignInStage.SignIn,
    /** 409 IDENTITY_IN_USE: ask before moving guest data (FR-USER-14). */
    val transferTarget: ExistingAccount? = null,
)

internal sealed interface SignInIntent {
    data object GoogleClicked : SignInIntent
    data class GoogleTokenReceived(val idToken: String?) : SignInIntent
    data object ConfirmTransfer : SignInIntent
    data object CancelTransfer : SignInIntent
}

internal sealed interface SignInUiEffect {
    /** Ask the platform for a Google id_token (Credential Manager lives in the Route). */
    data object RequestGoogleToken : SignInUiEffect
    data object Done : SignInUiEffect
}
