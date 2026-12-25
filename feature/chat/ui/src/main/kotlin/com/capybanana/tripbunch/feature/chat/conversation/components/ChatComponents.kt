package com.capybanana.tripbunch.feature.chat.conversation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.chat.domain.model.ChatMessage
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AvatarSize
import com.capybanana.tripbunch.designsystem.component.StateIllustration
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.SkeletonBlock
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import kotlinx.datetime.TimeZone

/**
 * One message, read as one element. Others: letter avatar, "Tên · 08:12", bubble. Mine: right-aligned bubble, no
 * avatar, "đang gửi" while queued, red "Chưa gửi được · Xem" (tap → SCR-025) when rejected.
 */
@Composable
internal fun MessageItem(message: ChatMessage, isMine: Boolean, onOpenRejected: () -> Unit) {
    val colors = TripTheme.colors
    if (isMine) {
        Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.End) {
            Bubble(message.body, colors.primaryContainer, colors.onPrimaryContainer)
            when (message.syncStatus) {
                SyncStatus.PENDING -> Text(stringResource(R.string.cht_sending), style = TripTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                SyncStatus.REJECTED -> Row(
                    Modifier.clickable(role = Role.Button, onClick = onOpenRejected).padding(vertical = TripTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
                ) {
                    Icon(TripIcons.Alert, contentDescription = null, tint = colors.error, modifier = Modifier.size(STATUS_ICON))
                    Text(
                        "${stringResource(R.string.cht_rejected)} · ${stringResource(R.string.gap_cht_rejected_view)}",
                        style = TripTheme.typography.bodySmall,
                        color = colors.error,
                    )
                }
                SyncStatus.SYNCED -> Unit
            }
        }
    } else {
        val name = message.senderName ?: stringResource(R.string.cht_deleted_user)
        Row(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        ) {
            MemberAvatar(name, message.senderMemberId.value, size = AvatarSize.Small)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "$name · ${message.createdAt.formatTime(TimeZone.currentSystemDefault())}",
                    style = TripTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Bubble(message.body, colors.card, colors.onSurface)
            }
        }
    }
}

@Composable
private fun Bubble(text: String, container: androidx.compose.ui.graphics.Color, content: androidx.compose.ui.graphics.Color) {
    Text(
        text,
        style = TripTheme.typography.bodyMedium,
        color = content,
        modifier = Modifier
            .widthIn(max = BUBBLE_MAX)
            .clip(RoundedCornerShape(TripTheme.radius.lg))
            .background(container)
            .padding(horizontal = TripTheme.spacing.md, vertical = TripTheme.spacing.sm),
    )
}

/** Top of the list: spinner while an older page loads, or "Không tải thêm tin cũ được · Thử lại" (E6). */
@Composable
internal fun OlderMessagesRow(failed: Boolean, onRetry: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        if (failed) {
            Text(stringResource(R.string.cht_err_load_more), style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.cht_retry)) }
        } else {
            val label = stringResource(R.string.cht_loading_older)
            CircularProgressIndicator(Modifier.size(STATUS_ICON * 2).semantics { contentDescription = label }, color = TripTheme.colors.primary, strokeWidth = 2.dp)
        }
    }
}

@Composable
internal fun ChatEmpty() {
    Column(
        Modifier.fillMaxSize().padding(TripTheme.spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md, Alignment.CenterVertically),
    ) {
        StateIllustration(R.drawable.illo_empty_chat)
        Text(stringResource(R.string.cht_empty), style = TripTheme.typography.titleSmall, color = TripTheme.colors.onSurface, textAlign = TextAlign.Center)
        Text(stringResource(R.string.gap_cht_empty_body), style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** First load with nothing cached (wireframe "Đang tải"): grey bubbles, the composer already works. */
@Composable
internal fun ChatSkeleton() {
    Column(
        Modifier.fillMaxSize().padding(TripTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md, Alignment.Bottom),
    ) {
        repeat(2) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
                SkeletonBlock(AvatarSize.Small.size, AvatarSize.Small.size)
                Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
                    SkeletonBlock(80.dp, 10.dp)
                    SkeletonBlock(200.dp, 36.dp)
                }
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { SkeletonBlock(180.dp, 36.dp) }
        }
    }
}

/** Text only (no emoji / attachment button); send disabled while the trimmed text is empty (AC-10), ≤ 2.000 (VM). */
@Composable
internal fun Composer(text: String, canSend: Boolean, onChange: (String) -> Unit, onSend: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(TripTheme.colors.card).padding(horizontal = TripTheme.spacing.lg, vertical = TripTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        TripTextField(
            value = text,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            placeholder = stringResource(R.string.cht_composer_placeholder),
            singleLine = false,
            compact = true,
        )
        FilledIconButton(
            onClick = onSend,
            enabled = canSend,
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = TripTheme.colors.primary, contentColor = TripTheme.colors.onPrimary),
        ) {
            Icon(TripIcons.Send, contentDescription = stringResource(R.string.cht_send))
        }
    }
}

private val BUBBLE_MAX = 280.dp
private val STATUS_ICON = 14.dp
