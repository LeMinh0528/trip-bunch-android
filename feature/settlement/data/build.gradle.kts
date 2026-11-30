plugins {
    alias(libs.plugins.tripbunch.android.library)
}

android {
    namespace = "com.capybanana.tripbunch.settlement.data"
}

dependencies {
    api(project(":feature:settlement:domain"))
    implementation(project(":core:network"))
    implementation(project(":core:database"))
    implementation(project(":core:sync"))
    implementation(libs.kotlinx.serialization.json)
}
