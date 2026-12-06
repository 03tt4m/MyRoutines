plugins {
    alias(libs.plugins.myroutines.kmp.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Shared infrastructure, not a feature (ADR 0002, ADR 0023): automation rules, their engine and their screen.
// It takes part in the passes of the reminders engine and reaches the features only through the ports in
// shared/core, so it depends on no feature.
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.database)
            implementation(projects.shared.designsystem)
            implementation(projects.shared.notifications)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.compose.material.icons.core)
        }
        getByName("desktopTest").dependencies {
            implementation(libs.sqldelight.sqlite.driver)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose.resources {
    packageOfResClass = "it.matteopinna.myroutines.automation.resources"
}
