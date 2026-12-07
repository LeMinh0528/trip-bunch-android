package com.capybanana.tripbunch.feature.auth.common

import androidx.annotation.StringRes
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.designsystem.R

/** Reason line (body) of the E3 error snackbar, by cause. */
internal enum class AuthFailure(@StringRes val guestReason: Int, @StringRes val signInReason: Int) {
    NETWORK(R.string.onb_err_guest_network, R.string.auth_err_network),
    SERVER(R.string.onb_err_guest_server, R.string.auth_err_server),
    RATE_LIMITED(R.string.onb_err_guest_rate_limited, R.string.auth_err_rate_limited),
    GOOGLE(R.string.onb_err_guest_server, R.string.auth_err_google),
    /** 409 on upgrade: the Google account already has data; the guest session is kept (AUTH-10, no transfer). */
    IDENTITY_IN_USE(R.string.onb_err_guest_server, R.string.auth_err_identity_in_use),
    ;

    companion object {
        fun of(code: ErrorCode?): AuthFailure = when (code) {
            ErrorCode.NETWORK -> NETWORK
            ErrorCode.RATE_LIMITED -> RATE_LIMITED
            ErrorCode.UNAUTHENTICATED, ErrorCode.VALIDATION_FAILED -> GOOGLE
            ErrorCode.IDENTITY_IN_USE -> IDENTITY_IN_USE
            else -> SERVER
        }
    }
}
