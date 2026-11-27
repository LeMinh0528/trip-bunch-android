package com.capybanana.tripbunch.designsystem.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CategoryGroup
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripIconGroup
import com.capybanana.tripbunch.designsystem.R

/**
 * Strong trip colour: calendar bars, swatches. Values are proposals in tokens.json (`color.trip`); in dark the two
 * colours close to the background (graphite, slate) are lifted (`color.trip.dark`).
 */
@Composable
fun TripColor.color(): Color = if (TripTheme.colors.isDark) darkColor() ?: lightColor() else lightColor()

private fun TripColor.darkColor(): Color? = when (this) {
    TripColor.SLATE -> Tokens.TripDark.slate
    TripColor.GRAPHITE -> Tokens.TripDark.graphite
    else -> null
}

private fun TripColor.lightColor(): Color = when (this) {
    TripColor.RED -> Tokens.Trip.red
    TripColor.ORANGE -> Tokens.Trip.orange
    TripColor.AMBER -> Tokens.Trip.amber
    TripColor.YELLOW -> Tokens.Trip.yellow
    TripColor.LIME -> Tokens.Trip.lime
    TripColor.GREEN -> Tokens.Trip.green
    TripColor.EMERALD -> Tokens.Trip.emerald
    TripColor.TEAL -> Tokens.Trip.teal
    TripColor.CYAN -> Tokens.Trip.cyan
    TripColor.SKY -> Tokens.Trip.sky
    TripColor.BLUE -> Tokens.Trip.blue
    TripColor.INDIGO -> Tokens.Trip.indigo
    TripColor.VIOLET -> Tokens.Trip.violet
    TripColor.PURPLE -> Tokens.Trip.purple
    TripColor.FUCHSIA -> Tokens.Trip.fuchsia
    TripColor.PINK -> Tokens.Trip.pink
    TripColor.ROSE -> Tokens.Trip.rose
    TripColor.BROWN -> Tokens.Trip.brown
    TripColor.SLATE -> Tokens.Trip.slate
    TripColor.GRAPHITE -> Tokens.Trip.graphite
}

/** Trip icon tile: 16% of the trip colour over the card (white); dark 26% over the dark card (`color.usage.tripIcon`). */
@Composable
fun TripColor.containerColor(): Color {
    val colors = TripTheme.colors
    val alpha = if (colors.isDark) Tokens.Trip.CONTAINER_ALPHA_DARK else Tokens.Trip.CONTAINER_ALPHA
    return color().copy(alpha = alpha).compositeOver(colors.card)
}

/** Trip icon glyph: 72% trip colour + 28% black; dark 62% + 38% white (≥ 3:1 even for yellow / lime). */
@Composable
fun TripColor.glyphColor(): Color =
    if (TripTheme.colors.isDark) lerp(Color.White, color(), Tokens.Trip.GLYPH_MIX_DARK)
    else lerp(Color.Black, color(), Tokens.Trip.GLYPH_MIX)

/**
 * Month-calendar event bar (background, ink). Light: the trip icon tint + the trip colour darkened 45%.
 * Dark (hifi-dark.css `.mcal .ev`): ~31% trip colour over surfaceContainerLow + light ink (`calendarBarDark.text`
 * where tokens give it, else 30% colour into white), ≥ 7.7:1.
 */
@Composable
fun TripColor.calendarBarColors(): Pair<Color, Color> {
    val colors = TripTheme.colors
    if (!colors.isDark) return containerColor() to lerp(color(), Color.Black, BAR_INK_DARKEN)
    val ink = when (this) {
        TripColor.BLUE -> Tokens.TripDark.blueBarText
        TripColor.ORANGE -> Tokens.TripDark.orangeBarText
        TripColor.GREEN -> Tokens.TripDark.greenBarText
        TripColor.PURPLE -> Tokens.TripDark.purpleBarText
        else -> lerp(Color.White, color(), DARK_BAR_INK_MIX)
    }
    return color().copy(alpha = DARK_BAR_MIX).compositeOver(colors.surfaceContainerLow) to ink
}

