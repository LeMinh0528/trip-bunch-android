package com.capybanana.tripbunch.app.di.feature

import com.capybanana.tripbunch.app.BuildConfig
import com.capybanana.tripbunch.app.di.AppData
import com.capybanana.tripbunch.feature.update.navigation.UpdateDeps

/** UpdateDeps for :feature:update:ui, built from the shared [AppData]. */
internal fun updateDeps(data: AppData): UpdateDeps = with(data) {
    UpdateDeps(appVersion = BuildConfig.VERSION_NAME, packageName = BuildConfig.APPLICATION_ID)
}
