package com.capybanana.tripbunch.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.isReducedMotion
import com.capybanana.tripbunch.designsystem.theme.isTouchExplorationOn
import com.capybanana.tripbunch.designsystem.theme.tripShadow
import kotlinx.coroutines.delay

/**
 * Kind of a TripBunch snackbar: the colour of the leading chip and its default glyph (wireframe `.snack` modifiers).
 * Info = the app handled it, just telling (`.info`, also E2); Error = E3 failure with "Thử lại" (`.act` / `.err`);
 * Rule = E4 refused by a trip rule (`.rule`); Success = done, usually with "Hoàn tác" (`.ok`).
 */
enum class TripSnackbarKind { Info, Error, Rule, Success }

/**
 * One message of the TripBunch snackbar, passed through [SnackbarHostState.showSnackbar] as its [SnackbarVisuals].
 * [message] is the only line, or the body under [title] (two-line layout, wireframe `.snack:has(> .grow > b)`).
 * [dismissible] shows ✕ (E4 by default). [icon] overrides the kind's glyph. Always [SnackbarDuration.Indefinite]:
 * [TripSnackbarHost] runs its own timeout (M3 has no 10 s and no "never" for an action bar).
 */
@Immutable
class TripSnackbarVisuals(
    override val message: String,
    val kind: TripSnackbarKind = TripSnackbarKind.Info,
    val title: String? = null,
    override val actionLabel: String? = null,
    val dismissible: Boolean = kind == TripSnackbarKind.Rule,
    val icon: ImageVector = kind.defaultIcon,
) : SnackbarVisuals {
    override val withDismissAction: Boolean get() = dismissible
    override val duration: SnackbarDuration get() = SnackbarDuration.Indefinite
}

private val TripSnackbarKind.defaultIcon: ImageVector
    get() = when (this) {
        TripSnackbarKind.Info -> TripIcons.Info
        TripSnackbarKind.Error -> TripIcons.Alert
        TripSnackbarKind.Rule -> TripIcons.Lock
        TripSnackbarKind.Success -> TripIcons.Check
    }

/**
 * TripBunch snackbar host (wireframe `.snack`, 09-errors.html "Thanh thông báo TripBunch"): ink-blue bar ([TripColors.snackbar], tokens), 16dp
 * corners, 12dp from the screen sides and 16dp above whatever [modifier] places it on (bottom nav, `.foot`, sheet).
 * Auto-hide: info 4 s, success + action 8 s, E3 and E4 without a button 10 s, E4 with a button never (✕ instead);
 * a bar with a button never hides while TalkBack is on. A 3dp timer bar shrinks over the time (hidden under reduced
 * motion). Plain [SnackbarHostState.showSnackbar] / [showActionMessage] calls map to a kind by their action label.
 * Swipe sideways to dismiss. TalkBack reads E3 / E4 at once (assertive), info / success politely.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    val retry = stringResource(R.string.action_retry)
    val undo = stringResource(R.string.trl_undo)
    SnackbarHost(hostState, modifier) { data ->
        val visuals = remember(data) { data.visuals.toTrip(retry, undo) }
        val timeout = autoHideMillis(visuals)
        val reduced = isReducedMotion()
        val left = remember(data) { Animatable(1f) }
        if (timeout != null) {
            LaunchedEffect(data, timeout) {
                if (reduced) delay(timeout) else left.animateTo(0f, tween(timeout.toInt(), easing = LinearEasing))
                data.dismiss()
            }
        }
        val swipe = rememberSwipeToDismissBoxState()
        LaunchedEffect(swipe.currentValue) { if (swipe.currentValue != SwipeToDismissBoxValue.Settled) data.dismiss() }
        SwipeToDismissBox(swipe, backgroundContent = {}) {
            TripSnackbar(
                visuals,
                onAction = data::performAction,
                onDismiss = data::dismiss,
                showClose = visuals.dismissible || timeout == null,
                timeLeft = if (timeout != null && !reduced) ({ left.value }) else null,
            )
        }
    }
}

/**
 * Show a TripBunch message; replaces the one on screen (an info waits behind an open E4 instead).
 * Returns true when the user tapped the action.
 */
suspend fun SnackbarHostState.showTripMessage(
    message: String,
    kind: TripSnackbarKind = TripSnackbarKind.Info,
    title: String? = null,
    actionLabel: String? = null,
    dismissible: Boolean = kind == TripSnackbarKind.Rule,
    icon: ImageVector = kind.defaultIcon,
): Boolean {
    replaceCurrent(incomingInfo = kind == TripSnackbarKind.Info)
    return showSnackbar(TripSnackbarVisuals(message, kind, title, actionLabel, dismissible, icon)) == SnackbarResult.ActionPerformed
}