// Derived colours of hifi-dark.css that tokens.json gives only in words (color.trip.calendarBarDark).
private const val BAR_INK_DARKEN = 0.45f
private const val DARK_BAR_MIX = 0.31f
private const val DARK_BAR_INK_MIX = 0.3f

/**
 * Identity hue of a category thumb (tokens.json `hue.categoryMap`: food coral, drink pink, lodging violet,
 * transport blue, sightseeing green, market pink, ticket amber, other teal).
 */
@Composable
fun Category.hue(): TripHue {
    val hues = TripTheme.hues
    return when (this) {
        Category.FOOD -> hues.coral
        Category.DRINKS, Category.COFFEE, Category.GROCERIES, Category.SHOPPING, Category.GIFT -> hues.pink
        Category.STAY -> hues.violet
        Category.FLIGHT, Category.COACH, Category.TRANSPORT, Category.RENTAL, Category.FUEL -> hues.blue
        Category.SIGHT, Category.TOUR -> hues.green
        Category.ENTERTAINMENT, Category.ACTIVITY -> hues.amber
        Category.SPA, Category.HEALTH, Category.LAUNDRY, Category.TELECOM, Category.VISA, Category.INSURANCE,
        Category.TIPS, Category.FEES, Category.OTHER -> hues.teal
    }
}

/** Fixed identity hue of a person (avatar), from a stable key such as the member id. */
@Composable
fun personHue(key: String): TripHue {
    val all = TripTheme.hues.all
    return all[Math.floorMod(key.hashCode(), all.size)]
}

@StringRes
fun TripColor.labelRes(): Int = when (this) {
    TripColor.RED -> R.string.trf_color_red
    TripColor.ORANGE -> R.string.trf_color_orange
    TripColor.AMBER -> R.string.trf_color_amber
    TripColor.YELLOW -> R.string.trf_color_yellow
    TripColor.LIME -> R.string.trf_color_lime
    TripColor.GREEN -> R.string.trf_color_green
    TripColor.EMERALD -> R.string.trf_color_emerald
    TripColor.TEAL -> R.string.trf_color_teal
    TripColor.CYAN -> R.string.trf_color_cyan
    TripColor.SKY -> R.string.trf_color_sky
    TripColor.BLUE -> R.string.trf_color_blue
    TripColor.INDIGO -> R.string.trf_color_indigo
    TripColor.VIOLET -> R.string.trf_color_violet
    TripColor.PURPLE -> R.string.trf_color_purple
    TripColor.FUCHSIA -> R.string.trf_color_fuchsia
    TripColor.PINK -> R.string.trf_color_pink
    TripColor.ROSE -> R.string.trf_color_rose
    TripColor.BROWN -> R.string.trf_color_brown
    TripColor.SLATE -> R.string.trf_color_slate
    TripColor.GRAPHITE -> R.string.trf_color_graphite
}

