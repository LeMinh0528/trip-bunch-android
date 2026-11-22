package com.capybanana.tripbunch.feature.trips.detail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * "Mời bạn bè" sheet (SCR-028 §1.2): Gửi link (system share), Mã QR (full screen), short link + Sao chép.
 * Without a cached link and offline the actions are disabled with "Cần mạng để lấy link".
 */
@Composable
internal fun InviteSheet(
    tripTitle: String,
    joinUrl: String?,
    onSendLink: () -> Unit,
    onShowQr: () -> Unit,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val hasLink = joinUrl != null
    TripBottomSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.inv_title, tripTitle),
        subtitle = stringResource(R.string.inv_subtitle),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            TripButton(stringResource(R.string.inv_send_link), onSendLink, icon = TripIcons.Send, enabled = hasLink, modifier = Modifier.weight(1f))
            TripButton(
                stringResource(R.string.inv_show_qr),
                onShowQr,
                icon = TripIcons.QrCode,
                style = TripButtonStyle.Secondary,
                enabled = hasLink,
                modifier = Modifier.weight(1f),
            )
        }
        if (joinUrl == null) {
            OfflineNote(stringResource(R.string.inv_need_network))
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
                TripTextField(
                    value = shortLink(joinUrl),
                    onValueChange = {},
                    readOnly = true,
                    leadingIcon = TripIcons.Link,
                    modifier = Modifier.weight(1f),
                )
                TripButton(stringResource(R.string.inv_copy), onCopy, icon = TripIcons.Copy, style = TripButtonStyle.Secondary, size = TripButtonSize.Small)
            }
        }
    }
}

/** "…/i/{token}" (the host is implied). */
internal fun shortLink(url: String): String = "…/i/" + url.substringAfterLast("/i/")
