package it.matteopinna.myroutines.core.rule

import it.matteopinna.myroutines.core.work.Energy
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Serializes a [RuleNode] to a compact text (spec §3/§4, ADR 0012) without external dependencies, so it can
 * live in `shared/core`. Empty = no rule. A malformed value decodes to null (treated as no rule).
 *
 * Format: leaf `L<cond>` (optionally `L<cond>#<tag>`), group `G<AND|OR>(<child>;<child>)`, not `N(<child>)`;
 * conditions `S`/`F`/`P`/`E`/`T`/`C`/`H`/`D`/`X` followed by their argument (profiles/places/values
 * comma-separated). The optional `#tag` on a leaf carries generic metadata (the dependency kind) and is
 * ignored by the evaluator. Inside values `%`, `,`, `;`, `)` and `#` are written as `%XX`, so text the user
 * typed cannot close a group; texts saved before this, without those characters, read the same.
 */
object RuleNodeCodec {
    fun encode(node: RuleNode?): String = node?.let(::encodeNode).orEmpty()

    fun decode(raw: String?): RuleNode? =
        raw
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { parseNode(it, 0) }.getOrNull() }
            ?.takeIf { it.second == raw.length }
            ?.first

    private fun encodeNode(node: RuleNode): String =
        when (node) {
            is RuleNode.Leaf -> {
                "L" + encodeCondition(node.condition) + (node.tag?.let { "#$it" }.orEmpty())
            }

            is RuleNode.Group -> {
                "G" + node.operator.name + "(" + node.children.joinToString(";") { encodeNode(it) } +
                    ")"
            }

            is RuleNode.Not -> {
                "N(" + encodeNode(node.child) + ")"
            }
        }

    private fun encodeCondition(condition: RuleCondition): String =
        when (condition) {
            is RuleCondition.StateIs -> "S${condition.entityId}:${condition.state}"
            is RuleCondition.FieldIs -> "F${condition.entityId}:${condition.fieldId}:${list(condition.values)}"
            is RuleCondition.ProfileIs -> "P" + list(condition.profiles)
            is RuleCondition.EnergyIs -> "E" + condition.energy.name
            is RuleCondition.AfterTime -> "T" + condition.time.toString()
            is RuleCondition.Completed -> "C" + condition.entityId
            is RuleCondition.PlaceIs -> "H" + list(condition.places)
            is RuleCondition.CalendarEventOn -> "D" + condition.day.toString()
            is RuleCondition.IsClosed -> "X" + condition.entityId
        }

    private fun parseNode(s: String, start: Int): Pair<RuleNode, Int> =
        when (s[start]) {
            'L' -> {
                val (cond, afterCond) = parseCondition(s, start + 1)
                // Optional `#tag` metadata (e.g. the dependency kind); the evaluator ignores it.
                if (afterCond < s.length && s[afterCond] == '#') {
                    val end = s.indexOfAny(charArrayOf(';', ')'), afterCond + 1).let { if (it < 0) s.length else it }
                    RuleNode.Leaf(cond, s.substring(afterCond + 1, end)) to end
                } else {
                    RuleNode.Leaf(cond) to afterCond
                }
            }

            'G' -> {
                parseGroup(s, start + 1)
            }

            'N' -> {
                val (child, afterChild) = parseNode(s, start + 2)
                require(s[afterChild] == ')')
                RuleNode.Not(child) to afterChild + 1
            }

            else -> {
                error("bad node")
            }
        }

    private fun parseGroup(s: String, start: Int): Pair<RuleNode, Int> {
        val operator = if (s.startsWith("AND", start)) RuleOperator.AND else RuleOperator.OR
        var index = s.indexOf('(', start) + 1
        val children = mutableListOf<RuleNode>()
        if (s[index] != ')') {
            var parsed = parseNode(s, index)
            children += parsed.first
            while (s[parsed.second] == ';') {
                parsed = parseNode(s, parsed.second + 1)
                children += parsed.first
            }
            index = parsed.second
        }
        require(s[index] == ')')
        return RuleNode.Group(operator, children) to index + 1
    }

    private fun parseCondition(s: String, start: Int): Pair<RuleCondition, Int> {
        val type = s[start]
        val argStart = start + 1
        // The argument ends at the next separator: `;`/`,` close a group, `#` introduces a leaf tag.
        val end = s.indexOfAny(charArrayOf(';', ')', '#'), argStart).let { if (it < 0) s.length else it }
        val argument = s.substring(argStart, end)
        return condition(type, argument) to end
    }

    private fun condition(type: Char, argument: String): RuleCondition =
        listCondition(type, argument) ?: singleCondition(type, argument)

    /** The conditions whose argument holds several values. */
    private fun listCondition(type: Char, argument: String): RuleCondition? =
        when (type) {
            'S' -> argument.split(':', limit = 2).let { RuleCondition.StateIs(it[0], it[1]) }
            'F' -> argument.split(':', limit = 3).let { RuleCondition.FieldIs(it[0], it[1], values(it[2])) }
            'P' -> RuleCondition.ProfileIs(values(argument))
            'H' -> RuleCondition.PlaceIs(values(argument))
            else -> null
        }

    private fun singleCondition(type: Char, argument: String): RuleCondition =
        when (type) {
            'E' -> RuleCondition.EnergyIs(Energy.fromStorage(argument) ?: error("bad energy"))
            'T' -> RuleCondition.AfterTime(LocalTime.parse(argument))
            'C' -> RuleCondition.Completed(argument)
            'D' -> RuleCondition.CalendarEventOn(LocalDate.parse(argument))
            'X' -> RuleCondition.IsClosed(argument)
            else -> error("bad condition")
        }

    private fun values(argument: String): Set<String> =
        argument
            .split(',')
            .map { unescape(it).trim() }
            .filter(String::isNotEmpty)
            .toSet()

    private fun list(values: Set<String>): String = values.joinToString(",") { escape(it) }

    private const val RESERVED = "%,;)#"

    private fun escape(value: String): String =
        buildString {
            value.forEach { char ->
                if (char in RESERVED) append('%').append(char.code.toString(HEX).padStart(2, '0')) else append(char)
            }
        }

    private fun unescape(value: String): String {
        if ('%' !in value) return value
        val out = StringBuilder()
        var index = 0
        while (index < value.length) {
            val hex = value.substring(minOf(index + 1, value.length), minOf(index + ESCAPE_LENGTH, value.length))
            if (value[index] == '%' && hex.length == 2 && hex.all(::isHexDigit)) {
                out.append(hex.toInt(HEX).toChar())
                index += ESCAPE_LENGTH
            } else {
                out.append(value[index])
                index++
            }
        }
        return out.toString()
    }

    private fun isHexDigit(char: Char): Boolean = char in '0'..'9' || char in 'a'..'f' || char in 'A'..'F'

    private const val HEX = 16
    private const val ESCAPE_LENGTH = 3
}
