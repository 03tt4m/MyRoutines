package it.matteopinna.myroutines.app.resources

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Guards the Compose string resources against double-encoded UTF-8 ("AttivitÃ " instead of "Attività"),
 * which shows up as garbled accents in the app.
 */
class StringResourcesEncodingTest {
    private val mojibake = Regex("[ÂÃâ][\u0080-¿Œ-ƒˆ-˜–-›€™]")

    @Test
    fun stringResourcesKeepTheirAccents() {
        val files =
            repositoryRoot()
                .walkTopDown()
                .onEnter { it.name !in setOf("build", ".git", ".gradle", "node_modules") }
                .filter { it.name == "strings.xml" && it.parentFile.parentFile.name == "composeResources" }
                .toList()
        assertTrue(files.isNotEmpty(), "No Compose strings.xml found")

        val broken =
            files.flatMap { file ->
                file.readLines(Charsets.UTF_8).mapIndexedNotNull { index, line ->
                    if (mojibake.containsMatchIn(line) || '�' in line) "${file.path}:${index + 1}" else null
                }
            }
        if (broken.isNotEmpty()) fail("Garbled accents in:\n" + broken.joinToString("\n"))
    }

    private fun repositoryRoot(): File =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }
}
