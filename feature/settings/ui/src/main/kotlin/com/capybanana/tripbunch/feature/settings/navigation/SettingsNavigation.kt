package com.capybanana.tripbunch.feature.settings.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.capybanana.tripbunch.core.sync.SyncRepository
import com.capybanana.tripbunch.feature.settings.editprofile.EditProfileViewModel
import com.capybanana.tripbunch.feature.settings.settings.SettingsViewModel
import com.capybanana.tripbunch.user.domain.AppPreferencesRepository
import com.capybanana.tripbunch.user.domain.DeleteAccountUseCase
import com.capybanana.tripbunch.user.domain.LogoutUseCase
import com.capybanana.tripbunch.user.domain.RequestDataExportUseCase
import com.capybanana.tripbunch.user.domain.SetThemeUseCase
import com.capybanana.tripbunch.user.domain.UpdateDefaultCurrencyUseCase
import com.capybanana.tripbunch.user.domain.UpdateDisplayNameUseCase
import com.capybanana.tripbunch.user.domain.UpdateLanguageUseCase
import com.capybanana.tripbunch.user.domain.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import com.capybanana.tripbunch.feature.settings.editprofile.EditProfileRoute as EditProfileEntry
import com.capybanana.tripbunch.feature.settings.settings.SettingsRoute as SettingsEntry

/** SCR-024, root of the "Cài đặt" tab (no Back). */
@Serializable
data object SettingsRoute

/** SCR-024 "Sửa hồ sơ", full screen over the tabs. */
@Serializable
data object EditProfileRoute

class SettingsDeps(
    val userRepository: UserRepository,
    val preferences: AppPreferencesRepository,
    val syncRepository: SyncRepository,
    val updateDisplayName: UpdateDisplayNameUseCase,
    val updateLanguage: UpdateLanguageUseCase,
    val updateDefaultCurrency: UpdateDefaultCurrencyUseCase,
    val setTheme: SetThemeUseCase,
    val logout: LogoutUseCase,
    val deleteAccount: DeleteAccountUseCase,
    val requestDataExport: RequestDataExportUseCase,
    val connectivity: Flow<Boolean>,
    val appVersion: String,
    val buildNumber: String,
    val supportEmail: String,
)

/**
 * [onUpgradeAccount] → SCR-002 upgrade mode; [onSignedOut] → SCR-001 after logout / account deletion;
 * [onLanguageChanged] lets :app apply the per-app language (AppCompatDelegate.setApplicationLocales).
 */
fun NavGraphBuilder.settingsGraph(
    navController: NavController,
    deps: SettingsDeps,
    onUpgradeAccount: () -> Unit,
    onSignedOut: () -> Unit,
    onLanguageChanged: (languageTag: String) -> Unit,
) {
    composable<SettingsRoute> { entry ->
        val saved by entry.savedStateHandle.getStateFlow(PROFILE_SAVED, false).collectAsStateWithLifecycle()
        SettingsEntry(
            viewModel = viewModel { SettingsViewModel(deps) },
            onUpgradeAccount = onUpgradeAccount,
            onSignedOut = onSignedOut,
            onLanguageChanged = onLanguageChanged,
            onEditProfile = { navController.navigate(EditProfileRoute) },
            profileSaved = saved,
            onProfileSavedShown = { entry.savedStateHandle[PROFILE_SAVED] = false },
        )
    }
    composable<EditProfileRoute> {
        EditProfileEntry(
            viewModel = viewModel { EditProfileViewModel(deps.userRepository, deps.updateDisplayName, deps.connectivity) },
            onSaved = {
                navController.previousBackStackEntry?.savedStateHandle?.set(PROFILE_SAVED, true)
                navController.popBackStack()
            },
            onClose = { navController.popBackStack() },
            onUpgrade = onUpgradeAccount,
        )
    }
}

/** Result flag Sửa hồ sơ → Cài đặt for the "Đã lưu" snackbar. */
private const val PROFILE_SAVED = "profile_saved"
