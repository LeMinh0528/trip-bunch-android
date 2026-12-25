plugins {
    alias(libs.plugins.tripbunch.android.feature.ui)
}

android {
    namespace = "com.capybanana.tripbunch.feature.itinerary"
}

dependencies {
    implementation(project(":feature:itinerary:domain"))
    implementation(libs.androidx.activity.compose) // BackHandler in Wishlist selection mode
    implementation(libs.maps.compose) // SCR-038 trip map, place form preview, pin picker
}
