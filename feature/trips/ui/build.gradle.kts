plugins {
    alias(libs.plugins.tripbunch.android.feature.ui)
}

android {
    namespace = "com.capybanana.tripbunch.feature.trips"
}

dependencies {
    implementation(project(":feature:trip:domain"))
    implementation(project(":feature:itinerary:domain"))
    implementation(project(":feature:user:domain"))
    implementation(project(":feature:settlement:domain"))
    implementation(project(":core:sync"))
    implementation(project(":core:money"))
    implementation(libs.zxing.core)
}
