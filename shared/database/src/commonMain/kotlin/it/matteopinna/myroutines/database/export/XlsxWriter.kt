package it.matteopinna.myroutines.database.export

import it.matteopinna.myroutines.database.backup.TableData
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

private const val HEADER = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
private const val PACKAGE = "http://schemas.openxmlformats.org/package/2006"
private const val OFFICE = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
private const val MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
private const val SHEET_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml"

/** Excel limits: characters in a sheet name and in a cell. */
private const val MAX_SHEET_NAME = 31
private const val MAX_CELL = 32_767

/**
 * A plain .xlsx with one sheet per table. Texts are inline strings, so nothing is ever read as a formula.
 */
internal object XlsxWriter {
    fun build(tables: List<TableData>): ByteArray {
        val numbers = tables.indices.map { it + 1 }
        val files =
            buildMap {
                put("[Content_Types].xml", contentTypes(numbers))
                put("_rels/.rels", relationships(listOf("officeDocument" to "xl/workbook.xml")))
                put("xl/workbook.xml", workbook(sheetNames(tables.map { it.name })))
                put(
                    "xl/_rels/workbook.xml.rels",
                    relationships(numbers.map { "worksheet" to "worksheets/sheet$it.xml" }),
                )
                tables.forEachIndexed { index, table -> put("xl/worksheets/sheet${index + 1}.xml", sheet(table)) }
            }
        return ZipWriter.build(files.mapValues { (HEADER + it.value).encodeToByteArray() })
    }

    /** Table names cut to what Excel accepts, kept different from each other. */
    fun sheetNames(names: List<String>): List<String> {
        val used = mutableSetOf<String>()
        return names.map { name ->
            var candidate = name.take(MAX_SHEET_NAME)
            var number = 2
            while (!used.add(candidate.lowercase())) {
                val suffix = "~${number++}"
                candidate = name.take(MAX_SHEET_NAME - suffix.length) + suffix
            }
            candidate
        }
    }

    private fun contentTypes(numbers: List<Int>): String =
        """<Types xmlns="$PACKAGE/content-types">""" +
            """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
            """<Default Extension="xml" ContentType="application/xml"/>""" +
            """<Override PartName="/xl/workbook.xml" ContentType="$SHEET_TYPE.sheet.main+xml"/>""" +
            numbers.joinToString("") {
                """<Override PartName="/xl/worksheets/sheet$it.xml" ContentType="$SHEET_TYPE.worksheet+xml"/>"""
            } + "</Types>"

    private fun relationships(targets: List<Pair<String, String>>): String =
        """<Relationships xmlns="$PACKAGE/relationships">""" +
            targets.withIndex().joinToString("") { (index, target) ->
                """<Relationship Id="rId${index + 1}" Type="$OFFICE/${target.first}" Target="${target.second}"/>"""
            } + "</Relationships>"

    private fun workbook(names: List<String>): String =
        """<workbook xmlns="$MAIN" xmlns:r="$OFFICE"><sheets>""" +
            names.withIndex().joinToString("") { (index, name) ->
                """<sheet name="${escape(name)}" sheetId="${index + 1}" r:id="rId${index + 1}"/>"""
            } + "</sheets></workbook>"

    private fun sheet(table: TableData): String {
        val out = StringBuilder("""<worksheet xmlns="$MAIN"><sheetData>""")
        appendRow(out, table.columns.map { JsonPrimitive(it) })
        liveRows(table).forEach { appendRow(out, it) }
        return out.append("</sheetData></worksheet>").toString()
    }

    private fun appendRow(out: StringBuilder, cells: List<JsonPrimitive>) {
        out.append("<row>")
        cells.forEach { value ->
            when {
                value is JsonNull -> {
                    out.append("<c/>")
                }

                value.isString -> {
                    out.append("""<c t="inlineStr"><is><t xml:space="preserve">""")
                    out.append(escape(value.content.take(MAX_CELL))).append("</t></is></c>")
                }

                else -> {
                    out.append("<c><v>").append(value.content).append("</v></c>")
                }
            }
        }
        out.append("</row>")
    }

    /** XML escaping; control characters that XML forbids are dropped. */
    private fun escape(text: String): String =
        buildString(text.length) {
            for (char in text) {
                when (char) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\t', '\n', '\r' -> append(char)
                    else -> if (char >= ' ' && char < '￾') append(char)
                }
            }
        }
}
