plugins {
    alias(libs.plugins.tripbunch.android.feature.ui)
}

android {
    namespace = "com.capybanana.tripbunch.feature.expense"
}

dependencies {
    implementation(project(":feature:expense:domain"))
    implementation(project(":feature:settlement:domain"))
    implementation(project(":feature:itinerary:domain"))
    implementation(project(":feature:trip:domain"))
    implementation(project(":core:money"))
    implementation(project(":core:sync"))
}
