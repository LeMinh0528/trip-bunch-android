package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Signature balance card (design-01 "Thẻ số dư"): solid [TripColors.balanceOwed] (owed / even) or
 * [TripColors.balanceDebt] (owing) with the white guilloche security pattern, all text white. A 32dp white-16%
 * direction tile + [label] + solid "go" disc to the breakdown, then the signed balance as the largest figure
 * (36 bold tabular), and [hint] under a white 22% line. [leading] (member avatar, SCR-014) puts the figure next to
 * the avatar at 30/38.
 */
@Composable
fun BalanceCard(
    label: String,
    balance: Money,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    hint: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = TripTheme.colors
    val card = TripComponents.BalanceCard
    val ground = if (balance.isNegative) colors.balanceDebt else colors.balanceOwed
    val muted = Color.White.copy(alpha = TripComponents.BalanceCard.mutedAlpha)
    val figure = TripTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum")
    Column(
        modifier
            .fillMaxWidth()
            .cardSurface(shape = RoundedCornerShape(TripTheme.radius.card), color = ground, outline = false, onClick = onClick)
            .guilloche()
            .padding(TripTheme.spacing.lg)
            .semantics(mergeDescendants = true) { },
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        if (leading != null) {
            // SCR-014 (wireframe): avatar, then the label as a muted `.m` line over the 30/38 figure; no tile row.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
                leading()
                Column(Modifier.weight(1f)) {
                    Text(label, style = TripTheme.typography.bodySmall, color = muted)
                    FitText(balance.format(signed = true), style = figure.copy(fontSize = card.avatarFigureSize, lineHeight = card.avatarFigureLine), color = Color.White)
                }
                if (onClick != null) GoButton(ground)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(card.topGap)) {
                if (!balance.isZero) DirectionTile(balance.isPositive)
                Text(label, style = TripTheme.typography.balanceLabel.copy(fontWeight = FontWeight.Medium), color = Color.White, modifier = Modifier.weight(1f))
                if (onClick != null) GoButton(ground)
            }
            FitText(balance.format(signed = true), style = figure.copy(fontSize = card.figureSize, lineHeight = card.figureLine), color = Color.White)
        }
        hint?.let {
            val line = Color.White.copy(alpha = TripComponents.BalanceCard.hintLineAlpha)
            Text(
                it,
                style = TripTheme.typography.bodySmall,
                color = muted,
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind { drawRect(line, size = Size(size.width, 1.dp.toPx())) }
                    .padding(top = HINT_GAP),
            )
        }
    }
}

@Composable
private fun DirectionTile(owed: Boolean) {
    Box(
        Modifier
            .size(TripComponents.BalanceCard.tile)
            .clip(RoundedCornerShape(TripTheme.radius.icon))
            .background(Color.White.copy(alpha = TripComponents.BalanceCard.iconTileAlpha)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (owed) TripIcons.ArrowDownLeft else TripIcons.ArrowUpRight,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(TripComponents.BalanceCard.tileIcon),
        )
    }
}

/** Solid "›" disc: 18% white mixed into the card colour, so it stays readable over the pattern. */
@Composable
private fun GoButton(ground: Color) {
    Box(
        Modifier
            .size(TripComponents.BalanceCard.go)
            .clip(CircleShape)
            .background(lerp(ground, Color.White, TripComponents.BalanceCard.goDiscMix)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(TripIcons.ChevronRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(TripComponents.BalanceCard.tileIcon))
    }
}

/**
 * White guilloche security pattern (wireframe.css `--guilloche`, tokens `balanceCard.guilloche`): a 360×150 frame
 * scaled to cover the card, anchored right (SVG xMaxYMid slice): 9 pairs of counter-phase sine waves, a rosette of
 * 12 ellipses 30×11 every 15° around (322,70) with a r6 circle, a 1-2 dotted line at y 146. Stroke widths are in
 * frame units, so they scale with it like the SVG.
 */
private fun Modifier.guilloche(): Modifier = drawWithCache {
    val card = TripComponents.BalanceCard
    val scale = maxOf(size.width / FRAME_W, size.height / FRAME_H)
    val dx = size.width - FRAME_W * scale
    val dy = (size.height - FRAME_H * scale) / 2
    val stroke = Stroke(card.guillocheStroke)
    val dotted = PathEffect.dashPathEffect(floatArrayOf(1f, 2f))
    val weak = Color.White.copy(alpha = card.guillocheAlpha)
    val strong = Color.White.copy(alpha = card.guillocheAlphaStrong)
    val rosette = Color.White.copy(alpha = card.guillocheRosetteAlpha)
    val dots = Color.White.copy(alpha = TripComponents.BalanceCard.guillocheDotAlpha)
    val waves = WAVES.map { (y, step, amp) -> wave(y, step, amp) to wave(y, step, -amp) }
    onDrawBehind {
        withTransform({ translate(dx, dy); scale(scale, scale, Offset.Zero) }) {
            waves.forEach { (a, b) ->
                drawPath(a, weak, style = stroke)
                drawPath(b, strong, style = stroke)
            }
            repeat(ROSETTE_PETALS) { i ->
                rotate(i * ROSETTE_STEP, ROSETTE_CENTER) {
                    drawOval(rosette, ROSETTE_CENTER - Offset(ROSETTE_RX, ROSETTE_RY), Size(ROSETTE_RX * 2, ROSETTE_RY * 2), style = stroke)
                }
            }
            drawCircle(rosette, ROSETTE_CORE, ROSETTE_CENTER, style = stroke)
            drawLine(dots, Offset(0f, DOT_Y), Offset(FRAME_W, DOT_Y), card.guillocheStroke, pathEffect = dotted)
        }
    }
}

/** SVG `M-40 y q(step/2) amp step 0 t step 0 …` across the frame: quadratic arcs alternating up / down. */
private fun wave(y: Float, step: Float, amp: Float) = Path().apply {
    moveTo(WAVE_START, y)
    var x = WAVE_START
    var a = amp
    while (x < FRAME_W) {
        quadraticTo(x + step / 2, y + a, x + step, y)
        x += step
        a = -a
    }
}

// Geometry of the `--guilloche` SVG (frame units): (y, step, control offset) of the weak wave of each pair.
private const val FRAME_W = 360f
private const val FRAME_H = 150f
private const val WAVE_START = -40f
private val WAVES = listOf(
    Triple(14f, 50f, 20f), Triple(30f, 45f, -18f), Triple(42f, 60f, 22f), Triple(58f, 35f, -14f), Triple(72f, 55f, 26f),
    Triple(88f, 45f, -20f), Triple(100f, 70f, 24f), Triple(116f, 40f, -16f), Triple(128f, 60f, 18f),
)
private val ROSETTE_CENTER = Offset(322f, 70f)
private const val ROSETTE_RX = 30f
private const val ROSETTE_RY = 11f
private const val ROSETTE_CORE = 6f
private const val ROSETTE_PETALS = 12
private const val ROSETTE_STEP = 15f
private const val DOT_Y = 146f
private val HINT_GAP = 10.dp

@TripPreviews
@Composable
private fun BalanceCardPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        BalanceCard("Bạn đang được nợ", Money(350_000, CurrencyCode.VND), onClick = {}, hint = "Xem từng khoản tạo nên số dư")
        BalanceCard("Bạn đang nợ", Money(-1_250_000_000, CurrencyCode.VND), onClick = {})
        BalanceCard("Lan đang được nợ", Money(2_500, CurrencyCode.USD), leading = { MemberAvatar("Lan", "lan") })
    }
}
