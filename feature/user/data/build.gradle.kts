plugins {
    alias(libs.plugins.tripbunch.android.library)
}

android {
    namespace = "com.capybanana.tripbunch.user.data"
}

dependencies {
    api(project(":feature:user:domain"))
    implementation(project(":core:network"))

}
