plugins {
    alias(libs.plugins.tripbunch.android.library)
}

android {
    namespace = "com.capybanana.tripbunch.history.data"
}

dependencies {
    api(project(":feature:history:domain"))

}
