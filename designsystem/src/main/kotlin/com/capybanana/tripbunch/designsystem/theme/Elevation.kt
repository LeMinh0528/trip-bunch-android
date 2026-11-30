package com.capybanana.tripbunch.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** One layer of a CSS-like box shadow (x, y, blur, spread, colour incl. alpha) from tokens.json `elevation`. */
@Immutable
data class ShadowToken(val x: Dp, val y: Dp, val blur: Dp, val spread: Dp, val color: Color)

/**
 * Shadow vocabulary (DESIGN "Elevation & Depth"). Cards on the tray use [card] (soft, teal-tinted), never M3
 * levels; nothing in sheets / dialogs casts a card shadow ("Soft Card Rule").
 */
@Immutable
data class TripElevation(
    val card: List<ShadowToken> = Tokens.Elevation.card,
    val level1: List<ShadowToken> = Tokens.Elevation.level1,
    val level2: List<ShadowToken> = Tokens.Elevation.level2,
    val level3: List<ShadowToken> = Tokens.Elevation.level3,
    val menu: List<ShadowToken> = Tokens.Elevation.menu,
    val dialog: List<ShadowToken> = Tokens.Elevation.dialog,
    /** Dialog icon tile, empty-card front tile. */
    val tile: List<ShadowToken> = Tokens.Elevation.tile,
    /** Upward shadow that lifts the content tray off the header band. */
    val tray: List<ShadowToken> = Tokens.Elevation.contentTray,
    /** Selected segment thumb. */
    val segment: List<ShadowToken> = Tokens.Elevation.segmentedThumb,
    /** App icon on the welcome / sign-in / update screens. */
    val appIcon: List<ShadowToken> = Tokens.Elevation.appIcon,
    /** Small round "go" button of the balance card. */
    val button: List<ShadowToken> = Tokens.Elevation.balanceGo,
    /** Wishlist selection bar (upward). */
    val selectionBar: List<ShadowToken> = Tokens.Elevation.selectionBar,
    /** TripBunch snackbar (tokens.json `color.snackbar.derived.shadow`, same in dark). */
    val snackbar: List<ShadowToken> = Tokens.Snackbar.shadow,
    /** Main FAB: primary-tinted lift (wireframe.css "Nút nổi nổi hơn"; tokens.json `fab` only describes it in words). */
    val fab: List<ShadowToken> = listOf(
        ShadowToken(0.dp, 6.dp, 16.dp, 0.dp, Tokens.Light.primary.copy(alpha = FAB_TINT_ALPHA)),
        ShadowToken(0.dp, 2.dp, 4.dp, 0.dp, Color.Black.copy(alpha = FAB_KEY_ALPHA)),
    ),
)

/** Dark (hifi-dark.css): hairline-ringed cards, black shadows, M3 levels .30/.15 → .50/.30, 5% white rim on overlays. */
internal val DarkTripElevation: TripElevation by lazy {
    val rim = ShadowToken(0.dp, 0.dp, 0.dp, 1.dp, Color.White.copy(alpha = OVERLAY_RIM_ALPHA))
    fun deeper(layers: List<ShadowToken>) = layers.mapIndexed { i, layer ->
        layer.copy(color = Color.Black.copy(alpha = if (i == 0) DARK_KEY_ALPHA else DARK_AMBIENT_ALPHA))
    }
    fun black(layers: List<ShadowToken>, alpha: Float) = layers.map { it.copy(color = Color.Black.copy(alpha = alpha)) }
    TripElevation(
        card = Tokens.Elevation.cardDark,
        level1 = listOf(rim) + deeper(Tokens.Elevation.level1),
        level2 = deeper(Tokens.Elevation.level2),
        level3 = deeper(Tokens.Elevation.level3),
        menu = listOf(rim) + black(Tokens.Elevation.menu.takeLast(1), DARK_MENU_ALPHA),
        dialog = listOf(rim) + black(Tokens.Elevation.dialog.takeLast(1), DARK_DIALOG_ALPHA),
        tile = black(Tokens.Elevation.tile, DARK_TILE_ALPHA),
        tray = Tokens.Elevation.contentTrayDark,
        segment = black(Tokens.Elevation.segmentedThumb, DARK_TILE_ALPHA),
        appIcon = Tokens.Elevation.appIcon,
        button = emptyList(),
        selectionBar = black(Tokens.Elevation.selectionBar, DARK_TILE_ALPHA),
        // A light-teal tint would glow on the dark tray: dark keeps the deeper M3 level 3.
        fab = deeper(Tokens.Elevation.level3),
    )
}

// hifi-dark.css values that tokens.json only describes in words (elevation.darkNote / dark.overlayRim).
private const val OVERLAY_RIM_ALPHA = 0.05f
private const val DARK_KEY_ALPHA = 0.5f
private const val DARK_AMBIENT_ALPHA = 0.3f
private const val DARK_MENU_ALPHA = 0.55f
private const val DARK_DIALOG_ALPHA = 0.6f
private const val DARK_TILE_ALPHA = 0.4f
private const val FAB_TINT_ALPHA = 0.34f
private const val FAB_KEY_ALPHA = 0.14f

/** Draws [layers] behind the content, clipped to [shape] like CSS box-shadow. Put it before `clip`/`background`. */
fun Modifier.tripShadow(layers: List<ShadowToken>, shape: Shape): Modifier =
    layers.fold(this) { modifier, layer ->
        modifier.dropShadow(
            shape,
            Shadow(layer.blur, layer.color, layer.spread, DpOffset(layer.x, layer.y)),
        )
    }
