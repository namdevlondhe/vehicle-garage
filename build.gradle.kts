import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.getSupportedKotlinVersion

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.detekt)
}

// One detekt configuration for every module.
subprojects {
    apply(plugin = "io.gitlab.arturbosch.detekt")

    extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
        buildUponDefaultConfig = true
        config.setFrom(rootProject.files("config/detekt/detekt.yml"))
    }

    tasks.withType<Detekt>().configureEach {
        jvmTarget = "17"
        reports {
            html.required.set(true)
            xml.required.set(false)
        }
    }

    // Detekt must run with the Kotlin version it was compiled against.
    configurations.matching { it.name == "detekt" }.all {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.jetbrains.kotlin") {
                useVersion(getSupportedKotlinVersion())
            }
        }
    }
}

// One task for every unit test: `testDebugUnitTest` in Android modules, `test` in the pure-Kotlin ones
// (plain `test` would also run Android release unit tests, which need nothing extra but double the time).
tasks.register("unitTests") {
    group = "verification"
    description = "Runs the unit tests of every module: JVM, Robolectric and Compose UI."
    subprojects.forEach { module ->
        dependsOn(
            module.tasks.matching { task ->
                task.name == "testDebugUnitTest" ||
                    (task.name == "test" && !module.plugins.hasPlugin("com.android.base"))
            },
        )
    }
}
