package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CategoryGroup
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FieldLabel(label, Modifier.weight(1f))
            TripButton(stringResource(R.string.exf_category_all), onSeeAll, style = TripButtonStyle.Ghost, size = TripButtonSize.Small, icon = TripIcons.ChevronRight)
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            tiles.forEach { category ->
                CategoryTile(category, selected = category == selected, onClick = { onSelect(category) }, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Icon + name tile; selected = teal fill. */
@Composable
fun CategoryTile(category: Category, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    val shape = RoundedCornerShape(TripTheme.radius.md)
    Column(
        modifier
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(if (selected) colors.primary else colors.surface)
            .border(1.dp, if (selected) colors.primary else colors.outline, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(TripTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs, Alignment.CenterVertically),
    ) {
        Icon(category.icon(), contentDescription = null, tint = if (selected) colors.onPrimary else colors.onPrimaryContainer, modifier = Modifier.size(20.dp))
        Text(
            stringResource(category.labelRes()),
            style = TripTheme.typography.micro,
            color = if (selected) colors.onPrimary else colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Full-screen picker: 25 categories in 5 groups; tap = select + close. With [allowAll] (filters on SCR-010 /
 * SCR-029) the first option is "Tất cả danh mục" and selecting it returns null.
 */
@OptIn(ExperimentalLayoutApi::class)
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
            FlowRow(
                Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
                maxItemsInEachRow = PER_ROW,
            ) {
                Category.entries.filter { it.group == group }.forEach { category ->
                    CategoryTile(category, selected = category == selected, onClick = { onSelect(category) }, modifier = Modifier.width(TILE_WIDTH))
                }
            }
        }
    }
}

private const val TILES = 4
private const val PER_ROW = 4
private val TILE_WIDTH = 76.dp

@TripPreviews
@Composable
private fun CategoryFieldPreview() = TripPreview {
    CategoryField(Category.SIGHT, {}, {}, label = "Danh mục", modifier = Modifier.padding(TripTheme.spacing.lg))
}
