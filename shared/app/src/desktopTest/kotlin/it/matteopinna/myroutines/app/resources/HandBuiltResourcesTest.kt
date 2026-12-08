package it.matteopinna.myroutines.app.resources

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Strings come from `Res.string`, never built by hand: a hand-built resource has no file behind it
 * and `stringResource()` throws as soon as it is drawn, closing the app.
 */
class HandBuiltResourcesTest {
    @Test
    fun noProductionCodeBuildsAStringResource() {
        val root =
            generateSequence(File("").absoluteFile) { it.parentFile }
                .first { File(it, "settings.gradle.kts").exists() }
        val sources =
            listOf("shared", "apps")
                .flatMap { File(root, it).walkTopDown().onEnter { dir -> dir.name != "build" }.toList() }
                .filter { it.extension == "kt" && "Test" !in it.relativeTo(root).invariantSeparatorsPath }
        assertTrue(sources.size > 100, "The scan found only ${sources.size} files")

        val constructor = Regex("""\b(StringResource|ResourceItem)\(""")
        val offenders =
            sources
                .filter { constructor.containsMatchIn(it.readText()) }
                .map { it.relativeTo(root).invariantSeparatorsPath }
        assertEquals(emptyList(), offenders)
    }
}
