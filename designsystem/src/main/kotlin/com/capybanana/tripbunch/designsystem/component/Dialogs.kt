package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Centred dialog (22dp radius) with stacked full-width actions, as in the wireframes.
 * [dismissible] = false for blocking dialogs (session expired): no outside tap, no back.
 */
@Composable
fun TripDialog(
    title: String,
    onDismiss: () -> Unit,
    confirm: StateAction,
    modifier: Modifier = Modifier,
    text: String? = null,
    icon: ImageVector? = null,
    iconTone: IconTileTone = IconTileTone.Neutral,
    dismiss: StateAction? = null,
    destructive: Boolean = false,
    dismissible: Boolean = true,
    content: (@Composable () -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = dismissible),
    ) {
        Surface(
            modifier = modifier.fillMaxWidth().semantics { paneTitle = title },
            shape = RoundedCornerShape(TripTheme.radius.sheet),
            color = TripTheme.colors.surface,
        ) {
            Column(
                Modifier.padding(TripTheme.spacing.xl),
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                icon?.let { IconTile(it, tone = iconTone) }
                Text(
                    title,
                    style = TripTheme.typography.title,
                    color = TripTheme.colors.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                text?.let { Text(it, style = TripTheme.typography.body, color = TripTheme.colors.onSurfaceMuted, textAlign = TextAlign.Center) }
                content?.invoke()
                TripButton(
                    confirm.text,
                    confirm.onClick,
                    icon = confirm.icon,
                    style = if (destructive) TripButtonStyle.Danger else TripButtonStyle.Primary,
                    modifier = Modifier.fillMaxWidth(),
                )
                dismiss?.let { TripButton(it.text, it.onClick, style = TripButtonStyle.Ghost, modifier = Modifier.fillMaxWidth()) }
            }
        }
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
) {
    TripDialog(
        title = title,
        text = text,
        icon = icon,
        iconTone = if (destructive) IconTileTone.Danger else IconTileTone.Neutral,
        onDismiss = onDismiss,
        confirm = StateAction(confirmText, onConfirm),
        dismiss = StateAction(stringResource(R.string.action_cancel), onDismiss),
        destructive = destructive,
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
    val matches = typed.trim() == expected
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
        text = "Lan còn nợ 200.000đ trong trip. Ghi chuyển tiền hoặc tất toán xong rồi xoá lại.",
        icon = TripIcons.Scale,
        iconTone = IconTileTone.Warning,
        onDismiss = {},
        confirm = StateAction("Xem số dư của Lan", {}),
        dismiss = StateAction("Đóng", {}),
    )
}
