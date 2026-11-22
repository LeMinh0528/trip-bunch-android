package com.capybanana.tripbunch.designsystem.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CategoryGroup
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripIconGroup
import com.capybanana.tripbunch.designsystem.R

/** Strong trip colour: calendar bars, swatches. Values are proposals in tokens.json (`color.trip`). */
fun TripColor.color(): Color = when (this) {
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

/** Pale tint behind the trip icon: 16% of the trip colour over surface (`containerMix`). */
@Composable
fun TripColor.containerColor(): Color = color().copy(alpha = Tokens.Trip.CONTAINER_ALPHA).compositeOver(TripTheme.colors.surface)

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

/**
 * Trip icon glyph. TODO(design): emoji are placeholders from wireframe 03; replace with the Design System artwork.
 * Emoji here are user-chosen content, not UI icons (DESIGN "Don't use emoji as UI icons").
 */
fun TripIcon.glyph(): String = when (this) {
    TripIcon.PLANE -> "✈️"
    TripIcon.CAR -> "🚗"
    TripIcon.MOTORBIKE -> "🛵"
    TripIcon.BUS -> "🚌"
    TripIcon.TRAIN -> "🚆"
    TripIcon.SHIP -> "🚢"
    TripIcon.BICYCLE -> "🚲"
    TripIcon.CABLE_CAR -> "🚠"
    TripIcon.BEACH -> "🏖️"
    TripIcon.ISLAND -> "🏝️"
    TripIcon.MOUNTAIN -> "⛰️"
    TripIcon.SNOW -> "❄️"
    TripIcon.FOREST -> "🌲"
    TripIcon.LAKE -> "🏞️"
    TripIcon.DESERT -> "🏜️"
    TripIcon.COUNTRYSIDE -> "🌾"
    TripIcon.CITY -> "🏙️"
    TripIcon.TEMPLE -> "🛕"
    TripIcon.CASTLE -> "🏰"
    TripIcon.AMUSEMENT_PARK -> "🎡"
    TripIcon.CAMPING -> "⛺"
    TripIcon.HIKING -> "🥾"
    TripIcon.BACKPACK -> "🎒"
    TripIcon.FOOD -> "🍜"
    TripIcon.COFFEE -> "☕"
    TripIcon.SHOPPING -> "🛍️"
    TripIcon.DIVING -> "🤿"
    TripIcon.FISHING -> "🎣"
    TripIcon.SKI -> "⛷️"
    TripIcon.GOLF -> "⛳"
    TripIcon.SPA -> "💆"
    TripIcon.CAMERA -> "📷"
    TripIcon.PARTY -> "🎉"
    TripIcon.BIRTHDAY -> "🎂"
    TripIcon.HONEYMOON -> "💑"
    TripIcon.FAMILY -> "👨‍👩‍👧"
    TripIcon.BUSINESS -> "💼"
    TripIcon.GRADUATION -> "🎓"
    TripIcon.LUNAR_NEW_YEAR -> "🧧"
    TripIcon.CHRISTMAS -> "🎄"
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
