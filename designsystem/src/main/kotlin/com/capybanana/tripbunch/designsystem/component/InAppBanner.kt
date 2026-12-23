package com.capybanana.tripbunch.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.isReducedMotion
import com.capybanana.tripbunch.designsystem.theme.tripShadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val Spec = TripComponents.InAppBanner

/**
 * Overlay slot for one in-app banner (14-notify): slides down under the status bar (fade only under reduced motion),
 * hides after `autoHideMs` (`autoHideActionMs` with an action, lengthened by the accessibility timeout), swipe up
 * dismisses. A new [banner] value replaces the shown one and restarts the timer. Put it on top of the root Box.
 */
@Composable
fun <T : Any> InAppBannerHost(
    banner: T?,
    hasAction: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    var last by remember { mutableStateOf(banner) }
    if (banner != null) last = banner
    val reduced = isReducedMotion()
    val enter = tween<Float>(Spec.enterMs.value.toInt(), easing = TripTheme.motion.emphasizedDecelerate)
    val accessibility = LocalAccessibilityManager.current
    if (banner != null) {
        val base = (if (hasAction) Spec.autoHideActionMs else Spec.autoHideMs).value.toLong()
        val timeout = accessibility?.calculateRecommendedTimeoutMillis(base, containsIcons = true, containsText = true, containsControls = hasAction) ?: base
        LaunchedEffect(banner, timeout) {
            if (timeout == Long.MAX_VALUE) return@LaunchedEffect
            delay(timeout)
            onDismiss()
        }
    }
    AnimatedVisibility(
        visible = banner != null,
        modifier = modifier,
        enter = if (reduced) fadeIn(enter) else slideInVertically(tween(Spec.enterMs.value.toInt(), easing = TripTheme.motion.emphasizedDecelerate)) { -it } + fadeIn(enter),
        exit = if (reduced) fadeOut() else slideOutVertically { -it } + fadeOut(),
    ) {
        val shown = last ?: return@AnimatedVisibility
        // Swipe up to dismiss: follows the finger upward, springs back when let go early.
        val drag = remember(shown) { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val threshold = with(LocalDensity.current) { DISMISS_DRAG.toPx() }
        Box(
            Modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = Spec.top, start = Spec.marginH, end = Spec.marginH)
                .offset { IntOffset(0, drag.value.roundToInt()) }
                .draggable(
                    rememberDraggableState { delta -> scope.launch { drag.snapTo((drag.value + delta).coerceAtMost(0f)) } },
                    Orientation.Vertical,
                    onDragStopped = { velocity ->
                        if (drag.value < -threshold || velocity < -FLING) onDismiss() else drag.animateTo(0f)
                    },
                ),
        ) { content(shown) }
    }
}

/**
 * The banner card (wireframe `.inoti`): [lead] 40dp (member avatar or [InAppBannerIcon]), title 2 lines, subline,
 * body 2 lines, optional small primary [actionLabel] pill, grab handle. Read politely by TalkBack.
 */
@Composable
fun InAppBanner(
    title: String,
    subline: String,
    body: String,
    lead: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = onClick,
) {
    val colors = TripTheme.colors
    val type = TripTheme.typography
    val shape = RoundedCornerShape(Spec.radius)
    Box(
        modifier
            .fillMaxWidth()
            .tripShadow(TripTheme.elevation.inAppBanner, shape)
            .clip(shape)
            .background(colors.surfaceContainerLowest)
            .border(Spec.border, colors.outlineVariant, shape)
            .clickable(onClick = onClick)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            Modifier.padding(start = Spec.paddingStart, top = Spec.paddingTop, end = Spec.paddingEnd, bottom = Spec.paddingBottom),
            horizontalArrangement = Arrangement.spacedBy(Spec.gap),
        ) {
            Box(Modifier.size(Spec.lead), contentAlignment = Alignment.Center) { lead() }
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = type.bodyMedium.copy(fontSize = Spec.titleSize, lineHeight = Spec.titleLine, fontWeight = FontWeight.SemiBold),
                    color = colors.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subline,
                    style = type.bodySmall.copy(fontSize = Spec.metaSize, lineHeight = Spec.metaLine, fontWeight = FontWeight.Medium),
                    color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = SUBLINE_TOP),
                )
                Text(
                    body,
                    style = type.bodyMedium.copy(fontSize = Spec.bodySize, lineHeight = Spec.bodyLine, fontWeight = FontWeight.Normal),
                    color = colors.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = BODY_TOP),
                )
                actionLabel?.let { label ->
                    Box(
                        Modifier
                            .padding(top = Spec.actionTop)
                            .minimumInteractiveComponentSize()
                            .height(Spec.actionHeight)
                            .clip(CircleShape)
                            .background(colors.primary)
                            .clickable(role = Role.Button, onClick = onAction)
                            .padding(horizontal = Spec.actionPaddingH),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, style = type.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = colors.onPrimary, maxLines = 1)
                    }
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = Spec.handleBottom)
                .size(Spec.handleWidth, Spec.handleHeight)
                .clip(CircleShape)
                .background(colors.outlineVariant),
        )
    }
}

/** 40dp lead tile of a non-chat banner: radius 12, 22dp filled glyph. */
@Composable
fun InAppBannerIcon(icon: ImageVector, container: Color, content: Color) {
    Box(Modifier.size(Spec.lead).clip(RoundedCornerShape(Spec.leadRadius)).background(container), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(Spec.leadIcon))
    }
}

private val SUBLINE_TOP = 1.dp
private val BODY_TOP = 2.dp
private val DISMISS_DRAG = 24.dp
private const val FLING = 1000f

@TripPreviews
@Composable
private fun InAppBannerPreview() = TripPreview {
    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InAppBanner(
            "Lan", "Trò chuyện · Đà Lạt cuối tuần · vừa xong", "Mai mấy giờ xuất phát vậy mọi người?",
            lead = { MemberAvatar("Lan", "m1") }, onClick = {},
        )
        InAppBanner(
            "Minh đã kết thúc hành trình", "Chi phí · Đà Lạt cuối tuần · vừa xong", "Bạn cần trả Lan 200.000đ.",
            lead = { InAppBannerIcon(TripIcons.FlagFilled, TripTheme.colors.warningContainer, TripTheme.colors.onWarningContainer) },
            onClick = {}, actionLabel = "Xem cách trả",
        )
    }
}
