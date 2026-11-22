package com.capybanana.tripbunch.feature.auth.signin.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AvatarSize
import com.capybanana.tripbunch.designsystem.component.MemberRow
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripDialog
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.user.domain.model.ExistingAccount

/** "Chuyển dữ liệu guest sang tài khoản đó?" after 409 IDENTITY_IN_USE. Cancel keeps the guest session. */
@Composable
internal fun TransferGuestDialog(account: ExistingAccount, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    TripDialog(
        title = stringResource(R.string.auth_transfer_guest_title),
        text = stringResource(R.string.auth_transfer_guest_body, account.displayName),
        onDismiss = onDismiss,
        confirm = StateAction(stringResource(R.string.auth_transfer_guest_confirm), onConfirm),
        dismiss = StateAction(stringResource(R.string.action_cancel), onDismiss),
    ) {
        MemberRow(
            name = account.displayName,
            memberKey = account.email,
            subtitle = "Google · ${account.email}",
            avatarSize = AvatarSize.Medium,
        )
    }
}

@TripPreviews
@Composable
private fun TransferGuestDialogPreview() = TripPreview {
    TransferGuestDialog(SignInPreviewData.account, {}, {})
}
