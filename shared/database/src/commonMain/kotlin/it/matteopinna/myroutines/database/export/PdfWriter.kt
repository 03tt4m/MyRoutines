package it.matteopinna.myroutines.database.export

private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val MARGIN = 40
private const val LEADING = 14
private const val FONT_SIZE = 10
private const val TITLE_SIZE = 13
private const val LINES_PER_PAGE = (PAGE_HEIGHT - 2 * MARGIN) / LEADING

/** Characters that surely fit a line of Helvetica 10 between the margins. */
private const val LINE_CHARS = 90
private const val FIRST_PAGE_OBJECT = 4
private const val OFFSET_DIGITS = 10
private const val OCTAL = 8
private const val OCTAL_DIGITS = 3

private val ASCII = ' '.code..'~'.code
private val LATIN = 0xA0..0xFF

/** Characters that Windows Latin puts outside the Latin-1 positions. */
@Suppress("MagicNumber")
private val TYPOGRAPHIC =
    mapOf('€' to 0x80, '…' to 0x85, '‘' to 0x91, '’' to 0x92, '“' to 0x93, '”' to 0x94, '–' to 0x96, '—' to 0x97)

/** One line of a document; [title] lines are larger. */
internal data class PdfLine(
    val text: String,
    val title: Boolean = false,
)

/**
 * A text-only A4 PDF with the built-in Helvetica font in the Windows Latin encoding, which covers the Italian,
 * English and Spanish letters; other characters show as "?".
 */
internal object PdfWriter {
    fun build(lines: List<PdfLine>): ByteArray {
        val pages = lines.flatMap(::wrap).chunked(LINES_PER_PAGE).ifEmpty { listOf(emptyList()) }
        val kids = pages.indices.joinToString(" ") { "${FIRST_PAGE_OBJECT + it * 2} 0 R" }
        val objects =
            mutableListOf(
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [$kids] /Count ${pages.size} >>",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>",
            )
        pages.forEachIndexed { index, page ->
            val content = content(page)
            objects +=
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH $PAGE_HEIGHT] " +
                "/Resources << /Font << /F1 3 0 R >> >> /Contents ${FIRST_PAGE_OBJECT + index * 2 + 1} 0 R >>"
            objects += "<< /Length ${content.length} >>\nstream\n$content\nendstream"
        }
        return assemble(objects)
    }

    private fun wrap(line: PdfLine): List<PdfLine> {
        val out = mutableListOf<PdfLine>()
        for (paragraph in line.text.split('\n')) {
            var rest = paragraph.trimEnd()
            while (rest.length > LINE_CHARS) {
                val space = rest.lastIndexOf(' ', LINE_CHARS)
                val cut = if (space > 0) space else LINE_CHARS
                out += line.copy(text = rest.take(cut))
                rest = rest.drop(cut).trimStart()
            }
            out += line.copy(text = rest)
        }
        return out
    }

    private fun content(lines: List<PdfLine>): String =
        lines.withIndex().joinToString("\n") { (index, line) ->
            val size = if (line.title) TITLE_SIZE else FONT_SIZE
            val y = PAGE_HEIGHT - MARGIN - (index + 1) * LEADING
            "BT /F1 $size Tf $MARGIN $y Td (${encode(line.text)}) Tj ET"
        }

    /** The text as a PDF string written with ASCII only, so that lengths in characters equal lengths in bytes. */
    private fun encode(text: String): String =
        buildString(text.length) {
            for (char in text) {
                val code = winAnsi(char)
                when {
                    char == '(' || char == ')' || char == '\\' -> append('\\').append(char)
                    code in ASCII -> append(code.toChar())
                    else -> append('\\').append(code.toString(OCTAL).padStart(OCTAL_DIGITS, '0'))
                }
            }
        }

    private fun winAnsi(char: Char): Int =
        when {
            char == '	' -> ' '.code
            char.code in ASCII || char.code in LATIN -> char.code
            else -> TYPOGRAPHIC[char] ?: '?'.code
        }

    private fun assemble(objects: List<String>): ByteArray {
        val out = StringBuilder("%PDF-1.4\n")
        val offsets =
            objects.mapIndexed { index, body ->
                val offset = out.length
                out.append("${index + 1} 0 obj\n").append(body).append("\nendobj\n")
                offset
            }
        val xref = out.length
        out.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { out.append(it.toString().padStart(OFFSET_DIGITS, '0')).append(" 00000 n \n") }
        out.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xref\n%%EOF\n")
        return out.toString().encodeToByteArray()
    }
}
