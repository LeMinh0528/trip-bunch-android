pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "TripBunch"

include(":app")
include(":designsystem")
include(":core:model", ":core:money", ":core:database", ":core:network", ":core:sync")

// Business domains for 1.0.0 (ADR-014 §2.3).
listOf("user", "trip", "itinerary", "expense", "settlement", "history", "chat", "prep").forEach { domain ->
    include(":feature:$domain:domain", ":feature:$domain:data")
}

// UI features for 1.0.0 (MOBILE §5).
listOf("auth", "trips", "itinerary", "expense", "stats", "members", "history", "settings", "sync", "update", "chat", "prep").forEach { feature ->
    include(":feature:$feature:ui")
}
