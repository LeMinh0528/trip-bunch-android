plugins {
    alias(libs.plugins.tripbunch.android.feature.ui)
}

android {
    namespace = "com.capybanana.tripbunch.feature.sync"
}

dependencies {
    implementation(project(":core:sync"))
    implementation(project(":feature:trip:domain"))
}
