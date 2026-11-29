package it.matteopinna.myroutines.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.desktop.DesktopExtension
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

/** Windows desktop app (Compose Desktop). Packaged as MSI; a portable folder comes from createDistributable. */
class DesktopApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")
            pluginManager.apply("org.jetbrains.compose")
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

            // No jvmTarget here: the app ships its own JDK 21 runtime, so Java and Kotlin both use
            // the build JDK's level. Shared modules stay on Java 17 for Android.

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
                        // Sync: loopback server for Google sign-in, elliptic-curve TLS for Google APIs.
                        modules("java.sql", "java.logging", "jdk.httpserver", "jdk.crypto.ec")
                        windows {
                            // Never change: Windows uses it to upgrade in place instead of installing side by side.
                            upgradeUuid = "4c1f7f0e-5d1b-4f7e-9a3e-2b6f0c9d8a71"
                            menuGroup = "MyRoutines"
                            // Install alongside the other apps (C:\Program Files\MyRoutines by default);
                            // the installer asks for elevation. dirChooser still lets the user pick a folder.
                            perUserInstall = false
                            dirChooser = true
                            shortcut = true
                            menu = true
                        }
                    }
                }
            }
        }
}
