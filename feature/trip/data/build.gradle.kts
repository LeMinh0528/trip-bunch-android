plugins {
    alias(libs.plugins.tripbunch.android.library)
}

android {
    namespace = "com.capybanana.tripbunch.trip.data"
}

dependencies {
    api(project(":feature:trip:domain"))
    implementation(project(":core:network"))
    implementation(project(":core:database"))
    implementation(project(":core:sync"))
    implementation(libs.kotlinx.serialization.json)
}
