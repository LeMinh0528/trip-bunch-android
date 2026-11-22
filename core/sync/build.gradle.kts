plugins {
    alias(libs.plugins.tripbunch.android.library)
}

android {
    namespace = "com.capybanana.tripbunch.core.sync"
}

dependencies {
    api(project(":core:model"))
}
