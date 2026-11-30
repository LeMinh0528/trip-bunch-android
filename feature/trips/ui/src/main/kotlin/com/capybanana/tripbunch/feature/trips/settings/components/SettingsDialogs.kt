package com.capybanana.tripbunch.feature.trips.settings.components

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.IconTileTone
import com.capybanana.tripbunch.designsystem.component.TripSnackbarKind
import com.capybanana.tripbunch.designsystem.component.TypeToConfirmDialog
import com.capybanana.tripbunch.designsystem.component.showTripMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.text.UiText
import com.capybanana.tripbunch.feature.trips.settings.SettingsDialog
import com.capybanana.tripbunch.feature.trips.settings.SettingsRule
import com.capybanana.tripbunch.feature.trips.settings.TripSettingsIntent
import java.util.Locale

/** Confirmations of SCR-022 (the E4 explanations are rule snackbars, [showSettingsRule]). */
@Composable
internal fun SettingsDialogs(dialog: SettingsDialog, tripTitle: String, onIntent: (TripSettingsIntent) -> Unit) {
    val dismiss = { onIntent(TripSettingsIntent.DismissDialog) }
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
    }
}

/**
 * E4 explanations of SCR-022 as rule snackbars (09-errors "Quy tắc · E4"): title = what did not happen, body = why,
 * the old dialog's way out as the action (the bar then stays, with ✕). Returns that way-out intent when tapped.
 */
internal suspend fun SnackbarHostState.showSettingsRule(rule: SettingsRule, tripTitle: String, context: Context, locale: Locale): TripSettingsIntent? {
    suspend fun show(title: UiText, body: UiText, icon: ImageVector, @StringRes action: Int? = null, onAction: TripSettingsIntent? = null) =
        onAction.takeIf {
            showTripMessage(
                body.resolve(context, locale),
                TripSnackbarKind.Rule,
                title = title.resolve(context, locale),
                actionLabel = action?.let(context::getString),
                icon = icon,
            )
        }
    val leave = UiText(R.string.tse_err_leave, listOf(tripTitle))
    return when (rule) {
        SettingsRule.OwnerMustTransfer ->
            show(leave, UiText(R.string.tse_leave_owner_first), TripIcons.UserCog, R.string.tse_transfer_owner, TripSettingsIntent.OpenTransfer)
        is SettingsRule.LeaveBlocked -> show(
            leave,
            if (rule.balance.isNegative) UiText(R.string.tse_err_leave_owes, listOf(-rule.balance)) else UiText(R.string.tse_err_leave_owed, listOf(rule.balance)),
            TripIcons.Scale,
            R.string.tse_view_my_balance,
            TripSettingsIntent.ViewMyBalance,
        )
        SettingsRule.TripChanged -> show(UiText(R.string.err_trip_changed_title), UiText(R.string.err_trip_changed_unknown), TripIcons.Sync)
        SettingsRule.NotOwner -> show(UiText(R.string.err_not_owner_title), UiText(R.string.err_not_owner_body), TripIcons.UserX)
        SettingsRule.ReopenArchived ->
            show(UiText(R.string.tse_err_reopen), UiText(R.string.tse_err_reopen_archived), TripIcons.Lock, R.string.tse_unarchive, TripSettingsIntent.Unarchive)
    }
}
