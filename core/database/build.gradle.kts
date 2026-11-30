plugins {
    alias(libs.plugins.tripbunch.android.library)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.capybanana.tripbunch.core.database"
}

dependencies {
    api(libs.androidx.room.runtime)
    api(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.kotlin.test)
}
