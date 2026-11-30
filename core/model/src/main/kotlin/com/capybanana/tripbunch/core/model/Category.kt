package com.capybanana.tripbunch.core.model

enum class CategoryGroup { FOOD_STAY, TRAVEL, FUN, PERSONAL, SERVICES }

/**
 * 25 categories shared by itinerary places and expenses (wireframe 04, sheet "Chọn danh mục").
 * Required everywhere, default [FOOD]. `key` is the semantic id stored in DB/API.
 */
enum class Category(val key: String, val group: CategoryGroup) {
    FOOD("food", CategoryGroup.FOOD_STAY),
    DRINKS("drinks", CategoryGroup.FOOD_STAY),
    COFFEE("coffee", CategoryGroup.FOOD_STAY),
    GROCERIES("groceries", CategoryGroup.FOOD_STAY),
    STAY("stay", CategoryGroup.FOOD_STAY),
    FLIGHT("flight", CategoryGroup.TRAVEL),
    COACH("coach", CategoryGroup.TRAVEL),
    TRANSPORT("transport", CategoryGroup.TRAVEL),
    RENTAL("rental", CategoryGroup.TRAVEL),
    FUEL("fuel", CategoryGroup.TRAVEL),
    SIGHT("sight", CategoryGroup.FUN),
    ENTERTAINMENT("entertainment", CategoryGroup.FUN),
    ACTIVITY("activity", CategoryGroup.FUN),
    TOUR("tour", CategoryGroup.FUN),
    SHOPPING("shopping", CategoryGroup.PERSONAL),
    GIFT("gift", CategoryGroup.PERSONAL),
    SPA("spa", CategoryGroup.PERSONAL),
    HEALTH("health", CategoryGroup.PERSONAL),
    LAUNDRY("laundry", CategoryGroup.PERSONAL),
    TELECOM("telecom", CategoryGroup.SERVICES),
    VISA("visa", CategoryGroup.SERVICES),
    INSURANCE("insurance", CategoryGroup.SERVICES),
    TIPS("tips", CategoryGroup.SERVICES),
    FEES("fees", CategoryGroup.SERVICES),
    OTHER("other", CategoryGroup.SERVICES),
    ;

    companion object {
        val DEFAULT = FOOD

        /** Default tiles of the one-row category field (SCR-007 / SCR-011). */
        val QUICK_ROW = listOf(FOOD, DRINKS, STAY, TRANSPORT)
        fun fromKey(key: String): Category = entries.firstOrNull { it.key == key } ?: OTHER
    }
}
