plugins {
    alias(libs.plugins.tripbunch.android.library.compose)
}

android {
    namespace = "com.capybanana.tripbunch.designsystem"
}

dependencies {
    api(project(":core:model"))
    implementation(project(":core:money"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.zxing.core)
}
