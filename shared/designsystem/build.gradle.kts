plugins {
    alias(libs.plugins.myroutines.kmp.compose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.shared.core)
        }
    }
}

compose.resources {
    packageOfResClass = "it.matteopinna.myroutines.designsystem.resources"
}
