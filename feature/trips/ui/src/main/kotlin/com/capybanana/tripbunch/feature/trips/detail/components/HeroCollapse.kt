package com.capybanana.tripbunch.feature.trips.detail.components

import androidx.compose.animation.core.animate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import kotlin.math.roundToInt

/**
 * SCR-028 collapsing header (wireframe 04 "Cuộn: thanh trên thu gọn"): scrolling a tab up first slides the hero away under
 * the actions row (the tabs stay pinned below it), then the tab scrolls; pulling down re-opens it only once the tab is back
 * at its top. Released part-way, it settles to the nearer end. Shared by the three tabs, so switching tabs keeps it as is.
 */
@Stable
internal class HeroCollapse(offset: Float = 0f) {
    /** Hero height in px: the scroll distance that fully collapses the header (measured by [heroCollapse]). */
    var range by mutableFloatStateOf(0f)
        private set

    /** 0 = open, [range] = collapsed. */
    var offset by mutableFloatStateOf(offset)
        private set

    /** 0 open → 1 collapsed. */
    val fraction: Float get() = if (range == 0f) 0f else (offset / range).coerceIn(0f, 1f)

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y >= 0f) return Offset.Zero
            return Offset(0f, -consume(-available.y))
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (available.y <= 0f) return Offset.Zero
            return Offset(0f, -consume(-available.y))
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            settle()
            return Velocity.Zero
        }
    }

    /** Moves the header by [delta] px (positive = collapse); returns the part used. */
    private fun consume(delta: Float): Float {
        val old = offset.coerceAtMost(range)
        offset = (old + delta).coerceIn(0f, range)
        return offset - old
    }

    suspend fun settle() {
        val from = offset.coerceAtMost(range)
        if (from <= 0f || from >= range) return
        animate(from, if (from < range / 2) 0f else range) { v, _ -> offset = v }
    }

    /** Tap on the selected tab: open the header again (the tab scrolls itself to the top). */
    suspend fun expand() {
        if (offset > 0f) animate(offset.coerceAtMost(range), 0f) { v, _ -> offset = v }
    }

    internal fun measured(height: Float) {
        range = height
    }

    companion object {
        val Saver = Saver<HeroCollapse, Float>({ it.offset }, { HeroCollapse(it) })
    }
}

@Composable
internal fun rememberHeroCollapse(): HeroCollapse = rememberSaveable(saver = HeroCollapse.Saver) { HeroCollapse() }

/** The hero shrinks from the top by the collapse offset: its content slides up under the actions row, clipped. */
internal fun Modifier.heroCollapse(state: HeroCollapse): Modifier = clipToBounds().layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    if (state.range != placeable.height.toFloat()) state.measured(placeable.height.toFloat())
    val shift = state.offset.coerceIn(0f, placeable.height.toFloat()).roundToInt()
    layout(placeable.width, placeable.height - shift) { placeable.place(0, -shift) }
}
