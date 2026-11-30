package com.capybanana.tripbunch.feature.settings.settings.components

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.capybanana.tripbunch.feature.settings.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/**
 * Fresh Google id_token for `DELETE /v1/me` (`reauth_token`, ≤ 5 min old, FR-USER-09). Null = sheet dismissed.
 * Same Credential Manager call as :feature:auth:ui GoogleIdTokenProvider (feature UIs cannot share code).
 * ponytail: a Google failure is logged and treated like a dismissed sheet (screen stays, nothing deleted, PRF-07);
 * add an error snackbar if testers hit it.
 */
internal object GoogleReauth {
    suspend fun requestIdToken(context: Context): String? {
        val clientId = context.getString(R.string.google_web_client_id)
        if (clientId.isBlank()) {
            Log.w(TAG, "google_web_client_id is empty for this flavor")
            return null
        }
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
            .build()
        return try {
            val credential = CredentialManager.create(context).getCredential(context, request).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleIdTokenCredential.createFrom(credential.data).idToken
            } else {
                Log.w(TAG, "unexpected credential type ${credential.type}")
                null
            }
        } catch (e: GetCredentialCancellationException) {
            null
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Google re-auth failed: ${e.type}", e)
            null
        } catch (e: GoogleIdTokenParsingException) {
            Log.w(TAG, "unreadable Google id token", e)
            null
        }
    }

    private const val TAG = "GoogleSignIn"
}
