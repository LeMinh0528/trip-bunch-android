package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Makes a small pill tappable while keeping a 48dp touch target. */
internal fun Modifier.clickableTag(onClick: () -> Unit): Modifier =
    heightIn(min = 32.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick)

/** Widens the element by [amount] on both sides, past its parent's padding (CSS `margin: 0 -16px`). */
fun Modifier.bleed(amount: Dp): Modifier = layout { measurable, constraints ->
    val extra = amount.roundToPx() * 2
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = (constraints.minWidth + extra).coerceAtMost(constraints.maxWidth + extra),
            maxWidth = constraints.maxWidth + extra,
        ),
    )
    layout(placeable.width - extra, placeable.height) { placeable.place(-extra / 2, 0) }
}
