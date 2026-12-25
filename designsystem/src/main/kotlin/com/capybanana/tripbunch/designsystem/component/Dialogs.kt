package com.capybanana.tripbunch.designsystem.component

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.Normalizer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import com.capybanana.tripbunch.designsystem.theme.isReducedMotion
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.tripShadow
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp

/**
 * TripBunch dialog (DESIGN "Hộp thoại", replaces the M3 dialog app-wide): white, 28dp, 18dp from the screen edges,
 * a pale wash on top by kind ([iconTone]: Neutral = brand / secondary container, Warning = warning, Danger = error;
 * [destructive] forces Danger), a 52dp icon tile on the left, bold 20/28 title on the left, body 14 on-surface-variant,
 * then two equal 48dp pills on one row: [dismiss] left, [confirm] right (primary, or error when destructive).
 * [centered] = success dialog ([illustration] above the title). [dismissible] = false for blocking dialogs (session
 * expired, trip created): no outside tap, no back.
 * [art] (2026-11-27, `component.dialog` art*): the header picture spans the top edge instead of the icon tile, wash by
 * the art's kind (none = white), title 22/28, body 16/23, 52dp buttons; [stacked] puts confirm above dismiss, full width.
 */
@Suppress("NAME_SHADOWING")
@Composable
fun TripDialog(
    title: String,
    onDismiss: () -> Unit,
    confirm: StateAction,
    modifier: Modifier = Modifier,
    text: String? = null,
    icon: ImageVector? = null,
    iconTone: IconTileTone? = null,
    dismiss: StateAction? = null,
    destructive: Boolean = false,
    dismissible: Boolean = true,
    centered: Boolean = false,
    illustration: (@Composable () -> Unit)? = null,
    art: DialogArt? = null,
    stacked: Boolean = false,
    content: (@Composable () -> Unit)? = null,
) {
    // Delete confirmations (destructive + trash icon) get the trash-can header art instead of the small icon tile
    // (2026-12-23: the tile read cheap next to the art dialogs); same look as "Bỏ … đang nhập?".
    // "Kết thúc hành trình?" (flag icon, every entry point) gets the finish-flag header (2026-12-24).
    val autoArt = art == null && illustration == null && !centered &&
        ((destructive && icon === TripIcons.Delete) || icon === TripIcons.Flag)
    val art = if (!autoArt) art else if (icon === TripIcons.Flag) DialogArt.End else DialogArt.Discard
    val icon = if (autoArt) null else icon
    val colors = TripTheme.colors
    // Explicit tone wins (logout: teal `.dic.brand` with a red action); otherwise destructive = Danger.
    val tone = if (art != null) art.tone else iconTone ?: if (destructive) IconTileTone.Danger else IconTileTone.Neutral
    val (wash, glyph) = when (tone) {
        IconTileTone.Neutral -> colors.secondaryContainer to colors.primary
        IconTileTone.Warning -> colors.warningContainer to colors.warning
        IconTileTone.Danger -> colors.errorContainer to colors.error
        null -> Color.Transparent to colors.primary
    }
    val d = TripComponents.Dialog
    val titleStyle = TripTheme.typography.dialogTitle.let { if (art != null) it.copy(fontSize = d.artTitleSize, lineHeight = d.artTitleLine) else it }
    val bodyStyle = TripTheme.typography.bodyMedium.let { if (art != null) it.copy(fontSize = d.artBodySize, lineHeight = d.artBodyLine) else it.copy(lineHeight = d.bodyLine) }
    val buttonHeight = if (art != null) d.artButtonHeight else d.buttonHeight
    val buttonStyle = TripTheme.typography.labelLarge.let { if (art != null) it.copy(fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold) else it }
    val shape = RoundedCornerShape(TripTheme.radius.xl)
    val align = if (centered) Alignment.CenterHorizontally else Alignment.Start
    Dialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = dismissible, usePlatformDefaultWidth = false),
    ) {
        // Enter: fade + scale 0.9→1 from the centre, medium2 emphasized decelerate; reduced motion: fade short3 only.
        val motion = TripTheme.motion
        val reduced = isReducedMotion()
        val appear = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            appear.animateTo(1f, if (reduced) tween(motion.short3) else tween(motion.medium2, easing = motion.emphasizedDecelerate))
        }
        FlatCards {
            Box(
                modifier
                    .graphicsLayer {
                        alpha = appear.value
                        if (!reduced) {
                            scaleX = DIALOG_START_SCALE + (1f - DIALOG_START_SCALE) * appear.value
                            scaleY = scaleX
                        }
                    }
                    .padding(horizontal = TripComponents.Dialog.margin)
                    .fillMaxWidth()
                    .clearFocusOnTap()
                    .tripShadow(TripTheme.elevation.dialog, shape)
                    .clip(shape)
                    .background(colors.overlay)
                    .semantics { paneTitle = title },
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(if (art != null) d.artWashHeight else d.washHeight)
                        .background(Brush.verticalGradient(listOf(wash.copy(alpha = if (colors.isDark) TripComponents.Dialog.washAlphaDark else TripComponents.Dialog.washAlpha), Color.Transparent))),
                )
                Column(Modifier.fillMaxWidth()) {
                art?.let {
                    val painter = painterResource(it.image)
                    Image(painter, contentDescription = null, modifier = Modifier.fillMaxWidth().aspectRatio(painter.intrinsicSize.width / painter.intrinsicSize.height))
                }
                Column(
                    Modifier.fillMaxWidth().padding(start = d.paddingH, end = d.paddingH, top = if (art != null) 0.dp else d.paddingTop, bottom = d.paddingBottom),
                    verticalArrangement = Arrangement.spacedBy(if (art != null) TripTheme.spacing.md else TripTheme.spacing.sm),
                    horizontalAlignment = align,
                ) {
                    illustration?.invoke()
                    icon?.let { DialogIcon(it, glyph, Modifier.padding(bottom = TripComponents.Dialog.iconGap)) }
                    Text(
                        title,
                        style = titleStyle,
                        color = colors.onSurface,
                        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                        modifier = Modifier.semantics { heading() },
                    )
                    text?.let {
                        Text(
                            it,
                            style = bodyStyle,
                            color = colors.onSurfaceVariant,
                            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                        )
                    }
                    content?.invoke()
                    val confirmButton = @Composable { m: Modifier ->
                        DialogButton(confirm, if (destructive) colors.error else colors.primary, if (destructive) colors.onError else colors.onPrimary, m, buttonHeight, buttonStyle)
                    }
                    val top = if (art != null) d.artActionsTop - TripTheme.spacing.md else TripTheme.spacing.md
                    if (stacked) {
                        Column(Modifier.fillMaxWidth().padding(top = top), verticalArrangement = Arrangement.spacedBy(d.actionGap)) {
                            confirmButton(Modifier.fillMaxWidth())
                            dismiss?.let { DialogButton(it, colors.overlayFill, colors.onSurface, Modifier.fillMaxWidth(), buttonHeight, buttonStyle) }
                        }
                    } else {
                        AdaptiveButtonRow(Modifier.fillMaxWidth().padding(top = top), gap = d.actionGap) {
                            dismiss?.let { DialogButton(it, colors.overlayFill, colors.onSurface, Modifier, buttonHeight, buttonStyle) }
                            confirmButton(Modifier)
                        }
                    }
                }
                }
            }
        }
    }
}

