plugins {
    alias(libs.plugins.tripbunch.android.library)
}

android {
    namespace = "com.capybanana.tripbunch.expense.data"
}

dependencies {
    api(project(":feature:expense:domain"))
    implementation(project(":core:network"))
    implementation(project(":core:database"))
    implementation(project(":core:sync"))
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.kotlin.test)
}
