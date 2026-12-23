package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.icon.icon
import com.capybanana.tripbunch.designsystem.icon.symbol
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.containerColor
import com.capybanana.tripbunch.designsystem.theme.glyphColor
import com.capybanana.tripbunch.designsystem.theme.hue
import com.capybanana.tripbunch.designsystem.theme.labelRes

/** Trip icon tile sizes (DESIGN "Biểu tượng chuyến đi"): tile / corner / glyph. */
enum class TripThumbSize(internal val tile: Dp, internal val radius: Dp, internal val glyph: Dp) {
    /** List thumb 40 / 12 / 22. */
    Thumb(TripComponents.TripIcon.thumb, TripComponents.TripIcon.thumbRadius, TripComponents.TripIcon.thumbGlyph),
    /** Trip detail hero 48 / 12 / 26 (design-01 `.bar .hero .thumb`; tokens still say 14). */
    Hero(TripComponents.TripIcon.hero, TripComponents.TripIcon.heroRadius, TripComponents.TripIcon.heroGlyph),
    /** Stats "By trip" row 36 / 12 / 20. */
    TripStat(TripComponents.TripIcon.tripStat, TripComponents.TripIcon.tripStatRadius, TripComponents.TripIcon.tripStatGlyph),
    /** Icon picker sheet 40 / 12 / 24. */
    Picker(TripComponents.TripIcon.picker, TripComponents.TripIcon.pickerRadius, TripComponents.TripIcon.pickerGlyph),
}

/**
 * Trip icon tile: filled Material Symbol in the trip glyph colour on the trip colour tint.
 * [label] = null when the icon name is already shown next to the tile.
 */
@Composable
fun TripThumb(
    icon: TripIcon,
    color: TripColor,
    modifier: Modifier = Modifier,
    size: TripThumbSize = TripThumbSize.Thumb,
    label: String? = stringResource(icon.labelRes()),
) {
    Box(
        modifier
            .size(size.tile)
            .clip(RoundedCornerShape(size.radius))
            .background(color.containerColor())
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon.symbol(), contentDescription = null, tint = color.glyphColor(), modifier = Modifier.size(size.glyph))
    }
}

/** Category thumb: the category's identity hue (container + on-hue icon). Decorative; the name is shown next to it. */
@Composable
fun CategoryThumb(category: Category, modifier: Modifier = Modifier, size: Dp = THUMB) {
    val hue = category.hue()
    Box(
        modifier.size(size).clip(RoundedCornerShape(TripTheme.radius.md)).background(hue.container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(category.icon(), contentDescription = null, tint = hue.content, modifier = Modifier.size(size * ICON_RATIO))
    }
}

/** Neutral = secondary container; Warning = warning container + warning glyph; Danger = error container + error glyph. */
enum class IconTileTone { Neutral, Warning, Danger }

/** 40dp round icon container (settings rows, prompt cards, dialogs-in-content). */
@Composable
fun IconTile(icon: ImageVector, modifier: Modifier = Modifier, tone: IconTileTone = IconTileTone.Neutral, size: Dp = TILE) {
    val colors = TripTheme.colors
    val (container, content) = when (tone) {
        IconTileTone.Neutral -> colors.secondaryContainer to colors.onSecondaryContainer
        IconTileTone.Warning -> colors.warningContainer to colors.warning
        // Dark: the saturated error container is mixed 60% into the card for a 40dp tile (hifi-dark.css `.row.danger`).
        IconTileTone.Danger -> (if (colors.isDark) colors.errorContainer.copy(alpha = DARK_DANGER_MIX).compositeOver(colors.card) else colors.errorContainer) to colors.error
    }
    Box(
        modifier.size(size).clip(CircleShape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * ICON_RATIO))
    }
}

private val THUMB = 40.dp
private val TILE = 40.dp

/** 20dp glyph in a 40dp container (DESIGN "Biểu tượng"). */
private const val ICON_RATIO = 0.5f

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

private const val DARK_DANGER_MIX = 0.6f
