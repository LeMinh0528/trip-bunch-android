plugins {
    alias(libs.plugins.tripbunch.android.feature.ui)
}

android {
    namespace = "com.capybanana.tripbunch.feature.history"
}

dependencies {
    implementation(project(":feature:history:domain"))
    implementation(project(":feature:trip:domain"))
}
