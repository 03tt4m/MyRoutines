plugins {
    alias(libs.plugins.myroutines.kmp.compose)
    alias(libs.plugins.kotlin.serialization)
}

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
            implementation(libs.compose.ui.backhandler)
        }
        getByName("desktopTest").dependencies {
            implementation(libs.sqldelight.sqlite.driver)
        }
    }
}

// Ensure generated Compose resources are visible to Kotlin compiler
kotlin {
    sourceSets.getByName("commonMain").kotlin.srcDir(
        file("build/generated/compose/resourceGenerator/kotlin/commonMainResourceAccessors"),
    )
}

compose.resources {
    packageOfResClass = "it.matteopinna.myroutines.feature.tasks.resources"
}
