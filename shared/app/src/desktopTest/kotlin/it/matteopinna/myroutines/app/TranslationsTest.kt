package it.matteopinna.myroutines.app

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertTrue

/** Every Italian text has an English and a Spanish one with the same placeholders (ADR 0032). */
class TranslationsTest {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "gradlew").exists() }

    private val originals =
        root
            .walkTopDown()
            .onEnter { it.name != "build" && !it.name.startsWith(".") }
            .filter { it.name == "strings.xml" && it.parentFile.name == "values" }
            .toList()

    @Test
    fun englishAndSpanishAreComplete() {
        assertTrue(originals.size > 1, "No string files found under $root")
        val problems =
            originals.flatMap { original ->
                val italian = entries(original)
                listOf("en", "es").flatMap { language ->
                    val file = File(original.parentFile.parentFile, "values-$language/strings.xml")
                    val translated = if (file.exists()) entries(file) else emptyMap()
                    val name = file.relativeTo(root).path
                    (italian.keys - translated.keys).map { "$name: missing $it" } +
                        (translated.keys - italian.keys).map { "$name: unknown $it" } +
                        italian.keys
                            .intersect(translated.keys)
                            .filter { placeholders(italian.getValue(it)) != placeholders(translated.getValue(it)) }
                            .map { "$name: placeholders of $it" }
                }
            }
        assertTrue(problems.isEmpty(), problems.take(50).joinToString("\n"))
    }

    /** Name to text; a plural or an array counts as one entry holding all its items. */
    private fun entries(file: File): Map<String, String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val children = document.documentElement.childNodes
        return (0 until children.length)
            .mapNotNull { children.item(it) as? Element }
            .filter { it.getAttribute("translatable") != "false" }
            .associate { it.getAttribute("name") to it.textContent }
    }

    private fun placeholders(text: String): Set<String> =
        Regex("""%(\d+\$)?[ds]""").findAll(text).map { it.value }.toSet()
}
