plugins {
    alias(libs.plugins.myroutines.kmp.compose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.shared.core)
            api(projects.shared.database)
            api(projects.shared.designsystem)
            api(projects.shared.notifications)
            implementation(projects.shared.feature.tasks)
            implementation(projects.shared.feature.timer)
            implementation(projects.shared.feature.routines)
            implementation(projects.shared.feature.calendar)
            implementation(projects.shared.feature.goals)
            implementation(projects.shared.feature.analytics)
            implementation(projects.shared.feature.search)
            api(projects.shared.sync)
            api(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.compose.material.icons.core)
            implementation(libs.compose.ui.backhandler)
        }
    }
}

compose.resources {
    packageOfResClass = "it.matteopinna.myroutines.app.resources"
}
