package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Wireframe `.wheel`: [Wheel] columns (and ":" / unit labels) side by side over one rounded band
 * (surface container highest) behind the middle row, which holds the selected values.
 */
@Composable
fun WheelRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Box(modifier.fillMaxWidth().padding(top = 4.dp, bottom = TripTheme.spacing.sm), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(BAND).clip(RoundedCornerShape(BAND_RADIUS)).background(TripTheme.colors.surfaceContainerHighest))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            content = content,
        )
    }
}

/** ":" between two wheels or a unit ("giờ", "phút") after one; same baseline as the selected row. */
@Composable
fun WheelLabel(text: String, unit: Boolean = false) {
    Text(
        text,
        style = if (unit) TripTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium) else selectedStyle(),
        color = if (unit) TripTheme.colors.onSurfaceVariant else TripTheme.colors.onSurface,
    )
}

/**
 * One wheel column: [count] options labelled by [label], the middle row is the selection. Scroll or fling (snaps
 * to a row) or tap a row; [onSelect] fires whenever the middle row changes. [cyclic] wraps around (hours, minutes).
 * [selected] is read once, when the wheel opens.
 */
@Composable
fun Wheel(
    count: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    label: (Int) -> String,
    modifier: Modifier = Modifier,
    cyclic: Boolean = false,
    contentDescription: String? = null,
) {
    // ponytail: "cyclic" = a long list started in the middle; 1000 laps is beyond any real scroll.
    val total = if (cyclic) count * CYCLES else count
    val first = if (cyclic) count * (CYCLES / 2) + selected else selected
    val state = rememberLazyListState(first)
    val scope = rememberCoroutineScope()
    val center by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - mid) }?.index ?: first
        }
    }
    val select by rememberUpdatedState(onSelect)
    LaunchedEffect(state) { snapshotFlow { center % count }.collect { select(it) } }
    LazyColumn(
        modifier
            .width(COLUMN)
            .height(ROW * VISIBLE)
            .semantics {
                contentDescription?.let { this.contentDescription = it }
                stateDescription = label(center % count)
            },
        state = state,
        flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Center),
        contentPadding = PaddingValues(vertical = ROW * (VISIBLE / 2)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items(total) { index ->
            val distance = abs(index - center)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(ROW)
                    .clickable { scope.launch { state.animateScrollToItem(index) } },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(index % count),
                    style = when (distance) {
                        0 -> selectedStyle()
                        1 -> TripTheme.typography.bodyLarge.copy(fontSize = 19.sp, fontFeatureSettings = "tnum")
                        else -> TripTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum")
                    },
                    color = when (distance) {
                        0 -> TripTheme.colors.onSurface
                        1 -> TripTheme.colors.onSurfaceVariant
                        else -> TripTheme.colors.onSurfaceVariant.copy(alpha = FAR_ALPHA)
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun selectedStyle() = TripTheme.typography.headlineSmall.copy(fontSize = 28.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")

// Wireframe: 40dp rows, 48dp band (14dp corners), 76dp columns, outer rows at 35%.
private val ROW = 44.dp
private val BAND = 48.dp
private val BAND_RADIUS = 14.dp
private val COLUMN = 76.dp
private const val VISIBLE = 5
private const val FAR_ALPHA = 0.35f
private const val CYCLES = 1000

@TripPreviews
@Composable
private fun WheelPreview() = TripPreview {
    WheelRow {
        Wheel(24, 18, {}, { "%02d".format(it) }, cyclic = true)
        WheelLabel(":")
        Wheel(12, 0, {}, { "%02d".format(it * 5) }, cyclic = true)
    }
}
