package com.capybanana.tripbunch.feature.auth.signin

import com.capybanana.tripbunch.feature.auth.common.AuthFailure

internal data class SignInUiState(
    val isUpgrade: Boolean = false,
    /** Opened from a join link / QR without a session (FR-MEM-03): invite card above the title. */
    val hasInvite: Boolean = false,
    val isOnline: Boolean = true,
    val isAuthenticating: Boolean = false,
)

internal sealed interface SignInIntent {
    data object GoogleClicked : SignInIntent
    data class GoogleTokenReceived(val idToken: String?) : SignInIntent
    /** Google gave no token (no account, SHA-1 not registered, Play services error): error snackbar, nothing sent (AUTH-03). */
    data object GoogleFailed : SignInIntent
    /** "Dùng thử không cần tài khoản" (moved here from SCR-001, 2026-12-07). */
    data object TryGuestClicked : SignInIntent
}

internal sealed interface SignInUiEffect {
    /** Ask the platform for a Google id_token (Credential Manager lives in the Route). */
    data object RequestGoogleToken : SignInUiEffect
    data object Done : SignInUiEffect
    data object OpenGuest : SignInUiEffect
    /** Google tapped with no connection (FR-08, 2026-12-23): info snackbar, the button itself is never disabled. */
    data object ShowOffline : SignInUiEffect

    /** E3 above the Google button (09-errors SCR-002): title by [upgrade], reason by [failure], "Thử lại" = tap Google again. */
    data class ShowError(val upgrade: Boolean, val failure: AuthFailure) : SignInUiEffect
}
