package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.containerColor

/** 24 / 34 / 56dp (DESIGN "Avatar"). TODO(design): component metrics are not in tokens.json yet. */
enum class AvatarSize(val size: Dp) { Small(24.dp), Medium(34.dp), Large(56.dp) }

/**
 * Letter avatar (FR-USER-16): 1–2 initials, background from the 8 base trip colours hashed by [colorKey]
 * (use the member id), dashed ring for placeholders. Decorative: the name is always next to it.
 */
@Composable
fun MemberAvatar(
    name: String,
    colorKey: String,
    modifier: Modifier = Modifier,
    size: AvatarSize = AvatarSize.Medium,
    isPlaceholder: Boolean = false,
) {
    val outline = TripTheme.colors.onSurfaceMuted
    val dashed = if (isPlaceholder) {
        Modifier.drawBehind {
            drawCircle(
                color = outline,
                style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))),
            )
        }
    } else {
        Modifier
    }
    Box(
        modifier
            .size(size.size)
            .clip(CircleShape)
            .background(avatarColor(colorKey).containerColor())
            .then(dashed)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials(name),
            style = when (size) {
                AvatarSize.Small -> TripTheme.typography.micro
                AvatarSize.Medium -> TripTheme.typography.label
                AvatarSize.Large -> TripTheme.typography.title
            },
            color = TripTheme.colors.onSurface,
        )
    }
}

/** Up to [max] overlapping avatars with a 2dp surface ring (wishlist voters). */
@Composable
fun AvatarStack(people: List<Pair<String, String>>, modifier: Modifier = Modifier, max: Int = 3) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
        people.take(max).forEach { (key, name) ->
            MemberAvatar(
                name = name,
                colorKey = key,
                size = AvatarSize.Small,
                modifier = Modifier.border(2.dp, TripTheme.colors.surface, CircleShape),
            )
        }
    }
}

private val AVATAR_COLORS = listOf(
    TripColor.RED, TripColor.ORANGE, TripColor.YELLOW, TripColor.GREEN,
    TripColor.TEAL, TripColor.BLUE, TripColor.PURPLE, TripColor.PINK,
)

private fun avatarColor(key: String): TripColor = AVATAR_COLORS[Math.floorMod(key.hashCode(), AVATAR_COLORS.size)]

internal fun initials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        words.isEmpty() -> ""
        words.size == 1 -> words[0].take(1).uppercase()
        else -> (words.first().take(1) + words.last().take(1)).uppercase()
    }
}

@TripPreviews
@Composable
private fun AvatarPreview() = TripPreview {
    Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        MemberAvatar("Minh", "dl-minh")
        MemberAvatar("Thảo Nguyễn", "jr-1", size = AvatarSize.Large)
        MemberAvatar("Phúc", "dl-phuc", isPlaceholder = true)
        AvatarStack(listOf("a" to "Lan", "b" to "Minh", "c" to "Phúc"))
    }
}
