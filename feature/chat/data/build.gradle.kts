plugins {
    alias(libs.plugins.tripbunch.android.library)
}

android {
    namespace = "com.capybanana.tripbunch.chat.data"
}

dependencies {
    api(project(":feature:chat:domain"))
    implementation(project(":core:network"))
    implementation(project(":core:database"))
    implementation(project(":core:sync"))
    implementation(libs.kotlinx.serialization.json)
}
