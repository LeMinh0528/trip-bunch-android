package com.capybanana.tripbunch.feature.settings.settings.components

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.UserId
import com.capybanana.tripbunch.feature.settings.settings.SettingsUiState
import com.capybanana.tripbunch.user.domain.model.DataExport
import com.capybanana.tripbunch.user.domain.model.SignInMethod
import com.capybanana.tripbunch.user.domain.model.UserProfile
import kotlinx.datetime.Instant

internal object SettingsPreviewData {
    val registered = UserProfile(
        id = UserId("user-minh"),
        displayName = "Minh Nguyễn Hoàng Phương Thảo",
        email = "minh.nguyen.hoang.phuong.thao@gmail.com",
        isGuest = false,
        locale = "vi",
        defaultCurrency = CurrencyCode.VND,
        signInMethods = listOf(SignInMethod.GOOGLE),
    )
    val guest = registered.copy(id = UserId("user-huy"), displayName = "Huy", email = null, isGuest = true, signInMethods = emptyList())

    private val base = SettingsUiState(isLoading = false, appVersion = "1.0.0", buildNumber = "1", supportEmail = "capybanana.dev@gmail.com")
    val content = base.copy(profile = registered, export = DataExport.Ready("https://example.com", Instant.fromEpochSeconds(0)))
    val guestContent = base.copy(profile = guest)
    val offline = content.copy(isOnline = false, export = DataExport.None)
    val loading = SettingsUiState()
}
