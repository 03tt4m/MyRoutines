package it.matteopinna.myroutines.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.ResValue
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** Android app module. AGP 9 compiles Kotlin itself, so no Kotlin Android plugin is applied. */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply("com.android.application")
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

            val version = appVersion
            val javaVersion = JavaVersion.toVersion(libs.findVersion("jvm-target").get().requiredVersion)

            // Static shortcuts name the app package in an XML resource, which has no manifest placeholders.
            extensions.configure<ApplicationAndroidComponentsExtension> {
                onVariants { variant ->
                    variant.resValues.put(
                        variant.makeResValueKey("string", "application_id"),
                        ResValue(variant.applicationId.get(), null),
                    )
                }
            }

            extensions.configure<ApplicationExtension> {
                namespace = "it.matteopinna.myroutines.android"
                compileSdk = libs.versionInt("android-compileSdk")
                defaultConfig {
                    applicationId = "it.matteopinna.myroutines"
                    minSdk = libs.versionInt("android-minSdk")
                    targetSdk = libs.versionInt("android-targetSdk")
                    versionCode = version.androidVersionCode
                    versionName = version.name
                }
                buildTypes {
                    getByName("debug") {
                        applicationIdSuffix = ".debug"
                        versionNameSuffix = "-debug"
                    }
                    getByName("release") {
                        isMinifyEnabled = true
                        isShrinkResources = true
                        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
                    }
                }
                compileOptions {
                    sourceCompatibility = javaVersion
                    targetCompatibility = javaVersion
                }
                buildFeatures {
                    compose = true
                    resValues = true
                }
                packaging {
                    resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
                }
            }
        }
}
