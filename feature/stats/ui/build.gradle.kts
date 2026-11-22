plugins {
    alias(libs.plugins.tripbunch.android.feature.ui)
}

android {
    namespace = "com.capybanana.tripbunch.feature.stats"
}

dependencies {
    implementation(project(":feature:expense:domain"))
}
