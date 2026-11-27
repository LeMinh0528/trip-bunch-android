package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CategoryGroup
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.icon
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.labelRes

/** Default tiles of the one-row picker; the selected category always moves to the first tile. */
val DefaultCategoryRow = listOf(Category.FOOD, Category.DRINKS, Category.STAY, Category.TRANSPORT)

/**
 * Category field of SCR-007 / SCR-011: label "Danh mục" + "Tất cả ›", then 4 tiles. Required, default Đồ ăn.
 */
@Composable
fun CategoryField(
    selected: Category,
    onSelect: (Category) -> Unit,
    onSeeAll: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    defaults: List<Category> = DefaultCategoryRow,
) {
    val tiles = (listOf(selected) + defaults.filter { it != selected }).take(TILES)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FieldLabel(label, Modifier.weight(1f))
            TripButton(stringResource(R.string.exf_category_all), onSeeAll, style = TripButtonStyle.Text, size = TripButtonSize.Small)
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            tiles.forEach { category ->
                CategoryTile(category, selected = category == selected, onClick = { onSelect(category) }, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Category tile (large filter chip, 12dp): outline-variant ring; selected = secondary container + filled glyph. */
@Composable
fun CategoryTile(category: Category, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, dense: Boolean = false) {
    val colors = TripTheme.colors
    val shape = RoundedCornerShape(TripTheme.radius.md)
    Column(
        modifier
            .heightIn(min = 60.dp)
            .clip(shape)
            .background(if (selected) colors.secondaryContainer else Color.Transparent)
            .border(1.dp, if (selected) Color.Transparent else colors.outlineVariant, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            // Wireframe `.cats.one > span`: 9 / 4 padding, 24dp glyph, 4dp, 12/16 label.
            .padding(horizontal = if (dense) 2.dp else TripTheme.spacing.xs, vertical = if (dense) TripTheme.spacing.sm else 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs, Alignment.CenterVertically),
    ) {
        Icon(
            category.icon(filled = selected),
            contentDescription = null,
            tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
            modifier = Modifier.size(TripTheme.sizes.icon),
        )
        Text(
            stringResource(category.labelRes()),
            // Sheet tiles: 11px, 1.2 line height, up to 3 lines ("Tàu & xe khách").
            style = if (dense) TripTheme.typography.labelSmall.copy(lineHeight = 14.sp, letterSpacing = 0.sp) else TripTheme.typography.labelMedium,
            color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = if (dense) 3 else 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Full-screen picker: 25 categories in 5 groups; tap = select + close. With [allowAll] (filters on SCR-010 /
 * SCR-029) the first option is "Tất cả danh mục" and selecting it returns null.
 */
@Composable
fun CategoryPickerSheet(
    selected: Category?,
    onSelect: (Category?) -> Unit,
    onDismiss: () -> Unit,
    allowAll: Boolean = false,
) {
    FullScreenSheet(title = stringResource(R.string.ds_category_sheet_title), onClose = onDismiss) {
        if (allowAll) {
            RadioRow(selected = selected == null, onClick = { onSelect(null) }, title = stringResource(R.string.flt_category_all))
        }
        CategoryGroup.entries.forEach { group ->
            SectionHeader(stringResource(group.labelRes()))
            // Wireframe `.sheet .cats.all`: 5 equal columns, 6dp gaps, compact tiles.
            Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(SHEET_GAP)) {
                Category.entries.filter { it.group == group }.chunked(PER_ROW).forEach { row ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(SHEET_GAP)) {
                        row.forEach { category ->
                            CategoryTile(
                                category,
                                selected = category == selected,
                                onClick = { onSelect(category) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                dense = true,
                            )
                        }
                        repeat(PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

private const val TILES = 4
private const val PER_ROW = 5
private val SHEET_GAP = 6.dp

@TripPreviews
@Composable
private fun CategoryFieldPreview() = TripPreview {
    CategoryField(Category.SIGHT, {}, {}, label = "Danh mục", modifier = Modifier.padding(TripTheme.spacing.lg))
}
