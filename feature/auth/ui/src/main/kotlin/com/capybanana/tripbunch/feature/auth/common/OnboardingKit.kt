package com.capybanana.tripbunch.feature.auth.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.auth.R as AuthR

// Shared pieces of the onboarding world (SCR-001 welcome + SCR-002), tokens.json `color.onboarding` / `assets.onboarding`.

/** Title 28/32 700 −0.02em (`assets.onboarding.typography.title`). */
internal val onboardingTitle: TextStyle
    @Composable get() = TripTheme.typography.headlineMedium.copy(
        fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.02).em,
    )

/** Body 15/22 (`assets.onboarding.typography.body`), ink at 78%. */
internal val onboardingBody: TextStyle
    @Composable get() = TripTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp)

internal val onboardingBodyColor: Color @Composable get() = TripTheme.colors.onOnboarding.copy(alpha = 0.78f)

/** Copy column padding (`assets.onboarding.spacing.contentX`). */
internal val OnboardingContentX = 24.dp

/** Logo: app mark 26×19 + "TripBunch" 18/700; decorative. White on a photo, ink on the cream background. */
@Composable
internal fun OnboardingLogo(onPhoto: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier.clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painterResource(if (onPhoto) AuthR.drawable.onb_mark_color else AuthR.drawable.onb_mark_duo),
            contentDescription = null,
            modifier = Modifier.size(width = 26.dp, height = 19.dp),
        )
        Text(
            stringResource(R.string.app_name),
            style = TripTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em),
            color = if (onPhoto) Color.White else TripTheme.colors.onOnboarding,
        )
    }
}

/**
 * Pages 2 / 3 and the invite page: image 112% of the screen width (transparent sides spill off-screen, so the
 * artwork sits ~8dp from the edges), pulled up 34 under the logo and 24 trimmed off its transparent bottom.
 */
@Composable
internal fun OnboardingInsetImage(@DrawableRes image: Int, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth().trim(top = 34.dp, bottom = 24.dp), contentAlignment = Alignment.TopCenter) {
        Image(
            painterResource(image),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.requiredWidth(maxWidth * 1.12f),
        )
    }
}

/** Layout overlap without a negative margin: reports [top] + [bottom] less height and draws [top] higher. */
internal fun Modifier.trim(top: Dp = 0.dp, bottom: Dp = 0.dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val t = top.roundToPx()
    layout(placeable.width, (placeable.height - t - bottom.roundToPx()).coerceAtLeast(0)) { placeable.place(0, -t) }
}

/** Page dots: 8dp, the current one 24dp wide in primary; read as "Trang n / total". */
@Composable
internal fun PageDots(page: Int, count: Int, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.onb_page_a11y, (page + 1).toString(), count.toString())
    Row(modifier.semantics(mergeDescendants = true) { contentDescription = label }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { i ->
            Box(
                Modifier.size(width = if (i == page) 24.dp else 8.dp, height = 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (i == page) TripTheme.colors.primary else TripTheme.colors.onOnboarding.copy(alpha = 0.22f)),
            )
        }
    }
}

/** Footer without bar or divider: 16 sides, 12 top, 18 bottom above the navigation bar. */
@Composable
internal fun OnboardingFooter(spacing: Dp = 2.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/** SCR-002 hero bottom edge: wave (SVG 100×100 `M0 0H100V78C80 74 62 80 44 90S12 101 0 99Z`, stretched). */
internal val WaveBottomShape = GenericShape { size, _ ->
    val x = size.width / 100f
    val y = size.height / 100f
    moveTo(0f, 0f)
    lineTo(100 * x, 0f)
    lineTo(100 * x, 78 * y)
    cubicTo(80 * x, 74 * y, 62 * x, 80 * y, 44 * x, 90 * y)
    cubicTo(26 * x, 100 * y, 12 * x, 101 * y, 0f, 99 * y)
    close()
}

/** White status-bar icons while a photo sits under the status bar; restores the previous look on leave. */
@Composable
internal fun WhiteStatusBarIcons(enabled: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(enabled) {
        val window = view.context.findActivity()?.window ?: return@DisposableEffect onDispose { }
        val controller = WindowCompat.getInsetsController(window, view)
        val before = controller.isAppearanceLightStatusBars
        controller.isAppearanceLightStatusBars = if (enabled) false else before
        onDispose { controller.isAppearanceLightStatusBars = before }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Space between the logo row and the status bar (`.onb .logo` padding 8 top / 6 bottom, 24 sides). */
internal val LogoPadding = Modifier.padding(start = OnboardingContentX, end = OnboardingContentX, top = 8.dp, bottom = 6.dp)
