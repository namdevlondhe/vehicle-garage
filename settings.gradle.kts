pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "vehicle-garage"

include(":app")
include(":core:model")
include(":core:domain")
include(":core:testing")
include(":core:network")
include(":core:database")
include(":core:datastore")
include(":core:data")
include(":core:sync")
include(":core:designsystem")
include(":feature:garage")
include(":feature:addvehicle")
include(":feature:vehicledetail")
include(":feature:settings")
