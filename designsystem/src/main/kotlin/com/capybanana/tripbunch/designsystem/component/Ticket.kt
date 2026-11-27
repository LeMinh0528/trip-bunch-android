package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/** One half of the ticket stub: bold figure + short label ("12 ngày đi", "5 điểm đến"). */
data class TicketStat(val value: String, val label: String)

/**
 * "Chuyến đã đi" boarding-pass ticket (DESIGN signature, SCR-026): 20dp corners, soft 118° gradient (primary
 * container → secondary container → success tint), a 48dp primary plane disc, the trip count as Display Small,
 * [label] on one line, optional [badge] (favourite count) top-right; a dashed perforation with two tray-coloured
 * notches, then the 2-stat stub.
 */
@Composable
fun TripTicket(count: String, label: String, stats: List<TicketStat>, modifier: Modifier = Modifier, badge: (@Composable () -> Unit)? = null) {
    val colors = TripTheme.colors
    val shape = RoundedCornerShape(TripTheme.radius.ticket)
    val ink = colors.onSecondaryContainer
    val gradient = Brush.linearGradient(
        0f to colors.primaryContainer.copy(alpha = TripComponents.Ticket.startMix).compositeOver(colors.secondaryContainer),
        TripComponents.Ticket.mid to colors.secondaryContainer,
        1f to colors.successContainer.copy(alpha = TripComponents.Ticket.endMix).compositeOver(colors.secondaryContainer),
        start = Offset.Zero,
        end = Offset.Infinite,
    )
    Column(modifier.fillMaxWidth().cardSurface(shape = shape).background(gradient).semantics(mergeDescendants = true) { }) {
        Box(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(start = TripTheme.spacing.lg, end = TripTheme.spacing.lg, top = TripTheme.spacing.lg, bottom = TripComponents.Ticket.mainBottom),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TripComponents.Ticket.mainGap),
            ) {
                Box(Modifier.size(TripComponents.Ticket.disc).clip(CircleShape).background(colors.primary), contentAlignment = Alignment.Center) {
                    Icon(TripIcons.Plane, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(TripComponents.Ticket.discIcon))
                }
                Column(Modifier.weight(1f)) {
                    Text(count, style = TripTheme.typography.displaySmall.copy(lineHeight = TripComponents.Ticket.countLine), color = colors.onSurface)
                    Text(label, style = TripTheme.typography.bodyMedium, color = ink, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
            badge?.let { Box(Modifier.align(Alignment.TopEnd).padding(TripTheme.spacing.lg)) { it() } }
        }
        Perforation()
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(start = TripTheme.spacing.lg, end = TripTheme.spacing.lg, top = TripTheme.spacing.md, bottom = TripComponents.Ticket.stubBottom),
        ) {
            stats.take(2).forEachIndexed { index, stat ->
                if (index > 0) {
                    Box(Modifier.padding(horizontal = TripComponents.Ticket.stubGap).width(1.dp).fillMaxHeight().background(ink.copy(alpha = TripComponents.Ticket.dividerAlpha)))
                }
                Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(TripComponents.Ticket.statGap)) {
                    Text(stat.value, style = TripTheme.typography.titleLarge.copy(fontWeight = TripTheme.typography.displaySmall.fontWeight, fontFeatureSettings = "tnum"), color = colors.onSurface)
                    Text(stat.label, style = TripTheme.typography.bodySmall.copy(fontSize = TripComponents.Ticket.statLabel), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Dashed tear line (on-secondary-container 35%, 10dp rhythm) with two 22dp notches in the tray colour. */
@Composable
private fun Perforation() {
    val colors = TripTheme.colors
    val line = colors.onSecondaryContainer.copy(alpha = TripComponents.Ticket.perforationAlpha)
    val notch = colors.contentTray
    Canvas(Modifier.fillMaxWidth().height(TripComponents.Ticket.notch)) {
        val y = size.height / 2
        drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())))
        drawCircle(notch, radius = size.height / 2, center = Offset(0f, y))
        drawCircle(notch, radius = size.height / 2, center = Offset(size.width, y))
    }
}


@TripPreviews
@Composable
private fun TicketPreview() = TripPreview {
    TripTicket("12", "chuyến đã đi", listOf(TicketStat("48", "ngày đi"), TicketStat("9", "điểm đến")), Modifier.padding(TripTheme.spacing.lg))
}
