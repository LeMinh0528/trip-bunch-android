plugins {
    alias(libs.plugins.tripbunch.android.application)
}

android {
    namespace = "com.capybanana.tripbunch.app"
    defaultConfig {
        applicationId = "com.capybanana.tripbunch"
        versionCode = 1
        versionName = "1.0.0"
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":designsystem"))
    implementation(project(":core:model"))
    implementation(project(":core:sync"))

    // Composition root: the only module that sees data modules (CODING_RULES §2.1).
    listOf("user", "trip", "itinerary", "expense", "settlement", "history").forEach { domain ->
        implementation(project(":feature:$domain:domain"))
        implementation(project(":feature:$domain:data"))
    }
    listOf("auth", "trips", "itinerary", "expense", "stats", "members", "history", "settings", "sync", "update").forEach { feature ->
        implementation(project(":feature:$feature:ui"))
    }

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
}
