package com.capybanana.tripbunch.user.data

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.UserId
import com.capybanana.tripbunch.core.model.UuidV7
import com.capybanana.tripbunch.user.domain.UserRepository
import com.capybanana.tripbunch.user.domain.model.DataExport
import com.capybanana.tripbunch.user.domain.model.SignInMethod
import com.capybanana.tripbunch.user.domain.model.UserProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.Clock
import kotlin.time.Duration.Companion.hours

/**
 * ponytail: in-memory session/profile; starts signed out so the app opens on SCR-001.
 * Replace with openapi client + secure token storage (DataStore + Keystore, MOBILE §3) + Room `users`.
 */
internal class InMemoryUserRepository(private val clock: Clock) : UserRepository {

    private val currentUser = MutableStateFlow<UserProfile?>(null)
    private val export = MutableStateFlow<DataExport>(DataExport.None)

    override fun observeCurrentUser(): Flow<UserProfile?> = currentUser

    // TODO(api): authGuest
    override suspend fun signInAsGuest(displayName: String) {
        delay(WRITE_DELAY)
        currentUser.value = UserProfile(
            id = UserId(UuidV7.generate()),
            displayName = displayName,
            email = null,
            isGuest = true,
            locale = "vi",
            defaultCurrency = CurrencyCode.VND,
            signInMethods = emptyList(),
        )
    }

    // TODO(api): authOAuth
    override suspend fun signInWithGoogle(idToken: String) {
        delay(WRITE_DELAY)
        currentUser.value = SAMPLE_GOOGLE_USER
    }

    // TODO(api): authUpgrade
    override suspend fun upgradeGuest(idToken: String, transferGuestData: Boolean) {
        delay(WRITE_DELAY)
        if (idToken == EXISTING_ACCOUNT_TOKEN && !transferGuestData) {
            throw AppException(
                ErrorCode.IDENTITY_IN_USE,
                details = mapOf("display_name" to SAMPLE_GOOGLE_USER.displayName, "email" to SAMPLE_GOOGLE_USER.email.orEmpty()),
            )
        }
        currentUser.update { user ->
            user?.copy(isGuest = false, email = SAMPLE_GOOGLE_USER.email, signInMethods = listOf(SignInMethod.GOOGLE))
        }
    }

    // TODO(api): authLogout
    override suspend fun logout(allDevices: Boolean) {
        delay(WRITE_DELAY)
        currentUser.value = null
    }

    // TODO(api): updateMe
    override suspend fun updateProfile(displayName: String?, locale: String?, defaultCurrency: CurrencyCode?) {
        delay(WRITE_DELAY)
        currentUser.update { user ->
            user?.copy(
                displayName = displayName ?: user.displayName,
                locale = locale ?: user.locale,
                defaultCurrency = defaultCurrency ?: user.defaultCurrency,
            )
        }
    }

    // TODO(api): deleteMe
    override suspend fun deleteAccount(idToken: String?) {
        delay(WRITE_DELAY)
        currentUser.value = null
    }

    // TODO(api): getMyExport
    override fun observeDataExport(): Flow<DataExport> = export

    // TODO(api): requestMyExport
    override suspend fun requestDataExport() {
        export.value = DataExport.Processing
        delay(EXPORT_DELAY)
        export.value = DataExport.Ready(url = "https://tripbunchapp.com/export/sample.zip", expiresAt = clock.now() + 24.hours)
    }

    private companion object {
        const val WRITE_DELAY = 400L
        const val EXPORT_DELAY = 2_000L

        /** Placeholder only: pass this token to simulate 409 IDENTITY_IN_USE during guest upgrade. */
        const val EXISTING_ACCOUNT_TOKEN = "existing-account"

        val SAMPLE_GOOGLE_USER = UserProfile(
            id = UserId("user-minh"),
            displayName = "Minh",
            email = "minh@gmail.com",
            isGuest = false,
            locale = "vi",
            defaultCurrency = CurrencyCode.VND,
            signInMethods = listOf(SignInMethod.GOOGLE),
        )
    }
}
