package com.capybanana.tripbunch.designsystem.theme

import androidx.compose.animation.core.Easing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/**
 * Colour roles from tokens.json (design-01 "Màu tiền polymer": primary = 20.000 blue #2D4FA0) + success / warning
 * custom colours + the TripBunch header band and content area. Names match iOS. Dynamic colour is off on purpose (MOBILE §3).
 */
@Immutable
data class TripColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val surface: Color,
    val surfaceDim: Color,
    val surfaceBright: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val inversePrimary: Color,
    val scrim: Color,
    val shadow: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    /** Status bar + top app bar + tabs: flat white (dark #161A24), 1dp outline-variant line below. */
    val headerBand: Color,
    /** Content area under the header (= surface): flat, no rounded tray. Also the ticket notches. */
    val contentTray: Color,
    val isDark: Boolean,
) {
    /**
     * The TripBunch "white card" role: cards, groups, fields. Light = surfaceContainerLowest; dark = color.dark.card
     * (dark lowest is darker than the background, so [DarkTripColors] maps lowest onto card, like hifi-dark.css).
     */
    val card: Color get() = surfaceContainerLowest

    /** Scrim behind dialogs, sheets and the open FAB menu: 32% light, 56% dark (DESIGN "Scrim"). */
    val scrimOverlay: Color get() = scrim.copy(alpha = if (isDark) Tokens.Elevation.SCRIM_DARK else Tokens.Elevation.SCRIM)

    /** Dialogs and the ⋯ menu: lowest (white) in light, one step above the card in dark. */
    val overlay: Color get() = if (isDark) surfaceContainerHigh else surfaceContainerLowest

    /** Grey buttons / icon tile inside dialogs, hovered menu item: surfaceContainerHigh light, Highest dark. */
    val overlayFill: Color get() = if (isDark) surfaceContainerHighest else surfaceContainerHigh

    /** Fixed white text / glyph on success / error fills (on-success / on-error in dark, where those fills are light). */
    val onSuccessFill: Color get() = if (isDark) onSuccess else Color.White
    val onErrorFill: Color get() = if (isDark) onError else Color.White

    /** SCR-001 / SCR-002 only (tokens.json `color.onboarding`): cream / butter background, ink, card. */
    val onboardingBackground: Color get() = if (isDark) Tokens.Onboarding.backgroundDark else Tokens.Onboarding.background
    val onboardingBackgroundAccent: Color get() = if (isDark) Tokens.Onboarding.backgroundAccentDark else Tokens.Onboarding.backgroundAccent
    val onOnboarding: Color get() = if (isDark) Tokens.Onboarding.onBackgroundDark else Tokens.Onboarding.onBackground
    val onboardingCard: Color get() = if (isDark) Tokens.Onboarding.cardDark else Tokens.Onboarding.card

    /** Pale sky of the 3 root headers and the Archive screen (tokens.json `color.rootHeader.sky`), ink. */
    val rootHeaderSky: Color get() = if (isDark) Tokens.RootHeader.skyDark else Tokens.RootHeader.sky
    val onRootHeader: Color get() = if (isDark) Tokens.RootHeader.onHeaderDark else Tokens.RootHeader.onHeader

    /** TripBunch snackbar (tokens.json `color.snackbar`, wireframe `.snack`): ink-blue ground, white ink, pale-blue action pill. */
    val snackbar: Color get() = if (isDark) Tokens.Snackbar.backgroundDark else Tokens.Snackbar.background
    val onSnackbar: Color get() = if (isDark) Tokens.Snackbar.contentDark else Tokens.Snackbar.content
    val snackbarAction: Color get() = if (isDark) Tokens.Snackbar.actionDark else Tokens.Snackbar.action
    val onSnackbarAction: Color get() = if (isDark) Tokens.Snackbar.onActionDark else Tokens.Snackbar.onAction

    /** Balance card ground (tokens.json `balanceOwed` / `balanceDebt`): owed / even = 20.000 blue, owing = 200.000 red. */
    val balanceOwed: Color get() = if (isDark) Tokens.Dark.balanceOwed else Tokens.Light.balanceOwed
    val balanceDebt: Color get() = if (isDark) Tokens.Dark.balanceDebt else Tokens.Light.balanceDebt
}

