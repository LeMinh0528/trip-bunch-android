package com.capybanana.tripbunch.feature.members.list.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.IconTileTone
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.designsystem.component.TripDialog
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.feature.members.list.MemberAction
import com.capybanana.tripbunch.feature.members.list.MembersIntent
import com.capybanana.tripbunch.feature.members.list.MembersOverlay
import com.capybanana.tripbunch.trip.domain.TripRules
import kotlin.math.abs
import com.capybanana.tripbunch.designsystem.component.DialogArt

/** Renders the one open sheet / dialog of SCR-015. */
@Composable
internal fun MembersOverlayHost(overlay: MembersOverlay?, onIntent: (MembersIntent) -> Unit) {
    val dismiss = { onIntent(MembersIntent.DismissOverlay) }
    when (overlay) {
        null -> Unit
        is MembersOverlay.Actions -> TripBottomSheet(onDismiss = dismiss, title = overlay.member.name) {
            overlay.member.actions.forEach { action ->
                ListRow(
                    title = stringResource(action.labelRes()),
                    leading = { IconTile(action.icon(), tone = action.tone()) },
                    onClick = { onIntent(MembersIntent.ChooseAction(overlay.member, action)) },
                )
            }
        }
        is MembersOverlay.NameInput -> NameInputDialog(overlay, onIntent)
        is MembersOverlay.ConfirmRemove -> ConfirmDialog(
            title = stringResource(R.string.mem_remove_confirm_title, overlay.member.name),
            text = stringResource(R.string.mem_remove_confirm_body),
            confirmText = stringResource(R.string.mem_remove),
            onConfirm = { onIntent(MembersIntent.Remove(overlay.member)) },
            onDismiss = dismiss,
            destructive = true,
            icon = TripIcons.Delete,
        )
        is MembersOverlay.ConfirmUnassign -> ConfirmDialog(
            title = stringResource(R.string.mem_unassign_confirm_title, overlay.member.name),
            text = stringResource(R.string.mem_unassign_confirm_body),
            confirmText = stringResource(R.string.mem_unassign),
            onConfirm = { onIntent(MembersIntent.Unassign(overlay.member)) },
            onDismiss = dismiss,
            icon = TripIcons.UserX,
        )
        is MembersOverlay.PickMergeTarget -> TripBottomSheet(
            onDismiss = dismiss,
            title = stringResource(R.string.mem_merge_pick_title, overlay.placeholder.name),
        ) {
            overlay.targets.forEach { target ->
                ListRow(
                    title = target.name,
                    leading = { MemberAvatar(target.name, target.id.value) },
                    onClick = { onIntent(MembersIntent.Merge(overlay.placeholder, target)) },
                )
            }
        }
        is MembersOverlay.HasBalance -> {
            val name = overlay.member.name
            val amount = overlay.balance.copy(amount = abs(overlay.balance.amount)).format()
            TripDialog(
                title = stringResource(R.string.mem_err_remove, name),
                text = if (overlay.balance.isPositive) {
                    stringResource(R.string.mem_error_has_balance_owed, name, amount)
                } else {
                    stringResource(R.string.mem_error_has_balance, name, amount)
                },
                art = DialogArt.Balance, // a rule, not a failure: amber scale, white dialog (E4)
                stacked = true,
                onDismiss = dismiss,
                confirm = StateAction(stringResource(R.string.mem_view_balance, name), { onIntent(MembersIntent.ViewBalance(overlay.member)) }),
                dismiss = StateAction(stringResource(R.string.action_close), dismiss),
            )
        }
        is MembersOverlay.ApproveNameTaken -> TripDialog(
            title = stringResource(R.string.mem_err_approve, overlay.name),
            text = stringResource(R.string.mem_err_approve_name_taken, overlay.name),
            icon = TripIcons.Scale,
            iconTone = IconTileTone.Warning,
            onDismiss = dismiss,
            confirm = StateAction(stringResource(R.string.action_ok), dismiss),
        )
    }
}

@Composable
private fun NameInputDialog(overlay: MembersOverlay.NameInput, onIntent: (MembersIntent) -> Unit) {
    val member = overlay.member
    var name by rememberSaveable(member?.id?.value) { mutableStateOf(member?.name.orEmpty()) }
    val title = when {
        member == null -> R.string.mem_add_placeholder
        member.isMe -> R.string.mem_nickname
        else -> R.string.mem_rename_placeholder
    }
    val context = LocalContext.current
    TripDialog(
        title = stringResource(title),
        onDismiss = { onIntent(MembersIntent.DismissOverlay) },
        confirm = StateAction(stringResource(R.string.mem_save), { onIntent(MembersIntent.SaveName(member, name.trim())) }),
        dismiss = StateAction(stringResource(R.string.action_cancel), { onIntent(MembersIntent.DismissOverlay) }),
    ) {
        TripTextField(
            value = name,
            onValueChange = { if (it.length <= TripRules.MEMBER_NAME_MAX) name = it },
            label = stringResource(R.string.prf_display_name),
            error = overlay.error?.resolve(context),
            counter = "${name.length} / ${TripRules.MEMBER_NAME_MAX}",
        )
    }
}

private fun MemberAction.labelRes(): Int = when (this) {
    MemberAction.RENAME -> R.string.mem_rename_placeholder
    MemberAction.NICKNAME -> R.string.mem_nickname
    MemberAction.MERGE -> R.string.mem_merge
    MemberAction.UNASSIGN -> R.string.mem_unassign
    MemberAction.REMOVE -> R.string.mem_remove
}

private fun MemberAction.icon() = when (this) {
    MemberAction.RENAME, MemberAction.NICKNAME -> TripIcons.Edit
    MemberAction.MERGE -> TripIcons.Users
    MemberAction.UNASSIGN -> TripIcons.UserX
    MemberAction.REMOVE -> TripIcons.Delete
}

private fun MemberAction.tone() = if (this == MemberAction.REMOVE) IconTileTone.Danger else IconTileTone.Neutral

