package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

enum class BannerTone { Info, Warning, Danger }

/** Inline banner (12dp radius). Info = teal mist, Warning = amber, Danger = red (sync paused, E5). */
@Composable
fun TripBanner(
    text: String,
    modifier: Modifier = Modifier,
    tone: BannerTone = BannerTone.Info,
    icon: ImageVector = if (tone == BannerTone.Info) TripIcons.Info else TripIcons.Warning,
    action: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = TripTheme.colors
    val (container, content) = when (tone) {
        BannerTone.Info -> colors.primaryContainer to colors.onPrimaryContainer
        BannerTone.Warning -> colors.warningContainer to colors.onWarningContainer
        BannerTone.Danger -> colors.negativeContainer to colors.negative
    }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TripTheme.radius.md))
            .background(container)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(TripTheme.spacing.md)
            .semantics { if (tone == BannerTone.Danger) liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(BANNER_ICON))
        Text(text, style = TripTheme.typography.body, color = content, modifier = Modifier.weight(1f))
        when {
            action != null -> Text(action, style = TripTheme.typography.bodyStrong, color = content)
            onClick != null -> Icon(TripIcons.ChevronRight, contentDescription = null, tint = content)
        }
    }
}

/** Permanent guest banner (FR-USER-12): not dismissible; tap → SCR-002 upgrade. */
@Composable
fun GuestBanner(onClick: () -> Unit, modifier: Modifier = Modifier) {
    TripBanner(stringResource(R.string.trl_guest_banner), modifier, onClick = onClick)
}

/** E2: "Cần mạng để …" right under a disabled online-only action. */
@Composable
fun OfflineNote(text: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        Icon(TripIcons.CloudOff, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted, modifier = Modifier.size(16.dp))
        Text(text, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
    }
}

/** Inline alert above the only action of a screen (sign-in / guest start errors). */
@Composable
fun ErrorBox(title: String, body: String, modifier: Modifier = Modifier, icon: ImageVector = TripIcons.Alert) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TripTheme.radius.md))
            .background(TripTheme.colors.negativeContainer)
            .padding(TripTheme.spacing.md)
            .semantics { liveRegion = LiveRegionMode.Assertive },
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        Icon(icon, contentDescription = null, tint = TripTheme.colors.negative, modifier = Modifier.size(BANNER_ICON))
        Column(Modifier.weight(1f)) {
            Text(title, style = TripTheme.typography.bodyStrong, color = TripTheme.colors.onSurface)
            Text(body, style = TripTheme.typography.body, color = TripTheme.colors.onSurface)
        }
    }
}

/** E6: one block failed to load; the rest of the screen still works. No retry button when offline. */
@Composable
fun BlockError(title: String, modifier: Modifier = Modifier, body: String? = null, onRetry: (() -> Unit)? = null) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TripTheme.radius.md))
            .background(TripTheme.colors.surface)
            .padding(TripTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        Icon(TripIcons.CloudOff, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted)
        Column(Modifier.weight(1f)) {
            Text(title, style = TripTheme.typography.bodyStrong, color = TripTheme.colors.onSurface)
            body?.let { Text(it, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted) }
        }
        onRetry?.let {
            TripButton(stringResource(R.string.action_retry), it, style = TripButtonStyle.Ghost, size = TripButtonSize.Small)
        }
    }
}

private val BANNER_ICON = 20.dp

@TripPreviews
@Composable
private fun BannersPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        GuestBanner(onClick = {})
        TripBanner("1 khoản chi chưa gửi được nên trip này tạm dừng đồng bộ", tone = BannerTone.Danger, action = "Xử lý", onClick = {})
        OfflineNote("Cần mạng để chốt sổ")
        ErrorBox("Đăng nhập không thành công", "Google chưa xác nhận được tài khoản. Thử lại sau ít phút.")
        BlockError("Không tải được lịch sử sửa", body = "Có lỗi khi tải, các phần khác vẫn dùng được", onRetry = {})
    }
}