@StringRes
fun TripIcon.labelRes(): Int = when (this) {
    TripIcon.PLANE -> R.string.trf_icon_plane
    TripIcon.CAR -> R.string.trf_icon_car
    TripIcon.MOTORBIKE -> R.string.trf_icon_motorbike
    TripIcon.BUS -> R.string.trf_icon_bus
    TripIcon.TRAIN -> R.string.trf_icon_train
    TripIcon.SHIP -> R.string.trf_icon_ship
    TripIcon.BICYCLE -> R.string.trf_icon_bicycle
    TripIcon.CABLE_CAR -> R.string.trf_icon_cable_car
    TripIcon.BEACH -> R.string.trf_icon_beach
    TripIcon.ISLAND -> R.string.trf_icon_island
    TripIcon.MOUNTAIN -> R.string.trf_icon_mountain
    TripIcon.SNOW -> R.string.trf_icon_snow
    TripIcon.FOREST -> R.string.trf_icon_forest
    TripIcon.LAKE -> R.string.trf_icon_lake
    TripIcon.DESERT -> R.string.trf_icon_desert
    TripIcon.COUNTRYSIDE -> R.string.trf_icon_countryside
    TripIcon.CITY -> R.string.trf_icon_city
    TripIcon.TEMPLE -> R.string.trf_icon_temple
    TripIcon.CASTLE -> R.string.trf_icon_castle
    TripIcon.AMUSEMENT_PARK -> R.string.trf_icon_amusement_park
    TripIcon.CAMPING -> R.string.trf_icon_camping
    TripIcon.HIKING -> R.string.trf_icon_hiking
    TripIcon.BACKPACK -> R.string.trf_icon_backpack
    TripIcon.FOOD -> R.string.trf_icon_food
    TripIcon.COFFEE -> R.string.trf_icon_coffee
    TripIcon.SHOPPING -> R.string.trf_icon_shopping
    TripIcon.DIVING -> R.string.trf_icon_diving
    TripIcon.FISHING -> R.string.trf_icon_fishing
    TripIcon.SKI -> R.string.trf_icon_ski
    TripIcon.GOLF -> R.string.trf_icon_golf
    TripIcon.SPA -> R.string.trf_icon_spa
    TripIcon.CAMERA -> R.string.trf_icon_camera
    TripIcon.PARTY -> R.string.trf_icon_party
    TripIcon.BIRTHDAY -> R.string.trf_icon_birthday
    TripIcon.HONEYMOON -> R.string.trf_icon_honeymoon
    TripIcon.FAMILY -> R.string.trf_icon_family
    TripIcon.BUSINESS -> R.string.trf_icon_business
    TripIcon.GRADUATION -> R.string.trf_icon_graduation
    TripIcon.LUNAR_NEW_YEAR -> R.string.trf_icon_lunar_new_year
    TripIcon.CHRISTMAS -> R.string.trf_icon_christmas
}

@StringRes
fun TripIconGroup.labelRes(): Int = when (this) {
    TripIconGroup.TRANSPORT -> R.string.trf_icon_group_transport
    TripIconGroup.DESTINATION -> R.string.trf_icon_group_destination
    TripIconGroup.ACTIVITY -> R.string.trf_icon_group_activity
    TripIconGroup.OCCASION -> R.string.trf_icon_group_occasion
}

@StringRes
fun Category.labelRes(): Int = when (this) {
    Category.FOOD -> R.string.exf_category_food
    Category.DRINKS -> R.string.exf_category_drinks
    Category.COFFEE -> R.string.exf_category_coffee
    Category.GROCERIES -> R.string.exf_category_groceries
    Category.STAY -> R.string.exf_category_stay
    Category.FLIGHT -> R.string.exf_category_flight
    Category.COACH -> R.string.exf_category_coach
    Category.TRANSPORT -> R.string.exf_category_transport
    Category.RENTAL -> R.string.exf_category_rental
    Category.FUEL -> R.string.exf_category_fuel
    Category.SIGHT -> R.string.exf_category_sight
    Category.ENTERTAINMENT -> R.string.exf_category_entertainment
    Category.ACTIVITY -> R.string.exf_category_activity
    Category.TOUR -> R.string.exf_category_tour
    Category.SHOPPING -> R.string.exf_category_shopping
    Category.GIFT -> R.string.exf_category_gift
    Category.SPA -> R.string.exf_category_spa
    Category.HEALTH -> R.string.exf_category_health
    Category.LAUNDRY -> R.string.exf_category_laundry
    Category.TELECOM -> R.string.exf_category_telecom
    Category.VISA -> R.string.exf_category_visa
    Category.INSURANCE -> R.string.exf_category_insurance
    Category.TIPS -> R.string.exf_category_tips
    Category.FEES -> R.string.exf_category_fees
    Category.OTHER -> R.string.exf_category_other
}

@StringRes
fun CategoryGroup.labelRes(): Int = when (this) {
    CategoryGroup.FOOD_STAY -> R.string.exf_category_group_food_stay
    CategoryGroup.TRAVEL -> R.string.exf_category_group_travel
    CategoryGroup.FUN -> R.string.exf_category_group_fun
    CategoryGroup.PERSONAL -> R.string.exf_category_group_personal
    CategoryGroup.SERVICES -> R.string.exf_category_group_services
}
