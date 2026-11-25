package it.matteopinna.myroutines.buildlogic

import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.desktop.DesktopExtension
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/** Windows desktop app (Compose Desktop). Packaged as MSI; a portable folder comes from createDistributable. */
class DesktopApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")
            pluginManager.apply("org.jetbrains.compose")
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

            extensions.configure<KotlinJvmProjectExtension> {
                compilerOptions {
                    jvmTarget.set(JvmTarget.fromTarget(libs.findVersion("jvm-target").get().requiredVersion))
                }
            }

            val version = appVersion
            extensions.getByType<ComposeExtension>().extensions.configure<DesktopExtension> {
                application {
                    mainClass = "it.matteopinna.myroutines.desktop.MainKt"
                    jvmArgs += "-Dmyroutines.version=${version.name}"
                    nativeDistributions {
                        targetFormats(TargetFormat.Msi)
                        packageName = "MyRoutines"
                        packageVersion = version.desktopPackageVersion
                        description = "MyRoutines"
                        vendor = "Matteo Pinna"
                        modules("java.sql")
                        windows {
                            // Never change: Windows uses it to upgrade in place instead of installing side by side.
                            upgradeUuid = "4c1f7f0e-5d1b-4f7e-9a3e-2b6f0c9d8a71"
                            menuGroup = "MyRoutines"
                            perUserInstall = true
                            dirChooser = true
                            shortcut = true
                            menu = true
                        }
                    }
                }
            }
        }
}
