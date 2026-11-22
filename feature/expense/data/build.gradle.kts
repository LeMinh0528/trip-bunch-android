plugins {
    alias(libs.plugins.tripbunch.android.library)
}

android {
    namespace = "com.capybanana.tripbunch.expense.data"
}

dependencies {
    api(project(":feature:expense:domain"))
}
