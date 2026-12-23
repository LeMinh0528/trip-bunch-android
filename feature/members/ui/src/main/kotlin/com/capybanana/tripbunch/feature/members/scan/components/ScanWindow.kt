package com.capybanana.tripbunch.feature.members.scan.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews

/**
 * Four white corner brackets of the scan frame, white on the camera feed regardless of theme.
 * Also dims the feed outside the frame (drawn past its own bounds), so give it a lower zIndex than the controls.
 */
@Composable
internal fun ScanWindow(modifier: Modifier = Modifier, size: Dp = 240.dp) {
    Canvas(modifier.size(size)) {
        val arm = this.size.width * ARM_RATIO
        val stroke = 4.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        val far = SCRIM_REACH.toPx()
        drawRect(Scrim, Offset(-far, -far), Size(w + 2 * far, far))
        drawRect(Scrim, Offset(-far, h), Size(w + 2 * far, far))
        drawRect(Scrim, Offset(-far, 0f), Size(far, h))
        drawRect(Scrim, Offset(w, 0f), Size(far, h))
        val corners = listOf(
            Offset(0f, 0f) to Offset(1f, 1f),
            Offset(w, 0f) to Offset(-1f, 1f),
            Offset(0f, h) to Offset(1f, -1f),
            Offset(w, h) to Offset(-1f, -1f),
        )
        corners.forEach { (corner, dir) ->
            drawLine(Color.White, corner, corner + Offset(arm * dir.x, 0f), stroke, StrokeCap.Round)
            drawLine(Color.White, corner, corner + Offset(0f, arm * dir.y), stroke, StrokeCap.Round)
        }
    }
}

private const val ARM_RATIO = 0.16f
private val SCRIM_REACH = 2000.dp

/** Feed dimming outside the frame; a camera overlay, independent of the app theme. */
private val Scrim = Color.Black.copy(alpha = 0.55f)

@TripPreviews
@Composable
private fun ScanWindowPreview() = TripPreview { ScanWindow() }
