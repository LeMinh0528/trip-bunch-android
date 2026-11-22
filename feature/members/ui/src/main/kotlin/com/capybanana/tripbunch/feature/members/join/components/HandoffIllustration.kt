package com.capybanana.tripbunch.feature.members.join.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.component.AvatarSize
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.isReducedMotion

/** "Bạn → (đồng hồ) → Owner". The amber clock pulses unless Reduce Motion is on. Decorative. */
@Composable
internal fun HandoffIllustration(myName: String, ownerName: String, modifier: Modifier = Modifier) {
    val reduced = isReducedMotion()
    val pulse by rememberInfiniteTransition(label = "pending").animateFloat(
        initialValue = 1f,
        targetValue = if (reduced) 1f else PULSE_SCALE,
        animationSpec = infiniteRepeatable(tween(TripTheme.motion.medium * PULSE_SLOWDOWN), RepeatMode.Reverse),
        label = "pending-pulse",
    )
    Row(
        modifier.clearAndSetSemantics { },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        MemberAvatar(myName, "me", size = AvatarSize.Large)
        Box(
            Modifier.size(CLOCK).scale(pulse).clip(CircleShape).background(TripTheme.colors.warningContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(TripIcons.Clock, contentDescription = null, tint = TripTheme.colors.onWarningContainer)
        }
        MemberAvatar(ownerName, "owner", size = AvatarSize.Large)
    }
}

private val CLOCK = 40.dp
private const val PULSE_SCALE = 1.15f
private const val PULSE_SLOWDOWN = 4

@TripPreviews
@Composable
private fun HandoffPreview() = TripPreview { HandoffIllustration("Lan", "Minh") }
