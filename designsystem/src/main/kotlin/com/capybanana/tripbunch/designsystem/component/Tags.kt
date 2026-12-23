package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/** Neutral = secondary container; Warning = pending / waiting only; Danger = rejected; OnBrand = sync state in the band. */
enum class TagTone { Neutral, Warning, Danger, OnBrand }

/** Status label (not tappable): 24dp, 8dp corners, Label Medium, optional 16dp icon. [compact] = 20dp / 11sp (trip card). */
@Composable
fun TripTag(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, tone: TagTone = TagTone.Neutral, compact: Boolean = false) {
    val colors = TripTheme.colors
    val (container, content) = when (tone) {
        TagTone.Neutral -> colors.secondaryContainer to colors.onSecondaryContainer
        TagTone.Warning, TagTone.OnBrand -> colors.warningContainer to colors.onWarningContainer
        TagTone.Danger -> colors.errorContainer to colors.onErrorContainer
    }
    Row(
        modifier
            .heightIn(min = if (compact) TripComponents.Tag.compactHeight else TripComponents.Tag.height)
            .clip(RoundedCornerShape(TripTheme.radius.sm))
            .background(container)
            .padding(horizontal = if (compact) TripComponents.Tag.compactPaddingH else TripTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
    ) {
        icon?.let { Icon(it, contentDescription = null, tint = content, modifier = Modifier.size(if (compact) TripComponents.Tag.compactIcon else TripComponents.Tag.icon)) }
        Text(text, style = if (compact) TripTheme.typography.labelSmall else TripTheme.typography.labelMedium, color = content, maxLines = 1)
    }
}

/** Trip phase of a [StatusChip] (tokens `component.statusChip`). */
enum class StatusChipTone { Ongoing, Upcoming, Settling, Ended }

/**
 * Trip status chip (design-01 `.stc`): 22dp pill, 6dp dot in the ink colour, 12/18 label. Ongoing = success
 * container, Upcoming = primary container, Settling = warning container, Ended / archived = surface container high.
 */
@Composable
fun StatusChip(text: String, tone: StatusChipTone, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    val chip = TripComponents.StatusChip
    val (container, content) = when (tone) {
        StatusChipTone.Ongoing -> colors.successContainer to colors.onSuccessContainer
        StatusChipTone.Upcoming -> colors.primaryContainer to colors.onPrimaryContainer
        StatusChipTone.Settling -> colors.warningContainer to colors.onWarningContainer
        StatusChipTone.Ended -> colors.surfaceContainerHigh to colors.onSurfaceVariant
    }
    Row(
        modifier
            .heightIn(min = chip.height)
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = chip.paddingH),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(chip.gap),
    ) {
        Box(Modifier.size(chip.dot).clip(CircleShape).background(content))
        Text(
            text,
            style = TripTheme.typography.labelSmall.copy(fontSize = chip.labelSize, lineHeight = chip.labelLine, letterSpacing = 0.sp),
            color = content,
            maxLines = 1,
        )
    }
}

/** M3 large badge: 16dp, error, Label Small. */
@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    Box(
        modifier
            .defaultMinSize(minWidth = TripComponents.Badge.height, minHeight = TripComponents.Badge.height)
            .clip(CircleShape)
            .background(colors.error)
            .padding(horizontal = TripTheme.spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(count.toString(), style = TripTheme.typography.labelSmall, color = colors.onError)
    }
}


@TripPreviews
@Composable
private fun TagsPreview() = TripPreview {
    Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        TripTag("Owner")
        TripTag("Đã lưu trữ", icon = TripIcons.Archive)
        TripTag("Bạn chọn: Lan", tone = TagTone.Warning)
        TripTag("Bị từ chối", icon = TripIcons.Alert, tone = TagTone.Danger)
        CountBadge(2)
        StatusChip("Đang diễn ra", StatusChipTone.Ongoing)
    }
}
