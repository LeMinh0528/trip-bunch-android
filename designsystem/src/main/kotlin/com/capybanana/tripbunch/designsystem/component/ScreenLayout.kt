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
import androidx.compose.material3.FabPosition
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Content area under a header (design-01): plain [TripColors.contentTray] (= surface), no rounded corners or shadow,
 * with the header's 1dp outline-variant bottom line drawn on its top edge (over scrolling content).
 * [bottomInset] = the area reaches the screen bottom: its ground runs under the system navigation bar and the
 * content stops above it. false when something sits under it (FooterBar), when a scaffold already pads the
 * content, or on root tabs (they keep [navBarClearance] themselves and scroll under the navigation bar).
 * [topLine] = false under [BrandRootHeader], whose sky fades into the tray instead.
 */
@Composable
fun ContentTray(
    modifier: Modifier = Modifier,
    bottomInset: Boolean = true,
    topLine: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val line = TripTheme.colors.outlineVariant
    Box(
        modifier
            .fillMaxWidth()
            .background(TripTheme.colors.contentTray)
            .drawWithContent {
                drawContent()
                if (topLine) drawRect(line, size = Size(size.width, 1.dp.toPx()))
            }
            .then(if (bottomInset) Modifier.navigationBarsPadding() else Modifier),
        content = content,
    )
}

/**
 * Scaffold of every screen with a top app bar: header band behind the bar, content inside a [ContentTray].
 * [content] gets the bottom / side padding only (the content area already starts under the top bar).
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
    /** false under [BrandRootHeader] (see [ContentTray]). */
    contentTopLine: Boolean = true,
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
        ContentTray(Modifier.padding(top = inner.calculateTopPadding()).fillMaxSize(), bottomInset = false, topLine = contentTopLine) {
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
            Panel { Text("Thẻ") }
        }
    }
}
