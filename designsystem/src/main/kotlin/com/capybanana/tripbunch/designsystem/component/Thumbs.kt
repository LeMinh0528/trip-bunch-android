package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.icon.icon
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.containerColor
import com.capybanana.tripbunch.designsystem.theme.glyph
import com.capybanana.tripbunch.designsystem.theme.labelRes

/** Trip colour/icon badge: the user-chosen glyph on the trip colour tint. */
@Composable
fun TripThumb(icon: TripIcon, color: TripColor, modifier: Modifier = Modifier, size: Dp = THUMB) {
    val label = stringResource(icon.labelRes())
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(TripTheme.radius.md))
            .background(color.containerColor())
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(icon.glyph(), fontSize = (size.value * GLYPH_RATIO).sp)
    }
}

/** Category thumb: teal mist with the category icon (decorative; the category name is shown next to it). */
@Composable
fun CategoryThumb(category: Category, modifier: Modifier = Modifier, size: Dp = THUMB) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(TripTheme.radius.md)).background(TripTheme.colors.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(category.icon(), contentDescription = null, tint = TripTheme.colors.onPrimaryContainer, modifier = Modifier.size(size / 2))
    }
}

enum class IconTileTone { Neutral, Warning, Danger }

/** 32dp icon tile (settings rows, menu rows, prompt cards). */
@Composable
fun IconTile(icon: ImageVector, modifier: Modifier = Modifier, tone: IconTileTone = IconTileTone.Neutral, size: Dp = TILE) {
    val colors = TripTheme.colors
    val (container, content) = when (tone) {
        IconTileTone.Neutral -> colors.primaryContainer to colors.onPrimaryContainer
        IconTileTone.Warning -> colors.warningContainer to colors.onWarningContainer
        IconTileTone.Danger -> colors.negativeContainer to colors.negative
    }
    Box(
        modifier.size(size).clip(RoundedCornerShape(TripTheme.radius.icon)).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * ICON_RATIO))
    }
}

private val THUMB = 40.dp
private val TILE = 32.dp
private const val GLYPH_RATIO = 0.5f
private const val ICON_RATIO = 0.56f

@TripPreviews
@Composable
private fun ThumbsPreview() = TripPreview {
    Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        TripThumb(TripIcon.PLANE, TripColor.BLUE)
        CategoryThumb(Category.FOOD)
        IconTile(TripIcons.Flag, tone = IconTileTone.Warning)
        IconTile(TripIcons.Delete, tone = IconTileTone.Danger)
    }
}
