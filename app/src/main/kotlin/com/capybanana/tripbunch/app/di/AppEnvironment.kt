package com.capybanana.tripbunch.app.di

import com.capybanana.tripbunch.app.BuildConfig

/**
 * Runtime environment of this build flavor (alpha / prod), see app/build.gradle.kts.
 * The only place that reads the env BuildConfig fields; everything else gets these values through AppContainer.
 * [apiBaseUrl] is for :core:network once it exists (TODO(api)).
 */
data class AppEnvironment(val name: String, val apiBaseUrl: String, val webBaseUrl: String) {
    companion object {
        fun fromBuildConfig() = AppEnvironment(BuildConfig.ENV_NAME, BuildConfig.API_BASE_URL, BuildConfig.WEB_BASE_URL)
    }
}
