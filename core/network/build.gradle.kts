plugins {
    alias(libs.plugins.tripbunch.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.openapi.generator)
}

android {
    namespace = "com.capybanana.tripbunch.core.network"
}

// Client generated from the copy of the spec repo's api/openapi.yaml (ADR-004, MOBILE §2). Never edit the output;
// update openapi.yaml (copied from the spec repo, see openapi.SOURCE) and rebuild.
val generatedDir = layout.buildDirectory.dir("generated/openapi")
openApiGenerate {
    generatorName.set("kotlin")
    library.set("jvm-okhttp4")
    inputSpec.set(file("openapi.yaml").absolutePath)
    outputDir.set(generatedDir.map { it.asFile.absolutePath })
    packageName.set("com.capybanana.tripbunch.core.network.generated")
    // Wipe the output first: a schema removed from the spec must not leave a stale generated model behind.
    cleanupOutput.set(true)
    configOptions.set(
        mapOf(
            "serializationLibrary" to "kotlinx_serialization",
            "dateLibrary" to "java8",
            "enumPropertyNaming" to "UPPERCASE",
            "omitGradleWrapper" to "true",
            "omitGradlePluginVersions" to "true",
        ),
    )
    // Free-form JSON (error details, change payloads) → JsonElement: kotlinx.serialization cannot serialize kotlin.Any.
    typeMappings.set(mapOf("AnyType" to "JsonElement"))
    importMappings.set(mapOf("JsonElement" to "kotlinx.serialization.json.JsonElement"))
    generateApiTests.set(false)
    generateModelTests.set(false)
    generateApiDocumentation.set(false)
    generateModelDocumentation.set(false)
}
android.sourceSets["main"].kotlin.srcDir(generatedDir.map { it.dir("src/main/kotlin") })
tasks.named("preBuild") { dependsOn(tasks.named("openApiGenerate")) }

dependencies {
    api(project(":core:model"))
    api(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.datastore.preferences)
}
