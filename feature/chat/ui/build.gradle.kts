plugins {
    alias(libs.plugins.tripbunch.android.feature.ui)
}

android {
    namespace = "com.capybanana.tripbunch.feature.chat"
}

dependencies {
    implementation(project(":feature:chat:domain"))
    implementation(project(":feature:trip:domain"))
}
