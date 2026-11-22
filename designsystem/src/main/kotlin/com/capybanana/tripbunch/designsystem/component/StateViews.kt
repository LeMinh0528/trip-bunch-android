package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.color

/** Button of an empty / error state. */
data class StateAction(val text: String, val onClick: () -> Unit, val icon: ImageVector? = null)

/** Small coloured glyph orbiting the illustration ("sat" in the wireframe). */
data class Satellite(val icon: ImageVector, val color: TripColor)

/** Illustration built from icons, no bitmaps: teal-mist disc, centre tile, up to two satellites. Decorative. */
@Composable
fun StateIllustration(icon: ImageVector, modifier: Modifier = Modifier, satellites: List<Satellite> = emptyList()) {
    Box(modifier.size(ILLUSTRATION).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(ILLUSTRATION).clip(CircleShape).background(TripTheme.colors.primaryContainer))
        Box(
            Modifier.size(TILE).clip(RoundedCornerShape(TripTheme.radius.lg)).background(TripTheme.colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = TripTheme.colors.primary, modifier = Modifier.size(32.dp))
        }
        satellites.take(2).forEachIndexed { index, satellite ->
            val offset = if (index == 0) SatelliteOffset(-38.dp, -30.dp) else SatelliteOffset(38.dp, 30.dp)
            Box(
                Modifier
                    .offset(offset.x, offset.y)
                    .size(SATELLITE)
                    .clip(CircleShape)
                    .background(TripTheme.colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(satellite.icon, contentDescription = null, tint = satellite.color.color(), modifier = Modifier.size(16.dp))
            }
        }
    }
}

private data class SatelliteOffset(val x: Dp, val y: Dp)

/** Empty state: illustration, title, body, up to two actions (primary + ghost). */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    satellites: List<Satellite> = emptyList(),
    primaryAction: StateAction? = null,
    secondaryAction: StateAction? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = TripTheme.spacing.xl, vertical = TripTheme.spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        StateIllustration(icon, satellites = satellites)
        Text(
            title,
            style = TripTheme.typography.title,
            color = TripTheme.colors.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        body?.let { Text(it, style = TripTheme.typography.body, color = TripTheme.colors.onSurfaceMuted, textAlign = TextAlign.Center) }
        primaryAction?.let {
            TripButton(it.text, it.onClick, icon = it.icon, modifier = Modifier.fillMaxWidth().padding(top = TripTheme.spacing.sm))
        }
        secondaryAction?.let { TripButton(it.text, it.onClick, icon = it.icon, style = TripButtonStyle.Ghost, modifier = Modifier.fillMaxWidth()) }
    }
}

/** E7 full-screen error: nothing to show. [onRetry] null when retrying cannot help (deleted, no access). */
@Composable
fun ErrorState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = TripIcons.CloudOff,
    onRetry: (() -> Unit)? = null,
    secondaryAction: StateAction? = null,
) {
    EmptyState(
        icon = icon,
        title = title,
        body = body,
        modifier = modifier,
        primaryAction = onRetry?.let { StateAction(stringResource(R.string.action_retry), it, TripIcons.Retry) },
        secondaryAction = secondaryAction,
    )
}

/** First-load spinner, centred in the available space. */
@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(TripTheme.spacing.xl), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = TripTheme.colors.primary)
    }
}

/** Grey placeholder bar while a value is loading (wireframe ".ph"). */
@Composable
fun SkeletonBlock(width: Dp, height: Dp = 12.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(TripTheme.radius.sm))
            .background(TripTheme.colors.outline)
            .clearAndSetSemantics { },
    )
}

private val ILLUSTRATION = 120.dp
private val TILE = 64.dp
private val SATELLITE = 32.dp


@TripPreviews
@Composable
private fun StateViewsPreview() = TripPreview {
    Column {
        EmptyState(
            icon = TripIcons.PlaneTakeoff,
            title = "Chưa có chuyến đi nào",
            body = "Tạo chuyến đi đầu tiên rồi mời bạn bè tham gia bằng link hoặc mã QR",
            satellites = listOf(Satellite(TripIcons.MapPin, TripColor.ORANGE), Satellite(TripIcons.Users, TripColor.BLUE)),
            primaryAction = StateAction("Tạo trip", {}, TripIcons.Plus),
            secondaryAction = StateAction("Tham gia bằng mã QR", {}, TripIcons.ScanQr),
        )
        ErrorState("Không tải được trip", "Trip này chưa có trên máy và đang không có mạng.", onRetry = {})
        SkeletonBlock(width = 120.dp)
    }
}
