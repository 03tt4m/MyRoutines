package it.matteopinna.myroutines.database.export

/** One record of a delimited file, with the line it starts on. */
internal data class DelimitedRecord(
    val line: Int,
    val cells: List<String>,
)

/**
 * CSV as RFC 4180 describes it: quoted cells may hold the separator, quotes (doubled) and line breaks. The
 * separator is the one the header uses more, comma or semicolon. Empty lines are skipped. Null when a quote
 * is left open.
 */
internal fun readDelimited(text: String): List<DelimitedRecord>? {
    val header = text.substringBefore('\n')
    val separator = if (header.count { it == ';' } > header.count { it == ',' }) ';' else ','
    return DelimitedReader(text, separator).read()
}

private class DelimitedReader(
    private val text: String,
    private val separator: Char,
) {
    private val records = mutableListOf<DelimitedRecord>()
    private var cells = mutableListOf<String>()
    private val cell = StringBuilder()
    private var quoted = false
    private var line = 1
    private var start = 1
    private var index = 0

    fun read(): List<DelimitedRecord>? {
        while (index < text.length) {
            if (quoted) readQuoted(text[index]) else readPlain(text[index])
            index++
        }
        if (quoted) return null
        endRecord()
        return records
    }

    private fun readQuoted(char: Char) {
        when {
            char != '"' -> {
                if (char == '\n') line++
                cell.append(char)
            }

            text.getOrNull(index + 1) == '"' -> {
                cell.append('"')
                index++
            }

            else -> {
                quoted = false
            }
        }
    }

    private fun readPlain(char: Char) {
        when {
            char == '"' && cell.isEmpty() -> {
                quoted = true
            }

            char == separator -> {
                endCell()
            }

            char == '\n' -> {
                endRecord()
                line++
                start = line
            }

            char != '\r' -> {
                cell.append(char)
            }
        }
    }

    private fun endCell() {
        cells.add(cell.toString())
        cell.clear()
    }

    private fun endRecord() {
        endCell()
        if (cells.any { it.isNotBlank() }) records.add(DelimitedRecord(start, cells))
        cells = mutableListOf()
    }
}
