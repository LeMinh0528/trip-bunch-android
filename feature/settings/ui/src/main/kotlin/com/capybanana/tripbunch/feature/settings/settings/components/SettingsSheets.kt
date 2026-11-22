package com.capybanana.tripbunch.feature.settings.settings.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.SettingsRow
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.user.domain.model.DisplayNameRules

/** Language tags offered by the app (strings exist for vi and en only). */
internal val AppLanguages = listOf("vi", "en")

internal fun languageLabel(tag: String): Int = if (tag == "en") R.string.prf_language_en else R.string.prf_language_vi

/** Edit display name: 1–50 chars, Save disabled while invalid or offline (SRS-SCR-024-AC-01). */
@Composable
internal fun EditNameSheet(text: String, isOnline: Boolean, onTextChange: (String) -> Unit, onSave: () -> Unit, onDismiss: () -> Unit) {
    val valid = DisplayNameRules.normalize(text) != null
    TripBottomSheet(onDismiss = onDismiss, title = stringResource(R.string.prf_display_name)) {
        TripTextField(
            value = text,
            onValueChange = { onTextChange(it.take(DisplayNameRules.MAX_LENGTH + 1)) },
            error = if (valid) null else stringResource(R.string.prf_display_name_invalid),
            counter = "${text.trim().length} / ${DisplayNameRules.MAX_LENGTH}",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        )
        if (!isOnline) OfflineNote(stringResource(R.string.prf_error_offline))
        TripButton(stringResource(R.string.prf_save), onSave, Modifier.fillMaxWidth(), enabled = valid && isOnline)
    }
}

@Composable
internal fun LanguageSheet(selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    TripBottomSheet(onDismiss = onDismiss, title = stringResource(R.string.prf_language)) {
        AppLanguages.forEach { tag ->
            RadioRow(selected = tag == selected, onClick = { onSelect(tag) }, title = stringResource(languageLabel(tag)))
        }
    }
}

/** "Đăng xuất": this device or every device (FR-USER-08); warns about unsynced changes. */
@Composable
internal fun LogoutSheet(pendingChanges: Int, onLogout: (allDevices: Boolean) -> Unit, onDismiss: () -> Unit) {
    TripBottomSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.prf_logout),
        subtitle = if (pendingChanges > 0) stringResource(R.string.prf_logout_pending_warning, pendingChanges) else null,
    ) {
        SettingsRow(TripIcons.LogOut, stringResource(R.string.prf_logout_this_device), { onLogout(false) })
        SettingsRow(TripIcons.Smartphone, stringResource(R.string.prf_logout_all_devices), { onLogout(true) })
    }
}
