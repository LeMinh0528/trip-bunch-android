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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
        steps.forEach { step -> StepRow(step) }
    }
}

@Composable
private fun StepRow(step: JoinStep) {
    val colors = TripTheme.colors
    val (container, content, icon) = when (step.state) {
        StepState.DONE -> Triple(colors.positive, colors.onPrimary, TripIcons.Check)
        StepState.CURRENT -> Triple(colors.warningContainer, colors.onWarningContainer, TripIcons.Clock)
        StepState.TODO -> Triple(colors.outline, colors.onSurfaceMuted, TripIcons.LogIn)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.Top) {
        Dot(icon, container, content)
        Column(Modifier.weight(1f).padding(bottom = TripTheme.spacing.sm)) {
            Text(
                step.title,
                style = TripTheme.typography.bodyStrong,
                color = if (step.state == StepState.TODO) colors.onSurfaceMuted else colors.onSurface,
            )
            Text(step.subtitle, style = TripTheme.typography.caption, color = colors.onSurfaceMuted)
        }
    }
}

@Composable
private fun Dot(icon: ImageVector, container: Color, content: Color) {
    Box(Modifier.size(DOT).clip(CircleShape).background(container), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(14.dp))
    }
}

private val DOT = 24.dp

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
