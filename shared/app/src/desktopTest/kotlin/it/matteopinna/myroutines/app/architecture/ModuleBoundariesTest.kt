package it.matteopinna.myroutines.app.architecture

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The module boundaries of ADR 0002, checked on build files and imports. Dependencies go one way,
 * app, feature, database and design system, core; the only feature that may use another is projects,
 * which extends tasks (ADR 0018). A new dependency between modules is an architecture decision:
 * change the ADR first, then the table here.
 */
class ModuleBoundariesTest {
    private val allowed: Map<String, Set<String>> =
        buildMap {
            put("core", emptySet())
            put("database", setOf("core"))
            put("designsystem", setOf("core"))
            put("notifications", setOf("core", "database", "designsystem"))
            put("automation", setOf("core", "database", "designsystem", "notifications"))
            put("sync", setOf("core", "database", "designsystem"))
            val base = setOf("core", "database", "designsystem")
            listOf("analytics", "goals", "search").forEach { put("feature.$it", base) }
            listOf("calendar", "routines", "tasks", "timer").forEach { put("feature.$it", base + "notifications") }
            put("feature.projects", base + "notifications" + "feature.tasks")
        }

    private val dependency = Regex("""projects\.shared\.((?:feature\.)?[a-z]+)""")
    private val import =
        Regex("""(?m)^import it\.matteopinna\.myroutines\.(feature\.[a-z]+|app|notifications|automation|sync)\b""")

    private fun root(): File =
        generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    private fun directory(module: String) = File(root(), "shared/" + module.replace('.', '/'))

    private fun forbidden(module: String, found: Sequence<String>): List<String> =
        found.filter { it != module && it !in allowed.getValue(module) }.distinct().toList()

    private fun dependenciesIn(buildFile: String) = dependency.findAll(buildFile).map { it.groupValues[1] }

    private fun importsIn(source: String) = import.findAll(source).map { it.groupValues[1] }

    @Test
    fun everySharedModuleHasARule() {
        val shared = File(root(), "settings.gradle.kts").readText()
        val modules =
            Regex("""include\(":shared:([a-z:]+)"\)""")
                .findAll(shared)
                .map { it.groupValues[1].replace(':', '.') }
                .toSet()

        // The app module wires everything together and may depend on any of them.
        assertEquals(modules - "app", allowed.keys)
    }

    @Test
    fun buildFilesDeclareOnlyAllowedDependencies() {
        val problems =
            allowed.keys.flatMap { module ->
                val buildFile = File(directory(module), "build.gradle.kts").readText()
                forbidden(module, dependenciesIn(buildFile)).map { "$module depends on $it" }
            }

        assertEquals(emptyList(), problems)
    }

    @Test
    fun sourcesImportOnlyAllowedModules() {
        val problems =
            allowed.keys.flatMap { module ->
                val sources =
                    File(directory(module), "src")
                        .walkTopDown()
                        .filter { it.isFile && it.extension == "kt" }
                        .toList()
                assertTrue(sources.isNotEmpty(), "no sources found for $module")
                sources.flatMap { file ->
                    forbidden(module, importsIn(file.readText())).map { "${file.name} in $module imports $it" }
                }
            }

        assertEquals(emptyList(), problems)
    }

    @Test
    fun aBrokenBoundaryIsRecognised() {
        val build = "implementation(projects.shared.core)\nimplementation(projects.shared.feature.projects)"
        val source =
            """
            import it.matteopinna.myroutines.feature.tasks.domain.Task
            import it.matteopinna.myroutines.feature.projects.domain.Anything
            import it.matteopinna.myroutines.app.App
            """.trimIndent()

        assertEquals(listOf("feature.projects"), forbidden("feature.tasks", dependenciesIn(build)))
        assertEquals(listOf("feature.projects", "app"), forbidden("feature.tasks", importsIn(source)))
        assertEquals(listOf("app"), forbidden("feature.projects", importsIn(source)))
    }
}
