plugins {
    alias(libs.plugins.tripbunch.android.library)
}

android {
    namespace = "com.capybanana.tripbunch.settlement.data"
}

dependencies {
    api(project(":feature:settlement:domain"))
}
