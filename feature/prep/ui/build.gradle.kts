plugins {
    alias(libs.plugins.tripbunch.android.feature.ui)
}

android {
    namespace = "com.capybanana.tripbunch.feature.prep"
}

dependencies {
    implementation(project(":feature:prep:domain"))
    implementation(project(":feature:trip:domain"))
}