/**
 * One-line message: error (E3) when [actionLabel] is "Thử lại", success when it is "Hoàn tác", info otherwise.
 * Returns true when the user tapped the action.
 */
suspend fun SnackbarHostState.showActionMessage(message: String, actionLabel: String? = null): Boolean {
    replaceCurrent(incomingInfo = actionLabel == null)
    return showSnackbar(message, actionLabel, duration = SnackbarDuration.Indefinite) == SnackbarResult.ActionPerformed
}

/** One bar at a time (09-errors "Mỗi lần một thanh"): dismiss the current one, unless an info would push an E4 aside. */
private fun SnackbarHostState.replaceCurrent(incomingInfo: Boolean) {
    val current = currentSnackbarData ?: return
    if (incomingInfo && (current.visuals as? TripSnackbarVisuals)?.kind == TripSnackbarKind.Rule) return
    current.dismiss()
}

private fun SnackbarVisuals.toTrip(retry: String, undo: String): TripSnackbarVisuals =
    this as? TripSnackbarVisuals ?: TripSnackbarVisuals(
        message = message,
        kind = when (actionLabel) {
            null -> TripSnackbarKind.Info
            retry -> TripSnackbarKind.Error
            undo -> TripSnackbarKind.Success
            else -> TripSnackbarKind.Info
        },
        actionLabel = actionLabel,
        dismissible = withDismissAction,
    )

/** ms before auto-hide, null = stays (09-errors "Thời gian"); the user's accessibility timeout can lengthen it. */
@Composable
private fun autoHideMillis(visuals: TripSnackbarVisuals): Long? {
    val motion = TripTheme.motion
    val screenReader = isTouchExplorationOn()
    val accessibility = LocalAccessibilityManager.current
    val hasAction = visuals.actionLabel != null
    val base = when {
        // Screen reader on: never auto-hide (SRS-ERR, same as iOS); E4 with a way out waits for the user.
        screenReader || (hasAction && visuals.kind == TripSnackbarKind.Rule) -> return null
        visuals.kind == TripSnackbarKind.Error || visuals.kind == TripSnackbarKind.Rule -> motion.snackbarTimeoutError
        hasAction -> motion.snackbarTimeoutWithAction
        else -> motion.snackbarTimeout
    }
    val millis = accessibility?.calculateRecommendedTimeoutMillis(base, containsIcons = true, containsText = true, containsControls = hasAction) ?: base
    return millis.takeIf { it != Long.MAX_VALUE }
}

/** The bar itself (wireframe `.snack`): one line, or title + body with the action on its own row. */
@Composable
private fun TripSnackbar(
    visuals: TripSnackbarVisuals,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
    showClose: Boolean,
    timeLeft: (() -> Float)?,
    modifier: Modifier = Modifier,
) {
    val colors = TripTheme.colors
    val spacing = TripTheme.spacing
    val shape = RoundedCornerShape(TripTheme.radius.lg)
    Box(
        modifier
            .padding(start = spacing.md, end = spacing.md, bottom = spacing.lg)
            .fillMaxWidth()
            .tripShadow(TripTheme.elevation.snackbar, shape)
            .clip(shape)
            .background(colors.snackbar)
            .semantics {
                liveRegion = when (visuals.kind) {
                    TripSnackbarKind.Error, TripSnackbarKind.Rule -> LiveRegionMode.Assertive
                    TripSnackbarKind.Info, TripSnackbarKind.Success -> LiveRegionMode.Polite
                }
            },
    ) {
        val title = visuals.title
        if (title == null) {
            // One line: [chip] [text] [action] [✕], centred.
            Row(
                Modifier.fillMaxWidth().heightIn(min = MIN_HEIGHT).padding(start = spacing.md, end = EDGE, top = EDGE, bottom = EDGE),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                KindChip(visuals)
                Text(visuals.message, style = TripTheme.typography.bodyMedium, color = colors.onSnackbar, modifier = Modifier.weight(1f).padding(vertical = TEXT_V))
                visuals.actionLabel?.let { ActionPill(it, onAction) }
                if (showClose) CloseButton(onDismiss)
            }
        } else {
            // Two lines: chip (+4 top), title + body, ✕ top right; the action right-aligned under the text.
            Column(
                Modifier.fillMaxWidth().heightIn(min = MIN_HEIGHT)
                    // The action's 48dp touch box already adds 6dp around the 36dp pill (wireframe: 6 above).
                    .padding(start = spacing.md, end = spacing.md, top = spacing.md, bottom = if (visuals.actionLabel != null) TEXT_V else spacing.md),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                    KindChip(visuals, Modifier.padding(top = spacing.xs))
                    Column(Modifier.weight(1f)) {
                        Text(title, style = TripTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.onSnackbar)
                        Text(visuals.message, style = TripTheme.typography.bodyMedium, color = colors.onSnackbar.copy(alpha = MUTED))
                    }
                    if (showClose) CloseButton(onDismiss)
                }
                visuals.actionLabel?.let { ActionPill(it, onAction, Modifier.align(Alignment.End)) }
            }
        }
        timeLeft?.let { left ->
            // `.tm`: action colour 75%, shrinks from full width to 0; drawn in the draw phase only.
            val bar = colors.snackbarAction.copy(alpha = TIMER_ALPHA)
            Box(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().height(TIMER_HEIGHT)
                    .drawBehind { drawRect(bar, size = size.copy(width = size.width * left())) },
            )
        }
    }
}

