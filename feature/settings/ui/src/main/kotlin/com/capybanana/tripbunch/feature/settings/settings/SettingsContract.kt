package com.capybanana.tripbunch.feature.settings.settings

import com.capybanana.tripbunch.core.model.frequentCurrencies
import com.capybanana.tripbunch.core.model.CurrencyCode
import androidx.annotation.StringRes
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.ThemePreference
import com.capybanana.tripbunch.user.domain.model.DataExport
import com.capybanana.tripbunch.user.domain.model.UserProfile

/** Open sheet / dialog; owned by the screen state, never a route (CODING_RULES §7.3). */
internal sealed interface SettingsOverlay {
    data object Language : SettingsOverlay
    data object Currency : SettingsOverlay
    data object Logout : SettingsOverlay
    data object DeleteAccount : SettingsOverlay
    data object DeleteGuestData : SettingsOverlay
    data object ReauthFailed : SettingsOverlay
}

internal data class SettingsUiState(
    val isLoading: Boolean = true,
    /** "Thường dùng" of the currency picker (FR-16). */
    val frequentCurrencies: List<CurrencyCode> = frequentCurrencies(),
    val profile: UserProfile? = null,
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val export: DataExport = DataExport.None,
    val pendingChanges: Int = 0,
    val isOnline: Boolean = true,
    val isBusy: Boolean = false,
    val overlay: SettingsOverlay? = null,
    val appVersion: String = "",
    val buildNumber: String = "",
    val supportEmail: String = "",
) {
    val isGuest: Boolean get() = profile?.isGuest == true
}

internal sealed interface SettingsIntent {
    data object EditProfileClicked : SettingsIntent
    data object LanguageClicked : SettingsIntent
    data class LanguageSelected(val tag: String) : SettingsIntent
    data object CurrencyClicked : SettingsIntent
    data class CurrencySelected(val code: String) : SettingsIntent
    data class ThemeSelected(val theme: ThemePreference) : SettingsIntent
    data object ExportClicked : SettingsIntent
    data object DownloadExportClicked : SettingsIntent
    data object LogoutClicked : SettingsIntent
    data class LogoutConfirmed(val allDevices: Boolean) : SettingsIntent
    data object DeleteClicked : SettingsIntent
    data object DeleteConfirmed : SettingsIntent
    data class ReauthTokenReceived(val idToken: String?) : SettingsIntent
    data object UpgradeClicked : SettingsIntent
    data object ContactSupportClicked : SettingsIntent
    data object RateClicked : SettingsIntent
    data object ShareAppClicked : SettingsIntent
    data object DismissOverlay : SettingsIntent
}

internal sealed interface SettingsUiEffect {
    data object OpenUpgrade : SettingsUiEffect
    data object OpenEditProfile : SettingsUiEffect
    data object SignedOut : SettingsUiEffect
    data class LanguageChanged(val tag: String) : SettingsUiEffect
    data class OpenUrl(val url: String) : SettingsUiEffect
    data class ContactSupport(val email: String, val userId: String) : SettingsUiEffect
    data object RateApp : SettingsUiEffect
    data object ShareApp : SettingsUiEffect

    /** Google re-auth before deleting a registered account (FR-USER-09). */
    data object RequestReauth : SettingsUiEffect

    /** E3 snackbar: "{what}. <reason by code>" with "Thử lại" when [retry] is set. */
    data class ShowError(@StringRes val what: Int, val code: ErrorCode?, val retry: SettingsIntent? = null) : SettingsUiEffect
}
