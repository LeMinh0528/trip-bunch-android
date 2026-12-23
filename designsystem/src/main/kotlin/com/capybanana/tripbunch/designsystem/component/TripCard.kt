package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.color
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.FlowRow

/** One item of an info line: 14dp icon + text (calendar = dates, pin = destination, shield / person = role…). */
data class InfoItem(val icon: ImageVector, val text: String)

/**
 * Secondary line with icons (DESIGN "Dòng phụ có biểu tượng"): 12/16 on-surface-variant, one line, items 10dp
 * apart, each a 14dp icon + text 4dp after it; the last item ellipsizes. At 200% font the items wrap onto more
 * lines (2dp apart) instead of being cut (wireframe `.fs200 .mi`).
 */
@Composable
fun InfoLine(items: List<InfoItem>, modifier: Modifier = Modifier) {
    val item = @Composable { info: InfoItem, itemModifier: Modifier, wrap: Boolean ->
        Row(itemModifier, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            Icon(info.icon, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = Modifier.size(TripComponents.TripCard.infoIcon))
            Text(
                info.text,
                style = TripTheme.typography.bodySmall.copy(letterSpacing = TripComponents.TripCard.infoTracking.sp),
                color = TripTheme.colors.onSurfaceVariant,
                maxLines = if (wrap) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = wrap,
            )
        }
    }
    if (TripTheme.isLargeFont) {
        FlowRow(
            modifier,
            horizontalArrangement = Arrangement.spacedBy(TripComponents.TripCard.infoGap),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) { items.forEach { item(it, Modifier, true) } }
        return
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(TripComponents.TripCard.infoGap), verticalAlignment = Alignment.CenterVertically) {
        items.forEachIndexed { index, info ->
            item(info, if (index == items.lastIndex) Modifier.weight(1f, fill = false) else Modifier, false)
        }
    }
}

/**
 * Trip summary row: thumb, Title Small name (wireframe `.b`) (one line, ellipsis), muted detail lines, optional extra content and
 * trailing. Used bare inside grouped lists (calendar, stats, trip settings).
 */
@Composable
fun TripRow(
    title: String,
    icon: TripIcon,
    color: TripColor,
    lines: List<String>,
    modifier: Modifier = Modifier,
    extra: (@Composable ColumnScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
        TripThumb(icon, color)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = TripTheme.typography.titleSmall, color = TripTheme.colors.onSurface, maxLines = TripTheme.nameMaxLines, overflow = TextOverflow.Ellipsis)
            lines.forEach { Text(it, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            extra?.invoke(this)
        }
        trailing?.invoke(this)
    }
}

/**
 * Trip card (DESIGN "Thẻ chuyến đi"): plain card, trip thumb, Title Card name (+ optional [statusTag] as a
 * [StatusChip] in [statusTone]), [info] lines with icons, the favourite star pinned top-right ([onToggleFavorite]
 * null = no star) and up to 3 stacked 22dp avatars + "+n" bottom-right ([people] = member key to name).
 * [dayLabel] (section Đang diễn ra, SCR-003 FR-19): the "Ngày n/N" pill next to the name.
 */
