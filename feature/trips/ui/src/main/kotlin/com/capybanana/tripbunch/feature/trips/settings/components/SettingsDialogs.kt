package com.capybanana.tripbunch.feature.trips.settings.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.IconTileTone
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripDialog
import com.capybanana.tripbunch.designsystem.component.TypeToConfirmDialog
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.feature.trips.settings.SettingsDialog
import com.capybanana.tripbunch.feature.trips.settings.TripSettingsIntent
import com.capybanana.tripbunch.designsystem.component.DialogArt

/** Confirmations (E-free) and E4 explanations of SCR-022. */
@Composable
internal fun SettingsDialogs(dialog: SettingsDialog, tripTitle: String, onIntent: (TripSettingsIntent) -> Unit) {
    val dismiss = { onIntent(TripSettingsIntent.DismissDialog) }
    val close = StateAction(stringResource(R.string.action_close), dismiss)
    when (dialog) {
        is SettingsDialog.ConfirmEnd -> ConfirmDialog(
            title = stringResource(R.string.ext_end_confirm_title),
            text = if (dialog.pendingExpenses > 0) {
                pluralStringResource(R.plurals.ext_end_confirm_unsynced, dialog.pendingExpenses, dialog.pendingExpenses)
            } else {
                stringResource(R.string.ext_end_confirm_body)
            },
            confirmText = stringResource(R.string.ext_end_confirm),
            onConfirm = { onIntent(TripSettingsIntent.ConfirmEnd) },
            onDismiss = dismiss,
            icon = TripIcons.Flag,
            iconTone = IconTileTone.Neutral, // wireframe `.dic.brand`
        )
        SettingsDialog.ConfirmArchive -> ConfirmDialog(
            title = stringResource(R.string.tse_archive),
            text = stringResource(R.string.tse_archive_balance_warning),
            confirmText = stringResource(R.string.tse_archive),
            onConfirm = { onIntent(TripSettingsIntent.ConfirmArchive) },
            onDismiss = dismiss,
            icon = TripIcons.Archive,
        )
        SettingsDialog.ConfirmDelete -> TypeToConfirmDialog(
            title = stringResource(R.string.tse_delete),
            text = stringResource(R.string.tse_delete_type_title),
            expected = tripTitle,
            confirmText = stringResource(R.string.tse_delete),
            onConfirm = { onIntent(TripSettingsIntent.ConfirmDelete) },
            onDismiss = dismiss,
        )
        SettingsDialog.ConfirmLeave -> ConfirmDialog(
            title = stringResource(R.string.tse_leave),
            text = stringResource(R.string.gap_tse_leave_confirm, tripTitle),
            confirmText = stringResource(R.string.tse_leave),
            onConfirm = { onIntent(TripSettingsIntent.ConfirmLeave) },
            onDismiss = dismiss,
            destructive = true,
            icon = TripIcons.LogOut,
        )
        SettingsDialog.OwnerMustTransfer -> TripDialog(
            title = stringResource(R.string.tse_leave),
            text = stringResource(R.string.tse_leave_owner_first),
            icon = TripIcons.UserCog,
            onDismiss = dismiss,
            confirm = StateAction(stringResource(R.string.tse_transfer_owner), { onIntent(TripSettingsIntent.OpenTransfer) }),
            dismiss = close,
        )
        is SettingsDialog.LeaveBlocked -> TripDialog(
            title = stringResource(R.string.tse_err_leave, tripTitle),
            // Amber scale: a rule, not a failure (wireframe 09).
            text = if (dialog.balance.isNegative) {
                stringResource(R.string.tse_err_leave_owes, (-dialog.balance).format())
            } else {
                stringResource(R.string.tse_err_leave_owed, dialog.balance.format())
            },
            art = DialogArt.Balance,
            stacked = true,
            onDismiss = dismiss,
            confirm = StateAction(stringResource(R.string.tse_view_my_balance), { onIntent(TripSettingsIntent.ViewMyBalance) }),
            dismiss = close,
        )
        SettingsDialog.TripChanged -> TripDialog(
            title = stringResource(R.string.err_trip_changed_title),
            text = stringResource(R.string.err_trip_changed_unknown),
            art = DialogArt.TripChanged,
            onDismiss = dismiss,
            confirm = StateAction(stringResource(R.string.action_ok), dismiss),
        )
        SettingsDialog.NotOwner -> TripDialog(
            title = stringResource(R.string.err_not_owner_title),
            text = stringResource(R.string.err_not_owner_body),
            icon = TripIcons.UserX,
            onDismiss = dismiss,
            confirm = StateAction(stringResource(R.string.action_ok), dismiss),
        )
        SettingsDialog.ReopenArchived -> TripDialog(
            title = stringResource(R.string.tse_err_reopen),
            text = stringResource(R.string.tse_err_reopen_archived),
            icon = TripIcons.Archive,
            iconTone = IconTileTone.Warning,
            onDismiss = dismiss,
            confirm = StateAction(stringResource(R.string.tse_unarchive), { onIntent(TripSettingsIntent.Unarchive) }),
            dismiss = close,
        )
    }
}
