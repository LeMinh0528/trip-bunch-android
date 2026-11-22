import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * Pure Kotlin/JVM module: :core:model, :core:money and every `:feature:<d>:domain`.
 * No Android, Room, HTTP client or UI on the classpath, so a domain that imports them fails to build (ADR-014 §5).
 */
class KotlinJvmConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        extensions.configure<JavaPluginExtension> {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
        configureKotlinCompile()
        dependencies {
            add("api", libs.lib("kotlinx-coroutines-core"))
            add("api", libs.lib("kotlinx-datetime"))
            add("testImplementation", libs.lib("kotlin-test"))
            add("testImplementation", libs.lib("junit"))
        }
    }
}
