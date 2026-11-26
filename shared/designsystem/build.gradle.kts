plugins {
    alias(libs.plugins.myroutines.kmp.compose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.shared.core)
            implementation(libs.compose.material.icons.core)
        }
    }
}

compose.resources {
    packageOfResClass = "it.matteopinna.myroutines.designsystem.resources"
}
