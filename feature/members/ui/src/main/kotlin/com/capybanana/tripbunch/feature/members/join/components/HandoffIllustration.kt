package com.capybanana.tripbunch.feature.members.join.components

import androidx.compose.runtime.getValue
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.isReducedMotion

/**
 * SCR-016 pending-approval illustration (216×60, illo_pending_approval): you (coral) → amber clock → Organizer
 * (teal + star). A light ring pulses out of the clock (scale .9→1.35, fading out) unless Reduce Motion is on.
 * Decorative.
 */
@Composable
internal fun HandoffIllustration(modifier: Modifier = Modifier) {
    Box(modifier.size(WIDTH, HEIGHT), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.illo_pending_approval), contentDescription = null, modifier = Modifier.size(WIDTH, HEIGHT))
        if (!isReducedMotion()) {
            val progress by rememberInfiniteTransition(label = "pending").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(TripTheme.motion.pendingRingLoop, easing = LinearEasing)),
                label = "pending-ring",
            )
            Box(
                Modifier
                    .size(RING)
                    .scale(PULSE_FROM + (PULSE_TO - PULSE_FROM) * progress)
                    .alpha(PULSE_ALPHA * (1f - progress))
                    .border(2.dp, TripTheme.colors.warning, CircleShape),
            )
        }
    }
}

// Frame and ring of pending-approval.svg (viewBox 216×60, ring r = 18 around the centre clock).
private val WIDTH = 216.dp
private val HEIGHT = 60.dp
private val RING = 36.dp
private const val PULSE_FROM = 0.9f
private const val PULSE_TO = 1.35f
private const val PULSE_ALPHA = 0.9f

@TripPreviews
@Composable
private fun HandoffPreview() = TripPreview { HandoffIllustration() }
