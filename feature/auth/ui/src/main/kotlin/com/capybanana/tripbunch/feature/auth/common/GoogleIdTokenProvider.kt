package com.capybanana.tripbunch.feature.auth.common

import android.content.Context

/**
 * Asks Google for an `id_token`. Returns null when the user dismissed the Google sheet (no error, FR-USER-01).
 * TODO(setup): Credential Manager + "Sign in with Google" (GetSignInWithGoogleOption) → id_token. Needs the
 * web client id from the backend's Google project; until then a fake token reaches the placeholder repository.
 */
internal object GoogleIdTokenProvider {
    @Suppress("UNUSED_PARAMETER")
    suspend fun requestIdToken(context: Context): String? = "fake-google-id-token"
}
