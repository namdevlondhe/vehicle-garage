// Test doubles shared by the domain and feature tests: in-memory repositories and a main-dispatcher rule.
plugins {
    alias(libs.plugins.garage.jvm.library)
}

dependencies {
    api(project(":core:domain"))
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
}
