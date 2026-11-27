package com.capybanana.tripbunch.feature.members.join.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.border
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

internal enum class StepState { DONE, CURRENT, TODO }

internal data class JoinStep(val title: String, val subtitle: String, val state: StepState)

/** The 3 waiting steps: sent ✓ → waiting (amber) → enter trip. */
@Composable
internal fun JoinSteps(steps: List<JoinStep>, modifier: Modifier = Modifier) {
    Panel(modifier) {
        steps.forEachIndexed { i, step -> StepRow(step, last = i == steps.lastIndex) }
    }
}

/**
 * Wireframe `.steps .st`: 28dp dot (done = primary ✓, current = amber, todo = ground with a ring),
 * a 2dp line down to the next dot (primary after a done step), title 14/500, muted line under it, 16dp apart.
 */
@Composable
private fun StepRow(step: JoinStep, last: Boolean) {
    val colors = TripTheme.colors
    val (container, content, icon) = when (step.state) {
        StepState.DONE -> Triple(colors.primary, colors.onPrimary, TripIcons.Check)
        StepState.CURRENT -> Triple(colors.warningContainer, colors.warning, TripIcons.Clock)
        StepState.TODO -> Triple(colors.surface, colors.onSurfaceVariant, TripIcons.LogIn)
    }
    val ring = when (step.state) {
        StepState.DONE -> colors.primary
        StepState.CURRENT -> colors.warning
        StepState.TODO -> colors.outlineVariant
    }
    val line = if (step.state == StepState.DONE) colors.primary else colors.outlineVariant
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(DOT).clip(CircleShape).background(container).border(2.dp, ring, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(14.dp)) }
            if (!last) Box(Modifier.padding(vertical = 2.dp).width(2.dp).weight(1f).background(line))
        }
        Column(Modifier.weight(1f).padding(top = 3.dp, bottom = if (last) 0.dp else TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                step.title,
                style = TripTheme.typography.titleSmall,
                color = when (step.state) {
                    StepState.TODO -> colors.onSurfaceVariant
                    StepState.CURRENT -> colors.warning
                    StepState.DONE -> colors.onSurface
                },
            )
            if (step.subtitle.isNotEmpty()) Text(step.subtitle, style = TripTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

private val DOT = 28.dp

@TripPreviews
@Composable
private fun JoinStepsPreview() = TripPreview {
    JoinSteps(
        listOf(
            JoinStep("Đã gửi yêu cầu · 10:02", "", StepState.DONE),
            JoinStep("Chờ Minh duyệt", "Minh thấy yêu cầu ở tab Thành viên", StepState.CURRENT),
            JoinStep("Vào trip", "Mở lại link hoặc quay lại app", StepState.TODO),
        ),
    )
}
