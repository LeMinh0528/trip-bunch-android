package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * "Mời bạn bè" (DESIGN, head of the Members tab): 64dp primary button, 18dp corners, card shadow; 44dp white-16%
 * icon tile, 15/600 title + on-primary 78% subtitle, 22dp chevron.
 */
@Composable
fun InviteButton(title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector = TripIcons.UserPlus) {
    val colors = TripTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = TripComponents.Invite.height)
            .cardSurface(shape = RoundedCornerShape(TripTheme.radius.invite), color = colors.primary, onClick = onClick)
            .padding(start = 10.dp, end = TripTheme.spacing.md, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        Box(
            Modifier.size(TripComponents.Invite.tile).clip(RoundedCornerShape(TripTheme.radius.menuItem)).background(colors.onPrimary.copy(alpha = TripComponents.Invite.tileAlpha)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(TripTheme.sizes.icon))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = TripTheme.typography.balanceLabel.copy(lineHeight = TripComponents.Invite.titleLine), color = colors.onPrimary, maxLines = 1)
            Text(
                subtitle,
                style = TripTheme.typography.bodySmall,
                color = colors.onPrimary.copy(alpha = TripComponents.Invite.mutedMix).compositeOver(colors.primary),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(TripIcons.ChevronRight, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(TripComponents.Invite.chevron))
    }
}

/** "Đăng xuất" at the bottom of Settings: white pill, 1dp error-35% ring, error label, card shadow. */
@Composable
fun SignOutButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = TripTheme.sizes.button)
            .cardSurface(
                shape = CircleShape,
                border = BorderStroke(1.dp, colors.error.copy(alpha = TripComponents.SignOut.ringMix)),
                onClick = onClick,
            )
            .padding(horizontal = TripTheme.spacing.xl, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm, Alignment.CenterHorizontally),
    ) {
        Icon(TripIcons.LogOut, contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
        Text(text, style = TripTheme.typography.labelLarge, color = colors.error)
    }
}

/**
 * Prompt card (past end date, archived…): 40dp icon tile + bold text, then "Để sau" on the left (auto) and the
 * main action on the right (fills), both 40dp. [warm] = the guest sign-in variant (warning container 45% over white).
 */
@Composable
fun PromptCard(
    icon: ImageVector,
    text: String,
    action: StateAction,
    modifier: Modifier = Modifier,
    body: String? = null,
    later: StateAction? = null,
    tone: IconTileTone = IconTileTone.Neutral,
    warm: Boolean = false,
) {
    val colors = TripTheme.colors
    val ground = if (warm) colors.warningContainer.copy(alpha = TripComponents.GuestCard.warningMix).compositeOver(colors.surfaceContainerLowest) else colors.surfaceContainerLowest
    Panel(modifier, color = ground) {
        Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconTile(icon, tone = tone)
                Column(Modifier.weight(1f)) {
                    Text(text, style = TripTheme.typography.titleSmall, color = colors.onSurface)
                    body?.let { Text(it, style = TripTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
                }
            }
            AdaptiveButtonRow(Modifier.fillMaxWidth(), equal = false) {
                later?.let { TripButton(it.text, it.onClick, style = TripButtonStyle.Ghost) } // wireframe `.btn.ghost`
                TripButton(action.text, action.onClick, icon = action.icon)
            }
        }
    }
}

/** Stat tile: secondary container, 12dp corners, 10dp padding, 24/32 bold figure + 12sp label. */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(TripTheme.radius.md)).background(TripTheme.colors.secondaryContainer).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(value, style = TripTheme.typography.amount, color = TripTheme.colors.onSecondaryContainer, maxLines = 1)
        Text(label, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSecondaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}


@TripPreviews
@Composable
private fun ActionCardsPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        InviteButton("Mời bạn bè", "Gửi link hoặc mã QR để bạn bè tham gia", {})
        PromptCard(TripIcons.Flag, "Chuyến đi đã qua ngày kết thúc", StateAction("Kết thúc hành trình", {}), later = StateAction("Để sau", {}))
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            StatTile("12", "chuyến", Modifier.weight(1f))
            StatTile("48", "ngày", Modifier.weight(1f))
        }
        SignOutButton("Đăng xuất", {})
    }
}
