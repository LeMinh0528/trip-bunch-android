package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

data class TripNavItem(val label: String, val icon: ImageVector)

/** Bottom nav: white with hairline, active item in a teal-mist pill (M3 indicator). */
@Composable
fun TripNavigationBar(items: List<TripNavItem>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    Column(modifier) {
        HorizontalDivider(color = colors.outline)
        NavigationBar(containerColor = colors.surface, tonalElevation = 0.dp) {
            items.forEachIndexed { index, item ->
                NavigationBarItem(
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    icon = { Icon(item.icon, contentDescription = null) },
                    label = { Text(item.label, style = TripTheme.typography.micro) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.onPrimaryContainer,
                        selectedTextColor = colors.primary,
                        indicatorColor = colors.primaryContainer,
                        unselectedIconColor = colors.onSurfaceMuted,
                        unselectedTextColor = colors.onSurfaceMuted,
                    ),
                )
            }
        }
    }
}

@TripPreviews
@Composable
private fun NavigationBarPreview() = TripPreview {
    TripNavigationBar(
        listOf(TripNavItem("Home", TripIcons.Home), TripNavItem("Thống kê", TripIcons.Stats), TripNavItem("Cài đặt", TripIcons.Settings)),
        selectedIndex = 0,
        onSelect = {},
    )
}
