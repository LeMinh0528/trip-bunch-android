package com.capybanana.tripbunch.feature.auth.signin

import com.capybanana.tripbunch.feature.auth.common.AuthFailure
import com.capybanana.tripbunch.user.domain.model.ExistingAccount

/** Which action failed decides the error snackbar title (sign-in / upgrade / transfer). */
internal enum class SignInStage { SignIn, Upgrade, Transfer }

internal data class SignInUiState(
    val isUpgrade: Boolean = false,
    val isOnline: Boolean = true,
    val isAuthenticating: Boolean = false,
    /** 409 IDENTITY_IN_USE: ask before moving guest data (FR-USER-14). */
    val transferTarget: ExistingAccount? = null,
)

internal sealed interface SignInIntent {
    data object GoogleClicked : SignInIntent
    data class GoogleTokenReceived(val idToken: String?) : SignInIntent
    /** Google gave no token (no account, SHA-1 not registered, Play services error): error snackbar, nothing sent (AUTH-03). */
    data object GoogleFailed : SignInIntent
    data object ConfirmTransfer : SignInIntent
    data object CancelTransfer : SignInIntent
}

internal sealed interface SignInUiEffect {
    /** Ask the platform for a Google id_token (Credential Manager lives in the Route). */
    data object RequestGoogleToken : SignInUiEffect
    data object Done : SignInUiEffect

    /** E3 above the Google button (09-errors SCR-002): title by [stage], reason by [failure], "Thử lại" = tap Google again. */
    data class ShowError(val stage: SignInStage, val failure: AuthFailure) : SignInUiEffect
}
