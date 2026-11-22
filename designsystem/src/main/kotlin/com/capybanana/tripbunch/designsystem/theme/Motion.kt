package com.capybanana.tripbunch.designsystem.theme

import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** True when the user turned animations off ("Remove animations"); swap motion for instant / fade (CODING_RULES §7.2). */
@Composable
fun isReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** Token-driven tween that becomes a snap under reduced motion. */
@Composable
fun <T> tripTween(medium: Boolean = false): FiniteAnimationSpec<T> {
    val motion = TripTheme.motion
    return if (isReducedMotion()) snap() else tween(if (medium) motion.medium else motion.short)
}
