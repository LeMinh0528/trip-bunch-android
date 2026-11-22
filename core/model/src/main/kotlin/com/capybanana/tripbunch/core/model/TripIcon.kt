package com.capybanana.tripbunch.core.model

enum class TripIconGroup { TRANSPORT, DESTINATION, ACTIVITY, OCCASION }

/** 40 trip icons in 4 groups (wireframe 03, Domain Requirements §2.4.0). `key` is stored without `trip.` prefix. */
enum class TripIcon(val key: String, val group: TripIconGroup) {
    PLANE("plane", TripIconGroup.TRANSPORT),
    CAR("car", TripIconGroup.TRANSPORT),
    MOTORBIKE("motorbike", TripIconGroup.TRANSPORT),
    BUS("bus", TripIconGroup.TRANSPORT),
    TRAIN("train", TripIconGroup.TRANSPORT),
    SHIP("ship", TripIconGroup.TRANSPORT),
    BICYCLE("bicycle", TripIconGroup.TRANSPORT),
    CABLE_CAR("cable_car", TripIconGroup.TRANSPORT),
    BEACH("beach", TripIconGroup.DESTINATION),
    ISLAND("island", TripIconGroup.DESTINATION),
    MOUNTAIN("mountain", TripIconGroup.DESTINATION),
    SNOW("snow", TripIconGroup.DESTINATION),
    FOREST("forest", TripIconGroup.DESTINATION),
    LAKE("lake", TripIconGroup.DESTINATION),
    DESERT("desert", TripIconGroup.DESTINATION),
    COUNTRYSIDE("countryside", TripIconGroup.DESTINATION),
    CITY("city", TripIconGroup.DESTINATION),
    TEMPLE("temple", TripIconGroup.DESTINATION),
    CASTLE("castle", TripIconGroup.DESTINATION),
    AMUSEMENT_PARK("amusement_park", TripIconGroup.DESTINATION),
    CAMPING("camping", TripIconGroup.ACTIVITY),
    HIKING("hiking", TripIconGroup.ACTIVITY),
    BACKPACK("backpack", TripIconGroup.ACTIVITY),
    FOOD("food", TripIconGroup.ACTIVITY),
    COFFEE("coffee", TripIconGroup.ACTIVITY),
    SHOPPING("shopping", TripIconGroup.ACTIVITY),
    DIVING("diving", TripIconGroup.ACTIVITY),
    FISHING("fishing", TripIconGroup.ACTIVITY),
    SKI("ski", TripIconGroup.ACTIVITY),
    GOLF("golf", TripIconGroup.ACTIVITY),
    SPA("spa", TripIconGroup.ACTIVITY),
    CAMERA("camera", TripIconGroup.ACTIVITY),
    PARTY("party", TripIconGroup.OCCASION),
    BIRTHDAY("birthday", TripIconGroup.OCCASION),
    HONEYMOON("honeymoon", TripIconGroup.OCCASION),
    FAMILY("family", TripIconGroup.OCCASION),
    BUSINESS("business", TripIconGroup.OCCASION),
    GRADUATION("graduation", TripIconGroup.OCCASION),
    LUNAR_NEW_YEAR("lunar_new_year", TripIconGroup.OCCASION),
    CHRISTMAS("christmas", TripIconGroup.OCCASION),
    ;

    companion object {
        val DEFAULT = PLANE
        fun fromKey(key: String): TripIcon = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** 20 trip colours (tokens.json `color.trip`, proposal). Stored as semantic key, never hex (CODING_RULES §6). */
enum class TripColor(val key: String) {
    RED("red"), ORANGE("orange"), AMBER("amber"), YELLOW("yellow"), LIME("lime"),
    GREEN("green"), EMERALD("emerald"), TEAL("teal"), CYAN("cyan"), SKY("sky"),
    BLUE("blue"), INDIGO("indigo"), VIOLET("violet"), PURPLE("purple"), FUCHSIA("fuchsia"),
    PINK("pink"), ROSE("rose"), BROWN("brown"), SLATE("slate"), GRAPHITE("graphite"),
    ;

    companion object {
        fun fromKey(key: String): TripColor = entries.firstOrNull { it.key == key } ?: BLUE
    }
}
