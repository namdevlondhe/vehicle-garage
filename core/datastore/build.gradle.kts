plugins {
    alias(libs.plugins.garage.android.library)
    alias(libs.plugins.garage.android.hilt)
}

android {
    namespace = "dev.namdev.garage.core.datastore"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.turbine)
}
