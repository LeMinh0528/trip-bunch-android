package com.capybanana.tripbunch.user.domain

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ThemePreference
import com.capybanana.tripbunch.user.domain.model.DataExport
import com.capybanana.tripbunch.user.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

/** Session + profile of the current user (User domain). Writes are online-only. */
interface UserRepository {
    /** `null` = no session. Stays non-null while the session is [SessionAlert.Expired] (root shows SCR-002 then). */
    fun observeCurrentUser(): Flow<UserProfile?>

    /** What the root must show over every screen because the session broke (error-states §4.1); null = nothing. */
    fun observeSessionAlert(): Flow<SessionAlert?>

    /** The user read the [SessionAlert.GuestReset] dialog. */
    fun dismissGuestReset()

    suspend fun signInAsGuest(displayName: String)

    suspend fun signInWithGoogle(idToken: String)

    /** Throws AppException(IDENTITY_IN_USE) when the Google account already has data; the guest session is kept. */
    suspend fun upgradeGuest(idToken: String)

    suspend fun logout(allDevices: Boolean)

    suspend fun updateProfile(displayName: String? = null, locale: String? = null, defaultCurrency: CurrencyCode? = null)

    /** Registered users confirm with a fresh Google [idToken]; guests pass null after typing "XOÁ". */
    suspend fun deleteAccount(idToken: String?)

    fun observeDataExport(): Flow<DataExport>

    suspend fun requestDataExport()
}

/** Session problems shown over every screen (SRS-ERR-FR-08). */
enum class SessionAlert {
    /**
     * Refresh rejected for a Google account: the root shows plain SCR-002 (error-states §4.1). Local data and outbox are
     * kept; signing in as the same user resumes sync, another user (or a guest) wipes them (SyncEngine owner).
     */
    Expired,

    /** This device's guest was deleted after 90 days (FR-USER-15); the app already runs on a new, empty guest. */
    GuestReset,
}

/** Device-only preferences (DataStore later), never sent to the server. */
interface AppPreferencesRepository {
    val theme: Flow<ThemePreference>

    suspend fun setTheme(theme: ThemePreference)

    /** Set when any request got 426 UPGRADE_REQUIRED; root navigation then shows only SCR-030 (FR-USER-17). */
    val isUpdateRequired: Flow<Boolean>

    /** The welcome carousel (SCR-001) was finished on this install: signed out → SCR-002 directly (2026-12-07). */
    val isOnboardingSeen: Boolean

    fun markOnboardingSeen()
}
