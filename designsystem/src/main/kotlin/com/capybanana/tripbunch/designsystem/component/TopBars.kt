package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** Leading action of a white top bar: Back for pushed screens, Close for forms / modal flows. */
enum class TopBarNavigation { Back, Close, None }

/**
 * White top bar with hairline for pushed sub-screens and forms (DESIGN "Band Rule"). Title 17/700, one line.
 * [subtitleContent] covers cases like "Ngày 2 ▾" or "Đang offline".
 */
@Composable
fun TripTopBar(
    title: String,
    onNavigate: () -> Unit,
    modifier: Modifier = Modifier,
    navigation: TopBarNavigation = TopBarNavigation.Back,
    subtitle: String? = null,
    subtitleContent: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier.background(TripTheme.colors.surface).windowInsetsPadding(WindowInsets.statusBars)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = BAR_HEIGHT).padding(horizontal = TripTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (navigation) {
                TopBarNavigation.Back -> TopBarIconButton(TripIcons.Back, stringResource(R.string.action_back), onNavigate)
                TopBarNavigation.Close -> TopBarIconButton(TripIcons.Close, stringResource(R.string.action_close), onNavigate)
                TopBarNavigation.None -> Spacer(Modifier.width(TripTheme.spacing.md))
            }
            Column(Modifier.weight(1f).padding(horizontal = TripTheme.spacing.xs)) {
                Text(
                    text = title,
                    style = TripTheme.typography.title,
                    color = TripTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                when {
                    subtitleContent != null -> subtitleContent()
                    subtitle != null -> Text(subtitle, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted, maxLines = 1)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        HorizontalDivider(color = TripTheme.colors.outline)
    }
}

/** 48dp touch target, 22dp glyph. [tint] defaults to ink; pass onPrimary inside the band. */
@Composable
fun TopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = TripTheme.colors.onSurface,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        colors = IconButtonDefaults.iconButtonColors(contentColor = tint, disabledContentColor = tint.copy(alpha = 0.4f)),
    ) {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(ICON))
    }
}

private val BAR_HEIGHT = 52.dp
private val ICON = 22.dp

@TripPreviews
@Composable
private fun TopBarPreview() = TripPreview {
    Column {
        TripTopBar(title = "Thêm khoản chi", onNavigate = {}, navigation = TopBarNavigation.Close)
        TripTopBar(title = "Wishlist", subtitle = "5 mục", onNavigate = {}, actions = {
            TripButton("Chọn", {}, style = TripButtonStyle.Ghost, size = TripButtonSize.Small)
        })
    }
}
