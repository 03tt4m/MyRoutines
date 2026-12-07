package it.matteopinna.myroutines.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** Shared KMP module with Android and desktop (JVM) targets. */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.multiplatform")
            pluginManager.apply("com.android.kotlin.multiplatform.library")

            val jvmTarget = JvmTarget.fromTarget(libs.findVersion("jvm-target").get().requiredVersion)

            extensions.configure<KotlinMultiplatformExtension> {
                (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget> {
                    namespace = androidNamespace
                    compileSdk = libs.versionInt("android-compileSdk")
                    minSdk = libs.versionInt("android-minSdk")
                    compilerOptions { this.jvmTarget.set(jvmTarget) }
                }
                jvm("desktop") {
                    compilerOptions { this.jvmTarget.set(jvmTarget) }
                }

                compilerOptions {
                    freeCompilerArgs.add("-Xexpect-actual-classes")
                }
                sourceSets.configureEach {
                    languageSettings.optIn("kotlin.time.ExperimentalTime")
                    languageSettings.optIn("kotlin.uuid.ExperimentalUuidApi")
                }

                sourceSets.getByName("commonTest").dependencies {
                    implementation(kotlin("test"))
                    implementation(libs.library("kotlinx-coroutines-test"))
                    implementation(libs.library("turbine"))
                }
            }

            // Texts written by code follow the process language: tests expect Italian on any machine.
            tasks.withType<Test>().configureEach { systemProperty("user.language", "it") }
        }
}
