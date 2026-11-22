plugins {
    alias(libs.plugins.tripbunch.kotlin.jvm)
}

dependencies {
    api(project(":core:model"))
    testImplementation(libs.kotlinx.serialization.json)
}
