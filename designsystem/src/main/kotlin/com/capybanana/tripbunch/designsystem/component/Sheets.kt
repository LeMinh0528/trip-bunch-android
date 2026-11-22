package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Short, fit-content sheet: keeps the grab handle and swipe (CODING_RULES §7.3). Not a route; the caller
 * owns the open state. Content scrolls when taller than the screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = TripTheme.radius.sheet, topEnd = TripTheme.radius.sheet),
        containerColor = TripTheme.colors.surface,
        scrimColor = TripTheme.colors.scrim,
        dragHandle = { BottomSheetDefaults.DragHandle(color = TripTheme.colors.outline) },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TripTheme.spacing.lg)
                .padding(bottom = TripTheme.spacing.xl)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
        ) {
            title?.let {
                Column {
                    Text(it, style = TripTheme.typography.title, color = TripTheme.colors.onSurface, modifier = Modifier.semantics { heading() })
                    subtitle?.let { s -> Text(s, style = TripTheme.typography.body, color = TripTheme.colors.onSurfaceMuted) }
                }
            }
            content()
        }
    }
}

/**
 * Full-height sheet with an X and a title. Forms set [swipeToDismiss] = false (no drag handle, no swipe) so
 * typed data is never lost by accident; pickers keep swipe (CODING_RULES §7.3).
 * [scrollable] = false when the content brings its own LazyColumn.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenSheet(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    swipeToDismiss: Boolean = true,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        modifier = modifier.windowInsetsPadding(WindowInsets.statusBars),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetGesturesEnabled = swipeToDismiss,
        shape = RoundedCornerShape(topStart = TripTheme.radius.sheet, topEnd = TripTheme.radius.sheet),
        containerColor = TripTheme.colors.surface,
        scrimColor = TripTheme.colors.scrim,
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(TripTheme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
            ) {
                TopBarIconButton(TripIcons.Close, stringResource(R.string.action_close), onClose)
                Column(Modifier.weight(1f)) {
                    Text(title, style = TripTheme.typography.title, color = TripTheme.colors.onSurface, modifier = Modifier.semantics { heading() })
                    subtitle?.let { Text(it, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted) }
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .padding(horizontal = TripTheme.spacing.lg)
                    .padding(bottom = TripTheme.spacing.xl)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
                content = content,
            )
        }
    }
}
