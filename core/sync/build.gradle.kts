plugins {
    alias(libs.plugins.tripbunch.android.library)
}

android {
    namespace = "com.capybanana.tripbunch.core.sync"
}

dependencies {
    api(project(":core:model"))
    // Data modules plug into the engine with JSON change payloads (SyncParticipant).
    api(libs.kotlinx.serialization.json)
    // Engine internals only: presentation sees SyncRepository, never Room or the API client (ADR-014 §2.3).
    implementation(project(":core:database"))
    implementation(project(":core:network"))
}
