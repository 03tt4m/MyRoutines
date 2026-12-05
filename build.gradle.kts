plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kmp.library) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.sqldelight) apply false
    alias(libs.plugins.spotless)
    alias(libs.plugins.detekt)
}

spotless {
    kotlin {
        target("**/*.kt")
        targetExclude("**/build/**")
        ktlint("1.8.0")
    }
    kotlinGradle {
        target("**/*.gradle.kts")
        targetExclude("**/build/**")
        ktlint("1.8.0")
    }
}

// One analysis for the whole repository, without type resolution: ./gradlew detekt (config/detekt).
detekt {
    source.setFrom("apps", "shared", "build-logic/convention/src")
    config.setFrom("config/detekt/detekt.yml")
    baseline = file("config/detekt/baseline.xml")
    buildUponDefaultConfig = true
    parallel = true
    basePath.set(rootDir)
}

// The analysis and the baseline must see the same files: generated code stays out of both.
tasks.withType<SourceTask>().matching { it.name.startsWith("detekt") }.configureEach {
    include("**/*.kt")
    exclude("**/build/**")
}

tasks.register("printVersion") {
    val version = providers.gradleProperty("myroutines.version")
    doLast { println(version.get()) }
}
