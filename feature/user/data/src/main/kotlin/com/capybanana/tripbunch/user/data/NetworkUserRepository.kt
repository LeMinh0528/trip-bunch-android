package com.capybanana.tripbunch.user.data

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.UserId
import com.capybanana.tripbunch.core.network.Network
import com.capybanana.tripbunch.core.network.generated.apis.AuthApi
import com.capybanana.tripbunch.core.network.generated.apis.MeApi
import com.capybanana.tripbunch.core.network.generated.models.AuthSession
import com.capybanana.tripbunch.core.network.generated.models.GuestAuthRequest
import com.capybanana.tripbunch.core.network.generated.models.LogoutRequest
import com.capybanana.tripbunch.core.network.generated.models.OAuthProvider
import com.capybanana.tripbunch.core.network.generated.models.OAuthRequest
import com.capybanana.tripbunch.core.network.generated.models.UpgradeRequest
import com.capybanana.tripbunch.core.network.generated.models.User
import com.capybanana.tripbunch.user.domain.SessionAlert
import com.capybanana.tripbunch.user.domain.UserRepository
import com.capybanana.tripbunch.user.domain.model.DataExport
import com.capybanana.tripbunch.user.domain.model.SignInMethod
import com.capybanana.tripbunch.user.domain.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration.Companion.hours

/**
 * Session + profile. Sign-in, upgrade, logout and GET /me call the backend through :core:network; the session
 * (tokens + last profile) lives in its Keystore-encrypted store, so the app opens signed in and offline (ONB-01).
 * A rejected refresh marks a Google session expired (root shows SCR-002, data kept) or silently re-enters the guest
 * (Network); [observeSessionAlert] tells the root which of the two happened.
 * Still in memory: profile edit, account deletion and data export (TODO(api) below).
 */
internal class NetworkUserRepository(private val network: Network, private val clock: Clock) : UserRepository {

    private val auth = network.api(::AuthApi)
    private val me = network.api(::MeApi)
    private val export = MutableStateFlow<DataExport>(DataExport.None)
    private val profileChecked = AtomicBoolean(false)

    override fun observeCurrentUser(): Flow<UserProfile?> = channelFlow {
        // Once per process: refresh the cached profile (and prove the session still works) in the background.
        if (profileChecked.compareAndSet(false, true)) launch { refreshProfile() }
        network.session.session.collect { send(it?.user?.toProfile()) }
    }

    override fun observeSessionAlert(): Flow<SessionAlert?> =
        combine(network.session.session.map { it?.expired == true }, network.guestReset) { expired, reset ->
            when {
                expired -> SessionAlert.Expired
                reset -> SessionAlert.GuestReset
                else -> null
            }
        }

    override fun dismissGuestReset() = network.consumeGuestReset()

    override suspend fun signInAsGuest(displayName: String) {
        val deviceId = network.session.deviceId()
        signedIn(network.call { auth.authGuest(GuestAuthRequest(deviceId, displayName, guestLocale())) })
    }

    override suspend fun signInWithGoogle(idToken: String) {
        val deviceId = network.session.deviceId()
        signedIn(network.call { auth.authOAuth(OAuthProvider.GOOGLE, OAuthRequest(idToken, deviceId, locale = oauthLocale())) })
    }

    /** 409 IDENTITY_IN_USE arrives as AppException; nothing changed server-side, the guest session stays. */
    override suspend fun upgradeGuest(idToken: String) {
        signedIn(network.call { auth.authUpgrade(UpgradeRequest(OAuthProvider.GOOGLE, idToken)) })
    }

    /** Network error / 5xx: keep the session, so it can still be revoked later (PRF-05). 401: it is already dead. */
    override suspend fun logout(allDevices: Boolean) {
        try {
            network.call { auth.authLogout(LogoutRequest(allDevices)) }
        } catch (e: AppException) {
            if (e.code != ErrorCode.UNAUTHENTICATED) throw e
        }
        network.session.clear()
    }

    // TODO(api): updateMe — applied to the cached profile only.
    override suspend fun updateProfile(displayName: String?, locale: String?, defaultCurrency: CurrencyCode?) {
        delay(WRITE_DELAY)
        val user = network.session.session.first()?.user ?: return
        network.session.saveUser(
            user.copy(
                displayName = displayName ?: user.displayName,
                locale = locale?.let { tag -> User.Locale.entries.firstOrNull { it.value == tag } } ?: user.locale,
                defaultCurrency = defaultCurrency?.code ?: user.defaultCurrency,
            ),
        )
    }

    // TODO(api): deleteMe — only signs out locally.
    override suspend fun deleteAccount(idToken: String?) {
        delay(WRITE_DELAY)
        network.session.clear()
    }

    // TODO(api): getMyExport
    override fun observeDataExport(): Flow<DataExport> = export

    // TODO(api): requestMyExport
    override suspend fun requestDataExport() {
        export.value = DataExport.Processing
        delay(EXPORT_DELAY)
        export.value = DataExport.Ready(url = "https://tripbunchapp.com/export/sample.zip", expiresAt = clock.now() + 24.hours)
    }

    private suspend fun signedIn(session: AuthSession) = network.session.save(session)

    /** Offline or server down: keep the cached profile. 401 after a failed refresh already cleared the session. */
    private suspend fun refreshProfile() {
        if (network.session.session.first() == null) return
        try {
            val user = network.call { me.getMe() }
            network.session.saveUser(user)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    private companion object {
        const val WRITE_DELAY = 400L
        const val EXPORT_DELAY = 2_000L

        /** Device language when the server knows it; the server defaults to vi (FR-USER-04). */
        fun deviceLanguage(): String = Locale.getDefault().language
        fun guestLocale() = GuestAuthRequest.Locale.entries.firstOrNull { it.value == deviceLanguage() }
        fun oauthLocale() = OAuthRequest.Locale.entries.firstOrNull { it.value == deviceLanguage() }

        fun User.toProfile() = UserProfile(
            id = UserId(id.toString()),
            displayName = displayName,
            email = email,
            isGuest = isGuest,
            locale = locale.value,
            defaultCurrency = CurrencyCode(defaultCurrency),
            signInMethods = if (isGuest) emptyList() else listOf(SignInMethod.GOOGLE),
        )
    }
}
