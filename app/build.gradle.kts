import com.android.build.api.dsl.ApplicationProductFlavor
import java.util.Properties

plugins {
    alias(libs.plugins.tripbunch.android.application)
}

/**
 * Endpoints + label of one runtime environment; read in :app via AppEnvironment only.
 * [googleWebClientId]: the environment's **web** OAuth client (Credential Manager `serverClientId`, so it is the
 * id_token `aud` the backend checks). A string resource that overrides the empty default in :feature:auth:ui and
 * :feature:settings:ui, which read it (docs/operations/SETUP_LOCAL_ALPHA.md C8).
 */
fun ApplicationProductFlavor.environment(name: String, apiBaseUrl: String, webBaseUrl: String, label: String, googleWebClientId: String) {
    dimension = "env"
    buildConfigField("String", "ENV_NAME", "\"$name\"")
    buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
    buildConfigField("String", "WEB_BASE_URL", "\"$webBaseUrl\"")
    resValue("string", "google_web_client_id", googleWebClientId)
    manifestPlaceholders["appLabel"] = label
    manifestPlaceholders["webHost"] = webBaseUrl.substringAfter("://")
}

// Git-ignored local.properties:
// - `tripbunch.apiBaseUrl=http://10.0.2.2:8080/v1` points debug builds at a local backend (optional).
// - `tripbunch.keystore.file=/abs/path.jks` + `tripbunch.keystore.alias` + `tripbunch.keystore.password` sign release
//   builds; without them release builds are unsigned. The key's SHA-256 is in trip-bunch-web/.well-known/assetlinks.json.
// - `tripbunch.mapsApiKey.alpha` / `tripbunch.mapsApiKey.prod`: Maps SDK for Android key of the flavor's Google Cloud
//   project (restricted to the package + SHA-1, API "Maps SDK for Android" only). Missing = the map renders grey.
val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
val localApiBaseUrl: String? = localProps.getProperty("tripbunch.apiBaseUrl")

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
            environment(
                "alpha", "https://alpha-api.tripbunchapp.com/v1", "https://alpha.tripbunchapp.com", "TripBunch α",
                googleWebClientId = "598559069780-hetpuhoa4tmtff14qidldq3024ferddg.apps.googleusercontent.com",
            )
            applicationIdSuffix = ".alpha"
            manifestPlaceholders["mapsApiKey"] = localProps.getProperty("tripbunch.mapsApiKey.alpha").orEmpty()
        }
        create("prod") {
            // Web client of Google Cloud project tripbunch-prod (docs/operations/SETUP_PROD.md P10).
            environment(
                "prod", "https://api.tripbunchapp.com/v1", "https://tripbunchapp.com", "TripBunch",
                googleWebClientId = "765891321917-0kph2bvadtd69c6ug1sb9pcl6d7e1drk.apps.googleusercontent.com",
            )
            manifestPlaceholders["mapsApiKey"] = localProps.getProperty("tripbunch.mapsApiKey.prod").orEmpty()
        }
    }
    signingConfigs {
        localProps.getProperty("tripbunch.keystore.file")?.let { path ->
            create("release") {
                storeFile = file(path)
                keyAlias = localProps.getProperty("tripbunch.keystore.alias")
                // keytool's default PKCS12 keystore uses one password for the store and the key.
                storePassword = localProps.getProperty("tripbunch.keystore.password")
                keyPassword = storePassword
            }
        }
    }
    buildTypes {
        // Build-type fields override flavor fields; release never sees the local override.
        debug {
            localApiBaseUrl?.let { buildConfigField("String", "API_BASE_URL", "\"$it\"") }
        }
        release {
            signingConfig = signingConfigs.findByName("release")
        }
    }
}

dependencies {
    implementation(project(":designsystem"))
    implementation(project(":core:model"))
    implementation(project(":core:sync"))
    implementation(project(":core:network"))
    implementation(project(":core:database"))

    // Composition root: the only module that sees data modules (CODING_RULES §2.1).
    listOf("user", "trip", "itinerary", "expense", "settlement", "history", "chat", "prep").forEach { domain ->
        implementation(project(":feature:$domain:domain"))
        implementation(project(":feature:$domain:data"))
    }
    listOf("auth", "trips", "itinerary", "expense", "stats", "members", "history", "settings", "sync", "update", "chat", "prep").forEach { feature ->
        implementation(project(":feature:$feature:ui"))
    }

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.lifecycle.process)
}
