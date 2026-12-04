plugins {
    alias(libs.plugins.garage.android.library)
    alias(libs.plugins.garage.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "dev.namdev.garage.core.network"
    buildFeatures.buildConfig = true
    defaultConfig {
        buildConfigField("String", "VPIC_URL", "\"https://vpic.nhtsa.dot.gov/api/vehicles/\"")
        buildConfigField("String", "RECALLS_URL", "\"https://api.nhtsa.gov/\"")
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.okhttp.mockwebserver)
}
