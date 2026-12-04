plugins {
    alias(libs.plugins.garage.android.feature)
}

android {
    namespace = "dev.namdev.garage.feature.settings"
}

dependencies {
    // Asks for the notification permission when recall checks are switched on.
    implementation(libs.androidx.activity.compose)
}
