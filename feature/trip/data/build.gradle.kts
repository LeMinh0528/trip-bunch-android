plugins {
    alias(libs.plugins.tripbunch.android.library)
}

android {
    namespace = "com.capybanana.tripbunch.trip.data"
}

dependencies {
    api(project(":feature:trip:domain"))

}
