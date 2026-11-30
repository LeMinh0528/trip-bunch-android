package com.capybanana.tripbunch.designsystem.theme

import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** True when the user turned animations off ("Remove animations"); swap motion for instant / fade (CODING_RULES §7.2). */
@Composable
fun isReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** TalkBack (touch exploration) on, live: the floating nav bar stops hiding, snackbars with a button stop auto-hiding. */
@Composable
fun isTouchExplorationOn(): Boolean {
    val manager = LocalContext.current.getSystemService(AccessibilityManager::class.java)
    var on by remember { mutableStateOf(manager.isTouchExplorationEnabled) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { on = it }
        manager.addTouchExplorationStateChangeListener(listener)
        onDispose { manager.removeTouchExplorationStateChangeListener(listener) }
    }
    return on
}

/**
 * Token tween for movement, size and colour changes (DESIGN "Chuyển động"); a snap under reduced motion.
 * Defaults: short4, standard easing.
 */
@Composable
fun <T> tripTween(duration: Int = TripTheme.motion.short4, easing: Easing = TripTheme.motion.standard, delay: Int = 0): FiniteAnimationSpec<T> =
    if (isReducedMotion()) snap() else tween(duration, delay, easing)

/** Fades survive reduced motion, capped at short3 (150ms) and without delay. */
@Composable
fun <T> tripFade(duration: Int = TripTheme.motion.short3, easing: Easing = TripTheme.motion.standard, delay: Int = 0): FiniteAnimationSpec<T> {
    val motion = TripTheme.motion
    return if (isReducedMotion()) tween(minOf(duration, motion.short3), easing = easing) else tween(duration, delay, easing)
}

/** The TripBunch spring (ζ 0.8, stiffness 380 ≈ response 0.35s): FAB "+" ↔ "×", FAB menu items. */
@Composable
fun <T> tripSpring(): FiniteAnimationSpec<T> {
    val motion = TripTheme.motion
    return if (isReducedMotion()) snap() else spring(motion.springDamping, motion.springStiffness)
}
