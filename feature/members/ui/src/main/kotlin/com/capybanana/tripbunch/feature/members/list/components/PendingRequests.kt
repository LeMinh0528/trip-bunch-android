package com.capybanana.tripbunch.feature.members.list.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AvatarSize
import com.capybanana.tripbunch.designsystem.component.AvatarStack
import com.capybanana.tripbunch.designsystem.component.FullScreenSheet
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.TripBanner
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.members.list.RequestItem

/**
 * "{n} người chờ duyệt" entry (wireframe `.card.reqentry`, 2026-11-25): up to 3 stacked 28dp avatars (newest first),
 * title, requester names, chevron. Opens [PendingSheet].
 */
@Composable
internal fun PendingEntryCard(requests: List<RequestItem>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val n = requests.size
    val names = when (n) {
        1 -> requests[0].requesterName
        2 -> stringResource(R.string.mem_pending_entry_names_two, requests[0].requesterName, requests[1].requesterName)
        else -> pluralStringResource(R.plurals.mem_pending_entry_names_more, n - 2, n - 2, requests[0].requesterName, requests[1].requesterName)
    }
    Panel(modifier, onClick = onClick, contentPadding = TripTheme.spacing.md) {
        Row(
            Modifier.heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
        ) {
            AvatarStack(requests.take(3).map { it.id.value to it.requesterName }, size = ENTRY_AVATAR)
            Column(Modifier.weight(1f)) {
                Text(
                    pluralStringResource(R.plurals.mem_pending_entry_title, n, n),
                    style = TripTheme.typography.titleSmall,
                    color = TripTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(names, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = Modifier.size(TripComponents.ListRow.chevron))
        }
    }
}

/**
 * Full-screen "Chờ duyệt" (wireframe 06): every request in one card, one row each with × (reject) / ✓ (approve),
 * sent on tap. Offline: buttons dimmed, banner on top. The screen's snackbar renders in the footer so E3 errors stay visible over the sheet.
 */
@Composable
internal fun PendingSheet(
    requests: List<RequestItem>,
    enabled: Boolean,
    isOnline: Boolean,
    busyIds: Set<JoinRequestId>,
    snackbar: SnackbarHostState,
    onApprove: (RequestItem) -> Unit,
    onReject: (RequestItem) -> Unit,
    onClose: () -> Unit,
) {
    FullScreenSheet(
        title = stringResource(R.string.mem_pending_sheet_title),
        subtitle = pluralStringResource(R.plurals.mem_pending_sheet_subtitle, requests.size, requests.size),
        onClose = onClose,
        snackbar = snackbar,
    ) {
        if (!isOnline) TripBanner(stringResource(R.string.mem_need_network), icon = TripIcons.CloudOff)
        GroupedList(requests) { request ->
            val active = enabled && request.id !in busyIds
            val name = request.requesterName
            ListRow(
                title = name,
                titleStyle = TripTheme.typography.titleSmall,
                subtitle = request.newName?.let { stringResource(R.string.mem_request_new_name, it) }
                    ?: stringResource(R.string.mem_request_claim, request.claimName.orEmpty()),
                modifier = Modifier.heightIn(min = ROW_MIN),
                leading = { MemberAvatar(name, request.id.value, size = AvatarSize.Compact) },
                trailing = {
                    // 40dp M3 icon buttons, 48dp touch targets side by side (8dp visual gap).
                    Row {
                        OutlinedIconButton({ onReject(request) }, enabled = active, shape = CircleShape) {
                            Icon(TripIcons.Close, stringResource(R.string.mem_reject_a11y, name), Modifier.size(ACTION_ICON))
                        }
                        FilledIconButton({ onApprove(request) }, enabled = active, shape = CircleShape) {
                            Icon(TripIcons.Check, stringResource(R.string.mem_approve_a11y, name), Modifier.size(ACTION_ICON))
                        }
                    }
                },
            )
        }
    }
}

private val ENTRY_AVATAR = 28.dp
private val ACTION_ICON = 20.dp

/** Wireframe `.req`: 64dp rows. */
private val ROW_MIN = 64.dp

@TripPreviews
@Composable
private fun PendingEntryCardPreview() = TripPreview {
    PendingEntryCard(PreviewData.requests, onClick = {})
}
