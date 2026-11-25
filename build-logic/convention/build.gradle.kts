plugins {
    `kotlin-dsl`
}

group = "it.matteopinna.myroutines.buildlogic"

kotlin {
    jvmToolchain(21)
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.gradle.plugin)
    compileOnly(libs.compose.compiler.gradle.plugin)
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "myroutines.kmp.library"
            implementationClass = "it.matteopinna.myroutines.buildlogic.KmpLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = "myroutines.kmp.compose"
            implementationClass = "it.matteopinna.myroutines.buildlogic.KmpComposeConventionPlugin"
        }
        register("androidApplication") {
            id = "myroutines.android.application"
            implementationClass = "it.matteopinna.myroutines.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("desktopApplication") {
            id = "myroutines.desktop.application"
            implementationClass = "it.matteopinna.myroutines.buildlogic.DesktopApplicationConventionPlugin"
        }
    }
}
