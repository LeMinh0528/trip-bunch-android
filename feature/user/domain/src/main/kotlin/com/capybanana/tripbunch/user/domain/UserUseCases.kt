package com.capybanana.tripbunch.user.domain

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.ThemePreference
import com.capybanana.tripbunch.user.domain.model.DisplayNameRules

class SignInAsGuestUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(rawName: String) {
        val name = DisplayNameRules.normalize(rawName) ?: throw AppException(ErrorCode.VALIDATION_FAILED)
        repository.signInAsGuest(name)
    }
}

class SignInWithGoogleUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(idToken: String) = repository.signInWithGoogle(idToken)
}

class UpgradeGuestUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(idToken: String, transferGuestData: Boolean = false) =
        repository.upgradeGuest(idToken, transferGuestData)
}

class LogoutUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(allDevices: Boolean) = repository.logout(allDevices)
}

class UpdateDisplayNameUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(rawName: String) {
        val name = DisplayNameRules.normalize(rawName) ?: throw AppException(ErrorCode.VALIDATION_FAILED)
        repository.updateProfile(displayName = name)
    }
}

class UpdateLanguageUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(languageTag: String) = repository.updateProfile(locale = languageTag)
}

class UpdateDefaultCurrencyUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(currency: CurrencyCode) = repository.updateProfile(defaultCurrency = currency)
}

class DeleteAccountUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(idToken: String?) = repository.deleteAccount(idToken)
}

class RequestDataExportUseCase(private val repository: UserRepository) {
    suspend operator fun invoke() = repository.requestDataExport()
}

class SetThemeUseCase(private val repository: AppPreferencesRepository) {
    suspend operator fun invoke(theme: ThemePreference) = repository.setTheme(theme)
}
