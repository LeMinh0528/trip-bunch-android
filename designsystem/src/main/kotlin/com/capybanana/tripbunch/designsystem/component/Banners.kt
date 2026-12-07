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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.designsystem.theme.TripComponents

enum class BannerTone { Info, Warning, Danger }

/** Inline banner (12dp, 12/16 padding, Body Medium). Info = secondary container, Warning = warning, Danger = error (E5). */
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
        BannerTone.Info -> colors.secondaryContainer to colors.onSecondaryContainer
        BannerTone.Warning -> colors.warningContainer to colors.onWarningContainer
        BannerTone.Danger -> colors.errorContainer to colors.onErrorContainer
    }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TripTheme.radius.md))
            .background(container)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = TripTheme.spacing.lg, vertical = TripTheme.spacing.md)
            .semantics { if (tone == BannerTone.Danger) liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(BANNER_ICON))
        Text(text, style = TripTheme.typography.bodyMedium, color = content, modifier = Modifier.weight(1f))
        when {
            action != null -> Text(action, style = TripTheme.typography.labelLarge, color = content)
            onClick != null -> Icon(TripIcons.ChevronRight, contentDescription = null, tint = content)
        }
    }
}

/**
 * Permanent guest banner (FR-USER-12, SCR-003 FR-05): not dismissible; row = info icon, "Chỉ lưu trên máy này",
 * primary pill "Đăng nhập" → SCR-002 upgrade ([onClick]); under it the 90-day line, full width; `component.guestBanner`.
 */
@Composable
fun GuestBanner(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    val c = TripComponents.GuestBanner
    val ground = if (colors.isDark) {
        colors.secondaryContainer.copy(alpha = 0.40f).compositeOver(colors.surfaceContainer)
    } else {
        colors.secondaryContainer.copy(alpha = 0.55f).compositeOver(colors.surfaceContainerLowest)
    }
    Column(
        modifier
            .fillMaxWidth()
            .heightIn(min = c.height)
            .clip(RoundedCornerShape(c.radius))
            .background(ground)
            .padding(start = c.paddingStart, end = c.paddingEnd, top = c.paddingY, bottom = c.paddingY),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(c.gap)) {
            Icon(TripIcons.Info, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(BANNER_ICON))
            Text(
                stringResource(R.string.trl_guest_banner),
                style = TripTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp),
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onClick,
                modifier = Modifier.heightIn(min = c.buttonHeight),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                contentPadding = PaddingValues(horizontal = c.buttonPaddingX),
                elevation = null,
            ) {
                Text(stringResource(R.string.trl_guest_sign_in), style = TripTheme.typography.labelLarge, maxLines = 1)
            }
        }
        // Why it matters, full width under the row (wireframe 02-home): a guest is deleted after 90 days without
        // opening the app (FR-USER-15). Indented to the title.
        Text(
            stringResource(R.string.trl_guest_banner_body),
            style = TripTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = BANNER_ICON + c.gap, end = c.paddingEnd),
        )
    }
}

/** E2: "Cần mạng để …" right under a disabled online-only action. */
@Composable
fun OfflineNote(text: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        Icon(TripIcons.CloudOff, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = Modifier.size(NOTE_ICON))
        Text(text, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
    }
}

/** E6: one block failed to load; the rest of the screen still works. No retry button when offline. */
@Composable
fun BlockError(title: String, modifier: Modifier = Modifier, body: String? = null, onRetry: (() -> Unit)? = null) {
    Row(
        modifier
            .fillMaxWidth()
            .cardSurface()
            .padding(TripTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        Icon(TripIcons.CloudOff, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = Modifier.size(TripTheme.sizes.icon))
        Column(Modifier.weight(1f)) {
            Text(title, style = TripTheme.typography.titleSmall, color = TripTheme.colors.onSurface)
            // `.blockerr`: body 14/20 muted.
            body?.let { Text(it, style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurfaceVariant) }
        }
        onRetry?.let {
            TripButton(stringResource(R.string.action_retry), it, style = TripButtonStyle.Ghost, size = TripButtonSize.Small)
        }
    }
}

private val BANNER_ICON = 20.dp
private val NOTE_ICON = 14.dp

@TripPreviews
@Composable
private fun BannersPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        GuestBanner(onClick = {})
        TripBanner("1 khoản chi chưa gửi được nên trip này tạm dừng đồng bộ", tone = BannerTone.Danger, action = "Xử lý", onClick = {})
        OfflineNote("Cần mạng để chốt sổ")
        BlockError("Không tải được lịch sử sửa", body = "Có lỗi khi tải, các phần khác vẫn dùng được", onRetry = {})
    }
}
