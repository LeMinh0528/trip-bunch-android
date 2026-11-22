package com.capybanana.tripbunch.feature.settings.settings.components

import android.content.Context

/**
 * Fresh Google id_token for `DELETE /v1/me` (`reauth_token`, ≤ 5 min old, FR-USER-09). Null = sheet dismissed.
 * TODO(setup): Credential Manager + "Sign in with Google", same setup as :feature:auth:ui.
 */
internal object GoogleReauth {
    @Suppress("UNUSED_PARAMETER")
    suspend fun requestIdToken(context: Context): String? = "fake-google-id-token"
}
