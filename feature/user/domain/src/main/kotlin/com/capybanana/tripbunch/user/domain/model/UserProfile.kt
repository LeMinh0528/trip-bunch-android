package com.capybanana.tripbunch.user.domain.model

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.UserId
import kotlinx.datetime.Instant

enum class SignInMethod { GOOGLE }

/** The signed-in user (guest or registered). `null` everywhere means "no session". */
data class UserProfile(
    val id: UserId,
    val displayName: String,
    val email: String?,
    val isGuest: Boolean,
    /** App language tag ("vi" / "en"); the UI applies it as per-app language. */
    val locale: String,
    val defaultCurrency: CurrencyCode,
    val signInMethods: List<SignInMethod>,
)

/** Account that already owns a Google identity (409 IDENTITY_IN_USE details, FR-USER-14). */
data class ExistingAccount(val displayName: String, val email: String)

sealed interface DataExport {
    data object None : DataExport
    data object Processing : DataExport
    data class Ready(val url: String, val expiresAt: Instant) : DataExport
    data object Expired : DataExport
}
