package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.tripShadow
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * Signature balance card (DESIGN "Thẻ số dư"): 135° wash by money direction (success container when owed, error
 * container when owing, white when even) fading to white, a faint ring in the corner, a 32dp direction tile + 15/600
 * [label] + round "go" button to the breakdown, then the signed balance as the largest figure (Display Small), and
 * [hint] under it. [leading] (member avatar, SCR-014) puts the figure next to the avatar at 30/38.
 */
@Composable
fun BalanceCard(
    label: String,
    balance: Money,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    hint: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = TripTheme.colors
    val white = colors.surfaceContainerLowest
    val direction = when {
        balance.isPositive -> colors.success
        balance.isNegative -> colors.error
        else -> null
    }
    val wash = when {
        balance.isPositive -> colors.successContainer.copy(alpha = if (colors.isDark) TripComponents.BalanceCard.positiveWashDark else TripComponents.BalanceCard.positiveWash).compositeOver(white)
        balance.isNegative -> colors.errorContainer.copy(alpha = if (colors.isDark) TripComponents.BalanceCard.negativeWashDark else TripComponents.BalanceCard.negativeWash).compositeOver(white)
        else -> white
    }
    val shape = RoundedCornerShape(TripTheme.radius.md)
    Box(
        modifier
            .fillMaxWidth()
            .cardSurface(shape = shape, color = white, onClick = onClick)
            .background(Brush.linearGradient(0f to wash, TripComponents.BalanceCard.washEnd to white, start = Offset.Zero, end = Offset.Infinite))
            .semantics(mergeDescendants = true) { },
    ) {
        direction?.let { ring ->
            // matchParentSize: the 150dp ring decorates the card without making it taller.
            Box(Modifier.matchParentSize()) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = TripComponents.BalanceCard.ringOffsetX, y = TripComponents.BalanceCard.ringOffsetY)
                        .wrapContentSize(unbounded = true)
                        .size(TripComponents.BalanceCard.ring)
                        .border(TripComponents.BalanceCard.ringWidth, ring.copy(alpha = if (colors.isDark) TripComponents.BalanceCard.ringAlphaDark else TripComponents.BalanceCard.ringAlpha), CircleShape),
                )
            }
        }
        Column(Modifier.fillMaxWidth().padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            if (leading != null) {
                // SCR-014 (wireframe): avatar, then the label as a muted `.m` line over the 30/38 figure; no tile row.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
                    leading()
                    Column(Modifier.weight(1f)) {
                        Text(label, style = TripTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        BalanceText(balance, style = TripTheme.typography.displaySmall.copy(fontSize = TripComponents.BalanceCard.avatarFigureSize, lineHeight = TripComponents.BalanceCard.avatarFigureLine))
                    }
                    if (onClick != null) GoButton()
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripComponents.BalanceCard.topGap)) {
                    direction?.let { DirectionTile(balance.isPositive, it) }
                    Text(label, style = TripTheme.typography.balanceLabel, color = colors.onSurface, modifier = Modifier.weight(1f))
                    if (onClick != null) GoButton()
                }
                BalanceText(balance, style = TripTheme.typography.displaySmall)
            }
            hint?.let { Text(it, style = TripTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
        }
    }
}

@Composable
private fun DirectionTile(owed: Boolean, color: Color) {
    Box(
        Modifier.size(TripComponents.BalanceCard.tile).clip(RoundedCornerShape(TripTheme.radius.icon)).background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (owed) TripIcons.ArrowDownLeft else TripIcons.ArrowUpRight,
            contentDescription = null,
            tint = TripTheme.colors.onPrimary,
            modifier = Modifier.size(TripComponents.BalanceCard.tileIcon),
        )
    }
}

@Composable
private fun GoButton() {
    Box(
        Modifier
            .size(TripComponents.BalanceCard.tile)
            .tripShadow(TripTheme.elevation.button, CircleShape)
            .clip(CircleShape)
            .background(TripTheme.colors.run { if (isDark) surfaceContainerHighest else surfaceContainerLowest }),
        contentAlignment = Alignment.Center,
    ) {
        Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = Modifier.size(TripComponents.BalanceCard.tileIcon))
    }
}


@TripPreviews
@Composable
private fun BalanceCardPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        BalanceCard("Bạn đang được nợ", Money(350_000, CurrencyCode.VND), onClick = {}, hint = "Xem từng khoản tạo nên số dư")
        BalanceCard("Bạn đang nợ", Money(-1_250_000_000, CurrencyCode.VND), onClick = {})
        BalanceCard("Lan đang được nợ", Money(2_500, CurrencyCode.USD), leading = { MemberAvatar("Lan", "lan") })
    }
}
