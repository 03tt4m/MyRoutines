package it.matteopinna.myroutines.app.accessibility

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Screen readers announce what a row does only when it says its role (ADR 0028). Every `clickable` of the
 * shared screens must name one; use `toggleable` or `selectable` where the row has a state.
 */
class ClickableRoleTest {
    private val clickable = Regex("""\.(combinedClickable|clickable)\s*[({]""")

    @Test
    fun everyClickableSaysItsRole() {
        val shared = File(repositoryRoot(), "shared")
        val sources =
            shared
                .walkTopDown()
                .onEnter { it.name != "build" }
                .filter { it.extension == "kt" && "commonMain" in it.invariantSeparatorsPath }
                .toList()
        assertTrue(sources.size > MIN_SOURCES, "Only ${sources.size} sources scanned")

        val missing =
            sources.flatMap { file ->
                val text = file.readText()
                clickable
                    .findAll(text)
                    .filterNot { "role =" in argumentsAt(text, it.range.last) }
                    .map { match ->
                        val line = text.take(match.range.first).count { it == '\n' } + 1
                        "${file.relativeTo(shared).invariantSeparatorsPath}:$line"
                    }.toList()
            }
        assertEquals(emptyList(), missing, "Add role = Role.Button (or another role) to these")
    }

    /** The text between the parentheses opened at [open]; empty for a bare trailing lambda. */
    private fun argumentsAt(text: String, open: Int): String {
        if (text[open] != '(') return ""
        var depth = 0
        for (index in open until text.length) {
            if (text[index] == '(') depth++
            if (text[index] == ')' && --depth == 0) return text.substring(open, index)
        }
        return ""
    }

    private fun repositoryRoot(): File =
        generateSequence(File(".").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    private companion object {
        const val MIN_SOURCES = 200
    }
}