internal val LightTripColors = with(Tokens.Light) {
    TripColors(
        primary, onPrimary, primaryContainer, onPrimaryContainer, secondary, onSecondary, secondaryContainer,
        onSecondaryContainer, tertiary, onTertiary, tertiaryContainer, onTertiaryContainer, error, onError, errorContainer,
        onErrorContainer, surface, surfaceDim, surfaceBright, surfaceContainerLowest, surfaceContainerLow, surfaceContainer,
        surfaceContainerHigh, surfaceContainerHighest, onSurface, onSurfaceVariant, outline, outlineVariant, inverseSurface,
        inverseOnSurface, inversePrimary, scrim, shadow, success, onSuccess, successContainer, onSuccessContainer, warning,
        onWarning, warningContainer, onWarningContainer, headerBand, contentTray, isDark = false,
    )
}

internal val DarkTripColors = with(Tokens.Dark) {
    TripColors(
        primary, onPrimary, primaryContainer, onPrimaryContainer, secondary, onSecondary, secondaryContainer,
        onSecondaryContainer, tertiary, onTertiary, tertiaryContainer, onTertiaryContainer, error, onError, errorContainer,
        onErrorContainer, surface, surfaceDim, surfaceBright,
        // The "white card" role in dark is color.dark.card, not the (darker than background) lowest.
        surfaceContainerLowest = card,
        surfaceContainerLow, surfaceContainer,
        surfaceContainerHigh, surfaceContainerHighest, onSurface, onSurfaceVariant, outline, outlineVariant, inverseSurface,
        inverseOnSurface, inversePrimary, scrim, shadow, success, onSuccess, successContainer, onSuccessContainer, warning,
        onWarning, warningContainer, onWarningContainer, headerBand, contentTray, isDark = true,
    )
}

/** One identity hue: avatar per person, category thumb (never money or system state — "Hues Are Identity"). */
@Immutable
data class TripHue(val container: Color, val content: Color)

/** The 7 identity hues (tokens.json `color.hue`); [DarkTripHues] flips each pair (dark container, light ink). */
@Immutable
data class TripHues(
    val teal: TripHue = TripHue(Tokens.Hue.tealContainer, Tokens.Hue.tealOn),
    val coral: TripHue = TripHue(Tokens.Hue.coralContainer, Tokens.Hue.coralOn),
    val violet: TripHue = TripHue(Tokens.Hue.violetContainer, Tokens.Hue.violetOn),
    val blue: TripHue = TripHue(Tokens.Hue.blueContainer, Tokens.Hue.blueOn),
    val amber: TripHue = TripHue(Tokens.Hue.amberContainer, Tokens.Hue.amberOn),
    val pink: TripHue = TripHue(Tokens.Hue.pinkContainer, Tokens.Hue.pinkOn),
    val green: TripHue = TripHue(Tokens.Hue.greenContainer, Tokens.Hue.greenOn),
) {
    /** Fixed order used to assign a hue to a person (DESIGN: M teal, L coral, P violet, H blue, T pink, K amber). */
    val all: List<TripHue> get() = listOf(teal, coral, violet, blue, pink, amber, green)
}

