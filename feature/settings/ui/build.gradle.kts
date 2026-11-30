plugins {
    alias(libs.plugins.tripbunch.android.feature.ui)
}

android {
    namespace = "com.capybanana.tripbunch.feature.settings"
}

dependencies {
    implementation(project(":feature:user:domain"))
    implementation(project(":core:sync"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
}
