package it.matteopinna.myroutines.app.architecture

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The current time and the zone of the user come from the injected `Clock` and `ZoneProvider`, so they
 * can be tested across midnight, daylight saving time and travel. Only the files listed here may read
 * them from the system.
 */
class TimeSourcesTest {
    private val allowed =
        setOf(
            // The two bindings.
            "CoreModule.kt",
            "ZoneProvider.kt",
            // The default of the driver factory, used by the database tests; the app passes the injected clock.
            "DesktopDatabaseModule.kt",
        )

    private val direct =
        Regex(
            """Clock\.System\b|currentSystemDefault\b|SystemZoneProvider\b""" +
                """|System\.currentTimeMillis\b|ZoneId\.systemDefault\b|TimeZone\.getDefault\b""" +
                """|(?:Instant|LocalDate|LocalDateTime|LocalTime|ZonedDateTime)\.now\(""",
        )

    private fun root(): File =
        generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    private fun productionSources(): List<File> =
        listOf("shared", "apps")
            .flatMap { File(root(), it).walkTopDown().onEnter { dir -> dir.name != "build" }.toList() }
            .filter { it.isFile && it.extension == "kt" }
            .filter { file ->
                val parts = file.invariantSeparatorsPath.substringAfter("/src/", "").substringBefore('/')
                parts == "main" || parts.endsWith("Main")
            }

    private fun usesIn(source: String): List<String> =
        direct
            .findAll(source)
            .map { it.value }
            .distinct()
            .toList()

    @Test
    fun productionCodeAsksTheInjectedClockAndZone() {
        val sources = productionSources()
        assertTrue(sources.any { "/apps/" in it.invariantSeparatorsPath }, "no app sources found")
        assertTrue(sources.any { "/commonMain/" in it.invariantSeparatorsPath }, "no shared sources found")

        val problems =
            sources
                .filterNot { it.name in allowed }
                .flatMap { file -> usesIn(file.readText()).map { "${file.name} uses $it" } }

        assertEquals(emptyList(), problems)
    }

    @Test
    fun aDirectUseIsRecognised() {
        val source = "val zone = TimeZone.currentSystemDefault()\nval now = Clock.System.now()"

        assertEquals(listOf("currentSystemDefault", "Clock.System"), usesIn(source))
        assertEquals(emptyList(), usesIn("val today = clock.today(zones.current())"))
    }
}
