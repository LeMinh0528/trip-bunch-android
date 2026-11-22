package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** Neutral = teal mist; Warning = amber (pending / waiting only); Danger = rejected; OnBrand = inside the band. */
enum class TagTone { Neutral, Warning, Danger, OnBrand }

/** Small pill label: roles, "placeholder", "tạm tính", sync state… */
@Composable
fun TripTag(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, tone: TagTone = TagTone.Neutral) {
    val colors = TripTheme.colors
    val (container, content) = when (tone) {
        TagTone.Neutral -> colors.primaryContainer to colors.onPrimaryContainer
        TagTone.Warning -> colors.warningContainer to colors.onWarningContainer
        TagTone.Danger -> colors.negativeContainer to colors.negative
        TagTone.OnBrand -> colors.onPrimaryOverlay to colors.onPrimary
    }
    Row(
        modifier
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = TripTheme.spacing.sm, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
    ) {
        icon?.let { Icon(it, contentDescription = null, tint = content, modifier = Modifier.size(TAG_ICON)) }
        Text(text, style = TripTheme.typography.micro, color = content, maxLines = 1)
    }
}

/** Count badge: negative pill with white digits; [inverted] = white with teal text (on trip tabs). */
@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier, inverted: Boolean = false) {
    val colors = TripTheme.colors
    Box(
        modifier
            .defaultMinSize(minWidth = BADGE, minHeight = BADGE)
            .clip(CircleShape)
            .background(if (inverted) colors.onPrimary else colors.negative)
            .padding(horizontal = TripTheme.spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(count.toString(), style = TripTheme.typography.micro, color = if (inverted) colors.primary else colors.onPrimary)
    }
}

private val TAG_ICON = 12.dp
private val BADGE = 18.dp

@TripPreviews
@Composable
private fun TagsPreview() = TripPreview {
    Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        TripTag("Owner")
        TripTag("Đã lưu trữ", icon = TripIcons.Archive)
        TripTag("Bạn chọn: Lan", tone = TagTone.Warning)
        TripTag("Bị từ chối", icon = TripIcons.Alert, tone = TagTone.Danger)
        CountBadge(2)
    }
}
