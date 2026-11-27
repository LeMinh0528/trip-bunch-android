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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.personHue
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/** 24 / 40 / 56dp (DESIGN "Avatar"), 32dp compact rows (pending requests), 88dp profile hero (tokens `component.avatar`). */
enum class AvatarSize(val size: Dp) {
    Small(TripComponents.Avatar.small), Compact(TripComponents.Avatar.stack), Medium(TripComponents.Avatar.medium), Large(TripComponents.Avatar.large), Hero(TripComponents.Avatar.hero)
}

/**
 * Letter avatar (FR-USER-16): 1–2 initials (500) on the person's identity hue, fixed by [colorKey] (use the member
 * id); dashed ring for placeholders. Decorative: the name is always next to it.
 */
@Composable
fun MemberAvatar(
    name: String,
    colorKey: String,
    modifier: Modifier = Modifier,
    size: AvatarSize = AvatarSize.Medium,
    isPlaceholder: Boolean = false,
) {
    LetterAvatar(name, colorKey, size.size, modifier, isPlaceholder)
}

@Composable
private fun LetterAvatar(name: String, colorKey: String, size: Dp, modifier: Modifier = Modifier, isPlaceholder: Boolean = false) {
    val hue = personHue(colorKey)
    val outline = TripTheme.colors.onSurfaceVariant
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
            .size(size)
            .clip(CircleShape)
            .background(hue.container)
            .then(dashed)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        // Under 32dp (stacks, chips) two letters crowd the circle: first letter only, as in the wireframe.
        Text(text = initialsOf(name).let { if (size < 32.dp) it.take(1) else it }, style = avatarText(size), color = hue.content, maxLines = 1)
    }
}

/**
 * Overlapping avatars (each lifted by a 2dp ring of [ringColor], the surface it sits on) ending with a primary
 * "+n" disc when [total] (defaults to the list size; trip cards pass `member_count` with a 3-item preview) is more
 * than [max]. Keys in [placeholders] get the dashed ring. Trip cards use 22dp, wishlist / members 32dp.
 * [contentDescription] = one read-out for the whole group ("4 thành viên"); null = decorative.
 */
@Composable
fun AvatarStack(
    people: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    max: Int = 3,
    size: Dp = TripComponents.Avatar.stack,
    ringColor: Color = TripTheme.colors.surfaceContainerLowest,
    total: Int = people.size,
    placeholders: Set<String> = emptySet(),
    contentDescription: String? = null,
) {
    val overlap = if (size < TripComponents.Avatar.stack) TripComponents.Avatar.overlapSmall else TripComponents.Avatar.overlap
    val hidden = total - minOf(max, people.size)
    Row(
        modifier.clearAndSetSemantics { contentDescription?.let { this.contentDescription = it } },
        horizontalArrangement = Arrangement.spacedBy(-overlap),
    ) {
        people.take(max).forEach { (key, name) ->
            LetterAvatar(name, key, size, Modifier.border(TripComponents.Avatar.ring, ringColor, CircleShape), isPlaceholder = key in placeholders)
        }
        if (hidden > 0) {
            Box(
                Modifier.size(size).border(TripComponents.Avatar.ring, ringColor, CircleShape).clip(CircleShape).background(TripTheme.colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.ds_avatar_more, hidden),
                    style = avatarText(size).copy(fontWeight = FontWeight.SemiBold),
                    color = TripTheme.colors.onPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun avatarText(size: Dp) = when {
    size <= AvatarSize.Small.size -> TripTheme.typography.labelSmall
    size < AvatarSize.Medium.size -> TripTheme.typography.labelMedium
    size < AvatarSize.Large.size -> TripTheme.typography.titleMedium
    size < AvatarSize.Hero.size -> TripTheme.typography.titleLarge
    else -> TripTheme.typography.displaySmall
}


/** 1–2 initials of a display name (used by avatars and the Settings profile card). */
fun initialsOf(name: String): String {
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
        AvatarStack(listOf("a" to "Lan", "b" to "Minh", "c" to "Phúc", "d" to "Huy"))
    }
}