internal val DarkTripHues = with(Tokens.Hue) {
    TripHues(
        teal = TripHue(tealContainerDark, tealOnDark),
        coral = TripHue(coralContainerDark, coralOnDark),
        violet = TripHue(violetContainerDark, violetOnDark),
        blue = TripHue(blueContainerDark, blueOnDark),
        amber = TripHue(amberContainerDark, amberOnDark),
        pink = TripHue(pinkContainerDark, pinkOnDark),
        green = TripHue(greenContainerDark, greenOnDark),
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

/** M3 shape scale + TripBunch custom corners (tokens.json `shape`). */
@Immutable
data class TripRadius(
    val xs: Dp = Tokens.Shape.extraSmall,
    val sm: Dp = Tokens.Shape.small,
    val md: Dp = Tokens.Shape.medium,
    val lg: Dp = Tokens.Shape.large,
    val xl: Dp = Tokens.Shape.extraLarge,
    val textField: Dp = Tokens.Shape.textField,
    val ticket: Dp = Tokens.Shape.ticket,
    val profileCard: Dp = Tokens.Shape.profileCard,
    /** Cards, groups, lists (16). */
    val card: Dp = Tokens.Shape.card,
    val dayBlock: Dp = Tokens.Shape.dayBlock,
    val rangeSummary: Dp = Tokens.Shape.rangeSummary,
    /** Balance / paid-card direction icon (10). */
    val icon: Dp = Tokens.Shape.directionIcon,
    /** Menu ⋯ item (14). */
    val menuItem: Dp = Tokens.Shape.menuItem,
    /** Large icon tile (14). */
    val largeIconTile: Dp = Tokens.Shape.largeIconTile,
    /** Invite button (18). */
    val invite: Dp = Tokens.Shape.invite,
    /** Menu ⋯ card (20). */
    val menu: Dp = Tokens.Shape.menu,
    /** Mini illustration tile (13). */
    val miniIllustrationTile: Dp = Tokens.Shape.miniIllustrationTile,
    /** Trip icon tile: list thumb / hero / form tile. */
    val tripIcon: Dp = Tokens.Shape.tripIcon,
    val tripIconHero: Dp = Tokens.Shape.tripIconHero,
    val tripIconForm: Dp = Tokens.Shape.tripIconForm,
)

/** Fixed component sizes (tokens.json `size`). */
@Immutable
data class TripSizes(
    val topAppBar: Dp = Tokens.Size.topAppBar,
    val navigationBar: Dp = Tokens.Size.navigationBar,
    val tab: Dp = Tokens.Size.tab,
    val button: Dp = Tokens.Size.button,
    val buttonMedium: Dp = Tokens.Size.buttonMedium,
    val buttonExtraSmall: Dp = Tokens.Size.buttonExtraSmall,
    val iconButtonTarget: Dp = Tokens.Size.iconButtonTarget,
    val fab: Dp = Tokens.Size.fab,
    val chip: Dp = Tokens.Size.chip,
    val textField: Dp = Tokens.Size.textField,
    val listItemOneLine: Dp = Tokens.Size.listItemOneLine,
    val listItemTwoLine: Dp = Tokens.Size.listItemTwoLine,
    val icon: Dp = Tokens.Size.icon,
)

/** Material state-layer and disabled opacities (tokens.json `stateLayer`). */
@Immutable
data class TripStateLayer(
    val pressed: Float = Tokens.StateLayer.pressed,
    val dragged: Float = Tokens.StateLayer.dragged,
    val disabledContainer: Float = Tokens.StateLayer.disabledContainer,
    val disabledContent: Float = Tokens.StateLayer.disabledContent,
)

/** Motion tokens (tokens.json `motion`; usage table in DESIGN "Chuyển động"). Durations in ms. */
@Immutable
data class TripMotion(
    val short2: Int = Tokens.Motion.short2,
    val short3: Int = Tokens.Motion.short3,
    val short4: Int = Tokens.Motion.short4,
    val medium1: Int = Tokens.Motion.medium1,
    val medium2: Int = Tokens.Motion.medium2,
    val medium3: Int = Tokens.Motion.medium3,
    val long2: Int = Tokens.Motion.long2,
    val standard: Easing = Tokens.Motion.standard,
    val standardAccelerate: Easing = Tokens.Motion.standardAccelerate,
    val emphasizedDecelerate: Easing = Tokens.Motion.emphasizedDecelerate,
    val emphasizedAccelerate: Easing = Tokens.Motion.emphasizedAccelerate,
    val springDamping: Float = Tokens.Motion.SPRING_DAMPING,
    val springStiffness: Float = Tokens.Motion.SPRING_STIFFNESS,
    val fabMenuOpenStagger: Int = Tokens.Motion.staggerFabMenuOpen,
    val fabMenuCloseStagger: Int = Tokens.Motion.staggerFabMenuClose,
    val dialogScrimLead: Int = Tokens.Motion.staggerDialogScrimLead,
    val dayBlockItemsStagger: Int = Tokens.Motion.staggerDayBlockItems,
    val pendingRingLoop: Int = Tokens.Motion.loopPendingRing,
    val pendingDotLoop: Int = Tokens.Motion.loopPendingDot,
    val snackbarTimeout: Long = Tokens.Motion.snackbarTimeoutDefault.toLong(),
    val snackbarTimeoutWithAction: Long = Tokens.Motion.snackbarTimeoutWithAction.toLong(),
    /** E3 with "Thử lại" and E4 without a button (10 s, 09-errors.html). */
    val snackbarTimeoutError: Long = Tokens.Motion.snackbarTimeoutError.toLong(),
) {
    /** Old aliases: short = short4, medium = medium2, long = long2. */
    val short: Int get() = short4
    val medium: Int get() = medium2
    val long: Int get() = long2
}

private val LocalTripColors = staticCompositionLocalOf { LightTripColors }
private val LocalTripHues = staticCompositionLocalOf { TripHues() }
private val LocalTripTypography = staticCompositionLocalOf { TripTypography() }
private val LocalTripSpacing = staticCompositionLocalOf { TripSpacing() }
private val LocalTripRadius = staticCompositionLocalOf { TripRadius() }
private val LocalTripSizes = staticCompositionLocalOf { TripSizes() }
private val LocalTripElevation = staticCompositionLocalOf { TripElevation() }
private val LocalTripStateLayer = staticCompositionLocalOf { TripStateLayer() }
private val LocalTripMotion = staticCompositionLocalOf { TripMotion() }

/** Entry point to the tokens: `TripTheme.colors.success`, `TripTheme.spacing.lg`, `TripTheme.hues.coral`… */
object TripTheme {
    val colors: TripColors @Composable get() = LocalTripColors.current
    val hues: TripHues @Composable get() = LocalTripHues.current
    val typography: TripTypography @Composable get() = LocalTripTypography.current
    val spacing: TripSpacing @Composable get() = LocalTripSpacing.current
    val radius: TripRadius @Composable get() = LocalTripRadius.current
    val sizes: TripSizes @Composable get() = LocalTripSizes.current
    val elevation: TripElevation @Composable get() = LocalTripElevation.current
    val stateLayer: TripStateLayer @Composable get() = LocalTripStateLayer.current
    val motion: TripMotion @Composable get() = LocalTripMotion.current

    /** Device font size 200% (wireframe 11-adapt §B, NFR-07): layouts switch to their large-text form. */
    val isLargeFont: Boolean @Composable get() = LocalDensity.current.fontScale >= LARGE_FONT_SCALE

    /** Max lines of a name in a list (trip, expense, person): 1 + "…", 2 at 200% font (tokens `fontScale200.nameMaxLines`). */
    val nameMaxLines: Int @Composable get() = if (isLargeFont) TripComponents.Adaptation.nameMaxLines else 1
}

private const val LARGE_FONT_SCALE = 2f

@Composable
fun TripBunchTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkTripColors else LightTripColors
    val typography = TripTypography()
    val radius = TripRadius()
    CompositionLocalProvider(
        LocalTripColors provides colors,
        LocalTripHues provides if (darkTheme) DarkTripHues else TripHues(),
        LocalTripElevation provides if (darkTheme) DarkTripElevation else TripElevation(),
        LocalTripTypography provides typography,
    ) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(),
            typography = typography.toMaterial(),
            shapes = Shapes(
                extraSmall = RoundedCornerShape(radius.xs),
                small = RoundedCornerShape(radius.sm),
                medium = RoundedCornerShape(radius.md),
                large = RoundedCornerShape(radius.lg),
                extraLarge = RoundedCornerShape(radius.xl),
            ),
        ) {
            // Text / icons without an explicit colour outside a Surface default to black: give them the theme ink.
            CompositionLocalProvider(LocalContentColor provides colors.onSurface, content = content)
        }
    }
}

private fun TripColors.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = inversePrimary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = surface,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceContainerHighest,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = Color.Transparent,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = scrimOverlay,
        surfaceBright = surfaceBright,
        surfaceDim = surfaceDim,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
    )
}
