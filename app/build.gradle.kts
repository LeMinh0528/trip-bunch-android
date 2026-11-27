import com.android.build.api.dsl.ApplicationProductFlavor
import java.util.Properties

plugins {
    alias(libs.plugins.tripbunch.android.application)
}

/** Endpoints + label of one runtime environment; read in :app via AppEnvironment only. */
fun ApplicationProductFlavor.environment(name: String, apiBaseUrl: String, webBaseUrl: String, label: String) {
    dimension = "env"
    buildConfigField("String", "ENV_NAME", "\"$name\"")
    buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
    buildConfigField("String", "WEB_BASE_URL", "\"$webBaseUrl\"")
    manifestPlaceholders["appLabel"] = label
    manifestPlaceholders["webHost"] = webBaseUrl.substringAfter("://")
}

// Optional, git-ignored: `tripbunch.apiBaseUrl=http://10.0.2.2:8080/v1` points debug builds at a local backend.
val localApiBaseUrl: String? = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}.getProperty("tripbunch.apiBaseUrl")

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

    // TODO(setup): Firebase — one google-services.json per flavor in src/alpha/ and src/prod/.
    flavorDimensions += "env"
    productFlavors {
        create("alpha") {
            environment("alpha", "https://alpha-api.tripbunchapp.com/v1", "https://alpha.tripbunchapp.com", "TripBunch α")
            applicationIdSuffix = ".alpha"
        }
        create("prod") {
            environment("prod", "https://api.tripbunchapp.com/v1", "https://tripbunchapp.com", "TripBunch")
        }
    }
    buildTypes {
        // Build-type fields override flavor fields; release never sees the local override.
        debug {
            localApiBaseUrl?.let { buildConfigField("String", "API_BASE_URL", "\"$it\"") }
        }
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
