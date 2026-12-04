plugins {
    alias(libs.plugins.garage.android.library)
    alias(libs.plugins.garage.android.compose)
}

android {
    namespace = "dev.namdev.garage.core.designsystem"
}

dependencies {
    api(libs.androidx.compose.material.icons.core)
}

dependencies {
    // Only for ErrorMessages: turning the domain's AppError into text the user can act on.
    implementation(project(":core:domain"))
}
