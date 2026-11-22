plugins {
    alias(libs.plugins.tripbunch.kotlin.jvm)
}

dependencies {
    api(project(":feature:expense:domain"))
    api(project(":feature:trip:domain"))
    api(project(":core:money"))
}
