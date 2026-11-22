plugins {
    alias(libs.plugins.tripbunch.android.feature.ui)
}

android {
    namespace = "com.capybanana.tripbunch.feature.update"
}

dependencies {

    implementation(libs.androidx.core.ktx)
}