/** 32dp round chip, 18dp glyph, coloured by kind (info: white 14% + action-cyan glyph). */
@Composable
private fun KindChip(visuals: TripSnackbarVisuals, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    val (fill, glyph) = when (visuals.kind) {
        TripSnackbarKind.Info -> colors.onSnackbar.copy(alpha = CHIP_INFO_ALPHA) to colors.snackbarAction
        TripSnackbarKind.Error -> colors.errorContainer to colors.onErrorContainer
        TripSnackbarKind.Rule -> colors.warningContainer to colors.onWarningContainer
        TripSnackbarKind.Success -> colors.successContainer to colors.onSuccessContainer
    }
    Box(modifier.size(CHIP).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) {
        Icon(visuals.icon, contentDescription = null, tint = glyph, modifier = Modifier.size(CHIP_GLYPH))
    }
}

/** `.do`: 36dp cyan pill, 14dp side padding, dark-teal label; 48dp touch target. */
@Composable
private fun ActionPill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .height(ACTION_HEIGHT)
            .clip(CircleShape)
            .background(TripTheme.colors.snackbarAction)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = ACTION_PADDING_X),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = TripTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = TripTheme.colors.onSnackbarAction, maxLines = 1)
    }
}

/** `.x`: 32dp box, 20dp ✕ at 80% white, "Đóng"; 48dp touch target. */
@Composable
private fun CloseButton(onClick: () -> Unit) {
    Box(
        Modifier.minimumInteractiveComponentSize().size(CHIP).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(TripIcons.Close, contentDescription = stringResource(R.string.action_close), tint = TripTheme.colors.onSnackbar.copy(alpha = MUTED), modifier = Modifier.size(CLOSE_ICON))
    }
}

private val MIN_HEIGHT = 56.dp
private val EDGE = 10.dp
private val TEXT_V = 6.dp
private val CHIP = 32.dp
private val CHIP_GLYPH = 18.dp
private val CLOSE_ICON = 20.dp
private val ACTION_HEIGHT = 36.dp
private val ACTION_PADDING_X = 14.dp
private val TIMER_HEIGHT = 3.dp
private const val MUTED = 0.8f
private const val CHIP_INFO_ALPHA = 0.14f
private const val TIMER_ALPHA = 0.75f

@TripPreviews
@Composable
private fun SnackbarPreview() = TripPreview {
    Column(Modifier.padding(vertical = TripTheme.spacing.lg)) {
        // E3 one line, E3 two lines, E4 rule + action + ✕, info, success + undo (09-errors.html).
        TripSnackbar(TripSnackbarVisuals("Chưa tạo được file PDF. Thử lại sau ít phút.", TripSnackbarKind.Error, actionLabel = "Thử lại", icon = TripIcons.WifiOff), {}, {}, showClose = false, timeLeft = { 0.55f })
        TripSnackbar(TripSnackbarVisuals("Kiểm tra mạng rồi thử lại", TripSnackbarKind.Error, title = "Chưa duyệt được Thảo", actionLabel = "Thử lại"), {}, {}, showClose = false, timeLeft = { 0.7f })
        TripSnackbar(TripSnackbarVisuals("Bỏ lưu trữ trước rồi mở lại", TripSnackbarKind.Rule, title = "Chuyến đi đang lưu trữ", actionLabel = "Bỏ lưu trữ"), {}, {}, showClose = true, timeLeft = null)
        TripSnackbar(TripSnackbarVisuals("Mục này vừa được sửa ở nơi khác, đã cập nhật bản mới nhất", icon = TripIcons.Sync), {}, {}, showClose = false, timeLeft = { 0.4f })
        TripSnackbar(TripSnackbarVisuals("Đã xoá khoản chi", TripSnackbarKind.Success, actionLabel = "Hoàn tác"), {}, {}, showClose = false, timeLeft = { 0.8f })
    }
}