/**
 * Header pictures of dialogs (docs illustrations/dialog-*.png → drawable-nodpi): transparent, drawn full width on top;
 * [tone] = the wash behind them (null = none, white dialog).
 */
enum class DialogArt(@DrawableRes val image: Int, val tone: IconTileTone?) {
    Discard(R.drawable.dialog_discard, IconTileTone.Danger),
    Session(R.drawable.dialog_session, IconTileTone.Warning),
    Archive(R.drawable.dialog_archive, IconTileTone.Warning),
    End(R.drawable.dialog_end, null),
    Shrink(R.drawable.dialog_shrink, null),
    Created(R.drawable.dialog_created, null),
}

/** 52dp white tile, 16dp corners, small teal-tinted shadow, 26dp glyph in the dialog kind colour. */
@Composable
private fun DialogIcon(icon: ImageVector, tint: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(TripComponents.Dialog.iconTileRadius)
    Box(
        modifier
            .size(TripComponents.Dialog.iconTile)
            .tripShadow(TripTheme.elevation.tile, shape)
            .clip(shape)
            .background(TripTheme.colors.run { if (isDark) surfaceContainerHighest else surfaceContainerLowest }),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(TripComponents.Dialog.icon))
    }
}

@Composable
private fun DialogButton(action: StateAction, container: Color, content: Color, modifier: Modifier, height: Dp, style: TextStyle) {
    Button(
        onClick = action.onClick,
        modifier = modifier.heightIn(min = height),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        elevation = null,
    ) {
        action.icon?.let { Icon(it, contentDescription = null, modifier = Modifier.padding(end = TripTheme.spacing.sm).size(TripComponents.Dialog.buttonIcon)) }
        Text(action.text, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}


/** Yes / cancel question before a consequential action (end trip, discard change, delete expense). */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    icon: ImageVector? = null,
    iconTone: IconTileTone = if (destructive) IconTileTone.Danger else IconTileTone.Warning,
) {
    TripDialog(
        title = title,
        text = text,
        icon = icon,
        iconTone = iconTone,
        onDismiss = onDismiss,
        confirm = StateAction(confirmText, onConfirm),
        dismiss = StateAction(stringResource(R.string.action_cancel), onDismiss),
        destructive = destructive,
    )
}

/**
 * Closing a form with unsaved input (SCR-004 / SCR-007 / SCR-011, wireframe 05): [title] per form, shared body,
 * "Tiếp tục nhập" left (also outside tap / Back), red "Bỏ" right. Callers skip it when nothing was typed.
 */
@Composable
fun DiscardDialog(title: String, onKeepEditing: () -> Unit, onDiscard: () -> Unit) {
    TripDialog(
        title = title,
        text = stringResource(R.string.form_discard_body),
        art = DialogArt.Discard,
        onDismiss = onKeepEditing,
        confirm = StateAction(stringResource(R.string.form_discard_confirm), onDiscard),
        dismiss = StateAction(stringResource(R.string.form_discard_keep), onKeepEditing),
        destructive = true,
    )
}

/** Permanent deletes: the user retypes [expected] (trip title, "XOÁ") before confirm unlocks. Case-sensitive. */
@Composable
fun TypeToConfirmDialog(
    title: String,
    text: String,
    expected: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    fieldLabel: String? = null,
) {
    var typed by rememberSaveable { mutableStateOf("") }
    // NFC + ignore case: "xoá" / "delete" typed on any keyboard still matches the word of the app language.
    val matches = Normalizer.normalize(typed.trim(), Normalizer.Form.NFC).equals(Normalizer.normalize(expected, Normalizer.Form.NFC), ignoreCase = true)
    TripDialog(
        title = title,
        text = text,
        icon = TripIcons.Delete,
        iconTone = IconTileTone.Danger,
        onDismiss = onDismiss,
        confirm = StateAction(confirmText, { if (matches) onConfirm() }),
        dismiss = StateAction(stringResource(R.string.action_cancel), onDismiss),
        destructive = true,
    ) {
        TripTextField(value = typed, onValueChange = { typed = it }, label = fieldLabel, placeholder = expected)
    }
}

@TripPreviews
@Composable
private fun DialogsPreview() = TripPreview {
    TripDialog(
        title = "Chưa xoá được Lan",
        text = "Lan còn nợ 200.000đ trong chuyến đi. Ghi chuyển tiền hoặc tất toán xong rồi xoá lại.",
        icon = TripIcons.Scale,
        iconTone = IconTileTone.Warning,
        onDismiss = {},
        confirm = StateAction("Xem số dư của Lan", {}),
        dismiss = StateAction("Đóng", {}),
    )
}

@TripPreviews
@Composable
private fun DestructiveDialogPreview() = TripPreview {
    ConfirmDialog("Đăng xuất?", "Bạn có thể đăng nhập lại bằng Google bất cứ lúc nào.", "Đăng xuất", {}, {}, destructive = true, icon = TripIcons.LogOut)
}

/** DESIGN "Chuyển động" › Hộp thoại: scale 0.9 → 1 on enter (not a token). */
private const val DIALOG_START_SCALE = 0.9f
