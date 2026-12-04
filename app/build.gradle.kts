plugins {
    alias(libs.plugins.garage.android.application)
    alias(libs.plugins.garage.android.compose)
    alias(libs.plugins.garage.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "dev.namdev.garage"

    defaultConfig {
        applicationId = "dev.namdev.garage"
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Signed with the debug key so `assembleRelease` gives an installable APK for trying R8 output.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    implementation(project(":core:sync"))
    implementation(project(":core:designsystem"))
    implementation(project(":feature:garage"))
    implementation(project(":feature:addvehicle"))
    implementation(project(":feature:vehicledetail"))
    implementation(project(":feature:settings"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.hilt.work)
    ksp(libs.hilt.androidx.compiler)

    testImplementation(libs.junit)
}
