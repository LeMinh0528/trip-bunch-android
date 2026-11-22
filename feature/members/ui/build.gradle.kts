plugins {
    alias(libs.plugins.tripbunch.android.feature.ui)
}

android {
    namespace = "com.capybanana.tripbunch.feature.members"
}

dependencies {
    implementation(project(":feature:trip:domain"))
    implementation(project(":feature:user:domain"))
}
