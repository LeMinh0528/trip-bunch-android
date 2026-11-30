package com.capybanana.tripbunch.app.di.feature

import com.capybanana.tripbunch.app.BuildConfig
import com.capybanana.tripbunch.app.di.AppData
import com.capybanana.tripbunch.core.sync.syncRepository
import com.capybanana.tripbunch.feature.settings.navigation.SettingsDeps
import com.capybanana.tripbunch.user.data.userRepository
import com.capybanana.tripbunch.user.domain.DeleteAccountUseCase
import com.capybanana.tripbunch.user.domain.LogoutUseCase
import com.capybanana.tripbunch.user.domain.RequestDataExportUseCase
import com.capybanana.tripbunch.user.domain.SetThemeUseCase
import com.capybanana.tripbunch.user.domain.UpdateDefaultCurrencyUseCase
import com.capybanana.tripbunch.user.domain.UpdateDisplayNameUseCase
import com.capybanana.tripbunch.user.domain.UpdateLanguageUseCase

/** SettingsDeps for :feature:settings:ui, built from the shared [AppData]. */
internal fun settingsDeps(data: AppData): SettingsDeps = with(data) {
    SettingsDeps(
        userRepository = userRepository,
        preferences = preferences,
        syncRepository = syncRepository,
        updateDisplayName = UpdateDisplayNameUseCase(userRepository),
        updateLanguage = UpdateLanguageUseCase(userRepository),
        updateDefaultCurrency = UpdateDefaultCurrencyUseCase(userRepository),
        setTheme = SetThemeUseCase(preferences),
        logout = LogoutUseCase(userRepository),
        deleteAccount = DeleteAccountUseCase(userRepository),
        requestDataExport = RequestDataExportUseCase(userRepository),
        connectivity = connectivity,
        appVersion = BuildConfig.VERSION_NAME,
        buildNumber = BuildConfig.VERSION_CODE.toString(),
        supportEmail = SUPPORT_EMAIL,
    )
}

/** Shown in "Liên hệ hỗ trợ" (SCR-024). */
private const val SUPPORT_EMAIL = "capybanana.dev@gmail.com"