@Composable
fun TripCard(
    title: String,
    icon: TripIcon,
    color: TripColor,
    info: List<List<InfoItem>>,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    statusTag: String? = null,
    statusTone: StatusChipTone = StatusChipTone.Ended,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    people: List<Pair<String, String>> = emptyList(),
    memberCount: Int = people.size,
    placeholders: Set<String> = emptySet(),
    dayLabel: String? = null,
) {
    Box(modifier.fillMaxWidth().cardSurface(onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(TripTheme.spacing.lg),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
        ) {
            TripThumb(icon, color)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    Modifier.padding(end = if (onToggleFavorite != null) TripComponents.TripCard.starClearance else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
                ) {
                    // Wireframe `.tripcard .b`: 14/20 500 (DESIGN.md says Title Card; the figures win).
                    Text(
                        title,
                        style = TripTheme.typography.titleSmall,
                        color = TripTheme.colors.onSurface,
                        maxLines = TripTheme.nameMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    statusTag?.let { StatusChip(it, statusTone) }
                    dayLabel?.let { DayChip(it) }
                }
                info.forEachIndexed { index, items ->
                    val clearPeople = index == info.lastIndex && people.isNotEmpty()
                    InfoLine(items, Modifier.padding(end = if (clearPeople) TripComponents.TripCard.peopleClearance else 0.dp))
                }
            }
        }
        onToggleFavorite?.let {
            FavoriteStar(isFavorite, it, Modifier.align(Alignment.TopEnd)
                    // The 48dp touch target is centred on the 20dp star that sits starInset from the corner.
                    .offset(x = (TripTheme.sizes.iconButtonTarget - TripComponents.TripCard.star) / 2 - TripComponents.TripCard.starInset, y = -((TripTheme.sizes.iconButtonTarget - TripComponents.TripCard.star) / 2 - TripComponents.TripCard.starInset)))
        }
        if (people.isNotEmpty()) {
            AvatarStack(
                people,
                Modifier.align(Alignment.BottomEnd).padding(end = TripComponents.TripCard.peopleEnd, bottom = TripComponents.TripCard.peopleBottom),
                size = TripComponents.TripCard.peopleAvatar,
                total = memberCount,
                placeholders = placeholders,
                contentDescription = pluralStringResource(R.plurals.trl_members_a11y, memberCount, memberCount),
            )
        }
    }
}

/** "Ngày n/N" pill: primary container, 20dp tall, 8dp sides, Label Small. */
@Composable
private fun DayChip(text: String) {
    Text(
        text,
        style = TripTheme.typography.labelSmall,
        color = TripTheme.colors.onPrimaryContainer,
        maxLines = 1,
        modifier = Modifier
            .clip(CircleShape)
            .background(TripTheme.colors.primaryContainer)
            .heightIn(min = TripComponents.TripCard.dayChipHeight)
            .wrapContentHeight(Alignment.CenterVertically)
            .padding(horizontal = TripTheme.spacing.sm),
    )
}


/** Favourite star: own favourite, toggles immediately (offline write). 20dp; filled amber when on. */
@Composable
fun FavoriteStar(isFavorite: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val label = stringResource(if (isFavorite) R.string.trl_favorite_remove else R.string.trl_favorite_add)
    IconToggleButton(checked = isFavorite, onCheckedChange = { onToggle() }, enabled = enabled, modifier = modifier) {
        Icon(
            if (isFavorite) TripIcons.StarFilled else TripIcons.Star,
            contentDescription = label,
            tint = if (isFavorite) TripColor.AMBER.color() else TripTheme.colors.onSurfaceVariant,
            modifier = Modifier.size(TripComponents.TripCard.star),
        )
    }
}


@TripPreviews
@Composable
private fun TripCardPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        TripCard(
            title = "Đà Lạt cuối tuần — một cái tên rất dài để thử dấu ba chấm",
            icon = TripIcon.PLANE,
            color = TripColor.BLUE,
            info = listOf(
                listOf(InfoItem(TripIcons.Calendar, "12/12 – 14/12"), InfoItem(TripIcons.MapPin, "Đà Lạt")),
                listOf(InfoItem(TripIcons.Shield, "Trưởng nhóm")),
            ),
            onClick = {},
            isFavorite = true,
            onToggleFavorite = {},
            people = listOf("m" to "Minh", "l" to "Lan", "p" to "Phúc", "h" to "Huy"),
        )
        TripCard(
            title = "Sapa 2025",
            icon = TripIcon.MOUNTAIN,
            color = TripColor.GREEN,
            info = listOf(listOf(InfoItem(TripIcons.Calendar, "03/03/2025 – 06/03/2025"))),
            statusTag = "Đã kết thúc",
            onToggleFavorite = {},
        )
    }
}
