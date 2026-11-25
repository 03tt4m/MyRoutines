package it.matteopinna.myroutines.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.versionInt(alias: String): Int = findVersion(alias).get().requiredVersion.toInt()

internal fun VersionCatalog.library(alias: String) = findLibrary(alias).get()

internal val Project.appVersion: AppVersion
    get() = AppVersion.parse(providers.gradleProperty("myroutines.version").get())

/** Android namespace derived from the Gradle path, e.g. :shared:feature:tasks -> it.matteopinna.myroutines.feature.tasks */
internal val Project.androidNamespace: String
    get() =
        "it.matteopinna.myroutines." +
            path
                .removePrefix(":")
                .removePrefix("shared:")
                .replace(':', '.')
                .replace('-', '_')
