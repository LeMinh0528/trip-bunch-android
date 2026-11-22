package com.capybanana.tripbunch.user.domain

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ThemePreference
import com.capybanana.tripbunch.user.domain.model.DataExport
import com.capybanana.tripbunch.user.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

/** Session + profile of the current user (User domain). Writes are online-only. */
interface UserRepository {
    /** `null` = no session (show SCR-001). */
    fun observeCurrentUser(): Flow<UserProfile?>

    suspend fun signInAsGuest(displayName: String)

    suspend fun signInWithGoogle(idToken: String)

    /** Throws AppException(IDENTITY_IN_USE, details: name, email) when the Google account already has data. */
    suspend fun upgradeGuest(idToken: String, transferGuestData: Boolean)

    suspend fun logout(allDevices: Boolean)

    suspend fun updateProfile(displayName: String? = null, locale: String? = null, defaultCurrency: CurrencyCode? = null)

    /** Registered users confirm with a fresh Google [idToken]; guests pass null after typing "XOÁ". */
    suspend fun deleteAccount(idToken: String?)

    fun observeDataExport(): Flow<DataExport>

    suspend fun requestDataExport()
}

/** Device-only preferences (DataStore later), never sent to the server. */
interface AppPreferencesRepository {
    val theme: Flow<ThemePreference>

    suspend fun setTheme(theme: ThemePreference)

    /** Set when any request got 426 UPGRADE_REQUIRED; root navigation then shows only SCR-030 (FR-USER-17). */
    val isUpdateRequired: Flow<Boolean>
}
