package com.capybanana.tripbunch.feature.auth.common

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.capybanana.tripbunch.feature.auth.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/**
 * Asks Google for an `id_token` through Credential Manager (the "Sign in with Google" sheet).
 * Returns null when the user dismissed the sheet (no error, FR-USER-01); throws [GoogleSignInException] otherwise.
 *
 * The server client id is the environment's **web** OAuth client (`google_web_client_id`, set per flavor in :app):
 * Google writes it into the token's `aud`, which the backend checks against GOOGLE_CLIENT_IDS. The Android OAuth
 * client (package + SHA-1) is never referenced here; Google matches it to the signed app. `DEVELOPER_ERROR` /
 * "[10]" in the log = SHA-1 or package not registered (docs/operations/SETUP_LOCAL_ALPHA.md C8).
 */
internal object GoogleIdTokenProvider {
    suspend fun requestIdToken(context: Context): String? {
        val clientId = context.getString(R.string.google_web_client_id)
        if (clientId.isBlank()) throw GoogleSignInException("google_web_client_id is empty for this flavor")
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
            .build()
        val credential = try {
            CredentialManager.create(context).getCredential(context, request).credential
        } catch (e: GetCredentialCancellationException) {
            return null
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Google sign-in failed: ${e.type}", e)
            throw GoogleSignInException(e.type, e)
        }
        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw GoogleSignInException("unexpected credential type ${credential.type}")
        }
        return try {
            GoogleIdTokenCredential.createFrom(credential.data).idToken
        } catch (e: GoogleIdTokenParsingException) {
            throw GoogleSignInException("unreadable Google id token", e)
        }
    }

    private const val TAG = "GoogleSignIn"
}

/** Google could not give a token (no account, SHA-1 not registered, Play services error…): SCR-002 shows `auth_err_google`. */
internal class GoogleSignInException(message: String, cause: Throwable? = null) : Exception(message, cause)
