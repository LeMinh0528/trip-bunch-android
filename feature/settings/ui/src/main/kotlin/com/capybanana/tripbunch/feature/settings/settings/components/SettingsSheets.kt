package com.capybanana.tripbunch.feature.settings.settings.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.IconTileTone
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.designsystem.icon.TripIcons

/** Language tags offered by the app (strings exist for vi and en only). */
internal val AppLanguages = listOf("vi", "en")

internal fun languageLabel(tag: String): Int = if (tag == "en") R.string.prf_language_en else R.string.prf_language_vi

@Composable
internal fun LanguageSheet(selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    TripBottomSheet(onDismiss = onDismiss, title = stringResource(R.string.prf_language)) {
        AppLanguages.forEach { tag ->
            RadioRow(selected = tag == selected, onClick = { onSelect(tag) }, title = stringResource(languageLabel(tag)))
        }
    }
}

/**
 * "Đăng xuất?" (SCR-024, wireframe 2026-11-23): confirmation only, destructive kind (error pill); no device choice
 * any more, so this always signs out this device. Warns about unsynced changes.
 */
@Composable
internal fun LogoutSheet(pendingChanges: Int, onLogout: (allDevices: Boolean) -> Unit, onDismiss: () -> Unit) {
    val body = stringResource(R.string.prf_logout_dialog_body)
    ConfirmDialog(
        title = stringResource(R.string.prf_logout_dialog_title),
        text = if (pendingChanges > 0) "${pluralStringResource(R.plurals.prf_logout_pending_warning, pendingChanges, pendingChanges)}\n$body" else body,
        confirmText = stringResource(R.string.prf_logout),
        onConfirm = { onLogout(false) },
        onDismiss = onDismiss,
        destructive = true,
        icon = TripIcons.LogOut,
        iconTone = IconTileTone.Neutral, // wireframe `.dic.brand`: teal head, red action
    )
}
