package com.capybanana.tripbunch.feature.members.list.components

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AvatarSize
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.TagTone
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.members.list.RequestItem
import kotlinx.datetime.Clock

/** One pending join request: who asks, the chosen name, when; Duyệt / Từ chối (Owner, online). */
@Composable
internal fun PendingRequestCard(
    request: RequestItem,
    enabled: Boolean,
    busy: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chosen = request.newName?.let { stringResource(R.string.mem_request_new_name, it) } ?: request.claimName.orEmpty()
    // Relative time ("5 phút trước") from the platform, already localised.
    val ago = DateUtils.getRelativeTimeSpanString(
        request.createdAt.toEpochMilliseconds(),
        Clock.System.now().toEpochMilliseconds(),
        DateUtils.MINUTE_IN_MILLIS,
    ).toString()
    Panel(modifier) {
        ListRow(
            title = request.requesterName,
            subtitle = stringResource(R.string.mem_request_subtitle, chosen, ago),
            titleStyle = TripTheme.typography.bodyStrong,
            leading = { MemberAvatar(request.requesterName, request.id.value, size = AvatarSize.Medium) },
        )
        if (request.sharesPlaceholder) {
            TripTag(stringResource(R.string.mem_request_same_name), tone = TagTone.Warning, modifier = Modifier.padding(start = INDENT))
        }
        Row(Modifier.padding(start = INDENT), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            TripButton(stringResource(R.string.mem_approve), onApprove, size = TripButtonSize.Small, enabled = enabled, loading = busy)
            TripButton(stringResource(R.string.mem_reject), onReject, style = TripButtonStyle.Ghost, size = TripButtonSize.Small, enabled = enabled && !busy)
        }
    }
}

/** Aligns the buttons with the name, past the 34dp avatar + gap. */
private val INDENT = 46.dp

@TripPreviews
@Composable
private fun PendingRequestCardPreview() = TripPreview {
    PendingRequestCard(PreviewData.requests.first(), enabled = true, busy = false, onApprove = {}, onReject = {})
}
