package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * Short, fit-content M3 sheet (surface container low, 28dp top corners, 32×4 handle) that keeps swipe
 * (CODING_RULES §7.3). Title 18/600 and subtitle run full width. Not a route; the caller owns the open state.
 * [onClose] switches to the full sheet head (×, title, [trailing], line) and a fixed [footer] ([SheetFooter]), as the
 * wheel pickers of SCR-007 use.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    onClose: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (onClose != null && title != null) {
        HeadedBottomSheet(onDismiss, modifier, title, subtitle, onClose, trailing, footer, content)
        return
    }
    val colors = TripTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = TripTheme.radius.xl, topEnd = TripTheme.radius.xl),
        containerColor = colors.surfaceContainerLow,
        scrimColor = colors.scrimOverlay,
        tonalElevation = 0.dp,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.onSurfaceVariant.copy(alpha = TripComponents.Sheet.handleAlpha)) },
    ) {
        FlatCards {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clearFocusOnTap()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = TripTheme.spacing.lg)
                    // Footer rule (tokens `component.footer`): system inset (applied by ModalBottomSheet) + 8, nothing more.
                    .padding(bottom = TripTheme.spacing.sm)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
            ) {
                title?.let {
                    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
                        Text(it, style = TripTheme.typography.titleSheet, color = colors.onSurface, modifier = Modifier.semantics { heading() })
                        subtitle?.let { s -> Text(s, style = TripTheme.typography.bodySmall, color = colors.onSurfaceVariant) } // `.m`
                    }
                }
                content()
            }
        }
    }
}

/**
 * Full-height sheet with the TripBunch sheet head: 48dp close, Title Sheet (one line), optional [trailing]
 * (e.g. a bold total on the right), outline-variant line under it. No handle and no swipe (16dp top padding), so
 * typed data is never lost by accident; partial [TripBottomSheet]s keep the handle and swipe.
 * [scrollable] = false when the content brings its own LazyColumn. [footer] = [SheetFooter] with the confirm button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenSheet(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    scrollable: Boolean = true,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    /** Floats over the bottom of the sheet (a sheet is its own window, the screen's host is hidden behind it). */
    snackbar: SnackbarHostState? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = TripTheme.colors
    ModalBottomSheet(
        onDismissRequest = onClose,
        // Wireframe `.sheet.full`: just below the status bar.
        modifier = modifier.windowInsetsPadding(WindowInsets.statusBars).padding(top = TripTheme.spacing.sm),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetGesturesEnabled = false,
        shape = RoundedCornerShape(topStart = TripTheme.radius.xl, topEnd = TripTheme.radius.xl),
        containerColor = colors.surfaceContainerLow,
        scrimColor = colors.scrimOverlay,
        tonalElevation = 0.dp,
        // Full-screen sheets have no handle and no swipe on either platform (DESIGN "Khác biệt nền tảng"):
        // close with ×, Cancel or Back only.
        dragHandle = null,
    ) {
        FlatCards {
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().clearFocusOnTap().padding(top = TripComponents.Sheet.fullSheetTop)) {
                    SheetHead(title, subtitle, onClose, trailing)
                    Column(
                        Modifier
                            .weight(1f)
                            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                            .padding(horizontal = TripTheme.spacing.lg)
                            .padding(top = TripTheme.spacing.md, bottom = if (footer == null) TripComponents.Sheet.paddingBottom else TripTheme.spacing.md)
                            .then(if (footer == null) Modifier.navigationBarsPadding() else Modifier),
                        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
                        content = content,
                    )
                    footer?.invoke()
                }
                snackbar?.let { TripSnackbarHost(it, Modifier.align(Alignment.BottomCenter).navigationBarsPadding()) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HeadedBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier,
    title: String,
    subtitle: String?,
    onClose: () -> Unit,
    trailing: (@Composable RowScope.() -> Unit)?,
    footer: (@Composable () -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = TripTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = TripTheme.radius.xl, topEnd = TripTheme.radius.xl),
        containerColor = colors.surfaceContainerLow,
        scrimColor = colors.scrimOverlay,
        tonalElevation = 0.dp,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.onSurfaceVariant.copy(alpha = TripComponents.Sheet.handleAlpha)) },
    ) {
        FlatCards {
            Column(Modifier.fillMaxWidth()) {
                SheetHead(title, subtitle, onClose, trailing)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TripTheme.spacing.lg, vertical = TripTheme.spacing.md)
                        .then(if (footer == null) Modifier.navigationBarsPadding() else Modifier),
                    verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
                    content = content,
                )
                footer?.invoke()
            }
        }
    }
}

@Composable
private fun SheetHead(title: String, subtitle: String?, onClose: () -> Unit, trailing: (@Composable RowScope.() -> Unit)?) {
    Column {
        Row(
            // Wireframe `.sheethead`: 8 left, 16 right, 14 under the 48dp close button, then the line.
            Modifier.fillMaxWidth().padding(start = TripTheme.spacing.sm, end = TripTheme.spacing.lg, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        ) {
            TopBarIconButton(TripIcons.Close, stringResource(R.string.action_close), onClose, tint = TripTheme.colors.onSurface)
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = TripTheme.typography.titleSheet,
                    color = TripTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                subtitle?.let { Text(it, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant, maxLines = 1) }
            }
            trailing?.let { Row(horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically, content = it) }
        }
        HorizontalDivider(color = TripTheme.colors.outlineVariant)
    }
}

/** Sheet foot: surface container low, line on top, holds the confirm button (min 112dp wide) on the right; 12 top, inset + 8 bottom. */
@Composable
fun SheetFooter(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(TripTheme.colors.surfaceContainerLow).navigationBarsPadding()) {
        HorizontalDivider(color = TripTheme.colors.outlineVariant)
        Row(
            Modifier.fillMaxWidth().padding(start = TripTheme.spacing.lg, end = TripTheme.spacing.lg, top = TripComponents.Footer.paddingTop, bottom = TripTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md, Alignment.End),
            content = content,
        )
    }
}

/** Bold total shown at the right of a sheet head ("Khoản dự kiến · 3.200.000đ"). */
@Composable
fun SheetHeadTotal(text: String, label: String? = null) {
    // Wireframe `.sh-sum`: optional muted "Tổng" over the bold total, right-aligned.
    Column(horizontalAlignment = Alignment.End) {
        label?.let { Text(it, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant) }
        Text(text, style = TripTheme.typography.amountSmall, color = TripTheme.colors.onSurface, maxLines = 1)
    }
}


@TripPreviews
@Composable
private fun SheetFooterPreview() = TripPreview {
    SheetFooter { TripButton("Xong", {}) }
}
