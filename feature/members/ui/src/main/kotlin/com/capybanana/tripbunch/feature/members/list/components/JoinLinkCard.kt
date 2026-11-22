package com.capybanana.tripbunch.feature.members.list.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.QrCodeImage
import com.capybanana.tripbunch.designsystem.component.SkeletonBlock
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * "Link tham gia": QR (tap → full screen), the link, copy + share. Works offline from the cached link (FR-MEM-19);
 * without a cached link and offline it says the link needs network.
 */
@Composable
internal fun JoinLinkCard(
    joinUrl: String?,
    isOnline: Boolean,
    onShowQr: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Panel(modifier) {
        Text(stringResource(R.string.mem_join_link), style = TripTheme.typography.bodyStrong, color = TripTheme.colors.onSurface)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
            if (joinUrl != null) {
                QrCodeImage(
                    content = joinUrl,
                    contentDescription = stringResource(R.string.inv_show_qr),
                    size = QR_SIZE,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onShowQr),
                )
            } else {
                SkeletonBlock(width = QR_SIZE, height = QR_SIZE)
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.mem_join_link_hint), style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
                joinUrl?.let {
                    Text(it, style = TripTheme.typography.caption, color = TripTheme.colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (joinUrl == null && !isOnline) OfflineNote(stringResource(R.string.inv_need_network))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            TripButton(
                stringResource(R.string.inv_copy),
                onCopy,
                style = TripButtonStyle.Ghost,
                size = TripButtonSize.Small,
                icon = TripIcons.Copy,
                enabled = joinUrl != null,
                modifier = Modifier.weight(1f),
            )
            TripButton(
                stringResource(R.string.inv_share),
                onShare,
                size = TripButtonSize.Small,
                icon = TripIcons.Share,
                enabled = joinUrl != null,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private val QR_SIZE = 72.dp

@TripPreviews
@Composable
private fun JoinLinkCardPreview() = TripPreview {
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        JoinLinkCard(PreviewData.JOIN_URL, isOnline = true, onShowQr = {}, onCopy = {}, onShare = {})
        JoinLinkCard(null, isOnline = false, onShowQr = {}, onCopy = {}, onShare = {})
    }
}
