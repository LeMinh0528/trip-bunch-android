package com.capybanana.tripbunch.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Semantic colours from tokens.json (names identical on iOS). Dynamic colour is off on purpose (MOBILE §3). */
@Immutable
data class TripColors(
    val primary: Color,
    val primaryContainer: Color,
    val onPrimary: Color,
    val onPrimaryMuted: Color,
    val onPrimaryContainer: Color,
    val background: Color,
    val surface: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val outline: Color,
    val positive: Color,
    val negative: Color,
    val negativeContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val visited: Color,
    val isDark: Boolean,
) {
    /** Translucent white used for controls inside the teal band (DESIGN "Ghost … inside the band"). */
    val onPrimaryOverlay: Color get() = onPrimary.copy(alpha = 0.14f)

    /** Modal scrim (rgba(11,30,29,.45) in the wireframe). */
    val scrim: Color get() = Color.Black.copy(alpha = 0.45f)
}

internal val LightTripColors = with(Tokens.Light) {
    TripColors(
        primary, primaryContainer, onPrimary, onPrimaryMuted, onPrimaryContainer, background, surface, onSurface,
        onSurfaceMuted, outline, positive, negative, negativeContainer, warning, warningContainer, onWarningContainer,
        visited, isDark = false,
    )
}

internal val DarkTripColors = with(Tokens.Dark) {
    TripColors(
        primary, primaryContainer, onPrimary, onPrimaryMuted, onPrimaryContainer, background, surface, onSurface,
        onSurfaceMuted, outline, positive, negative, negativeContainer, warning, warningContainer, onWarningContainer,
        visited, isDark = true,
    )
}

@Immutable
data class TripSpacing(
    val xs: Dp = Tokens.Spacing.xs,
    val sm: Dp = Tokens.Spacing.sm,
    val md: Dp = Tokens.Spacing.md,
    val lg: Dp = Tokens.Spacing.lg,
    val xl: Dp = Tokens.Spacing.xl,
)

@Immutable
data class TripRadius(
    val sm: Dp = Tokens.Radius.sm,
    val md: Dp = Tokens.Radius.md,
    val lg: Dp = Tokens.Radius.lg,
    val sheet: Dp = Tokens.Radius.sheet,
    // TODO(design): icon (10) and fab (18) radii exist in DESIGN.md but not in tokens.json.
    val icon: Dp = 10.dp,
    val fab: Dp = 18.dp,
)

@Immutable
data class TripMotion(
    val short: Int = Tokens.Motion.durationShort,
    val medium: Int = Tokens.Motion.durationMedium,
)

private val LocalTripColors = staticCompositionLocalOf { LightTripColors }
private val LocalTripTypography = staticCompositionLocalOf { TripTypography() }
private val LocalTripSpacing = staticCompositionLocalOf { TripSpacing() }
private val LocalTripRadius = staticCompositionLocalOf { TripRadius() }
private val LocalTripMotion = staticCompositionLocalOf { TripMotion() }

/** Entry point to the tokens: `TripTheme.colors.positive`, `TripTheme.spacing.lg`… */
object TripTheme {
    val colors: TripColors @Composable get() = LocalTripColors.current
    val typography: TripTypography @Composable get() = LocalTripTypography.current
    val spacing: TripSpacing @Composable get() = LocalTripSpacing.current
    val radius: TripRadius @Composable get() = LocalTripRadius.current
    val motion: TripMotion @Composable get() = LocalTripMotion.current
}

@Composable
fun TripBunchTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkTripColors else LightTripColors
    val typography = TripTypography()
    val radius = TripRadius()
    CompositionLocalProvider(
        LocalTripColors provides colors,
        LocalTripTypography provides typography,
        LocalTripSpacing provides TripSpacing(),
        LocalTripRadius provides radius,
        LocalTripMotion provides TripMotion(),
    ) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(),
            typography = typography.toMaterial(),
            shapes = Shapes(
                extraSmall = RoundedCornerShape(radius.sm),
                small = RoundedCornerShape(radius.icon),
                medium = RoundedCornerShape(radius.md),
                large = RoundedCornerShape(radius.lg),
                extraLarge = RoundedCornerShape(radius.sheet),
            ),
            content = content,
        )
    }
}

private fun TripColors.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = primary,
        onSecondary = onPrimary,
        secondaryContainer = primaryContainer,
        onSecondaryContainer = onPrimaryContainer,
        tertiary = warning,
        tertiaryContainer = warningContainer,
        onTertiaryContainer = onWarningContainer,
        background = background,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = background,
        onSurfaceVariant = onSurfaceMuted,
        surfaceContainerLowest = surface,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surface,
        surfaceTint = Color.Transparent,
        inverseSurface = onSurface,
        inverseOnSurface = surface,
        inversePrimary = primaryContainer,
        outline = outline,
        outlineVariant = outline,
        error = negative,
        onError = onPrimary,
        errorContainer = negativeContainer,
        onErrorContainer = negative,
        scrim = scrim,
    )
}
