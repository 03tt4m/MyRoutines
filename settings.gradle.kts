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

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "MyRoutines"

include(":apps:android")
include(":apps:desktop")
include(":shared:core")
include(":shared:database")
include(":shared:designsystem")
include(":shared:app")
include(":shared:notifications")
include(":shared:automation")
include(":shared:sync")
include(":shared:feature:tasks")
include(":shared:feature:projects")
include(":shared:feature:timer")
include(":shared:feature:routines")
include(":shared:feature:calendar")
include(":shared:feature:goals")
include(":shared:feature:analytics")
include(":shared:feature:search")
