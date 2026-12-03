package it.matteopinna.myroutines.app.resources

import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Keeps every text file of the repository in UTF-8 without BOM and free of double encoding
 * (an accented letter saved twice, which shows up garbled in the app and in the documents).
 *
 * The markers are written as escapes, so that this file passes its own check.
 * The scanned files are also declared as inputs of `desktopTest` in `shared/app/build.gradle.kts`.
 */
class RepositoryEncodingTest {
    private val utf8Bom = bytes(0xEF, 0xBB, 0xBF)

    private val doubleEncoding =
        Regex(
            listOf(
                // UTF-8 read as Windows-1252 or Latin-1.
                "[\u00C2\u00C3\u00E2][\u0080-\u00BF\u0152-\u0192\u02C6-\u02DC\u2013-\u203A\u20AC\u2122]",
                "\u00C3[\u00C0-\u00D6\u00D8-\u00F6\u00F8-\u00FF]",
                // UTF-8 read as code page 437 or 850.
                "[\u251C\u252C]",
                "\u00D4\u00C7",
                "\u0393\u00C7",
                // Replacement character left by a lossy conversion.
                "\uFFFD",
            ).joinToString("|"),
        )

    private val textExtensions =
        setOf("bat", "html", "json", "kt", "kts", "md", "pro", "properties", "rules") +
            setOf("sh", "sq", "sqm", "toml", "txt", "xml", "yaml", "yml")

    private val textFileNames = setOf(".editorconfig", ".gitattributes", ".gitignore", "LICENSE", "gradlew")

    @Test
    fun repositoryTextFilesAreCleanUtf8() {
        val root = repositoryRoot()
        val files = textFiles(root).associateBy { it.relativeTo(root).invariantSeparatorsPath }
        // Guards against a filter that silently stops looking at part of the repository.
        val sentinels =
            listOf(
                ".github/workflows/release.yml",
                "CHANGELOG.md",
                "gradle.properties",
                "docs/REGOLE.md",
                "shared/database/src/commonMain/sqldelight/it/matteopinna/myroutines/database/Task.sq",
                "shared/app/src/commonMain/composeResources/values/strings.xml",
            )
        assertEquals(emptyList(), sentinels.filterNot { it in files }, "Files missing from the scan")

        val broken =
            files.flatMap { (path, file) -> encodingProblems(file.readBytes()).map { "$path: $it" } }
        if (broken.isNotEmpty()) {
            fail("Encoding problems (files must be UTF-8 without BOM):\n" + broken.joinToString("\n"))
        }
    }

    @Test
    fun cleanTextPasses() {
        val clean =
            listOf(
                "",
                "a",
                "ab",
                "Attivit\u00E0, perch\u00E9, cos\u00EC, pi\u00F9, \u00C8 gi\u00E0 l\u00EC",
                "\u00A7 3, 20 \u20AC, 5 \u00B0C, \u2019 \u2014 \u2026 \u2713",
                // Legitimate words with the letters that also start a double encoding.
                "S\u00E3o Paulo, \u00E2me, ch\u00E2teau",
                "riga uno\r\nriga due\n",
                "fuori dal piano base: \uD83D\uDE00",
            )
        clean.forEach { assertEquals(emptyList(), encodingProblems(it.encodeToByteArray()), it) }
    }

    @Test
    fun byteOrderMarkIsRejectedAtTheStartAndInside() {
        assertProblem("line 1: byte order mark", utf8Bom)
        assertProblem("line 1: byte order mark", utf8Bom + "name: Release".encodeToByteArray())
        assertProblem("line 2: byte order mark", "uno\n\uFEFFdue".encodeToByteArray())
    }

    @Test
    fun utf16IsRejectedWithAndWithoutByteOrderMark() {
        val text = "Attivit\u00E0"
        assertProblem("UTF-16", bytes(0xFF, 0xFE) + text.toByteArray(Charsets.UTF_16LE))
        assertProblem("UTF-16", bytes(0xFE, 0xFF) + text.toByteArray(Charsets.UTF_16BE))
        assertProblem("NUL byte", "abc".toByteArray(Charsets.UTF_16LE))
        assertProblem("NUL byte", "abc".toByteArray(Charsets.UTF_16BE))
    }

    @Test
    fun invalidUtf8IsRejected() {
        // An accented letter saved with the Windows code page, and a sequence cut in half.
        assertProblem("not valid UTF-8", "citt\u00E0".toByteArray(charset("windows-1252")))
        assertProblem("not valid UTF-8", bytes(0x61, 0xC3))
    }

    @Test
    fun doubleEncodingIsRejectedWithItsLine() {
        val samples =
            listOf(
                // Windows-1252: e grave, a grave, section sign, apostrophe, dash, e grave capital.
                "\u00C3\u00A8",
                "\u00C3\u00A0",
                "\u00C2\u00A7",
                "\u00E2\u20AC\u2122",
                "\u00E2\u20AC\u201C",
                "\u00C3\u02C6",
                "\u00C3\u00C9",
                // Code pages 437 and 850.
                "\u252C\u00BA",
                "\u251C\u00E1",
                "\u00D4\u00C7\u00D6",
                "\uFFFD",
            )
        samples.forEach { assertProblem("line 3: double encoding", "uno\ndue\ntre $it".encodeToByteArray()) }
    }

    @Test
    fun doubleEncodingProducedByARealRoundTripIsRejected() {
        val characters =
            listOf("\u00E0", "\u00E8", "\u00E9", "\u00EC", "\u00F2", "\u00F9", "\u00C8", "\u00A7", "\u2019")
        listOf("windows-1252", "IBM850", "IBM437").forEach { codePage ->
            characters.forEach { character ->
                val garbled = String(character.encodeToByteArray(), charset(codePage))
                assertTrue(encodingProblems(garbled.encodeToByteArray()).isNotEmpty(), "$codePage: $garbled")
            }
        }
    }

    private fun assertProblem(
        expected: String,
        content: ByteArray,
    ) {
        val problems = encodingProblems(content)
        assertTrue(problems.any { expected in it }, "Expected \"$expected\", found $problems")
    }

    private fun encodingProblems(content: ByteArray): List<String> {
        if (content.startsWith(bytes(0xFF, 0xFE)) || content.startsWith(bytes(0xFE, 0xFF))) {
            return listOf("saved as UTF-16")
        }
        if (0.toByte() in content) return listOf("contains a NUL byte (UTF-16 without BOM, or a binary file)")
        val text =
            try {
                Charsets.UTF_8
                    .newDecoder()
                    .decode(ByteBuffer.wrap(content))
                    .toString()
            } catch (_: CharacterCodingException) {
                return listOf("not valid UTF-8")
            }
        return text.lines().flatMapIndexed { index, line ->
            listOfNotNull(
                "line ${index + 1}: byte order mark (BOM)".takeIf { '\uFEFF' in line },
                "line ${index + 1}: double encoding".takeIf { doubleEncoding.containsMatchIn(line) },
            )
        }
    }

    private fun textFiles(root: File): List<File> =
        root
            .walkTopDown()
            .onEnter { it == root || !isSkippedDirectory(it.name) }
            .filter { it.isFile && it.name != "local.properties" }
            .filter { it.extension in textExtensions || it.name in textFileNames }
            .toList()

    // Build outputs and local tool folders; ".github" is the only hidden folder under version control.
    private fun isSkippedDirectory(name: String): Boolean =
        name == "build" || name == "node_modules" || (name.startsWith(".") && name != ".github")

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
        size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }

    private fun bytes(vararg values: Int): ByteArray = ByteArray(values.size) { values[it].toByte() }

    private fun repositoryRoot(): File =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }
}
