package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FabPosition
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.tripShadow

/**
 * Content tray (DESIGN "Band And Tray Rule"): content-tray ground with 24dp top corners and an upward soft shadow,
 * sitting on the header band right under the top app bar / tabs. The band colour shows behind the corners.
 * [bottomInset] = the tray reaches the screen bottom: its ground runs under the system navigation bar and the
 * content stops above it. false when something sits under the tray (FooterBar), when a scaffold already pads the
 * content, or on root tabs (they keep [navBarClearance] themselves and scroll under the floating bar).
 * [ground] shows behind the corners: transparent on root screens, whose [rootHeaderBackground] runs under the tray.
 */
@Composable
fun ContentTray(
    modifier: Modifier = Modifier,
    bottomInset: Boolean = true,
    ground: Color = TripTheme.colors.headerBand,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(topStart = TripTheme.radius.tray, topEnd = TripTheme.radius.tray)
    Box(
        modifier
            .fillMaxWidth()
            .background(ground)
            .tripShadow(TripTheme.elevation.tray, shape)
            .clip(shape)
            .background(TripTheme.colors.contentTray)
            .then(if (bottomInset) Modifier.navigationBarsPadding() else Modifier),
        content = content,
    )
}

/**
 * Scaffold of every screen with a top app bar: band behind the bar, content inside a [ContentTray].
 * [content] gets the bottom / side padding only (the tray already starts under the top bar).
 */
@Composable
fun TripScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    containerColor: Color = TripTheme.colors.headerBand,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        floatingActionButtonPosition = floatingActionButtonPosition,
        containerColor = containerColor,
        contentWindowInsets = contentWindowInsets,
    ) { inner ->
        val direction = LocalLayoutDirection.current
        ContentTray(Modifier.padding(top = inner.calculateTopPadding()).fillMaxSize(), bottomInset = false, ground = containerColor) {
            content(
                PaddingValues(
                    start = inner.calculateStartPadding(direction),
                    end = inner.calculateEndPadding(direction),
                    bottom = inner.calculateBottomPadding(),
                ),
            )
        }
    }
}

/**
 * Footer holding a screen's main action (forms, tokens `component.footer`): surface with an outline-variant line on
 * top, 12 top / 16 side padding, bottom = system inset (gesture / 3-button bar) + 8, nothing more; above the keyboard.
 * The only place a screen footer adds the bottom inset: parents must not pad or consume it again. Buttons inside default to [TripButtonSize.Medium] (56dp).
 */
@Composable
fun FooterBar(modifier: Modifier = Modifier, spacing: Dp = TripTheme.spacing.sm, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(TripTheme.colors.surface).navigationBarsPadding().imePadding()) {
        HorizontalDivider(color = TripTheme.colors.outlineVariant)
        Column(
            Modifier.fillMaxWidth().padding(
                start = TripComponents.Footer.paddingHorizontal,
                end = TripComponents.Footer.paddingHorizontal,
                top = TripComponents.Footer.paddingTop,
                bottom = TripTheme.spacing.sm,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) { CompositionLocalProvider(LocalInFooter provides true) { content() } }
    }
}

@TripPreviews
@Composable
private fun ScreenLayoutPreview() = TripPreview {
    TripScaffold(
        topBar = { TripTopBar("Thêm khoản chi", {}, navigation = TopBarNavigation.Close) },
        bottomBar = { FooterBar { TripButton("Lưu", {}, Modifier.fillMaxWidth(), size = TripButtonSize.Medium) } },
    ) { padding ->
        Column(Modifier.padding(padding).padding(TripTheme.spacing.lg)) {
            Panel { Text("Thẻ trên khay") }
        }
    }
}
