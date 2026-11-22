package com.capybanana.tripbunch.feature.update.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import com.capybanana.tripbunch.feature.update.forceupdate.ForceUpdateRoute as ForceUpdateEntry

/** SCR-030; :app makes it the only destination while the 426 flag is set (FR-USER-17). */
@Serializable
data object ForceUpdateRoute

class UpdateDeps(val appVersion: String, val packageName: String)

fun NavGraphBuilder.updateGraph(deps: UpdateDeps) {
    composable<ForceUpdateRoute> { ForceUpdateEntry(deps.packageName) }
}
