plugins {
    alias(libs.plugins.tripbunch.android.library)
}

android {
    namespace = "com.capybanana.tripbunch.itinerary.data"
}

dependencies {
    api(project(":feature:itinerary:domain"))
}
