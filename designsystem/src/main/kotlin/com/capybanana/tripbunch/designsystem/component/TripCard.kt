package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Trip summary row: thumb, bold title (one line, ellipsis), muted detail lines, optional extra content
 * (tags) and trailing (favourite star). Used bare inside grouped lists (calendar, stats) and inside [TripCard].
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
            Text(title, style = TripTheme.typography.bodyStrong, color = TripTheme.colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            lines.forEach { Text(it, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted) }
            extra?.invoke(this)
        }
        trailing?.invoke(this)
    }
}

/** Trip card on Home / Favourites / Archived and the trip preview in SCR-004 / SCR-016 / SCR-022. */
@Composable
fun TripCard(
    title: String,
    icon: TripIcon,
    color: TripColor,
    lines: List<String>,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    extra: (@Composable ColumnScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Panel(modifier, onClick = onClick) {
        TripRow(title, icon, color, lines, extra = extra, trailing = trailing)
    }
}

/** "Yêu thích" star: own favourite, toggles immediately (offline write). */
@Composable
fun FavoriteStar(isFavorite: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, onBrand: Boolean = false) {
    val label = stringResource(if (isFavorite) R.string.trl_favorite_remove else R.string.trl_favorite_add)
    val tint = when {
        onBrand -> TripTheme.colors.onPrimary
        isFavorite -> TripTheme.colors.primary
        else -> TripTheme.colors.onSurfaceMuted
    }
    IconToggleButton(checked = isFavorite, onCheckedChange = { onToggle() }, enabled = enabled, modifier = modifier) {
        Icon(if (isFavorite) TripIcons.StarFilled else TripIcons.Star, contentDescription = label, tint = tint)
    }
}

@TripPreviews
@Composable
private fun TripCardPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg)) {
        TripCard(
            title = "Đà Lạt cuối tuần — một cái tên rất dài để thử dấu ba chấm",
            icon = TripIcon.PLANE,
            color = TripColor.BLUE,
            lines = listOf("12/12 – 14/12 · Đà Lạt", "Owner"),
            onClick = {},
            trailing = { FavoriteStar(isFavorite = true, onToggle = {}) },
        )
    }
}
