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
            api(projects.shared.automation)
            implementation(projects.shared.feature.tasks)
            implementation(projects.shared.feature.projects)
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

// RepositoryEncodingTest reads text files from the whole repository: unless they are declared here,
// Gradle reports the test as up to date after a change to a document or to another module.
tasks.withType<Test>().matching { it.name == "desktopTest" }.configureEach {
    inputs
        .files(
            fileTree(rootDir) {
                listOf("bat", "html", "json", "kt", "kts", "md", "pro", "properties", "rules")
                    .plus(listOf("sh", "sq", "sqm", "toml", "txt", "xml", "yaml", "yml"))
                    .forEach { include("**/*.$it") }
                include("**/.editorconfig", "**/.gitattributes", "**/.gitignore", "**/LICENSE", "**/gradlew")
                exclude("**/build/**", "**/node_modules/**", "**/local.properties")
                exclude("**/.git/**", "**/.gradle/**", "**/.kotlin/**", "**/.idea/**", "**/.vscode/**", "**/.claude/**")
            },
        ).withPropertyName("repositoryTextFiles")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
