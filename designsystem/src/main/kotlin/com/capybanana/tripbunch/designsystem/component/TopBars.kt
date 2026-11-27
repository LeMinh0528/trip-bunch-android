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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** Leading action of a top bar: Back for pushed screens, Close for forms / modal flows. */
enum class TopBarNavigation { Back, Close, None }

/**
 * M3 small top app bar on the header band (DESIGN "Top app bar"): 64dp, Title Large on one line, Body Small
 * subtitle, 48dp icon buttons (leading on-surface, actions on-surface-variant). [subtitleContent] covers cases like
 * "Ngày 2 ▾" or "Đang offline". [containerColor] = transparent only for the auth screens ("bar.clear").
 */
@Composable
fun TripTopBar(
    title: String,
    onNavigate: () -> Unit,
    modifier: Modifier = Modifier,
    navigation: TopBarNavigation = TopBarNavigation.Back,
    subtitle: String? = null,
    subtitleContent: (@Composable () -> Unit)? = null,
    containerColor: Color = TripTheme.colors.headerBand,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier.background(containerColor).windowInsetsPadding(WindowInsets.statusBars)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = TripTheme.sizes.topAppBar)
                .padding(horizontal = TripTheme.spacing.xs, vertical = TripTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (navigation) {
                TopBarNavigation.Back -> TopBarIconButton(TripIcons.Back, stringResource(R.string.action_back), onNavigate, tint = TripTheme.colors.onSurface)
                TopBarNavigation.Close -> TopBarIconButton(TripIcons.Close, stringResource(R.string.action_close), onNavigate, tint = TripTheme.colors.onSurface)
                TopBarNavigation.None -> Spacer(Modifier.width(TripTheme.spacing.md))
            }
            Column(Modifier.weight(1f).padding(horizontal = TripTheme.spacing.xs)) {
                Text(
                    text = title,
                    style = TripTheme.typography.titleLarge,
                    color = TripTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                when {
                    subtitleContent != null -> subtitleContent()
                    subtitle != null -> Text(
                        subtitle,
                        style = TripTheme.typography.bodySmall,
                        color = TripTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            CompositionLocalProvider(LocalContentColor provides TripTheme.colors.onSurfaceVariant) {
                Row(verticalAlignment = Alignment.CenterVertically, content = actions)
            }
        }
    }
}

/** 48dp touch target, 24dp glyph. [tint] defaults to the local content colour (top bar: on-surface-variant for actions). */
@Composable
fun TopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LocalContentColor.current,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = tint,
            disabledContentColor = tint.copy(alpha = TripTheme.stateLayer.disabledContent),
        ),
    ) {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(TripTheme.sizes.icon))
    }
}

@TripPreviews
@Composable
private fun TopBarPreview() = TripPreview {
    Column {
        TripTopBar(title = "Thêm khoản chi", onNavigate = {}, navigation = TopBarNavigation.Close)
        TripTopBar(title = "Muốn đi", subtitle = "5 mục", onNavigate = {}, actions = {
            TripButton("Chọn", {}, style = TripButtonStyle.Text, size = TripButtonSize.Small)
        })
        ContentTray { Text("Nội dung", Modifier.padding(TripTheme.spacing.lg)) }
    }
}
